package com.io.aaos.vehicle.dashboard.data.car

import android.car.VehicleGear
import android.car.hardware.CarPropertyValue
import com.io.aaos.vehicle.dashboard.domain.model.Celsius
import com.io.aaos.vehicle.dashboard.domain.model.Gear
import com.io.aaos.vehicle.dashboard.domain.model.Meters
import com.io.aaos.vehicle.dashboard.domain.model.MetersPerSecond
import com.io.aaos.vehicle.dashboard.domain.model.Milliwatts
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Available
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unavailable
import com.io.aaos.vehicle.dashboard.domain.model.WattHours
import org.junit.Assert.assertEquals
import org.junit.Test

class PropertyMapperTest {
    private val mapper = PropertyMapper()

    private fun map(property: VehicleProperty<*>, value: Any?) = mapper.map(property, propertyValue(value))

    private val samples: List<Triple<VehicleProperty<*>, Any, Any>> =
        listOf(
            Triple(VehicleProperties.speed, -2f, MetersPerSecond(-2f)),
            Triple(VehicleProperties.batteryLevel, 30_000f, WattHours(30_000f)),
            Triple(VehicleProperties.currentCapacity, 58_000f, WattHours(58_000f)),
            Triple(VehicleProperties.initialCapacity, 60_000f, WattHours(60_000f)),
            Triple(VehicleProperties.range, 200_000f, Meters(200_000f)),
            Triple(VehicleProperties.chargeRate, -5_000_000f, Milliwatts(-5_000_000f)),
            Triple(VehicleProperties.chargePortConnected, true, true),
            Triple(VehicleProperties.gear, VehicleGear.GEAR_DRIVE, Gear.Drive),
            Triple(VehicleProperties.parkingBrake, false, false),
            Triple(VehicleProperties.outsideTemperature, -3.5f, Celsius(-3.5f)),
            Triple(VehicleProperties.make, "Maker", "Maker"),
            Triple(VehicleProperties.model, "Model", "Model"),
            Triple(VehicleProperties.modelYear, 2027, 2027)
        )

    @Test
    fun `T-08 全プロパティを型と単位を保って変換する`() {
        assertEquals(13, samples.map { it.first.id }.distinct().size)
        for ((property, raw, expected) in samples) {
            assertEquals(property.name, Available(expected), map(property, raw))
        }
    }

    @Test
    fun `T-08 STATUS_AVAILABLE以外は値があっても捨てる`() {
        val statuses =
            listOf(
                CarPropertyValue.STATUS_UNAVAILABLE,
                CarPropertyValue.STATUS_ERROR,
                CarPropertyValue.STATUS_NOT_AVAILABLE_GENERAL
            )
        for ((property, raw, _) in samples) {
            for (status in statuses) {
                assertEquals(property.name, Unavailable, mapper.map(property, propertyValue(raw, status = status)))
            }
        }
    }

    @Test
    fun `T-08 型が違う値とnullは取得不可にする`() {
        for ((property, _, _) in samples) {
            assertEquals(property.name, Unavailable, map(property, 1L))
            assertEquals(property.name, Unavailable, map(property, null))
        }
    }

    @Test
    fun `T-08 ギアはPとRとNとDだけを区別し、それ以外をOtherにする`() {
        val expected =
            mapOf(
                VehicleGear.GEAR_PARK to Gear.Park,
                VehicleGear.GEAR_REVERSE to Gear.Reverse,
                VehicleGear.GEAR_NEUTRAL to Gear.Neutral,
                VehicleGear.GEAR_DRIVE to Gear.Drive,
                VehicleGear.GEAR_FIRST to Gear.Other,
                VehicleGear.GEAR_UNKNOWN to Gear.Other,
                -1 to Gear.Other
            )

        for ((raw, gear) in expected) assertEquals(Available(gear), map(VehicleProperties.gear, raw))
    }

    @Test
    fun `T-08 有限でない数と空の文字列と0以下の年式は取得不可にする`() {
        for (broken in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertEquals(Unavailable, map(VehicleProperties.speed, broken))
        }
        assertEquals(Unavailable, map(VehicleProperties.make, ""))
        assertEquals(Unavailable, map(VehicleProperties.modelYear, 0))
    }

    @Test
    fun `T-08 容量は今の容量を優先し、取れないか0なら新車時の容量を使う`() {
        val current = Available(WattHours(58_000f))
        val initial = Available(WattHours(60_000f))

        assertEquals(current, selectCapacity(current, initial))
        assertEquals(initial, selectCapacity(Unavailable, initial))
        assertEquals(initial, selectCapacity(Available(WattHours(0f)), initial))
    }
}
