package com.io.aaos.vehicle.dashboard.feature.drive

enum class DetailDestination { Battery, VehicleInfo, Settings }

/** 走行画面が詳細画面のモジュールを参照しないよう、実装は `:app` が渡す。 */
interface DetailNavigator {
    fun open(destination: DetailDestination)
}
