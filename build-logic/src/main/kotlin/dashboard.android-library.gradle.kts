plugins {
    id("com.android.library")
    id("dashboard.kotlin-options")
    id("dashboard.module-boundary")
    id("dashboard.quality")
}

android {
    compileSdk {
        version = release(catalog.version("android-compileSdk").toInt()) {
            minorApiLevel = catalog.version("android-compileSdkMinor").toInt()
        }
    }
    defaultConfig {
        minSdk = catalog.version("android-minSdk").toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        configureDashboardLint()
    }
}
