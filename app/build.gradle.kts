plugins {
    id("dashboard.android-application")
    id("dashboard.hilt")
}

android {
    namespace = "com.io.aaos.vehicle.dashboard"
    defaultConfig {
        applicationId = "com.io.aaos.vehicle.dashboard"
        versionCode = 1
        versionName = "0.1.0"
    }
    flavorDimensions += "source"
    productFlavors {
        create("car") { dimension = "source" }
        create("demo") {
            dimension = "source"
            applicationIdSuffix = ".demo"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

dependencies {
    implementation(project(":core:ui"))
    implementation(project(":data:local"))
    implementation(project(":domain"))
    implementation(project(":feature:detail"))
    implementation(project(":feature:drive"))
    "carImplementation"(project(":data:car"))
    "demoImplementation"(project(":data:fake"))
}
