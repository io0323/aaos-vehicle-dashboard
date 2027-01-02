package com.io.aaos.vehicle.dashboard.data.car

import android.car.Car
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.content.Context
import android.content.pm.PackageManager
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

@Suppress("DEPRECATION")
internal fun propertyValue(
    value: Any?,
    timestamp: Long = 0,
    status: Int = CarPropertyValue.STATUS_AVAILABLE
): CarPropertyValue<*> = mockk<CarPropertyValue<Any?>> {
    every { this@mockk.value } returns value
    every { this@mockk.timestamp } returns timestamp
    every { this@mockk.status } returns status
}

/** 車両側の代わり。登録していないプロパティは、対応なしになる。 */
internal class FakeVehicle {
    val readings = mutableMapOf<Int, () -> CarPropertyValue<*>>()
    val deniedPermissions = mutableSetOf<String>()

    val manager: CarPropertyManager =
        mockk {
            every { getCarPropertyConfig(any()) } answers
                { if (firstArg<Int>() in readings) mockk() else null }
            every { getProperty<Any>(any<Int>(), any<Int>()) } answers
                {
                    @Suppress("UNCHECKED_CAST")
                    readings.getValue(firstArg()).invoke() as CarPropertyValue<Any>
                }
        }

    val car: Car = mockk { every { getCarManager(Car.PROPERTY_SERVICE) } returns manager }

    val context: Context =
        mockk {
            every { checkSelfPermission(any()) } answers
                {
                    val isDenied = firstArg<String>() in deniedPermissions
                    if (isDenied) PackageManager.PERMISSION_DENIED else PackageManager.PERMISSION_GRANTED
                }
        }

    operator fun set(property: VehicleProperty<*>, value: Any) = set(property, value, timestamp = 0)

    fun set(property: VehicleProperty<*>, value: Any, timestamp: Long) {
        val source = propertyValue(value, timestamp)
        readings[property.id] = { source }
    }

    fun fail(property: VehicleProperty<*>) {
        readings[property.id] = { throw IllegalStateException("broken") }
    }
}

/** 購読の開始と解除を数え、通知を好きなときに送る。 */
internal class FakeSubscriber : PropertySubscriber {
    private val senders = mutableMapOf<Int, (CarPropertyValue<*>) -> Unit>()
    val failures = mutableMapOf<Int, Exception>()
    val rates = mutableMapOf<Int, Float>()
    var subscribeCount = 0
        private set

    val active: Set<Int>
        get() = senders.keys

    override fun events(manager: CarPropertyManager, propertyId: Int, rateHz: Float): Flow<CarPropertyValue<*>> =
        callbackFlow {
            failures[propertyId]?.let { throw it }
            subscribeCount++
            rates[propertyId] = rateHz
            senders[propertyId] = { trySend(it) }
            awaitClose { senders.remove(propertyId) }
        }

    fun send(property: VehicleProperty<*>, value: Any, timestamp: Long) =
        senders.getValue(property.id).invoke(propertyValue(value, timestamp))
}
