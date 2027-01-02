package com.io.aaos.vehicle.dashboard.data.fake

import com.io.aaos.vehicle.dashboard.domain.model.AppSettings
import com.io.aaos.vehicle.dashboard.domain.model.DemoScene
import com.io.aaos.vehicle.dashboard.domain.model.DriveStatus
import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Available
import com.io.aaos.vehicle.dashboard.domain.repository.SettingsRepository
import com.io.aaos.vehicle.dashboard.domain.usecase.CalculateBatteryPercent
import com.io.aaos.vehicle.dashboard.domain.usecase.EvaluateBatteryWarning
import com.io.aaos.vehicle.dashboard.domain.usecase.ObserveDriveStatus
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.testTimeSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DemoPlayerTest {
    private object MetricSettings : SettingsRepository {
        override val settings: Flow<AppSettings> = flowOf(AppSettings(UnitSystem.Metric))

        override suspend fun setUnitSystem(unit: UnitSystem) = Unit
    }

    private fun TestScope.advance(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    private fun TestScope.latestFrame(player: DemoPlayer): () -> DemoFrame {
        var latest: DemoFrame? = null
        backgroundScope.launch { player.frames.collect { latest = it } }
        runCurrent()
        return { checkNotNull(latest) }
    }

    @Test
    fun `T-12 警告は75秒では出ず76秒で出て155秒で消える`() = runTest {
        val player = DemoPlayer(testTimeSource)
        val observe =
            ObserveDriveStatus(
                FakeVehicleRepository(player),
                MetricSettings,
                EvaluateBatteryWarning(CalculateBatteryPercent())
            )
        var latest: DriveStatus? = null
        backgroundScope.launch { observe().collect { latest = it } }
        runCurrent()

        val warnings = mutableMapOf<Int, Boolean>()
        val percents = mutableMapOf<Int, Any>()
        for (second in 0..240) {
            val status = checkNotNull(latest)
            warnings[second] = status.batteryWarning
            percents[second] = status.batteryPercent
            advance(1.seconds)
        }

        assertEquals((76 until 155).toList(), warnings.filterValues { it }.keys.toList())
        assertEquals(listOf(21, 20, 21, 22).map { Available(it) }, listOf(75, 76, 154, 155).map(percents::get))
    }

    @Test
    fun `経過に合わせて状態を進める`() = runTest {
        val frame = latestFrame(DemoPlayer(testTimeSource))

        for (second in listOf(0, 30, 60, 120, 225, 240)) {
            advance(second.seconds - currentTime.milliseconds)
            assertEquals(DemoScenario.frameAt(second.seconds), frame())
        }
    }

    @Test
    fun `シナリオを選ぶとその始まりから再生する`() = runTest {
        val player = DemoPlayer(testTimeSource)
        val frame = latestFrame(player)

        for (scene in DemoScene.entries) {
            player.select(scene)
            runCurrent()
            assertEquals(DemoScenario.frameAt(scene.start), frame())
            // 制限中は選べないため、制限のない充電の場面まで進める
            advance(240.seconds - scene.start + DemoScene.Charge.start)
        }
    }

    @Test
    fun `一時停止中は状態を保ち再開すると続きから進む`() = runTest {
        val player = DemoPlayer(testTimeSource)
        player.select(DemoScene.Charge)
        val frame = latestFrame(player)
        advance(10.seconds)

        player.pause()
        advance(60.seconds)
        assertEquals(DemoScenario.frameAt(130.seconds), frame())

        player.resume()
        advance(20.seconds)
        assertEquals(DemoScenario.frameAt(150.seconds), frame())
    }

    @Test
    fun `一時停止中にシナリオを選ぶと再生を始める`() = runTest {
        val player = DemoPlayer(testTimeSource)
        val frame = latestFrame(player)
        player.pause()

        player.select(DemoScene.Cruise)
        advance(30.seconds)

        assertEquals(DemoScenario.frameAt(60.seconds), frame())
    }

    @Test
    fun `制限中はシナリオの選択と一時停止を受け付けない`() = runTest {
        val player = DemoPlayer(testTimeSource)
        val frame = latestFrame(player)
        advance(60.seconds)

        player.select(DemoScene.Charge)
        player.pause()
        advance(10.seconds)

        assertEquals(DemoScenario.frameAt(70.seconds), frame())
    }

    @Test
    fun `走行制限はRestrictedから始まり受け取る画面がなくても場面に合わせて変わる`() = runTest {
        val repository = FakeRestrictionRepository(DemoPlayer(testTimeSource), backgroundScope)
        assertEquals(DrivingRestriction.Restricted, repository.restriction.value)

        runCurrent()
        assertEquals(DrivingRestriction.Unrestricted, repository.restriction.value)
        advance(6.seconds)
        assertEquals(DrivingRestriction.Restricted, repository.restriction.value)
        advance(114.seconds)
        assertEquals(DrivingRestriction.Unrestricted, repository.restriction.value)
    }

    @Test
    fun `画面から離れて5秒以上たって戻ってもUnrestrictedのままになる`() = runTest {
        val player = DemoPlayer(testTimeSource)
        player.select(DemoScene.Charge)
        val repository = FakeRestrictionRepository(player, backgroundScope)
        val leaving = backgroundScope.launch { repository.restriction.collect {} }
        runCurrent()

        leaving.cancel()
        advance(10.seconds)
        val received = mutableListOf<DrivingRestriction>()
        backgroundScope.launch { repository.restriction.toList(received) }
        advance(1.seconds)

        assertEquals(listOf(DrivingRestriction.Unrestricted), received)
    }

    @Test
    fun `一時停止しているかどうかを知らせる`() = runTest {
        val player = DemoPlayer(testTimeSource)
        val received = mutableListOf<Boolean>()
        backgroundScope.launch { player.isPaused.toList(received) }
        runCurrent()

        player.pause()
        runCurrent()
        player.resume()
        runCurrent()

        assertEquals(listOf(false, true, false), received)
    }

    @Test
    fun `車両情報は切断中だけ取得不可になる`() = runTest {
        val repository = FakeVehicleRepository(DemoPlayer(testTimeSource))
        assertNotEquals(VehicleInfo.Unavailable, repository.vehicleInfo.first())

        advance(225.seconds)
        assertEquals(VehicleInfo.Unavailable, repository.vehicleInfo.first())
    }
}
