package com.io.aaos.vehicle.dashboard.feature.drive

import android.app.Application
import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.io.aaos.vehicle.dashboard.core.ui.DashboardTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "ja-w1408dp-h792dp-night-mdpi")
class DriveScreenTest {
    private val compose = createComposeRule()

    // テスト用のActivityをアプリのマニフェストに入れないよう、ここで登録する
    private val registerActivity =
        object : ExternalResource() {
            override fun before() {
                val application = ApplicationProvider.getApplicationContext<Application>()
                shadowOf(application.packageManager)
                    .addActivityIfNotPresent(ComponentName(application, ComponentActivity::class.java))
            }
        }

    @get:Rule
    val rules: RuleChain = RuleChain.outerRule(registerActivity).around(compose)

    @Test
    fun `T-13 制限中は許可した項目だけを出し、操作もスクロールもできない`() {
        show(DriveSamples.restrictedLowBattery)

        assertEquals(
            listOf("デモ", "電池残量が少なくなっています", "車速 128 km/h", "ギア D", "電池残量 19 %", "航続可能距離 76 km"),
            descriptions()
        )
        compose.onAllNodes(hasClickAction()).assertCountEquals(0)
        compose.onAllNodes(hasScrollAction()).assertCountEquals(0)
    }

    @Test
    fun `T-13 制限中は値がない理由を出さない`() {
        show(DriveSamples.restrictedMissing)

        assertEquals(
            listOf("車速 値がありません", "ギア 値がありません", "電池残量 値がありません", "航続可能距離 値がありません"),
            descriptions()
        )
    }

    @Test
    @Config(qualifiers = "ja-w411dp-h500dp-night-mdpi")
    fun `T-13 狭く低い画面でも制限中はスクロールしない`() {
        show(DriveSamples.restrictedLowBattery)

        compose.onAllNodes(hasScrollAction()).assertCountEquals(0)
    }

    @Test
    fun `T-13 車速の変化を自動で読み上げない`() {
        show(DriveSamples.charging)

        compose
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion), useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun `T-13 操作領域は76dp以上`() {
        show(DriveSamples.charging)

        val buttons = compose.onAllNodes(hasClickAction())
        val count = buttons.fetchSemanticsNodes().size
        assertEquals(MENU_BUTTONS + DEMO_BUTTONS, count)
        repeat(count) { buttons[it].assertHeightIsAtLeast(76.dp).assertWidthIsAtLeast(76.dp) }
    }

    @Test
    fun `デモでなければデモの表示と操作を出さない`() {
        show(DriveSamples.unrestrictedMissing)

        compose.onNodeWithText("デモ").assertDoesNotExist()
        compose.onAllNodes(hasClickAction()).assertCountEquals(MENU_BUTTONS)
    }

    @Test
    fun `メニューとデモの操作を渡す`() {
        val events = mutableListOf<DriveEvent>()
        show(DriveSamples.charging, events::add)

        compose.onNodeWithText("電池と充電").performClick()
        compose.onNodeWithText("一時停止").performClick()

        assertEquals(listOf(DriveEvent.OpenDetail(DetailDestination.Battery), DriveEvent.PauseDemo), events)
    }

    private fun show(state: DriveUiState, onEvent: (DriveEvent) -> Unit = {}) =
        compose.setContent { DashboardTheme { DriveScreen(state, onEvent) } }

    /** 画面に出ている文字と読み上げの説明を、漏れなく上から集める。 */
    private fun descriptions(): List<String> {
        val nodes = compose.onAllNodes(SemanticsMatcher("すべて") { true }).fetchSemanticsNodes()
        assertTrue(nodes.isNotEmpty())
        return nodes.flatMap { it.spokenTexts() }
    }

    private fun SemanticsNode.spokenTexts(): List<String> =
        config.getOrNull(SemanticsProperties.ContentDescription).orEmpty() +
            config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text }

    private companion object {
        const val MENU_BUTTONS = 3
        const val DEMO_BUTTONS = 5
    }
}
