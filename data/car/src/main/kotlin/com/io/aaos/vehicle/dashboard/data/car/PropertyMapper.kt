package com.io.aaos.vehicle.dashboard.data.car

import android.car.hardware.CarPropertyValue
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import javax.inject.Inject

internal class PropertyMapper @Inject constructor() {
    // 代わりのgetPropertyStatusはAPI 35以降にしかない
    @Suppress("DEPRECATION")
    fun <T : Any> map(property: VehicleProperty<T>, source: CarPropertyValue<*>): VehicleValue<T> {
        if (source.status != CarPropertyValue.STATUS_AVAILABLE) return VehicleValue.Unavailable
        return property.convert(source.value)?.let { VehicleValue.Available(it) } ?: VehicleValue.Unavailable
    }
}
