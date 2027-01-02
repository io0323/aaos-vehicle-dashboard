package com.io.aaos.vehicle.dashboard.data.car

import android.car.Car
import android.car.drivingstate.CarUxRestrictions
import android.car.drivingstate.CarUxRestrictionsManager
import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction
import com.io.aaos.vehicle.dashboard.domain.repository.DrivingRestrictionRepository
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn

/** @param eventDispatcher Car APIの通知と同じスレッド */
@OptIn(ExperimentalCoroutinesApi::class)
internal class CarRestrictionRepository @Inject constructor(
    connection: CarConnection,
    @CarEventDispatcher eventDispatcher: CoroutineDispatcher,
    @CarScope scope: CoroutineScope
) : DrivingRestrictionRepository {
    // 画面に戻るたびに初期値の制限中へ戻り、詳細画面が閉じるのを防ぐ
    override val restriction: StateFlow<DrivingRestriction> =
        connection.state
            .flatMapLatest { connected ->
                connected?.restrictions()?.flowOn(eventDispatcher) ?: flowOf(DrivingRestriction.Restricted)
            }.stateIn(scope, SharingStarted.Eagerly, DrivingRestriction.Restricted)

    private fun Connected.restrictions(): Flow<DrivingRestriction> = callbackFlow {
        // 前の接続の「制限なし」を、読み取りが終わるまで残さない
        trySend(DrivingRestriction.Restricted)
        val manager =
            checkNotNull(car.getCarManager(Car.CAR_UX_RESTRICTION_SERVICE) as? CarUxRestrictionsManager) {
                "no CarUxRestrictionsManager"
            }
        manager.registerListener { trySend(it.toRestriction()) }
        // 通知と同じスレッドで読む。別のスレッドでは、読んだ後に始まった制限を古い値で上書きすることがある
        trySend(readCurrent(manager))
        awaitClose { runCatching { manager.unregisterListener() } }
    }.conflate().catch { cause ->
        logFailure(TAG, "restriction", cause)
        emit(DrivingRestriction.Restricted)
    }

    // 読めなくても登録は続け、次の通知で回復できるようにする。例外の種類はOSの版で違う
    @Suppress("TooGenericExceptionCaught")
    private fun readCurrent(manager: CarUxRestrictionsManager): DrivingRestriction = try {
        manager.currentCarUxRestrictions.toRestriction()
    } catch (e: RuntimeException) {
        logFailure(TAG, "restriction", e)
        DrivingRestriction.Restricted
    }

    private fun CarUxRestrictions?.toRestriction(): DrivingRestriction =
        if (this?.isRequiresDistractionOptimization == false) {
            DrivingRestriction.Unrestricted
        } else {
            DrivingRestriction.Restricted
        }

    private companion object {
        const val TAG = "CarRestriction"
    }
}
