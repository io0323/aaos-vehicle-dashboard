package com.io.aaos.vehicle.dashboard.feature.drive

import com.github.takahirom.roborazzi.captureRoboImage
import com.io.aaos.vehicle.dashboard.core.ui.DashboardTheme
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode

/**
 * T-13 走行画面。
 *
 * 向き、昼夜、言語は、どの2つの組み合わせも一度は現れる4通りに絞り、制限中と制限なしのそれぞれに割り当てる。
 * 4状態と警告は、その4通りに振り分ける。
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DriveScreenshotTest {
    @Test
    fun `T-13 制限中で低残量 横 夜 日本語`() =
        capture("restricted_low_battery_landscape_night_ja", LANDSCAPE_NIGHT_JA, DriveSamples.restrictedLowBattery)

    @Test
    fun `T-13 制限中で低残量 縦 夜 英語`() =
        capture("restricted_low_battery_portrait_night_en", PORTRAIT_NIGHT_EN, DriveSamples.restrictedLowBattery)

    @Test
    fun `T-13 制限中で値なし 横 昼 英語`() =
        capture("restricted_missing_landscape_day_en", LANDSCAPE_DAY_EN, DriveSamples.restrictedMissing)

    @Test
    fun `T-13 制限中で値なし 縦 昼 日本語`() =
        capture("restricted_missing_portrait_day_ja", PORTRAIT_DAY_JA, DriveSamples.restrictedMissing)

    @Test
    fun `T-13 制限なしで充電中 横 昼 英語`() =
        capture("unrestricted_charging_landscape_day_en", LANDSCAPE_DAY_EN, DriveSamples.charging)

    @Test
    fun `T-13 制限なしで充電中 縦 昼 日本語`() =
        capture("unrestricted_charging_portrait_day_ja", PORTRAIT_DAY_JA, DriveSamples.charging)

    @Test
    fun `T-13 制限なしで値なし 横 夜 日本語`() =
        capture("unrestricted_missing_landscape_night_ja", LANDSCAPE_NIGHT_JA, DriveSamples.unrestrictedMissing)

    @Test
    fun `T-13 制限なしで値なし 縦 夜 英語`() =
        capture("unrestricted_missing_portrait_night_en", PORTRAIT_NIGHT_EN, DriveSamples.unrestrictedMissing)

    /** システムバーの分だけ低くなった横画面に、最も多くの項目を出す。 */
    @Test
    fun `T-13 OQ-5 低い横画面で帯の項目が最も多い`() =
        capture("crowded_header_short_landscape_night_ja", "ja-w1408dp-h620dp-night-mdpi", DriveSamples.crowdedHeader)

    /** 車速の数字が最小の大きさまで縮む。 */
    @Test
    fun `T-13 OQ-5 低い横画面で制限なし`() =
        capture("unrestricted_short_landscape_day_en", "en-w1408dp-h620dp-notnight-mdpi", DriveSamples.charging)

    /** 長い理由の文を、項目名と並べられない幅で出す。 */
    @Test
    fun `T-13 狭い画面で値なし`() =
        capture("unrestricted_missing_compact_day_ja", COMPACT_TALL_DAY_JA, DriveSamples.unrestrictedMissing)

    @Test
    fun `T-13 狭い画面で制限中`() = capture(
        "restricted_low_battery_compact_night_ja",
        COMPACT_NIGHT_JA,
        DriveSamples.restrictedLowBattery
    )

    /** スクロールする画面の下端まで撮るため、高さを足す。 */
    @Test
    fun `T-13 狭い画面で制限なし`() =
        capture("crowded_header_compact_day_en", "en-w411dp-h1400dp-notnight-mdpi", DriveSamples.crowdedHeader)

    private fun capture(name: String, qualifiers: String, state: DriveUiState) {
        RuntimeEnvironment.setQualifiers(qualifiers)
        captureRoboImage("src/test/screenshots/drive_$name.png") {
            DashboardTheme { DriveScreen(state, onEvent = {}) }
        }
    }

    private companion object {
        const val COMPACT_NIGHT_JA = "ja-w411dp-h914dp-night-mdpi"
        const val COMPACT_TALL_DAY_JA = "ja-w411dp-h1100dp-notnight-mdpi"
        const val LANDSCAPE_NIGHT_JA = "ja-w1408dp-h792dp-night-mdpi"
        const val LANDSCAPE_DAY_EN = "en-w1408dp-h792dp-notnight-mdpi"
        const val PORTRAIT_NIGHT_EN = "en-w800dp-h1280dp-night-mdpi"
        const val PORTRAIT_DAY_JA = "ja-w800dp-h1280dp-notnight-mdpi"
    }
}
