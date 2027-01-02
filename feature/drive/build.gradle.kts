plugins {
    id("dashboard.android-library")
    id("dashboard.compose")
    id("dashboard.hilt")
    id("dashboard.screenshot-test")
}

android {
    namespace = "com.io.aaos.vehicle.dashboard.feature.drive"
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":domain"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    testImplementation(libs.kotlinx.coroutines.test)
}
