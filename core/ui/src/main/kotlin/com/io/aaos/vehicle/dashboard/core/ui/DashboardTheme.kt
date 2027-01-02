// 色は設計書の表と見比べられるよう、そのまま書く
@file:Suppress("MagicNumber")

package com.io.aaos.vehicle.dashboard.core.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val nightColors =
    darkColorScheme(
        background = Color(0xFF0B0F14),
        onBackground = Color(0xFFF2F5F8),
        surface = Color(0xFF161C24),
        onSurface = Color(0xFFF2F5F8),
        onSurfaceVariant = Color(0xFFA9B4C0),
        primary = Color(0xFF4FC3F7),
        error = Color(0xFFFFB74D)
    )

private val dayColors =
    lightColorScheme(
        background = Color(0xFFF5F7FA),
        onBackground = Color(0xFF12181F),
        surface = Color(0xFFFFFFFF),
        onSurface = Color(0xFF12181F),
        onSurfaceVariant = Color(0xFF4A5663),
        primary = Color(0xFF00658F),
        error = Color(0xFF9A4A00)
    )

private val typography =
    Typography(
        displaySmall = numberStyle(48.sp),
        titleLarge = TextStyle(fontSize = 28.sp, lineHeight = 1.2.em),
        bodyLarge = TextStyle(fontSize = 24.sp, lineHeight = 1.25.em)
    )

/** 値が変わっても桁の位置が動かないよう、等幅の字形にする。 */
fun numberStyle(size: TextUnit): TextStyle =
    TextStyle(fontSize = size, lineHeight = 1.1.em, fontFeatureSettings = "tnum")

/** 警告の色は `error` に割り当てる。 */
@Composable
fun DashboardTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (darkTheme) nightColors else dayColors,
        typography = typography,
        content = content
    )
}
