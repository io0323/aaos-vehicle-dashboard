package com.io.aaos.vehicle.dashboard.domain.usecase

import com.io.aaos.vehicle.dashboard.domain.TestVehicleRepository
import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Available
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unavailable
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unsupported
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetVehicleInfoTest {
    @Test
    fun `T-05 車両情報は項目ごとの状態を保つ`() = runTest {
        val info = VehicleInfo(make = Available("A"), model = Unsupported, modelYear = Unavailable)

        assertEquals(info, GetVehicleInfo(TestVehicleRepository(emptyFlow(), info))())
    }
}
