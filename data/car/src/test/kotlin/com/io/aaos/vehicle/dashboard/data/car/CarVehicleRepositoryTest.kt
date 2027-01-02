package com.io.aaos.vehicle.dashboard.data.car

import android.car.Car
import android.os.Build
import com.io.aaos.vehicle.dashboard.domain.model.Gear
import com.io.aaos.vehicle.dashboard.domain.model.MetersPerSecond
import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Available
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.PermissionDenied
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unavailable
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unsupported
import com.io.aaos.vehicle.dashboard.domain.model.WattHours
import io.mockk.every
import io.mockk.mockk
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CarVehicleRepositoryTest {
    private val vehicle =
        FakeVehicle().apply {
            this[VehicleProperties.speed] = 0f
            this[VehicleProperties.gear] = 4
            this[VehicleProperties.parkingBrake] = true
            this[VehicleProperties.batteryLevel] = 30_000f
            this[VehicleProperties.currentCapacity] = 58_000f
            this[VehicleProperties.initialCapacity] = 60_000f
            this[VehicleProperties.range] = 200_000f
            this[VehicleProperties.chargeRate] = 0f
            this[VehicleProperties.chargePortConnected] = false
            this[VehicleProperties.outsideTemperature] = 20f
            this[VehicleProperties.make] = "Maker"
            this[VehicleProperties.model] = "Model"
            this[VehicleProperties.modelYear] = 2027
        }
    private val subscriber = FakeSubscriber()
    private val connection = CarConnection(vehicle.context, mockk())
    private var elapsedNanos = 0L

    private fun TestScope.repository() = CarVehicleRepository(
        connection,
        PropertyReader(
            PropertyGate(vehicle.context, Build.VERSION_CODES.UPSIDE_DOWN_CAKE),
            subscriber,
            PropertyMapper()
        ) { elapsedNanos },
        StandardTestDispatcher(testScheduler),
        backgroundScope
    )

    private fun <T> TestScope.collect(flow: Flow<T>): Pair<MutableList<T>, Job> {
        val received = mutableListOf<T>()
        val job = backgroundScope.launch { flow.toList(received) }
        runCurrent()
        return received to job
    }

    private fun TestScope.advance(duration: Duration) {
        advanceTimeBy(duration)
        runCurrent()
    }

    private fun connect(car: Car = vehicle.car) = connection.onLifecycleChanged(car, true)

    private fun disconnect() = connection.onLifecycleChanged(vehicle.car, false)

    @Test
    fun `接続すると9項目がそろい、設計書の頻度で購読する`() = runTest {
        val (received, _) = collect(repository().snapshot)
        assertEquals(listOf(VehicleSnapshot.Unavailable), received)

        connect()
        runCurrent()

        val latest = received.last()
        assertEquals(Available(MetersPerSecond(0f)), latest.speed)
        assertEquals(Available(Gear.Park), latest.gear)
        assertEquals(Available(WattHours(58_000f)), latest.batteryCapacity)
        assertTrue(latest.toString(), "Unavailable" !in latest.toString())
        assertEquals(5f, subscriber.rates[VehicleProperties.speed.id])
        assertEquals(1f, subscriber.rates[VehicleProperties.chargeRate.id])
        assertTrue(VehicleProperties.initialCapacity.id !in subscriber.active)
    }

    @Test
    fun `T-10 切断すると全項目を取得不可にし、購読を残さない`() = runTest {
        val (received, _) = collect(repository().snapshot)
        connect()
        runCurrent()
        assertEquals(9, subscriber.active.size)

        disconnect()
        runCurrent()

        assertEquals(VehicleSnapshot.Unavailable, received.last())
        assertTrue(subscriber.active.isEmpty())
    }

    @Test
    fun `T-10 同じCarで再接続しても、切断の通知がなくても購読し直す`() = runTest {
        val (received, _) = collect(repository().snapshot)
        connect()
        runCurrent()
        assertEquals(9, subscriber.subscribeCount)

        vehicle[VehicleProperties.speed] = 10f
        connect()
        runCurrent()

        assertEquals(18, subscriber.subscribeCount)
        assertEquals(9, subscriber.active.size)
        assertEquals(Available(MetersPerSecond(10f)), received.last().speed)
    }

    @Test
    fun `見る画面がなくなって5秒後に購読を止め、次の画面に古い値を渡さない`() = runTest {
        val repository = repository()
        connect()
        val (_, screen) = collect(repository.snapshot)

        screen.cancel()
        advance(4_999.milliseconds)
        assertEquals(9, subscriber.active.size)
        advance(1.milliseconds)
        assertTrue(subscriber.active.isEmpty())

        val (received, _) = collect(repository.snapshot)
        assertEquals(VehicleSnapshot.Unavailable, received.first())
    }

    @Test
    fun `猶予のうちに次の画面を開くと、購読を続けて値を読み直す`() = runTest {
        val repository = repository()
        connect()
        val (_, screen) = collect(repository.snapshot)
        screen.cancel()
        advance(1.seconds)
        vehicle[VehicleProperties.speed] = 3f

        val (received, _) = collect(repository.snapshot)

        assertEquals(9, subscriber.subscribeCount)
        assertEquals(Available(MetersPerSecond(3f)), received.last().speed)
    }

    @Test
    fun `表示中は30秒ごとに読み直す`() = runTest {
        connect()
        val (received, _) = collect(repository().snapshot)
        vehicle.fail(VehicleProperties.speed)

        advance(29.seconds)
        assertEquals(Available(MetersPerSecond(0f)), received.last().speed)
        advance(1.seconds)

        assertEquals(Unavailable, received.last().speed)
        assertEquals(Available(Gear.Park), received.last().gear)
    }

    @Test
    fun `読み直しに失敗した値は、時刻が同じまま回復しても戻る`() = runTest {
        connect()
        val repository = repository()
        vehicle.set(VehicleProperties.speed, 3f, timestamp = 10)
        val (received, _) = collect(repository.snapshot)
        elapsedNanos = 100
        vehicle.fail(VehicleProperties.speed)
        repository.refresh()
        runCurrent()
        assertEquals(Unavailable, received.last().speed)

        vehicle.set(VehicleProperties.speed, 3f, timestamp = 10)
        repository.refresh()
        runCurrent()

        assertEquals(Available(MetersPerSecond(3f)), received.last().speed)
    }

    @Test
    fun `通知より古い読み直しの結果を捨てる`() = runTest {
        connect()
        val repository = repository()
        val (received, _) = collect(repository.snapshot)
        subscriber.send(VehicleProperties.speed, 20f, timestamp = 100)
        runCurrent()

        vehicle.set(VehicleProperties.speed, 5f, timestamp = 99)
        repository.refresh()
        runCurrent()
        assertEquals(Available(MetersPerSecond(20f)), received.last().speed)

        // 通知より前に始めた読み取りの失敗も、通知より古い
        elapsedNanos = 99
        vehicle.fail(VehicleProperties.speed)
        repository.refresh()
        runCurrent()
        assertEquals(Available(MetersPerSecond(20f)), received.last().speed)

        vehicle.set(VehicleProperties.speed, 6f, timestamp = 101)
        repository.refresh()
        runCurrent()
        assertEquals(Available(MetersPerSecond(6f)), received.last().speed)
    }

    @Test
    fun `1項目の購読に失敗してもほかの項目を続け、30秒後にやり直す`() = runTest {
        subscriber.failures[VehicleProperties.speed.id] = PropertySubscribeException(VehicleProperties.speed.id)
        connect()
        val (received, _) = collect(repository().snapshot)
        assertEquals(Unavailable, received.last().speed)

        subscriber.send(VehicleProperties.gear, 8, timestamp = 1)
        runCurrent()
        assertEquals(Available(Gear.Drive), received.last().gear)

        subscriber.failures.clear()
        advance(30.seconds)
        assertEquals(Available(MetersPerSecond(0f)), received.last().speed)
    }

    @Test
    fun `T-09 権限なしと未対応を項目ごとに区別し、許可した後のrefreshで購読する`() = runTest {
        val speed = VehicleProperties.speed
        vehicle.deniedPermissions += speed.permission
        vehicle.readings -= VehicleProperties.outsideTemperature.id
        connect()
        val repository = repository()
        val (received, _) = collect(repository.snapshot)
        assertEquals(PermissionDenied, received.last().speed)
        assertEquals(Unsupported, received.last().outsideTemperature)
        assertTrue(speed.id !in subscriber.active)

        vehicle.deniedPermissions.clear()
        repository.refresh()
        runCurrent()

        assertEquals(Available(MetersPerSecond(0f)), received.last().speed)
        assertTrue(speed.id in subscriber.active)
    }

    @Test
    fun `容量は両方の結果が出るまで流さず、新車時の容量で計算した残量を見せない`() = runTest {
        connect()
        val (received, _) = collect(repository().snapshot)

        val capacities = received.map { it.batteryCapacity }.distinct()
        assertEquals(listOf(Unavailable, Available(WattHours(58_000f))), capacities)
    }

    @Test
    fun `T-10 接続前に開いても、接続と再接続のたびに車両情報を読み直す`() = runTest {
        val (received, _) = collect(repository().vehicleInfo)
        assertEquals(listOf(VehicleInfo.Unavailable), received)

        connect()
        runCurrent()
        assertEquals(VehicleInfo(Available("Maker"), Available("Model"), Available(2027)), received.last())

        disconnect()
        runCurrent()
        assertEquals(VehicleInfo.Unavailable, received.last())

        vehicle[VehicleProperties.model] = "Model 2"
        connect()
        runCurrent()
        assertEquals(Available("Model 2"), received.last().model)
    }

    @Test
    fun `車両情報は項目ごとに失敗を分ける`() = runTest {
        vehicle.fail(VehicleProperties.make)
        vehicle.readings -= VehicleProperties.model.id
        connect()

        val (received, _) = collect(repository().vehicleInfo)

        assertEquals(VehicleInfo(Unavailable, Unsupported, Available(2027)), received.last())
    }

    @Test
    fun `マネージャーを取れない接続では取得不可のままにする`() = runTest {
        connect(mockk { every { getCarManager(Car.PROPERTY_SERVICE) } returns null })
        val repository = repository()

        assertEquals(VehicleSnapshot.Unavailable, collect(repository.snapshot).first.last())
        assertEquals(VehicleInfo.Unavailable, collect(repository.vehicleInfo).first.last())
    }
}
