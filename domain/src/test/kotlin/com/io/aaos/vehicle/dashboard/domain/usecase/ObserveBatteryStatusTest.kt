package com.io.aaos.vehicle.dashboard.domain.usecase

import com.io.aaos.vehicle.dashboard.domain.TestSettingsRepository
import com.io.aaos.vehicle.dashboard.domain.TestVehicleRepository
import com.io.aaos.vehicle.dashboard.domain.model.BatteryStatus
import com.io.aaos.vehicle.dashboard.domain.model.ChargingState
import com.io.aaos.vehicle.dashboard.domain.model.Meters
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

class ObserveBatteryStatusTest {
    private val settings = TestSettingsRepository()

    private suspend fun statusOf(snapshot: VehicleSnapshot): BatteryStatus =
        ObserveBatteryStatus(TestVehicleRepository(flowOf(snapshot)), settings, CalculateBatteryPercent())().first()

    private val parked =
        BatteryStatus(
            percent = Available(50),
            energyKilowattHours = Available(30.0),
            capacityKilowattHours = Available(60.0),
            range = Available(200),
            unit = UnitSystem.Metric,
            charging = Available(ChargingState.Disconnected),
            chargingKilowatts = Available(0.0)
        )

    @Test
    fun `電池の値を表示用にまとめる`() = runTest {
        assertEquals(parked, statusOf(parkedSnapshot))
        assertEquals(
            Available(12.6),
            statusOf(parkedSnapshot.copy(batteryLevel = Available(WattHours(12_594f)))).energyKilowattHours
        )

        settings.setUnitSystem(UnitSystem.Imperial)
        assertEquals(parked.copy(range = Available(124), unit = UnitSystem.Imperial), statusOf(parkedSnapshot))
    }

    @Test
    fun `T-04 充電電力はケーブルの接続中で正のときだけ示す`() = runTest {
        val connected = parkedSnapshot.copy(chargePortConnected = Available(true))

        assertEquals(
            Available(50.0),
            statusOf(connected.copy(chargeRate = Available(Milliwatts(50_000_000f)))).chargingKilowatts
        )
        for (snapshot in listOf(
            connected.copy(chargeRate = Available(Milliwatts(-1_000_000f))),
            parkedSnapshot.copy(chargeRate = Available(Milliwatts(20_000_000f)))
        )) {
            assertEquals(Available(0.0), statusOf(snapshot).chargingKilowatts)
        }
        assertEquals(PermissionDenied, statusOf(connected.copy(chargeRate = PermissionDenied)).chargingKilowatts)
    }

    @Test
    fun `T-05 電池の値は項目ごとに失敗の理由を保つ`() = runTest {
        val status = statusOf(parkedSnapshot.copy(batteryLevel = PermissionDenied, batteryCapacity = Unsupported))

        assertEquals(PermissionDenied, status.percent)
        assertEquals(PermissionDenied, status.energyKilowattHours)
        assertEquals(Unsupported, status.capacityKilowattHours)
    }

    @Test
    fun `T-05 電池の値が有限でないか容量が0ならUnavailableにする`() = runTest {
        val status =
            statusOf(
                parkedSnapshot.copy(
                    batteryLevel = Available(WattHours(Float.NaN)),
                    range = Available(Meters(Float.POSITIVE_INFINITY)),
                    chargeRate = Available(Milliwatts(Float.NaN))
                )
            )

        assertEquals(
            listOf(Unavailable, Unavailable, Unavailable, Unavailable),
            listOf(status.percent, status.energyKilowattHours, status.range, status.chargingKilowatts)
        )
        assertEquals(
            Unavailable,
            statusOf(parkedSnapshot.copy(batteryCapacity = Available(WattHours(0f)))).capacityKilowattHours
        )
    }
}
