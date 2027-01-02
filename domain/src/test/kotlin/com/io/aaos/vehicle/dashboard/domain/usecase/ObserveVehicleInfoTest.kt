package com.io.aaos.vehicle.dashboard.domain.usecase

import com.io.aaos.vehicle.dashboard.domain.TestVehicleRepository
import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Available
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unavailable
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue.Unsupported
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class ObserveVehicleInfoTest {
    @Test
    fun `T-05 車両情報は読み直しのたびに項目ごとの状態を保って届く`() = runTest {
        val info = VehicleInfo(make = Available("A"), model = Unsupported, modelYear = Unavailable)

        val updates = flowOf(VehicleInfo.Unavailable, info)

        assertEquals(
            listOf(VehicleInfo.Unavailable, info),
            ObserveVehicleInfo(TestVehicleRepository(emptyFlow(), updates))().toList()
        )
    }
}
