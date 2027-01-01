package com.io.aaos.vehicle.dashboard.data.fake

import com.io.aaos.vehicle.dashboard.domain.model.Celsius
import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction.Restricted
import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction.Unrestricted
import com.io.aaos.vehicle.dashboard.domain.model.Gear
import com.io.aaos.vehicle.dashboard.domain.model.MetersPerSecond
import com.io.aaos.vehicle.dashboard.domain.model.Milliwatts
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Available
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.PermissionDenied
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unavailable
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unsupported
import com.io.aaos.vehicle.dashboard.domain.model.mapValue
import com.io.aaos.vehicle.dashboard.domain.usecase.displayRange
import com.io.aaos.vehicle.dashboard.domain.usecase.displaySpeed
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import org.junit.Assert.assertEquals
import org.junit.Test

class DemoScenarioTest {
    private fun at(second: Int) = DemoScenario.frameAt(second.seconds)

    private fun speedAt(second: Int) = at(second).snapshot.speed.mapValue { displaySpeed(it, UnitSystem.Metric) }

    @Test
    fun `T-12 車速は時点の間を直線で補う`() {
        assertEquals(
            listOf(0, 0, 20, 40, 60, 80, 70, 60, 0).map { Available(it) },
            listOf(0, 6, 18, 30, 45, 60, 80, 100, 115).map(::speedAt)
        )
    }

    @Test
    fun `T-12 走行制限は6秒から120秒の前までと切断中だけ有効になる`() {
        val restricted = (0 until 240).filter { at(it).restriction == Restricted }

        assertEquals((6 until 120) + (225 until 240), restricted)
        assertEquals(Unrestricted, DemoScenario.frameAt(5_999.milliseconds).restriction)
    }

    @Test
    fun `T-12 ギアとブレーキは直前の時点の値を保つ`() {
        assertEquals(Available(Gear.Park), at(4).snapshot.gear)
        assertEquals(Available(true), at(4).snapshot.parkingBrakeOn)
        assertEquals(Available(Gear.Drive), at(119).snapshot.gear)
        assertEquals(Available(false), at(5).snapshot.parkingBrakeOn)
        assertEquals(Available(Gear.Park), at(120).snapshot.gear)
    }

    @Test
    fun `T-12 航続可能距離は残量1パーセントあたり4kmになる`() {
        assertEquals(
            listOf(92, 76, 96).map { Available(it) },
            listOf(0, 120, 175).map {
                at(it).snapshot.range.mapValue { range -> displayRange(range, UnitSystem.Metric) }
            }
        )
    }

    @Test
    fun `T-12 ケーブルは120秒から180秒まで接続し充電は125秒から175秒まで続く`() {
        val seconds = 0 until 225
        val connected = seconds.filter { at(it).snapshot.chargePortConnected == Available(true) }
        val charging = seconds.filter { at(it).snapshot.chargeRate == Available(Milliwatts(50_000_000f)) }

        assertEquals((120 until 180).toList(), connected)
        assertEquals((125 until 175).toList(), charging)
    }

    @Test
    fun `T-12 異常の場面は取得不可と未対応と権限なしを順に再現する`() {
        assertEquals(Unavailable, at(180).snapshot.speed)
        assertEquals(Unavailable, at(194).snapshot.speed)
        assertEquals(Available(MetersPerSecond(0f)), at(195).snapshot.speed)
        assertEquals(Available(Celsius(22f)), at(194).snapshot.outsideTemperature)
        assertEquals(Unsupported, at(195).snapshot.outsideTemperature)

        val denied = at(210).snapshot
        assertEquals(
            List(4) { PermissionDenied },
            listOf(denied.speed, denied.batteryLevel, denied.range, denied.chargeRate)
        )
        assertEquals(Available(Gear.Park), denied.gear)
    }

    @Test
    fun `T-12 225秒からの切断では全項目が取得不可で制限中になる`() {
        for (second in 225 until 240) {
            assertEquals(DemoFrame(VehicleSnapshot.Unavailable, Restricted), at(second))
        }
    }

    @Test
    fun `T-12 240秒で0秒へ戻る`() {
        assertEquals(at(0), at(240))
        assertEquals(at(75), at(240 * 3 + 75))
    }
}
