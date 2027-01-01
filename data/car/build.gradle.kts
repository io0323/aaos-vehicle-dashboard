plugins {
    id("dashboard.android-library")
}

android {
    namespace = "com.io.aaos.vehicle.dashboard.data.car"
    useLibrary("android.car")
}

dependencies {
    implementation(project(":domain"))
}
