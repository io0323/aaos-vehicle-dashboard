plugins {
    id("dashboard.android-library")
    id("dashboard.compose")
}

android {
    namespace = "com.io.aaos.vehicle.dashboard.feature.drive"
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":domain"))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
}
