package com.io.aaos.vehicle.dashboard.feature.detail

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.io.aaos.vehicle.dashboard.core.ui.DashboardTheme
import com.io.aaos.vehicle.dashboard.domain.repository.DemoController
import dagger.hilt.android.AndroidEntryPoint
import java.util.Optional
import javax.inject.Inject

enum class DetailScreen { Battery, VehicleInfo, Settings }

/** 1つの詳細画面だけを表示する。別の画面へは走行画面に戻ってから移る。 */
@AndroidEntryPoint
class DetailActivity : ComponentActivity() {
    @Inject
    lateinit var demoController: Optional<DemoController>

    private val batteryViewModel: BatteryViewModel by viewModels()
    private val vehicleInfoViewModel: VehicleInfoViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val screen = DetailScreen.valueOf(requireNotNull(intent.getStringExtra(EXTRA_SCREEN)))
        val frame = DetailFrame(isDemo = demoController.isPresent, onBack = ::finish)
        setContent {
            DashboardTheme {
                when (screen) {
                    DetailScreen.Battery -> {
                        val state by batteryViewModel.uiState.collectAsStateWithLifecycle()
                        BatteryScreen(state, frame)
                    }

                    DetailScreen.VehicleInfo -> {
                        val state by vehicleInfoViewModel.uiState.collectAsStateWithLifecycle()
                        VehicleInfoScreen(state, frame)
                    }

                    DetailScreen.Settings -> {
                        val state by settingsViewModel.uiState.collectAsStateWithLifecycle()
                        SettingsScreen(state, frame)
                    }
                }
            }
        }
    }

    companion object {
        private const val EXTRA_SCREEN = "screen"

        /** メニューを続けて押しても、画面を重ねない。 */
        fun createIntent(context: Context, screen: DetailScreen): Intent = Intent(context, DetailActivity::class.java)
            .putExtra(EXTRA_SCREEN, screen.name)
            .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
    }
}
