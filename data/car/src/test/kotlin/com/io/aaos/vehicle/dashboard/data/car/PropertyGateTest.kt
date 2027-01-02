package com.io.aaos.vehicle.dashboard.data.car

import android.os.Build
import io.mockk.verify
import org.junit.Assert.assertEquals
import org.junit.Test

class PropertyGateTest {
    private val vehicle = FakeVehicle()
    private val property = VehicleProperties.speed

    private fun check(property: VehicleProperty<*> = this.property, sdkInt: Int = Build.VERSION_CODES.TIRAMISU) =
        PropertyGate(vehicle.context, sdkInt).check(vehicle.manager, property)

    @Test
    fun `T-09 権限も対応もあれば購読できる`() {
        vehicle[property] = 0f

        assertEquals(PropertyAccess.Allowed, check())
    }

    @Test
    fun `T-09 権限があって対応がなければ未対応にする`() {
        assertEquals(PropertyAccess.Unsupported, check())
    }

    @Test
    fun `T-09 権限を先に調べ、なければ対応を調べずに権限なしにする`() {
        vehicle.deniedPermissions += property.permission

        assertEquals(PropertyAccess.PermissionDenied, check())
        verify(exactly = 0) { vehicle.manager.getCarPropertyConfig(any()) }
    }

    @Test
    fun `T-09 OSの版が足りないプロパティは未対応にする`() {
        val capacity = VehicleProperties.currentCapacity
        vehicle[capacity] = 60_000f

        assertEquals(PropertyAccess.Unsupported, check(capacity, Build.VERSION_CODES.TIRAMISU))
        assertEquals(PropertyAccess.Allowed, check(capacity, Build.VERSION_CODES.UPSIDE_DOWN_CAKE))
    }
}
