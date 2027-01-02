package com.io.aaos.vehicle.dashboard.feature.drive

import com.io.aaos.vehicle.dashboard.domain.model.AppSettings
import com.io.aaos.vehicle.dashboard.domain.model.DemoScene
import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction
import com.io.aaos.vehicle.dashboard.domain.model.Gear
import com.io.aaos.vehicle.dashboard.domain.model.MetersPerSecond
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import com.io.aaos.vehicle.dashboard.domain.model.WattHours
import com.io.aaos.vehicle.dashboard.domain.repository.DemoController
import com.io.aaos.vehicle.dashboard.domain.repository.DrivingRestrictionRepository
import com.io.aaos.vehicle.dashboard.domain.repository.SettingsRepository
import com.io.aaos.vehicle.dashboard.domain.repository.VehicleRepository
import com.io.aaos.vehicle.dashboard.domain.usecase.CalculateBatteryPercent
import com.io.aaos.vehicle.dashboard.domain.usecase.EvaluateBatteryWarning
import com.io.aaos.vehicle.dashboard.domain.usecase.ObserveDriveStatus
import java.util.Optional
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DriveViewModelTest {
    private val snapshot = MutableStateFlow(drivingSnapshot)
    private val restriction = MutableStateFlow(DrivingRestriction.Restricted)
    private val demo = FakeDemoController()
    private val evaluateBatteryWarning = EvaluateBatteryWarning(CalculateBatteryPercent())

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `最初の値が届くまでは制限中で、全項目の値がない`() {
        val state = viewModel().uiState.value

        assertTrue(state is DriveUiState.Restricted)
        assertEquals(VehicleValue.Unavailable, state.primary.speed)
        assertFalse(state.primary.batteryWarning)
    }

    @Test
    fun `走行制限に合わせて状態を切り替える`() = runTest {
        val viewModel = viewModel().also { observe(it) }
        assertTrue(viewModel.uiState.value is DriveUiState.Restricted)
        assertEquals(VehicleValue.Available(36), viewModel.uiState.value.primary.speed)

        restriction.value = DrivingRestriction.Unrestricted
        assertTrue(viewModel.uiState.value is DriveUiState.Unrestricted)

        restriction.value = DrivingRestriction.Restricted
        assertTrue(viewModel.uiState.value is DriveUiState.Restricted)
    }

    @Test
    fun `受け取る画面がなくなったら、古い値を残さず制限中に戻す`() = runTest {
        restriction.value = DrivingRestriction.Unrestricted
        val viewModel = viewModel()
        val screen = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        assertTrue(viewModel.uiState.value is DriveUiState.Unrestricted)

        screen.cancel()
        testScheduler.runCurrent()

        assertTrue(viewModel.uiState.value is DriveUiState.Restricted)
        assertEquals(VehicleValue.Unavailable, viewModel.uiState.value.primary.speed)
    }

    @Test
    fun `T-03 20で警告した後、21のときに詳細画面から戻っても警告が続き22で消える`() = runTest {
        val viewModel = viewModel()
        snapshot.value = batterySnapshot(percent = 20)
        val screen = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        assertTrue(viewModel.uiState.value.primary.batteryWarning)

        screen.cancel()
        testScheduler.runCurrent()
        snapshot.value = batterySnapshot(percent = 21)
        observe(viewModel)
        assertEquals(VehicleValue.Available(21), viewModel.uiState.value.primary.batteryPercent)
        assertTrue(viewModel.uiState.value.primary.batteryWarning)

        snapshot.value = batterySnapshot(percent = 22)
        assertFalse(viewModel.uiState.value.primary.batteryWarning)
    }

    @Test
    fun `T-03 走行画面を作り直しても警告が続く`() = runTest {
        snapshot.value = batterySnapshot(percent = 20)
        observe(viewModel())
        snapshot.value = batterySnapshot(percent = 21)

        val recreated = viewModel().also { observe(it) }

        assertTrue(recreated.uiState.value.primary.batteryWarning)
    }

    @Test
    fun `車速か電池の権限がないときだけ案内を出す`() = runTest {
        restriction.value = DrivingRestriction.Unrestricted
        val viewModel = viewModel().also { observe(it) }
        assertFalse((viewModel.uiState.value as DriveUiState.Unrestricted).needsPermission)

        snapshot.value = drivingSnapshot.copy(speed = VehicleValue.PermissionDenied)
        assertTrue((viewModel.uiState.value as DriveUiState.Unrestricted).needsPermission)

        snapshot.value = drivingSnapshot.copy(batteryLevel = VehicleValue.PermissionDenied)
        assertTrue((viewModel.uiState.value as DriveUiState.Unrestricted).needsPermission)
    }

    @Test
    fun `デモの操作の実装がなければデモではない`() = runTest {
        assertTrue(viewModel().uiState.value.primary.isDemo)

        val carViewModel = viewModel(Optional.empty()).also { observe(it) }
        restriction.value = DrivingRestriction.Unrestricted

        assertFalse(carViewModel.uiState.value.primary.isDemo)
        carViewModel.onEvent(DriveEvent.PauseDemo)
        assertFalse((carViewModel.uiState.value as DriveUiState.Unrestricted).isDemoPaused)
    }

    @Test
    fun `制限なしのときだけデモを操作できる`() = runTest {
        val viewModel = viewModel().also { observe(it) }
        viewModel.onEvent(DriveEvent.SelectDemoScene(DemoScene.Charge))
        viewModel.onEvent(DriveEvent.PauseDemo)
        assertEquals(emptyList<String>(), demo.calls)

        restriction.value = DrivingRestriction.Unrestricted
        viewModel.onEvent(DriveEvent.SelectDemoScene(DemoScene.Charge))
        viewModel.onEvent(DriveEvent.PauseDemo)
        assertTrue((viewModel.uiState.value as DriveUiState.Unrestricted).isDemoPaused)
        viewModel.onEvent(DriveEvent.ResumeDemo)

        assertEquals(listOf("Charge", "pause", "resume"), demo.calls)
    }

    @Test
    fun `制限なしのときだけ詳細画面を開く`() = runTest {
        val viewModel = viewModel()
        val opened = openedBy(viewModel)
        viewModel.onEvent(DriveEvent.OpenDetail(DetailDestination.Battery))
        assertEquals(emptyList<DetailDestination>(), opened)

        restriction.value = DrivingRestriction.Unrestricted
        viewModel.onEvent(DriveEvent.OpenDetail(DetailDestination.Settings))
        assertEquals(listOf(DetailDestination.Settings), opened)
    }

    @Test
    fun `押した後に制限が始まったら詳細画面を開かない`() = runTest {
        restriction.value = DrivingRestriction.Unrestricted
        val viewModel = viewModel()
        viewModel.onEvent(DriveEvent.OpenDetail(DetailDestination.Battery))
        restriction.value = DrivingRestriction.Restricted

        val opened = openedBy(viewModel)
        restriction.value = DrivingRestriction.Unrestricted

        assertEquals(emptyList<DetailDestination>(), opened)
    }

    private fun batterySnapshot(percent: Int) = drivingSnapshot.copy(
        batteryLevel = VehicleValue.Available(WattHours(percent * 600f)),
        batteryCapacity = VehicleValue.Available(WattHours(60_000f))
    )

    private fun TestScope.observe(viewModel: DriveViewModel) {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
    }

    private fun TestScope.openedBy(viewModel: DriveViewModel): List<DetailDestination> {
        val opened = mutableListOf<DetailDestination>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.openDetail.collect(opened::add) }
        return opened
    }

    private fun viewModel(demoController: Optional<DemoController> = Optional.of(demo)): DriveViewModel {
        val vehicles =
            object : VehicleRepository {
                override val snapshot = this@DriveViewModelTest.snapshot

                override val vehicleInfo = flowOf(VehicleInfo.Unavailable)

                override suspend fun refresh() = Unit
            }
        val settings =
            object : SettingsRepository {
                override val settings = flowOf(AppSettings(UnitSystem.Metric))

                override suspend fun setUnitSystem(unit: UnitSystem) = Unit
            }
        val restrictions =
            object : DrivingRestrictionRepository {
                override val restriction = this@DriveViewModelTest.restriction
            }
        return DriveViewModel(
            ObserveDriveStatus(vehicles, settings, evaluateBatteryWarning),
            restrictions,
            demoController
        )
    }

    private class FakeDemoController : DemoController {
        val calls = mutableListOf<String>()

        override val isPaused = MutableStateFlow(false)

        override fun select(scene: DemoScene) {
            calls += scene.name
        }

        override fun pause() {
            calls += "pause"
            isPaused.value = true
        }

        override fun resume() {
            calls += "resume"
            isPaused.value = false
        }
    }

    private companion object {
        val drivingSnapshot =
            VehicleSnapshot.Unavailable.copy(
                speed = VehicleValue.Available(MetersPerSecond(10f)),
                gear = VehicleValue.Available(Gear.Drive)
            )
    }
}
