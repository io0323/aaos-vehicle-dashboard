plugins {
    id("dashboard.android-library")
    id("dashboard.compose")
}

android {
    namespace = "com.io.aaos.vehicle.dashboard.core.ui"
}

dependencies {
    api(libs.androidx.compose.material3)
}
