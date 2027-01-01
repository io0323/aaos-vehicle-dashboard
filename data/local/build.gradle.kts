plugins {
    id("dashboard.android-library")
}

android {
    namespace = "com.io.aaos.vehicle.dashboard.data.local"
}

dependencies {
    implementation(project(":domain"))
}
