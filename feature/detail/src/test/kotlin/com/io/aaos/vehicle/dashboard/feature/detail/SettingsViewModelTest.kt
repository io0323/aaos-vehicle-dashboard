package com.io.aaos.vehicle.dashboard.feature.detail

import com.io.aaos.vehicle.dashboard.domain.model.AppSettings
import com.io.aaos.vehicle.dashboard.domain.model.DemoScene
import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction
import com.io.aaos.vehicle.dashboard.domain.model.MetersPerSecond
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import com.io.aaos.vehicle.dashboard.domain.repository.DemoController
import com.io.aaos.vehicle.dashboard.domain.repository.DrivingRestrictionRepository
import com.io.aaos.vehicle.dashboard.domain.repository.SettingsRepository
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import java.util.Optional
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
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
class SettingsViewModelTest {
    private val vehicles = FakeVehicles()
    private val settings = FakeSettings()
    private val restriction = MutableStateFlow(DrivingRestriction.Unrestricted)
    private val granted = mutableSetOf<AppPermission>()

    private fun viewModel(demo: DemoController? = null) = SettingsViewModel(
        settings,
        vehicles,
        object : DrivingRestrictionRepository {
            override val restriction = this@SettingsViewModelTest.restriction
        },
        { it in granted },
        Optional.ofNullable(demo),
        "1.2.3"
    )

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `T-17 権限の状態を、値の読み取りの結果ではなくOSの権限から求める`() = runTest {
        granted += AppPermission.Speed
        val viewModel = viewModel()
        observe(viewModel)

        assertEquals(PermissionState.Granted, viewModel.uiState.value.speedPermission)
        assertEquals(PermissionState.Requestable, viewModel.uiState.value.batteryPermission)
    }

    @Test
    fun `T-17 選んだ権限だけを求め、許可されたら読み直す`() = runTest {
        val viewModel = viewModel()
        observe(viewModel)
        val actions = actionsOf(viewModel)

        viewModel.onEvent(SettingsEvent.AllowPermission(AppPermission.Battery))
        assertEquals(listOf(SettingsAction.RequestPermission(AppPermission.Battery)), actions)

        granted += AppPermission.Battery
        viewModel.onEvent(answer(AppPermission.Battery, isGranted = true))

        assertEquals(PermissionState.Granted, viewModel.uiState.value.batteryPermission)
        assertEquals(PermissionState.Requestable, viewModel.uiState.value.speedPermission)
        assertEquals(1, vehicles.refreshCount)
    }

    @Test
    fun `T-17 押した時点で制限中なら何もしない`() = runTest {
        restriction.value = DrivingRestriction.Restricted
        val viewModel = viewModel()
        val actions = actionsOf(viewModel)

        viewModel.onEvent(SettingsEvent.AllowPermission(AppPermission.Speed))
        restriction.value = DrivingRestriction.Unrestricted

        assertEquals(emptyList<SettingsAction>(), actions)
    }

    @Test
    fun `押した後に制限が始まったらOSの画面を開かない`() = runTest {
        val viewModel = viewModel()
        viewModel.onEvent(SettingsEvent.AllowPermission(AppPermission.Speed))
        restriction.value = DrivingRestriction.Restricted

        val actions = actionsOf(viewModel)
        restriction.value = DrivingRestriction.Unrestricted

        assertEquals(emptyList<SettingsAction>(), actions)
    }

    @Test
    fun `T-17 確認画面を出せなくなった権限だけ、OSの設定を開くボタンに替える`() = runTest {
        val viewModel = viewModel()
        observe(viewModel)
        val actions = actionsOf(viewModel)

        viewModel.onEvent(answer(AppPermission.Speed, isGranted = false, canAskAgain = true))
        assertEquals(PermissionState.Requestable, viewModel.uiState.value.speedPermission)

        viewModel.onEvent(answer(AppPermission.Speed, isGranted = false, canAskAgain = false))
        assertEquals(PermissionState.Blocked, viewModel.uiState.value.speedPermission)
        assertEquals(PermissionState.Requestable, viewModel.uiState.value.batteryPermission)

        viewModel.onEvent(SettingsEvent.AllowPermission(AppPermission.Speed))
        assertEquals(listOf(SettingsAction.OpenSystemSettings), actions)
        assertEquals(0, vehicles.refreshCount)
    }

    @Test
    fun `T-17 OSの設定で許可して戻ると、権限を調べ直して値も読み直す`() = runTest {
        val viewModel = viewModel()
        observe(viewModel)
        viewModel.onEvent(answer(AppPermission.Speed, isGranted = false, canAskAgain = false))

        granted += AppPermission.Speed
        viewModel.onEvent(SettingsEvent.ScreenResumed)
        viewModel.onEvent(SettingsEvent.ScreenResumed)

        assertEquals(PermissionState.Granted, viewModel.uiState.value.speedPermission)
        assertEquals(1, vehicles.refreshCount)
    }

    @Test
    fun `デモでは読み取りの結果から権限の状態を求め、許可のボタンを出さない`() = runTest {
        val viewModel = viewModel(NoOpDemoController)
        observe(viewModel)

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
    fun `保存されている単位とアプリの版を示す`() = runTest {
        val viewModel = viewModel()
        observe(viewModel)

        settings.settings.value = AppSettings(UnitSystem.Imperial)

        assertEquals(UnitSystem.Imperial, viewModel.uiState.value.unit)
        assertEquals("1.2.3", viewModel.uiState.value.appVersion)
    }

    private fun answer(permission: AppPermission, isGranted: Boolean, canAskAgain: Boolean = false) =
        SettingsEvent.PermissionAnswered(permission, isGranted, canAskAgain)

    private fun TestScope.observe(viewModel: SettingsViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun TestScope.actionsOf(viewModel: SettingsViewModel): List<SettingsAction> {
        val actions = mutableListOf<SettingsAction>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.actions.toList(actions) }
        return actions
    }

    private class FakeVehicles : VehicleRepository {
        override val snapshot = MutableStateFlow(VehicleSnapshot.Unavailable)
        override val vehicleInfo = flowOf(VehicleInfo.Unavailable)
        var refreshCount = 0

        override suspend fun refresh() {
            refreshCount++
        }
    }

    private class FakeSettings : SettingsRepository {
        override val settings = MutableStateFlow(AppSettings(UnitSystem.Metric))

        override suspend fun setUnitSystem(unit: UnitSystem) = Unit
    }

    private object NoOpDemoController : DemoController {
        override val isPaused = flowOf(false)

        override fun select(scene: DemoScene) = Unit

        override fun pause() = Unit

        override fun resume() = Unit
    }
}
