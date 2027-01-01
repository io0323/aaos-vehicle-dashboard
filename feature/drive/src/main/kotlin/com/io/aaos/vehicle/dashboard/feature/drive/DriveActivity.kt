package com.io.aaos.vehicle.dashboard.feature.drive

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

class DriveActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DriveScreen() }
    }
}
