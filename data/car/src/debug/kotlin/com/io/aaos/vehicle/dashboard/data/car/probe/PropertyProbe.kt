package com.io.aaos.vehicle.dashboard.data.car.probe

import android.car.Car
import android.car.VehiclePropertyIds
import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build

internal data class ProbeTarget(
    val name: String,
    val propertyId: Int,
    val permission: String,
    val minSdk: Int = Build.VERSION_CODES.TIRAMISU
)

internal data class ProbeResult(
    val target: ProbeTarget,
    val permissionGranted: Boolean,
    val config: String,
    val reading: String
) {
    override fun toString(): String {
        val permission = target.permission.substringAfterLast('.')
        val granted = if (permissionGranted) "granted" else "denied"
        return "${target.name}: config=$config, $permission=$granted, $reading"
    }
}

internal val probeTargets = listOf(
    ProbeTarget("PERF_VEHICLE_SPEED", VehiclePropertyIds.PERF_VEHICLE_SPEED, Car.PERMISSION_SPEED),
    ProbeTarget("EV_BATTERY_LEVEL", VehiclePropertyIds.EV_BATTERY_LEVEL, Car.PERMISSION_ENERGY),
    ProbeTarget(
        "EV_CURRENT_BATTERY_CAPACITY",
        VehiclePropertyIds.EV_CURRENT_BATTERY_CAPACITY,
        Car.PERMISSION_ENERGY,
        minSdk = Build.VERSION_CODES.UPSIDE_DOWN_CAKE
    ),
    ProbeTarget("INFO_EV_BATTERY_CAPACITY", VehiclePropertyIds.INFO_EV_BATTERY_CAPACITY, Car.PERMISSION_CAR_INFO),
    ProbeTarget("RANGE_REMAINING", VehiclePropertyIds.RANGE_REMAINING, Car.PERMISSION_ENERGY),
    ProbeTarget(
        "EV_BATTERY_INSTANTANEOUS_CHARGE_RATE",
        VehiclePropertyIds.EV_BATTERY_INSTANTANEOUS_CHARGE_RATE,
        Car.PERMISSION_ENERGY
    ),
    ProbeTarget("EV_CHARGE_PORT_CONNECTED", VehiclePropertyIds.EV_CHARGE_PORT_CONNECTED, Car.PERMISSION_ENERGY_PORTS),
    ProbeTarget("GEAR_SELECTION", VehiclePropertyIds.GEAR_SELECTION, Car.PERMISSION_POWERTRAIN),
    ProbeTarget("PARKING_BRAKE_ON", VehiclePropertyIds.PARKING_BRAKE_ON, Car.PERMISSION_POWERTRAIN),
    ProbeTarget(
        "ENV_OUTSIDE_TEMPERATURE",
        VehiclePropertyIds.ENV_OUTSIDE_TEMPERATURE,
        Car.PERMISSION_EXTERIOR_ENVIRONMENT
    ),
    ProbeTarget("INFO_MAKE", VehiclePropertyIds.INFO_MAKE, Car.PERMISSION_CAR_INFO),
    ProbeTarget("INFO_MODEL", VehiclePropertyIds.INFO_MODEL, Car.PERMISSION_CAR_INFO),
    ProbeTarget("INFO_MODEL_YEAR", VehiclePropertyIds.INFO_MODEL_YEAR, Car.PERMISSION_CAR_INFO)
)

/** 読み取りに数秒かかることがあるため、メインスレッドから呼ばない。 */
internal fun probe(context: Context, manager: CarPropertyManager, target: ProbeTarget): ProbeResult {
    val granted = context.checkSelfPermission(target.permission) == PackageManager.PERMISSION_GRANTED
    if (Build.VERSION.SDK_INT < target.minSdk) {
        val skipped = "skipped(API<${target.minSdk})"
        return ProbeResult(target, granted, skipped, skipped)
    }
    return ProbeResult(
        target = target,
        permissionGranted = granted,
        config = describe { if (manager.getCarPropertyConfig(target.propertyId) != null) "present" else "null" },
        // configがnullでも読み、どの例外になるかを記録する
        reading = describe { describeValue(manager.getProperty<Any>(target.propertyId, GLOBAL_AREA_ID)) }
    )
}

private const val GLOBAL_AREA_ID = 0

// 代わりのgetPropertyStatusはAPI 35以降にしかない
@Suppress("DEPRECATION")
private fun describeValue(property: CarPropertyValue<*>?): String {
    if (property == null) return "value=null"
    val status = when (property.status) {
        CarPropertyValue.STATUS_AVAILABLE -> "AVAILABLE"
        CarPropertyValue.STATUS_UNAVAILABLE -> "UNAVAILABLE"
        CarPropertyValue.STATUS_ERROR -> "ERROR"
        else -> property.status.toString()
    }
    return "status=$status, value=${property.value}"
}

// Car APIが投げる例外の種類そのものを調べる画面なので、型を絞らずに受けて記録する
@Suppress("TooGenericExceptionCaught")
private fun describe(read: () -> String): String = try {
    read()
} catch (e: RuntimeException) {
    "exception=${e.javaClass.simpleName}"
}
