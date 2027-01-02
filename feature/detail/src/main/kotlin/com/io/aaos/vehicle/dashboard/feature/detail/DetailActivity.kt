package com.io.aaos.vehicle.dashboard.feature.detail

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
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

    private val permissionLaunchers =
        AppPermission.entries.associateWith { permission ->
            registerForActivityResult(RequestPermission()) { isGranted ->
                settingsViewModel.onEvent(
                    SettingsEvent.PermissionAnswered(
                        permission,
                        isGranted,
                        canAskAgain = shouldShowRequestPermissionRationale(permission.id)
                    )
                )
            }
        }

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

                    DetailScreen.Settings -> Settings(frame)
                }
            }
        }
    }

    @Composable
    private fun Settings(frame: DetailFrame) {
        val state by settingsViewModel.uiState.collectAsStateWithLifecycle()
        LifecycleResumeEffect(Unit) {
            settingsViewModel.onEvent(SettingsEvent.ScreenResumed)
            onPauseOrDispose {}
        }
        LaunchedEffect(Unit) {
            repeatOnLifecycle(Lifecycle.State.STARTED) { settingsViewModel.actions.collect(::perform) }
        }
        SettingsScreen(state, frame, settingsViewModel::onEvent)
    }

    private fun perform(action: SettingsAction) {
        when (action) {
            is SettingsAction.RequestPermission ->
                permissionLaunchers.getValue(action.permission).launch(action.permission.id)

            SettingsAction.OpenSystemSettings ->
                startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
                )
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
