import com.android.build.api.artifact.SingleArtifact

plugins {
    id("com.android.application")
    id("dashboard.kotlin-options")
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
        targetSdk = catalog.version("android-targetSdk").toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        configureDashboardLint()
    }
}

val verifyNoInternetPermission = tasks.register("verifyNoInternetPermission") {
    group = "verification"
    description = "すべてのビルドの統合後マニフェストに、INTERNET権限がないことを調べる"
}

androidComponents {
    onVariants { variant ->
        val name = variant.name.replaceFirstChar(Char::uppercase)
        val verify = tasks.register<VerifyNoInternetPermissionTask>("verify${name}NoInternetPermission") {
            mergedManifest = variant.artifacts.get(SingleArtifact.MERGED_MANIFEST)
        }
        verifyNoInternetPermission.configure { dependsOn(verify) }
        // 標準のcheckは既定のバリアントしかLintにかけないため、carとdemoの両方を加える
        if (variant.buildType == "debug") {
            tasks.named("check") { dependsOn("lint$name") }
        }
    }
}

tasks.named("check") { dependsOn(verifyNoInternetPermission) }
