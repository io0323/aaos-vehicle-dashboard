package com.io.aaos.vehicle.dashboard.data.car

import android.car.Car
import android.car.hardware.property.CarPropertyManager
import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import com.io.aaos.vehicle.dashboard.domain.model.WattHours
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.shareIn

@OptIn(ExperimentalCoroutinesApi::class)
internal class CarVehicleRepository @Inject constructor(
    private val connection: CarConnection,
    private val reader: PropertyReader,
    @CarIoDispatcher ioDispatcher: CoroutineDispatcher,
    @CarScope scope: CoroutineScope
) : VehicleRepository {
    private val refreshes =
        MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    private val sharedSnapshot =
        connection.state
            .flatMapLatest { connected -> connected?.snapshots() ?: flowOf(VehicleSnapshot.Unavailable) }
            .flowOn(ioDispatcher)
            .shareIn(
                scope,
                SharingStarted.WhileSubscribed(STOP_TIMEOUT.inWholeMilliseconds, replayExpirationMillis = 0),
                replay = 1
            )

    // 停止の猶予のうちに画面へ戻ると購読が続いているため、表示のたびに読み直しを頼む
    override val snapshot: Flow<VehicleSnapshot> = sharedSnapshot.onStart { refresh() }.distinctUntilChanged()

    override val vehicleInfo: Flow<VehicleInfo> =
        connection.state
            .flatMapLatest { connected -> connected?.vehicleInfo() ?: flowOf(VehicleInfo.Unavailable) }
            .flowOn(ioDispatcher)

    override suspend fun refresh() {
        refreshes.emit(Unit)
    }

    private fun Connected.snapshots(): Flow<VehicleSnapshot> = flow {
        val manager = propertyManager()
        emitAll(
            merge(
                reader.observe(manager, refreshes, VehicleProperties.speed).asUpdate { copy(speed = it) },
                reader.observe(manager, refreshes, VehicleProperties.gear).asUpdate { copy(gear = it) },
                reader.observe(manager, refreshes, VehicleProperties.parkingBrake).asUpdate {
                    copy(parkingBrakeOn = it)
                },
                reader.observe(manager, refreshes, VehicleProperties.batteryLevel).asUpdate { copy(batteryLevel = it) },
                observeCapacity(manager).asUpdate { copy(batteryCapacity = it) },
                reader.observe(manager, refreshes, VehicleProperties.range).asUpdate { copy(range = it) },
                reader.observe(manager, refreshes, VehicleProperties.chargeRate).asUpdate { copy(chargeRate = it) },
                reader.observe(manager, refreshes, VehicleProperties.chargePortConnected).asUpdate {
                    copy(chargePortConnected = it)
                },
                reader.observe(manager, refreshes, VehicleProperties.outsideTemperature).asUpdate {
                    copy(outsideTemperature = it)
                }
            ).scan(VehicleSnapshot.Unavailable) { snapshot, update -> snapshot.update() }
        )
    }.catch { cause ->
        logFailure(TAG, "snapshot", cause)
        emit(VehicleSnapshot.Unavailable)
    }

    private fun <T> Flow<VehicleValue<T>>.asUpdate(
        update: VehicleSnapshot.(VehicleValue<T>) -> VehicleSnapshot
    ): Flow<VehicleSnapshot.() -> VehicleSnapshot> = map { value -> { update(value) } }

    /**
     * 両方の結果が出るまで流さない。新車時の容量で先に計算すると、残量が一瞬低く出て、
     * 消えない警告が始まることがある。
     */
    private fun observeCapacity(manager: CarPropertyManager): Flow<VehicleValue<WattHours>> = combine(
        reader.observe(manager, refreshes, VehicleProperties.currentCapacity),
        reader.observe(manager, refreshes, VehicleProperties.initialCapacity),
        ::selectCapacity
    ).distinctUntilChanged()

    private fun Connected.vehicleInfo(): Flow<VehicleInfo> = flow {
        emit(VehicleInfo.Unavailable)
        val manager = propertyManager()
        emit(
            VehicleInfo(
                make = reader.readOnce(manager, VehicleProperties.make),
                model = reader.readOnce(manager, VehicleProperties.model),
                modelYear = reader.readOnce(manager, VehicleProperties.modelYear)
            )
        )
    }.catch { cause ->
        logFailure(TAG, "vehicleInfo", cause)
        emit(VehicleInfo.Unavailable)
    }

    private fun Connected.propertyManager() =
        checkNotNull(car.getCarManager(Car.PROPERTY_SERVICE) as? CarPropertyManager) { "no CarPropertyManager" }

    private companion object {
        const val TAG = "CarVehicleRepository"
        val STOP_TIMEOUT = 5.seconds
    }
}

/** 劣化を反映した今の容量を優先する。0は「不明」を表すため使わない。 */
internal fun selectCapacity(
    current: VehicleValue<WattHours>,
    initial: VehicleValue<WattHours>
): VehicleValue<WattHours> = when {
    current is VehicleValue.Available && current.value.value > 0f -> current
    initial is VehicleValue.Available || current == VehicleValue.Unsupported -> initial
    else -> current
}
