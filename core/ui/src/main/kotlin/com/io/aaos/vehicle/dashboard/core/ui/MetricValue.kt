package com.io.aaos.vehicle.dashboard.core.ui

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/** 画面に出す値。ドメイン層に依存しないため、4状態からの変換は各画面が行う。 */
sealed interface MetricValue {
    data class Present(val text: String, val unit: String? = null) : MetricValue
}

enum class MissingValue(@param:StringRes internal val reason: Int, @param:StringRes internal val description: Int) :
    MetricValue {
    PermissionDenied(R.string.value_permission_denied, R.string.value_permission_denied),
    Unsupported(R.string.value_unsupported, R.string.value_unsupported),
    Unavailable(R.string.value_unavailable, R.string.value_unavailable),

    /** 読み取れたが、示せる値ではない。 */
    NoValue(R.string.value_none, R.string.value_none_description)
}

/** 数字、単位、項目名を1つにまとめた、読み上げの説明。 */
@Composable
fun metricDescription(label: String, value: MetricValue, showReason: Boolean): String = when (value) {
    is MetricValue.Present -> listOfNotNull(label, value.text, value.unit)

    is MissingValue ->
        listOf(label, stringResource(if (showReason) value.description else R.string.value_none_description))
}.joinToString(" ")
