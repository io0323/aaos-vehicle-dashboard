plugins {
    id("dashboard.android-library")
    id("dashboard.hilt")
}

android {
    namespace = "com.io.aaos.vehicle.dashboard.data.fake"
}

dependencies {
    implementation(project(":domain"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
