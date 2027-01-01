package com.io.aaos.vehicle.dashboard.domain.model

import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Available
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.PermissionDenied
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unavailable
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unsupported
import org.junit.Assert.assertEquals
import org.junit.Test

class VehicleValueTest {
    @Test
    fun `T-05 2つの値は4状態の全組み合わせで優先順どおりになる`() {
        val one = Available(1)
        val expected =
            mapOf(
                (one to one) to Available(2),
                (one to PermissionDenied) to PermissionDenied,
                (one to Unsupported) to Unsupported,
                (one to Unavailable) to Unavailable,
                (PermissionDenied to one) to PermissionDenied,
                (PermissionDenied to PermissionDenied) to PermissionDenied,
                (PermissionDenied to Unsupported) to PermissionDenied,
                (PermissionDenied to Unavailable) to PermissionDenied,
                (Unsupported to one) to Unsupported,
                (Unsupported to PermissionDenied) to PermissionDenied,
                (Unsupported to Unsupported) to Unsupported,
                (Unsupported to Unavailable) to Unsupported,
                (Unavailable to one) to Unavailable,
                (Unavailable to PermissionDenied) to PermissionDenied,
                (Unavailable to Unsupported) to Unsupported,
                (Unavailable to Unavailable) to Unavailable
            )

        val actual = expected.mapValues { (pair, _) -> combineValues(pair.first, pair.second) { a, b -> a + b } }

        assertEquals(expected, actual)
    }

    @Test
    fun `T-05 計算できない組み合わせはUnavailableになる`() {
        assertEquals(Unavailable, combineValues(Available(1), Available(2)) { _, _ -> null })
    }

    @Test
    fun `T-05 1つの値の変換は失敗の理由を保つ`() {
        val failures = listOf<VehicleValue<Int>>(PermissionDenied, Unsupported, Unavailable)

        assertEquals(failures, failures.map { value -> value.mapValue { it + 1 } })
        assertEquals(Available(2), Available(1).mapValue { it + 1 })
        assertEquals(Unavailable, Available(1).mapValue { null })
    }
}
