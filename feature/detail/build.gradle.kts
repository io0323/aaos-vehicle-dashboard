plugins {
    id("dashboard.android-library")
}

android {
    namespace = "com.io.aaos.vehicle.dashboard.feature.detail"
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":domain"))
    implementation(libs.androidx.activity)
}
