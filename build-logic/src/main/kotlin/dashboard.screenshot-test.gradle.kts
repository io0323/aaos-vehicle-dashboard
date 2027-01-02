plugins {
    id("com.android.library")
    id("io.github.takahirom.roborazzi")
}

android {
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

roborazzi {
    // 基準画像をコミットするため、buildの外に置く
    outputDir = layout.projectDirectory.dir("src/test/screenshots")
}

dependencies {
    testImplementation(catalog.findLibrary("androidx-compose-ui-test-junit4").get())
    testImplementation(catalog.findLibrary("junit").get())
    testImplementation(catalog.findLibrary("robolectric").get())
    testImplementation(catalog.findLibrary("roborazzi").get())
    testImplementation(catalog.findLibrary("roborazzi-compose").get())
}
