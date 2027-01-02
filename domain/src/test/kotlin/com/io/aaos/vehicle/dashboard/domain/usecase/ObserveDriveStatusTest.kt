package com.io.aaos.vehicle.dashboard.domain.usecase

import com.io.aaos.vehicle.dashboard.domain.TestSettingsRepository
import com.io.aaos.vehicle.dashboard.domain.TestVehicleRepository
import com.io.aaos.vehicle.dashboard.domain.model.Celsius
import com.io.aaos.vehicle.dashboard.domain.model.ChargingState
import com.io.aaos.vehicle.dashboard.domain.model.DriveStatus
import com.io.aaos.vehicle.dashboard.domain.model.Gear
import com.io.aaos.vehicle.dashboard.domain.model.Meters
import com.io.aaos.vehicle.dashboard.domain.model.MetersPerSecond
import com.io.aaos.vehicle.dashboard.domain.model.Milliwatts
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Available
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.PermissionDenied
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unavailable
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unsupported
import com.io.aaos.vehicle.dashboard.domain.model.WattHours
import com.io.aaos.vehicle.dashboard.domain.parkedSnapshot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveDriveStatusTest {
    private val settings = TestSettingsRepository()

    private suspend fun statusOf(snapshot: VehicleSnapshot): DriveStatus = ObserveDriveStatus(
        TestVehicleRepository(flowOf(snapshot)),
        settings,
        EvaluateBatteryWarning(CalculateBatteryPercent())
    )().first()

    private val parked =
        DriveStatus(
            speed = Available(0),
            gear = Available(Gear.Park),
            batteryPercent = Available(50),
            batteryWarning = false,
            range = Available(200),
            unit = UnitSystem.Metric,
            outsideTemperature = Available(22),
            parkingBrakeOn = Available(true),
            charging = Available(ChargingState.Disconnected)
        )

    @Test
    fun `全項目を表示用の値にまとめる`() = runTest { assertEquals(parked, statusOf(parkedSnapshot)) }

    @Test
    fun `T-01 単位の設定を車速と航続可能距離に反映する`() = runTest {
        settings.setUnitSystem(UnitSystem.Imperial)

        val status = statusOf(parkedSnapshot.copy(speed = Available(MetersPerSecond(27.78f))))

        assertEquals(
            parked.copy(speed = Available(62), range = Available(124), unit = UnitSystem.Imperial),
            status
        )
    }

    @Test
    fun `T-05 NaNと無限大はUnavailableにする`() = runTest {
        for (broken in listOf(Float.NaN, Float.POSITIVE_INFINITY, Float.NEGATIVE_INFINITY)) {
            val status =
                statusOf(
                    parkedSnapshot.copy(
                        speed = Available(MetersPerSecond(broken)),
                        batteryLevel = Available(WattHours(broken)),
                        range = Available(Meters(broken)),
                        outsideTemperature = Available(Celsius(broken)),
                        chargePortConnected = Available(true),
                        chargeRate = Available(Milliwatts(broken))
                    )
                )

            assertEquals(
                parked.copy(
                    speed = Unavailable,
                    batteryPercent = Unavailable,
                    range = Unavailable,
                    outsideTemperature = Unavailable,
                    charging = Available(ChargingState.Connected)
                ),
                status
            )
        }
    }

    @Test
    fun `T-05 残量と容量の失敗は優先順で1つにまとめる`() = runTest {
        val status =
            statusOf(parkedSnapshot.copy(batteryLevel = PermissionDenied, batteryCapacity = Unsupported))

        assertEquals(PermissionDenied, status.batteryPercent)
    }

    @Test
    fun `T-04 充電電力が取れなくてもケーブルの状態は示す`() = runTest {
        val connected = parkedSnapshot.copy(chargePortConnected = Available(true))

        assertEquals(
            Available(ChargingState.Charging(kilowatts = 50f)),
            statusOf(connected.copy(chargeRate = Available(Milliwatts(50_000_000f)))).charging
        )
        assertEquals(
            Available(ChargingState.Connected),
            statusOf(connected.copy(chargeRate = PermissionDenied)).charging
        )
        assertEquals(Unsupported, statusOf(parkedSnapshot.copy(chargePortConnected = Unsupported)).charging)
    }
}
