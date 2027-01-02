package com.io.aaos.vehicle.dashboard.app

import android.content.Context
import com.io.aaos.vehicle.dashboard.feature.detail.DetailActivity
import com.io.aaos.vehicle.dashboard.feature.detail.DetailScreen
import com.io.aaos.vehicle.dashboard.feature.drive.DetailDestination
import com.io.aaos.vehicle.dashboard.feature.drive.DetailNavigator
import dagger.hilt.android.qualifiers.ActivityContext
import javax.inject.Inject

internal class AppDetailNavigator @Inject constructor(@param:ActivityContext private val context: Context) :
    DetailNavigator {
    override fun open(destination: DetailDestination) {
        val screen =
            when (destination) {
                DetailDestination.Battery -> DetailScreen.Battery
                DetailDestination.VehicleInfo -> DetailScreen.VehicleInfo
                DetailDestination.Settings -> DetailScreen.Settings
            }
        context.startActivity(DetailActivity.createIntent(context, screen))
    }
}
