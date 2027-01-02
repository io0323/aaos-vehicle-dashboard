package com.io.aaos.vehicle.dashboard.feature.detail

import com.io.aaos.vehicle.dashboard.domain.model.AppSettings
import com.io.aaos.vehicle.dashboard.domain.model.ChargingState
import com.io.aaos.vehicle.dashboard.domain.model.MetersPerSecond
import com.io.aaos.vehicle.dashboard.domain.model.Milliwatts
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import com.io.aaos.vehicle.dashboard.domain.model.WattHours
import com.io.aaos.vehicle.dashboard.domain.repository.SettingsRepository
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import com.io.aaos.vehicle.dashboard.domain.usecase.CalculateBatteryPercent
import com.io.aaos.vehicle.dashboard.domain.usecase.ObserveBatteryStatus
import com.io.aaos.vehicle.dashboard.domain.usecase.ObserveVehicleInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DetailViewModelsTest {
    private val vehicles = FakeVehicles()
    private val settings = FakeSettings()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `電池の画面は残量と充電の状態を示す`() = runTest {
        val viewModel = BatteryViewModel(ObserveBatteryStatus(vehicles, settings, CalculateBatteryPercent()))
        assertEquals(VehicleValue.Unavailable, viewModel.uiState.value.status.percent)

        observe(viewModel.uiState)
        vehicles.snapshot.value =
            VehicleSnapshot.Unavailable.copy(
                batteryLevel = VehicleValue.Available(WattHours(30_000f)),
                batteryCapacity = VehicleValue.Available(WattHours(60_000f)),
                chargePortConnected = VehicleValue.Available(true),
                chargeRate = VehicleValue.Available(Milliwatts(50_000_000f))
            )

        val status = viewModel.uiState.value.status
        assertEquals(VehicleValue.Available(50), status.percent)
        assertEquals(VehicleValue.Available(ChargingState.Charging(50f)), status.charging)
    }

    @Test
    fun `車両情報の画面は車両の情報と項目ごとの対応状況を示す`() = runTest {
        val viewModel = VehicleInfoViewModel(ObserveVehicleInfo(vehicles), vehicles)
        assertEquals(VehicleInfo.Unavailable, viewModel.uiState.value.info)

        observe(viewModel.uiState)
        vehicles.snapshot.value = VehicleSnapshot.Unavailable.copy(outsideTemperature = VehicleValue.Unsupported)
        vehicles.vehicleInfo.value = connectedInfo

        assertEquals(connectedInfo, viewModel.uiState.value.info)
        assertEquals(VehicleValue.Unsupported, viewModel.uiState.value.snapshot.outsideTemperature)
    }

    @Test
    fun `設定の画面は読み取りの結果から権限の状態を求める`() = runTest {
        val viewModel = SettingsViewModel(settings, vehicles, "1.2.3")
        observe(viewModel.uiState)

        listOf(
            VehicleValue.Available(MetersPerSecond(0f)) to PermissionState.Granted,
            VehicleValue.Unsupported to PermissionState.Granted,
            VehicleValue.PermissionDenied to PermissionState.Denied,
            VehicleValue.Unavailable to PermissionState.Unknown
        ).forEach { (speed, expected) ->
            vehicles.snapshot.value = VehicleSnapshot.Unavailable.copy(speed = speed)
            assertEquals(expected, viewModel.uiState.value.speedPermission)
            assertEquals(PermissionState.Unknown, viewModel.uiState.value.batteryPermission)
        }

        vehicles.snapshot.value = VehicleSnapshot.Unavailable.copy(batteryLevel = VehicleValue.PermissionDenied)
        assertEquals(PermissionState.Denied, viewModel.uiState.value.batteryPermission)
    }

    @Test
    fun `設定の画面は保存されている単位とアプリの版を示す`() = runTest {
        val viewModel = SettingsViewModel(settings, vehicles, "1.2.3")
        observe(viewModel.uiState)

        settings.settings.value = AppSettings(UnitSystem.Imperial)

        assertEquals(UnitSystem.Imperial, viewModel.uiState.value.unit)
        assertEquals("1.2.3", viewModel.uiState.value.appVersion)
    }

    private fun TestScope.observe(uiState: Flow<*>) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { uiState.collect {} }
    }

    private class FakeVehicles : VehicleRepository {
        override val snapshot = MutableStateFlow(VehicleSnapshot.Unavailable)

        override val vehicleInfo = MutableStateFlow(VehicleInfo.Unavailable)

        override suspend fun refresh() = Unit
    }

    private companion object {
        val connectedInfo =
            VehicleInfo(
                make = VehicleValue.Available("Maker"),
                model = VehicleValue.Available("Model"),
                modelYear = VehicleValue.Available(2027)
            )
    }

    private class FakeSettings : SettingsRepository {
        override val settings = MutableStateFlow(AppSettings(UnitSystem.Metric))

        override suspend fun setUnitSystem(unit: UnitSystem) = Unit
    }
}
