package com.io.aaos.vehicle.dashboard.feature.detail

import androidx.compose.runtime.Composable
import com.github.takahirom.roborazzi.captureRoboImage
import com.io.aaos.vehicle.dashboard.core.ui.DashboardTheme
import com.io.aaos.vehicle.dashboard.domain.model.BatteryStatus
import com.io.aaos.vehicle.dashboard.domain.model.Celsius
import com.io.aaos.vehicle.dashboard.domain.model.ChargingState
import com.io.aaos.vehicle.dashboard.domain.model.Gear
import com.io.aaos.vehicle.dashboard.domain.model.Meters
import com.io.aaos.vehicle.dashboard.domain.model.UnitSystem
import com.io.aaos.vehicle.dashboard.domain.model.VehicleInfo
import com.io.aaos.vehicle.dashboard.domain.model.VehicleSnapshot
import com.io.aaos.vehicle.dashboard.domain.model.VehicleValue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

/**
 * T-13 詳細画面。
 *
 * 向き、昼夜、言語は、どの2つの組み合わせも一度は現れる4通りに絞る。
 * 値のある状態とない状態を、その4通りに振り分ける。制限中は表示しない画面なので、制限の有無は変えない。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DetailScreenshotTest {
    private val demoFrame = DetailFrame(isDemo = true, onBack = {})
    private val carFrame = DetailFrame(isDemo = false, onBack = {})

    private val charging =
        BatteryUiState(
            BatteryStatus(
                percent = VehicleValue.Available(100),
                energyKilowattHours = VehicleValue.Available(60.0),
                capacityKilowattHours = VehicleValue.Available(60.0),
                range = VehicleValue.Available(400),
                unit = UnitSystem.Metric,
                charging = VehicleValue.Available(ChargingState.Charging(kilowatts = 150f)),
                chargingKilowatts = VehicleValue.Available(150.0)
            )
        )

    private val batteryMissing =
        BatteryUiState(
            BatteryStatus(
                percent = VehicleValue.PermissionDenied,
                energyKilowattHours = VehicleValue.PermissionDenied,
                capacityKilowattHours = VehicleValue.Unavailable,
                range = VehicleValue.Unsupported,
                unit = UnitSystem.Metric,
                charging = VehicleValue.Available(ChargingState.Connected),
                chargingKilowatts = VehicleValue.Unavailable
            )
        )

    private val vehicleInfo =
        VehicleInfoUiState(
            info =
                VehicleInfo(
                    make = VehicleValue.Available("Demo Motors"),
                    model = VehicleValue.Available("Demo EV"),
                    modelYear = VehicleValue.Available(2027)
                ),
            snapshot =
                VehicleSnapshot.Unavailable.copy(
                    speed = VehicleValue.PermissionDenied,
                    gear = VehicleValue.Available(Gear.Park),
                    range = VehicleValue.Available(Meters(0f)),
                    chargePortConnected = VehicleValue.Unsupported,
                    outsideTemperature = VehicleValue.Available(Celsius(0f))
                )
        )

    private val vehicleInfoMissing =
        VehicleInfoUiState(
            info =
                VehicleInfo(
                    make = VehicleValue.Unavailable,
                    model = VehicleValue.PermissionDenied,
                    modelYear = VehicleValue.Unsupported
                ),
            snapshot = VehicleSnapshot.Unavailable
        )

    private val settings =
        SettingsUiState(
            unit = UnitSystem.Metric,
            speedPermission = PermissionState.Granted,
            batteryPermission = PermissionState.Denied,
            appVersion = "0.3.0"
        )

    private val settingsUnknown =
        settings.copy(
            unit = UnitSystem.Imperial,
            speedPermission = PermissionState.Unknown,
            batteryPermission = PermissionState.Unknown
        )

    private val settingsNotAllowed =
        settings.copy(
            speedPermission = PermissionState.Requestable,
            batteryPermission = PermissionState.Blocked
        )

    @Test
    fun `T-13 電池 充電中 横 夜 日本語`() =
        capture("battery_charging_landscape_night_ja", LANDSCAPE_NIGHT_JA) { BatteryScreen(charging, demoFrame) }

    @Test
    fun `T-13 電池 充電中 縦 昼 日本語`() =
        capture("battery_charging_portrait_day_ja", PORTRAIT_DAY_JA) { BatteryScreen(charging, demoFrame) }

    @Test
    fun `T-13 電池 値なし 横 昼 英語`() =
        capture("battery_missing_landscape_day_en", LANDSCAPE_DAY_EN) { BatteryScreen(batteryMissing, carFrame) }

    @Test
    fun `T-13 電池 値なし 縦 夜 英語`() =
        capture("battery_missing_portrait_night_en", PORTRAIT_NIGHT_EN) { BatteryScreen(batteryMissing, carFrame) }

    @Test
    fun `T-13 車両情報 値あり 横 昼 英語`() =
        capture("vehicle_info_landscape_day_en", LANDSCAPE_DAY_EN) { VehicleInfoScreen(vehicleInfo, demoFrame) }

    @Test
    fun `T-13 車両情報 値あり 縦 昼 日本語`() =
        capture("vehicle_info_portrait_day_ja", PORTRAIT_DAY_JA) { VehicleInfoScreen(vehicleInfo, demoFrame) }

    @Test
    fun `T-13 車両情報 値なし 横 夜 日本語`() = capture("vehicle_info_missing_landscape_night_ja", LANDSCAPE_NIGHT_JA) {
        VehicleInfoScreen(vehicleInfoMissing, carFrame)
    }

    @Test
    fun `T-13 車両情報 値なし 縦 夜 英語`() = capture("vehicle_info_missing_portrait_night_en", PORTRAIT_NIGHT_EN) {
        VehicleInfoScreen(vehicleInfoMissing, carFrame)
    }

    @Test
    fun `T-13 設定 横 夜 日本語`() =
        capture("settings_landscape_night_ja", LANDSCAPE_NIGHT_JA) { SettingsScreen(settings, demoFrame, onEvent = {}) }

    @Test
    fun `T-13 設定 縦 夜 英語`() =
        capture("settings_portrait_night_en", PORTRAIT_NIGHT_EN) { SettingsScreen(settings, demoFrame, onEvent = {}) }

    @Test
    fun `T-13 設定 権限が不明 横 昼 英語`() = capture("settings_unknown_landscape_day_en", LANDSCAPE_DAY_EN) {
        SettingsScreen(settingsUnknown, carFrame, onEvent = {})
    }

    @Test
    fun `T-13 設定 権限が不明 縦 昼 日本語`() = capture("settings_unknown_portrait_day_ja", PORTRAIT_DAY_JA) {
        SettingsScreen(settingsUnknown, carFrame, onEvent = {})
    }

    @Test
    fun `T-13 設定 許可のボタン 横 昼 英語`() = capture("settings_allow_landscape_day_en", LANDSCAPE_DAY_EN) {
        SettingsScreen(settingsNotAllowed, carFrame, onEvent = {})
    }

    @Test
    fun `T-13 設定 許可のボタン 狭い画面`() = capture("settings_allow_compact_night_ja", COMPACT_NIGHT_JA) {
        SettingsScreen(settingsNotAllowed, carFrame, onEvent = {})
    }

    /** 項目名と値が最も長く、並べられない幅。 */
    @Test
    fun `T-13 電池 値なし 狭い画面`() =
        capture("battery_missing_compact_night_ja", COMPACT_NIGHT_JA) { BatteryScreen(batteryMissing, demoFrame) }

    private fun capture(name: String, qualifiers: String, content: @Composable () -> Unit) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        captureRoboImage("src/test/screenshots/detail_$name.png") { DashboardTheme(content = content) }
    }

    private companion object {
        const val LANDSCAPE_NIGHT_JA = "ja-w1408dp-h792dp-night-mdpi"
        const val LANDSCAPE_DAY_EN = "en-w1408dp-h792dp-notnight-mdpi"
        const val PORTRAIT_NIGHT_EN = "en-w800dp-h1280dp-night-mdpi"
        const val PORTRAIT_DAY_JA = "ja-w800dp-h1280dp-notnight-mdpi"
        const val COMPACT_NIGHT_JA = "ja-w411dp-h914dp-night-mdpi"
    }
}
