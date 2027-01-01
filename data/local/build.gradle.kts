plugins {
    id("dashboard.android-library")
    id("dashboard.hilt")
}

android {
    namespace = "com.io.aaos.vehicle.dashboard.data.local"
}

dependencies {
    implementation(project(":domain"))
}
