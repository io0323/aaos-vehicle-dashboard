package com.io.aaos.vehicle.dashboard.feature.detail

/** 利用者の許可が要る権限。ほかの車両データの権限は、インストール時に与えられる。 */
internal enum class AppPermission(val id: String) {
    Speed("android.car.permission.CAR_SPEED"),
    Battery("android.car.permission.CAR_ENERGY")
}

internal fun interface PermissionChecker {
    fun isGranted(permission: AppPermission): Boolean
}
