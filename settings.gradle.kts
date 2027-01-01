pluginManagement {
    includeBuild("build-logic")
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "aaos-vehicle-dashboard"

include(
    ":app",
    ":core:ui",
    ":data:car",
    ":data:fake",
    ":data:local",
    ":domain",
    ":feature:detail",
    ":feature:drive"
)
