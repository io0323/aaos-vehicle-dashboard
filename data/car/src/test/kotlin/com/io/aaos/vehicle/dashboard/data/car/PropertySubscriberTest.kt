package com.io.aaos.vehicle.dashboard.data.car

import android.car.hardware.CarPropertyValue
import android.car.hardware.property.CarPropertyManager
import android.car.hardware.property.CarPropertyManager.CarPropertyEventCallback
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

@Suppress("DEPRECATION")
@OptIn(ExperimentalCoroutinesApi::class)
class PropertySubscriberTest {
    private val legacyCallbacks = mutableListOf<CarPropertyEventCallback>()
    private val modernCallbacks = mutableListOf<CarPropertyEventCallback>()
    private val manager =
        mockk<CarPropertyManager> {
            every { registerCallback(any(), ID, RATE) } answers { legacyCallbacks.add(firstArg()) }
            every { unregisterCallback(any(), ID) } answers { legacyCallbacks.remove(firstArg()) }
            every { subscribePropertyEvents(ID, RATE, any()) } answers { modernCallbacks.add(thirdArg()) }
            every { unsubscribePropertyEvents(ID, any()) } answers { modernCallbacks.remove(secondArg()) }
        }
    private val legacy = LegacyPropertySubscriber()
    private val modern = ModernPropertySubscriber(legacy)

    @Test
    fun `T-18 2つの方式で同じ通知が届き、受け取りをやめると解除する`() = runTest {
        for ((subscriber, callbacks) in listOf(legacy to legacyCallbacks, modern to modernCallbacks)) {
            val received = mutableListOf<CarPropertyValue<*>>()
            val job =
                launch(UnconfinedTestDispatcher(testScheduler)) {
                    subscriber.events(manager, ID, RATE).toList(received)
                }
            val value = propertyValue(1f)
            callbacks.single().onChangeEvent(value)

            assertEquals(listOf(value), received)
            job.cancel()
            testScheduler.runCurrent()
            assertTrue(callbacks.isEmpty())
        }
    }

    @Test
    fun `登録を断られたら例外にし、登録を残さない`() = runTest {
        every { manager.registerCallback(any(), ID, RATE) } returns false
        every { manager.subscribePropertyEvents(ID, RATE, any()) } returns false

        for (subscriber in listOf(legacy, modern)) {
            try {
                subscriber.events(manager, ID, RATE).toList()
                fail("例外にならなかった")
            } catch (expected: PropertySubscribeException) {
                assertEquals("propertyId=$ID", expected.message)
            }
        }
        assertTrue(legacyCallbacks.isEmpty() && modernCallbacks.isEmpty())
    }

    @Test
    fun `T-18 新しい方式のメソッドがなければ古い方式に切り替えて、解除もする`() = runTest {
        every { manager.subscribePropertyEvents(ID, RATE, any()) } throws NoSuchMethodError()

        val job = launch(UnconfinedTestDispatcher(testScheduler)) { modern.events(manager, ID, RATE).collect {} }
        assertEquals(1, legacyCallbacks.size)

        job.cancel()
        testScheduler.runCurrent()
        assertTrue(legacyCallbacks.isEmpty())
    }

    @Test
    fun `新しい方式のほかの失敗では切り替えない`() = runTest {
        every { manager.subscribePropertyEvents(ID, RATE, any()) } throws SecurityException()

        try {
            modern.events(manager, ID, RATE).toList()
            fail("例外にならなかった")
        } catch (_: SecurityException) {
            verify(exactly = 0) { manager.registerCallback(any(), any(), any()) }
        }
    }

    @Test
    fun `切断後の解除の失敗で落ちない`() = runTest {
        every { manager.unregisterCallback(any(), ID) } throws IllegalStateException()

        val job = launch(UnconfinedTestDispatcher(testScheduler)) { legacy.events(manager, ID, RATE).collect {} }
        job.cancel()
        job.join()

        assertTrue(job.isCancelled)
    }

    private companion object {
        const val ID = 1
        const val RATE = 5f
    }
}
