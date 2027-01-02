package com.io.aaos.vehicle.dashboard.data.car

import android.car.Car
import android.content.Context
import android.os.Handler
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** @param generation 再接続で同じ [Car] が渡されても、別の接続として扱うための番号 */
internal data class Connected(val car: Car, val generation: Long)

/** CarServiceとの接続。切断中はnull。 */
@Singleton
internal class CarConnection @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:CarEventHandler private val handler: Handler
) {
    private val generation = AtomicLong()
    private val _state = MutableStateFlow<Connected?>(null)
    val state: StateFlow<Connected?> = _state.asStateFlow()

    fun start() {
        Car.createCar(context, handler, Car.CAR_WAIT_TIMEOUT_DO_NOT_WAIT, ::onLifecycleChanged)
    }

    fun onLifecycleChanged(car: Car, ready: Boolean) {
        val connected = if (ready) Connected(car, generation.incrementAndGet()) else null
        Log.i(TAG, if (connected == null) "disconnected" else "connected: generation=${connected.generation}")
        _state.value = connected
    }

    private companion object {
        const val TAG = "CarConnection"
    }
}
