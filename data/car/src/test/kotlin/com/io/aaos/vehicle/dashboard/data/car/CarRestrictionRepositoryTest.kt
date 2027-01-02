package com.io.aaos.vehicle.dashboard.data.car

import android.car.Car
import android.car.drivingstate.CarUxRestrictions
import android.car.drivingstate.CarUxRestrictionsManager
import android.car.drivingstate.CarUxRestrictionsManager.OnUxRestrictionsChangedListener
import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction.Restricted
import com.io.aaos.vehicle.dashboard.domain.model.DrivingRestriction.Unrestricted
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class CarRestrictionRepositoryTest {
    private var listener: OnUxRestrictionsChangedListener? = null
    private var registerCount = 0
    private val manager =
        mockk<CarUxRestrictionsManager> {
            every { registerListener(any()) } answers
                {
                    listener = firstArg()
                    registerCount++
                }
            every { unregisterListener() } answers { listener = null }
            every { currentCarUxRestrictions } returns restrictions(required = false)
        }
    private val car = mockk<Car> { every { getCarManager(Car.CAR_UX_RESTRICTION_SERVICE) } returns manager }
    private val connection = CarConnection(mockk(), mockk())

    private fun restrictions(required: Boolean) =
        mockk<CarUxRestrictions> { every { isRequiresDistractionOptimization } returns required }

    private fun TestScope.repository() =
        CarRestrictionRepository(connection, StandardTestDispatcher(testScheduler), backgroundScope)
            .also { runCurrent() }

    private fun TestScope.setConnected(ready: Boolean) {
        connection.onLifecycleChanged(car, ready)
        runCurrent()
    }

    @Test
    fun `T-10 接続するまでは制限中で、接続すると今の値を読む`() = runTest {
        val repository = repository()
        assertEquals(Restricted, repository.restriction.value)

        setConnected(true)

        assertEquals(Unrestricted, repository.restriction.value)
    }

    @Test
    fun `通知に合わせて切り替える`() = runTest {
        val repository = repository()
        setConnected(true)

        listener?.onUxRestrictionsChanged(restrictions(required = true))
        runCurrent()
        assertEquals(Restricted, repository.restriction.value)

        listener?.onUxRestrictionsChanged(restrictions(required = false))
        runCurrent()
        assertEquals(Unrestricted, repository.restriction.value)
    }

    @Test
    fun `T-10 切断中は制限中に戻し、同じCarで再接続すると登録し直す`() = runTest {
        val repository = repository()
        setConnected(true)

        setConnected(false)
        assertEquals(Restricted, repository.restriction.value)
        assertNull(listener)

        setConnected(true)
        assertEquals(Unrestricted, repository.restriction.value)
        assertEquals(2, registerCount)
    }

    @Test
    fun `T-10 再接続で制限を読めなければ制限中にし、次の通知で回復する`() = runTest {
        val repository = repository()
        setConnected(true)
        every { manager.currentCarUxRestrictions } throws IllegalStateException()

        setConnected(true)

        assertEquals(Restricted, repository.restriction.value)
        listener?.onUxRestrictionsChanged(restrictions(required = false))
        runCurrent()
        assertEquals(Unrestricted, repository.restriction.value)

        setConnected(false)
        assertNull(listener)
    }

    @Test
    fun `制限の値やマネージャーがなければ制限中にする`() = runTest {
        every { manager.currentCarUxRestrictions } returns null
        val repository = repository()
        setConnected(true)
        assertEquals(Restricted, repository.restriction.value)

        every { car.getCarManager(Car.CAR_UX_RESTRICTION_SERVICE) } returns null
        setConnected(true)
        assertEquals(Restricted, repository.restriction.value)
    }
}
