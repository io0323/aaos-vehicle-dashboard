package com.io.aaos.vehicle.dashboard.data.car

import android.car.hardware.property.CarPropertyManager
import android.util.Log
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import javax.inject.Inject
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.withTimeoutOrNull

/** 1つのプロパティを4状態の値にする。読み取りに数秒かかることがあるため、IO用のスレッドで使う。 */
@OptIn(ExperimentalCoroutinesApi::class)
internal class PropertyReader @Inject constructor(
    private val gate: PropertyGate,
    private val subscriber: PropertySubscriber,
    private val mapper: PropertyMapper,
    private val clock: ElapsedClock
) {
    /** 権限と対応を確かめながら、通知と読み直しのうち新しい方を流す。 */
    fun <T : Any> observe(
        manager: CarPropertyManager,
        refreshes: Flow<Unit>,
        property: VehicleProperty<T>
    ): Flow<VehicleValue<T>> = rereads(refreshes)
        .map { gate.check(manager, property) }
        .distinctUntilChanged()
        .flatMapLatest { access ->
            when (access) {
                PropertyAccess.PermissionDenied -> flowOf(VehicleValue.PermissionDenied)
                PropertyAccess.Unsupported -> flowOf(VehicleValue.Unsupported)
                PropertyAccess.Allowed -> values(manager, refreshes, property)
            }
        }.retryWhen { cause, _ ->
            // 1項目の失敗で、ほかの項目を止めない
            if (cause !is Exception) return@retryWhen false
            logFailure(TAG, property.name, cause)
            emit(VehicleValue.Unavailable)
            withTimeoutOrNull(REREAD_INTERVAL) { refreshes.first() }
            true
        }.distinctUntilChanged()

    private fun <T : Any> values(
        manager: CarPropertyManager,
        refreshes: Flow<Unit>,
        property: VehicleProperty<T>
    ): Flow<VehicleValue<T>> {
        val events =
            property.rateHz?.let { rateHz ->
                subscriber.events(manager, property.id, rateHz).map {
                    Update.Received(mapper.map(property, it), it.timestamp)
                }
            } ?: emptyFlow()
        return merge(events, rereads(refreshes).map { reread(manager, property) })
            .scan(Latest<T>()) { latest, update -> latest.next(update) }
            .mapNotNull { it.value }
    }

    private fun <T : Any> reread(manager: CarPropertyManager, property: VehicleProperty<T>): Update<T> {
        val startedAt = clock.elapsedNanos()
        val source = read(manager, property) ?: return Update.Failed(startedAt)
        return Update.Received(mapper.map(property, source), source.timestamp)
    }

    fun <T : Any> readOnce(manager: CarPropertyManager, property: VehicleProperty<T>): VehicleValue<T> =
        when (gate.check(manager, property)) {
            PropertyAccess.PermissionDenied -> VehicleValue.PermissionDenied

            PropertyAccess.Unsupported -> VehicleValue.Unsupported

            PropertyAccess.Allowed ->
                read(manager, property)?.let { mapper.map(property, it) } ?: VehicleValue.Unavailable
        }

    // 投げられる例外の種類はOSの版で違い、どれでも「取得不可」にする。中断関数は呼ばないため、中断は混ざらない
    @Suppress("TooGenericExceptionCaught")
    private fun read(manager: CarPropertyManager, property: VehicleProperty<*>) = try {
        manager.getProperty<Any>(property.id, GLOBAL_AREA_ID)
    } catch (e: RuntimeException) {
        logFailure(TAG, property.name, e)
        null
    }

    /** 受け取り始めた直後、30秒ごと、読み直しを頼まれるたびに流れる。 */
    private fun rereads(refreshes: Flow<Unit>): Flow<Unit> = merge(
        refreshes,
        flow {
            while (true) {
                emit(Unit)
                delay(REREAD_INTERVAL)
            }
        }
    )

    private companion object {
        const val TAG = "PropertyReader"
        const val GLOBAL_AREA_ID = 0
        val REREAD_INTERVAL = 30.seconds
    }
}

/** 車両の値を残さないよう、例外は種類だけを出す。 */
internal fun logFailure(tag: String, target: String, cause: Throwable) {
    Log.w(tag, "$target: ${cause.javaClass.simpleName}")
}

private sealed interface Update<out T> {
    data class Received<T>(val value: VehicleValue<T>, val timestamp: Long) : Update<T>

    data class Failed(val startedAt: Long) : Update<Nothing>
}

/** 通知と読み直しは別々に届くため、取得時刻の新しい方を残す。 */
private data class Latest<T>(val value: VehicleValue<T>? = null, val timestamp: Long = Long.MIN_VALUE) {
    fun next(update: Update<T>): Latest<T> = when (update) {
        is Update.Received -> if (update.timestamp < timestamp) this else Latest(update.value, update.timestamp)

        // 読んでいる間に通知が届いていれば、失敗の方が古い。
        // 時刻は変えない。値が変わらなければ、回復しても同じ時刻の値が返るため
        is Update.Failed -> if (update.startedAt < timestamp) this else copy(value = VehicleValue.Unavailable)
    }
}
