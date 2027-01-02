plugins {
    id("dashboard.android-library")
    id("dashboard.hilt")
}

android {
    namespace = "com.io.aaos.vehicle.dashboard.data.car"
    useLibrary("android.car")
}

dependencies {
    implementation(project(":domain"))
}
