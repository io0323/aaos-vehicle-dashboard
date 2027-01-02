plugins {
    id("dashboard.android-library")
    id("dashboard.compose")
    id("dashboard.hilt")
    id("dashboard.screenshot-test")
}

android {
    namespace = "com.io.aaos.vehicle.dashboard.feature.detail"
    // 名前が重なると、アプリにまとめるときに片方の文言で上書きされる
    resourcePrefix = "detail_"
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":domain"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    testImplementation(libs.kotlinx.coroutines.test)
}
