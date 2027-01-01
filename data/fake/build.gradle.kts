plugins {
    id("dashboard.android-library")
}

android {
    namespace = "com.io.aaos.vehicle.dashboard.data.fake"
}

dependencies {
    implementation(project(":domain"))
}
