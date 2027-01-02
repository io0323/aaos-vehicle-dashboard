package com.io.aaos.vehicle.dashboard.domain.usecase

import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Available
import com.io.aaos.vehicle.dashboard.domain.model.WattHours
import com.io.aaos.vehicle.dashboard.domain.parkedSnapshot
import kotlinx.coroutines.flow.asFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class EvaluateBatteryWarningTest {
    private val evaluate = EvaluateBatteryWarning(CalculateBatteryPercent())

    private fun withPercent(percent: Int): VehicleSnapshot =
        parkedSnapshot.copy(batteryLevel = Available(WattHours(percent * 600f)))

    @Test
    fun `T-03 前の状態を流れの中で引き継ぐ`() = runTest {
        val snapshots = listOf(21, 20, 21, 22, 21).map(::withPercent)

        val warnings = evaluate(snapshots.asFlow()).map { it.warning }.toList()

        assertEquals(listOf(false, true, true, false, false), warnings)
    }

    @Test
    fun `T-03 残量が取れなくなると解除し戻っても21では警告しない`() = runTest {
        val unknown = parkedSnapshot.copy(batteryLevel = VehicleValue.Unavailable)

        val readings = evaluate(listOf(withPercent(20), unknown, withPercent(21)).asFlow()).toList()

        assertEquals(listOf(true, false, false), readings.map { it.warning })
        assertEquals(listOf(Available(20), VehicleValue.Unavailable, Available(21)), readings.map { it.percent })
    }

    @Test
    fun `T-03 受け取り直しても前の状態を引き継ぎ22で解除する`() = runTest {
        assertEquals(listOf(true), warningsOf(withPercent(20)))

        assertEquals(listOf(true), warningsOf(withPercent(21)))
        assertEquals(listOf(false), warningsOf(withPercent(22)))
        assertEquals(listOf(false), warningsOf(withPercent(21)))
    }

    @Test
    fun `T-03 受け取り直した直後の値が届く前の状態では警告を忘れない`() = runTest {
        warningsOf(withPercent(20))

        assertEquals(listOf(false, true), warningsOf(VehicleSnapshot.Unavailable, withPercent(21)))
    }

    @Test
    fun `T-03 値が届いた後に残量が取れなくなったら、受け取り直しても21では警告しない`() = runTest {
        warningsOf(withPercent(20), VehicleSnapshot.Unavailable)

        assertEquals(listOf(false), warningsOf(withPercent(21)))
    }

    @Test
    fun `T-03 権限なしは届く前の状態と区別して警告を消す`() = runTest {
        warningsOf(withPercent(20))
        warningsOf(parkedSnapshot.copy(batteryLevel = VehicleValue.PermissionDenied))

        assertEquals(listOf(false), warningsOf(withPercent(21)))
    }

    private suspend fun warningsOf(vararg snapshots: VehicleSnapshot): List<Boolean> =
        evaluate(snapshots.asList().asFlow()).map { it.warning }.toList()
}
