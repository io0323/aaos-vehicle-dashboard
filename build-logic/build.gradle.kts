plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.gradlePlugin.android)
    implementation(libs.gradlePlugin.compose)
    implementation(libs.gradlePlugin.detekt)
    implementation(libs.gradlePlugin.hilt)
    implementation(libs.gradlePlugin.kotlin)
    implementation(libs.gradlePlugin.kover)
    implementation(libs.gradlePlugin.ksp)
    implementation(libs.gradlePlugin.ktlint)
    implementation(libs.gradlePlugin.roborazzi)
}
