package com.io.aaos.vehicle.dashboard.data.car

import android.car.hardware.property.CarPropertyManager
import android.content.Context
import android.content.pm.PackageManager
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

internal enum class PropertyAccess { Allowed, PermissionDenied, Unsupported }

/**
 * 購読の前に、権限、対応の順で調べる。
 *
 * 権限がないと対応の有無も分からず、`registerCallback` はどちらでも `false` を返すため、先に区別しておく。
 */
internal class PropertyGate @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:SdkInt private val sdkInt: Int
) {
    fun check(manager: CarPropertyManager, property: VehicleProperty<*>): PropertyAccess = when {
        context.checkSelfPermission(property.permission) != PackageManager.PERMISSION_GRANTED ->
            PropertyAccess.PermissionDenied

        sdkInt < property.minSdk || manager.getCarPropertyConfig(property.id) == null -> PropertyAccess.Unsupported

        else -> PropertyAccess.Allowed
    }
}
