package com.io.aaos.vehicle.dashboard.data.car

import android.car.Car
import android.car.VehicleGear
import android.car.VehiclePropertyIds
import android.car.hardware.property.CarPropertyManager
import android.os.Build
import com.io.aaos.vehicle.dashboard.domain.model.Celsius
import com.io.aaos.vehicle.dashboard.domain.model.Gear
import com.io.aaos.vehicle.dashboard.domain.model.Meters
import com.io.aaos.vehicle.dashboard.domain.model.MetersPerSecond
import com.io.aaos.vehicle.dashboard.domain.model.Milliwatts
import com.io.aaos.vehicle.dashboard.domain.model.WattHours

/**
 * 1つのプロパティの読み方。
 *
 * @param rateHz nullなら購読せず、読み取りだけを行う
 * @param convert 型や値が想定と違うときはnullを返す
 */
internal class VehicleProperty<T : Any>(
    val name: String,
    val id: Int,
    val permission: String,
    val rateHz: Float? = null,
    val minSdk: Int = Build.VERSION_CODES.TIRAMISU,
    val convert: (Any?) -> T?
)

/** 詳細設計書3章の表。 */
internal object VehicleProperties {
    private const val SPEED_RATE_HZ = 5f
    private const val DEFAULT_RATE_HZ = 1f
    private const val ON_CHANGE = CarPropertyManager.SENSOR_RATE_ONCHANGE

    val speed =
        VehicleProperty(
            "PERF_VEHICLE_SPEED",
            VehiclePropertyIds.PERF_VEHICLE_SPEED,
            Car.PERMISSION_SPEED,
            SPEED_RATE_HZ
        ) { finite(it)?.let(::MetersPerSecond) }

    val batteryLevel =
        VehicleProperty(
            "EV_BATTERY_LEVEL",
            VehiclePropertyIds.EV_BATTERY_LEVEL,
            Car.PERMISSION_ENERGY,
            DEFAULT_RATE_HZ
        ) { finite(it)?.let(::WattHours) }

    val currentCapacity =
        VehicleProperty(
            "EV_CURRENT_BATTERY_CAPACITY",
            VehiclePropertyIds.EV_CURRENT_BATTERY_CAPACITY,
            Car.PERMISSION_ENERGY,
            ON_CHANGE,
            minSdk = Build.VERSION_CODES.UPSIDE_DOWN_CAKE
        ) { finite(it)?.let(::WattHours) }

    val initialCapacity =
        VehicleProperty(
            "INFO_EV_BATTERY_CAPACITY",
            VehiclePropertyIds.INFO_EV_BATTERY_CAPACITY,
            Car.PERMISSION_CAR_INFO
        ) { finite(it)?.let(::WattHours) }

    val range =
        VehicleProperty(
            "RANGE_REMAINING",
            VehiclePropertyIds.RANGE_REMAINING,
            Car.PERMISSION_ENERGY,
            DEFAULT_RATE_HZ
        ) { finite(it)?.let(::Meters) }

    val chargeRate =
        VehicleProperty(
            "EV_BATTERY_INSTANTANEOUS_CHARGE_RATE",
            VehiclePropertyIds.EV_BATTERY_INSTANTANEOUS_CHARGE_RATE,
            Car.PERMISSION_ENERGY,
            DEFAULT_RATE_HZ
        ) { finite(it)?.let(::Milliwatts) }

    val chargePortConnected =
        VehicleProperty(
            "EV_CHARGE_PORT_CONNECTED",
            VehiclePropertyIds.EV_CHARGE_PORT_CONNECTED,
            Car.PERMISSION_ENERGY_PORTS,
            ON_CHANGE
        ) { it as? Boolean }

    val gear =
        VehicleProperty(
            "GEAR_SELECTION",
            VehiclePropertyIds.GEAR_SELECTION,
            Car.PERMISSION_POWERTRAIN,
            ON_CHANGE
        ) { (it as? Int)?.let(::gearOf) }

    val parkingBrake =
        VehicleProperty(
            "PARKING_BRAKE_ON",
            VehiclePropertyIds.PARKING_BRAKE_ON,
            Car.PERMISSION_POWERTRAIN,
            ON_CHANGE
        ) { it as? Boolean }

    val outsideTemperature =
        VehicleProperty(
            "ENV_OUTSIDE_TEMPERATURE",
            VehiclePropertyIds.ENV_OUTSIDE_TEMPERATURE,
            Car.PERMISSION_EXTERIOR_ENVIRONMENT,
            DEFAULT_RATE_HZ
        ) { finite(it)?.let(::Celsius) }

    val make = VehicleProperty("INFO_MAKE", VehiclePropertyIds.INFO_MAKE, Car.PERMISSION_CAR_INFO) { text(it) }

    val model = VehicleProperty("INFO_MODEL", VehiclePropertyIds.INFO_MODEL, Car.PERMISSION_CAR_INFO) { text(it) }

    val modelYear =
        VehicleProperty("INFO_MODEL_YEAR", VehiclePropertyIds.INFO_MODEL_YEAR, Car.PERMISSION_CAR_INFO) { value ->
            (value as? Int)?.takeIf { it > 0 }
        }

    private fun finite(value: Any?): Float? = (value as? Float)?.takeIf { it.isFinite() }

    private fun text(value: Any?): String? = (value as? String)?.takeIf { it.isNotBlank() }

    private fun gearOf(value: Int): Gear = when (value) {
        VehicleGear.GEAR_PARK -> Gear.Park
        VehicleGear.GEAR_REVERSE -> Gear.Reverse
        VehicleGear.GEAR_NEUTRAL -> Gear.Neutral
        VehicleGear.GEAR_DRIVE -> Gear.Drive
        else -> Gear.Other
    }
}
