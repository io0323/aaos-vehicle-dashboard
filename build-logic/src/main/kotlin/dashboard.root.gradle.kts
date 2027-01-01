plugins {
    base
    id("org.jlleitschuh.gradle.ktlint")
}

ktlint {
    version = catalog.version("ktlint")
}

val verifyCarApiBoundary = tasks.register<VerifyCarApiBoundaryTask>("verifyCarApiBoundary") {
    group = "verification"
    description = "android.carのimportが:data:car以外にないことを調べる"
    sources.from(
        fileTree(layout.projectDirectory) {
            include("**/src/**/*.kt", "**/src/**/*.java")
            exclude("data/car/**", "build-logic/**", "**/build/**")
        },
    )
    rootDirectory = layout.projectDirectory
    report = layout.buildDirectory.file("reports/car-api-boundary.txt")
}

tasks.named("check") { dependsOn(verifyCarApiBoundary) }
