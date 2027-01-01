package com.io.aaos.vehicle.dashboard.domain.usecase

import com.io.aaos.vehicle.dashboard.domain.model.ChargingState
import com.io.aaos.vehicle.dashboard.domain.model.Meters
import com.io.aaos.vehicle.dashboard.domain.model.MetersPerSecond
import com.io.aaos.vehicle.dashboard.domain.model.Milliwatts
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.WattHours
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DriveCalculationsTest {
    private val capacity = WattHours(60_000f)

    @Test
    fun `T-01 車速は絶対値を四捨五入したkmhになる`() {
        assertEquals(0, displaySpeed(MetersPerSecond(0f), UnitSystem.Metric))
        assertEquals(7, displaySpeed(MetersPerSecond(-2.0f), UnitSystem.Metric))
        assertEquals(100, displaySpeed(MetersPerSecond(27.78f), UnitSystem.Metric))
    }

    @Test
    fun `T-01 車速はmphでも絶対値を四捨五入する`() {
        assertEquals(0, displaySpeed(MetersPerSecond(0f), UnitSystem.Imperial))
        assertEquals(4, displaySpeed(MetersPerSecond(-2.0f), UnitSystem.Imperial))
        assertEquals(62, displaySpeed(MetersPerSecond(27.78f), UnitSystem.Imperial))
    }

    @Test
    fun `T-02 容量60000Whで0から100までの全整数が一致する`() {
        val percents = (0..100).toList()

        assertEquals(percents, percents.map { batteryPercent(WattHours(it * 600f), capacity) })
    }

    @Test
    fun `T-02 端数は切り捨て0から100に収める`() {
        assertEquals(20, batteryPercent(WattHours(12_594f), capacity))
        assertEquals(100, batteryPercent(WattHours(66_000f), capacity))
        assertEquals(0, batteryPercent(WattHours(-600f), capacity))
    }

    @Test
    fun `T-02 容量が0以下か有限でない値なら計算しない`() {
        val level = WattHours(30_000f)

        assertNull(batteryPercent(level, WattHours(0f)))
        assertNull(batteryPercent(level, WattHours(-60_000f)))
        for (broken in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            assertNull(batteryPercent(level, WattHours(broken)))
            assertNull(batteryPercent(WattHours(broken), capacity))
        }
    }

    @Test
    fun `T-03 20で警告し21では前の状態を保ち22で解除する`() {
        assertFalse(nextBatteryWarning(previous = false, percent = 21))
        assertTrue(nextBatteryWarning(previous = false, percent = 20))
        assertTrue(nextBatteryWarning(previous = true, percent = 21))
        assertFalse(nextBatteryWarning(previous = true, percent = 22))
    }

    @Test
    fun `T-03 残量がなければ警告を解除する`() {
        assertFalse(nextBatteryWarning(previous = true, percent = null))
    }

    @Test
    fun `T-04 未接続なら回生中でも充電にしない`() {
        assertEquals(ChargingState.Disconnected, chargingState(connected = false, rate = Milliwatts(50_000_000f)))
        assertEquals(ChargingState.Disconnected, chargingState(connected = false, rate = null))
    }

    @Test
    fun `T-04 接続中で電力が正のときだけ充電中にする`() {
        assertEquals(ChargingState.Connected, chargingState(connected = true, rate = null))
        assertEquals(ChargingState.Connected, chargingState(connected = true, rate = Milliwatts(0f)))
        assertEquals(ChargingState.Connected, chargingState(connected = true, rate = Milliwatts(-1_000_000f)))
        assertEquals(
            ChargingState.Charging(kilowatts = 50f),
            chargingState(connected = true, rate = Milliwatts(50_000_000f))
        )
    }

    @Test
    fun `航続可能距離は変換してから切り捨てる`() {
        assertEquals(92, displayRange(Meters(92_000f), UnitSystem.Metric))
        assertEquals(91, displayRange(Meters(91_999f), UnitSystem.Metric))
        assertEquals(57, displayRange(Meters(92_000f), UnitSystem.Imperial))
        assertEquals(0, displayRange(Meters(1_609f), UnitSystem.Imperial))
        assertEquals(1, displayRange(Meters(1_610f), UnitSystem.Imperial))
    }
}
