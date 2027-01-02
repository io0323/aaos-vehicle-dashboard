plugins {
    id("dashboard.android-library")
    id("dashboard.hilt")
}

android {
    namespace = "com.io.aaos.vehicle.dashboard.data.car"
    useLibrary("android.car")
    testOptions {
        unitTests {
            // ログの出力が、テストで例外にならないようにする
            isReturnDefaultValues = true
        }
    }
}

dependencies {
    implementation(project(":domain"))
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    // Car APIのクラスはfinalかコンストラクタが非公開で、自分で代わりを作れない
    testImplementation(libs.mockk)
}
