plugins {
    id("dashboard.android-library")
    id("dashboard.compose")
}

android {
    namespace = "com.io.aaos.vehicle.dashboard.core.ui"
}

dependencies {
    // 版を書かずにmaterial3を公開しているので、Composeを使わないモジュールにも版を伝える
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.material3)
}
