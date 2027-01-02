package com.io.aaos.vehicle.dashboard.data.car

import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.car.hardware.property.CarPropertyManager.CarPropertyEventCallback
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.emitAll

internal class PropertySubscribeException(propertyId: Int) : Exception("propertyId=$propertyId")

internal interface PropertySubscriber {
    fun events(manager: CarPropertyManager, propertyId: Int, rateHz: Float): Flow<CarPropertyValue<*>>
}

/** API 33と34の方式。 */
@Suppress("DEPRECATION")
internal class LegacyPropertySubscriber : PropertySubscriber {
    override fun events(manager: CarPropertyManager, propertyId: Int, rateHz: Float): Flow<CarPropertyValue<*>> =
        propertyEvents(
            propertyId = propertyId,
            subscribe = { manager.registerCallback(it, propertyId, rateHz) },
            unsubscribe = { manager.unregisterCallback(it, propertyId) }
        )
}

/** API 35以降の方式。メソッドのない端末では [fallback] に切り替える。 */
internal class ModernPropertySubscriber(private val fallback: PropertySubscriber) : PropertySubscriber {
    override fun events(manager: CarPropertyManager, propertyId: Int, rateHz: Float): Flow<CarPropertyValue<*>> =
        propertyEvents(
            propertyId = propertyId,
            subscribe = { manager.subscribePropertyEvents(propertyId, rateHz, it) },
            unsubscribe = { manager.unsubscribePropertyEvents(propertyId, it) }
        ).catch { cause ->
            if (cause !is NoSuchMethodError) throw cause
            logFailure("PropertySubscriber", "subscribePropertyEvents", cause)
            emitAll(fallback.events(manager, propertyId, rateHz))
        }
}

private fun propertyEvents(
    propertyId: Int,
    subscribe: (CarPropertyEventCallback) -> Boolean,
    unsubscribe: (CarPropertyEventCallback) -> Unit
): Flow<CarPropertyValue<*>> = callbackFlow<CarPropertyValue<*>> {
    val callback =
        object : CarPropertyEventCallback {
            override fun onChangeEvent(value: CarPropertyValue<*>) {
                trySend(value)
            }

            // 値の書き込みの失敗を知らせるもので、読み取りだけのアプリには関係しない
            override fun onErrorEvent(propertyId: Int, areaId: Int) = Unit
        }
    if (!subscribe(callback)) close(PropertySubscribeException(propertyId))
    // 切断後の解除は失敗することがあるが、購読はすでにCarServiceと一緒に消えている
    awaitClose { runCatching { unsubscribe(callback) } }
}.conflate()
