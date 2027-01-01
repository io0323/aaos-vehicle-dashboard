import com.android.build.api.dsl.Lint

internal fun Lint.configureDashboardLint() {
    warningsAsErrors = true
    abortOnError = true
    // 新しい版が公開されただけでCIが失敗するのを防ぐ。版はカタログで固定している
    disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
}
