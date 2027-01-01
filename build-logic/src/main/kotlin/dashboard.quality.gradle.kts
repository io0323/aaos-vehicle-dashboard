plugins {
    id("io.gitlab.arturbosch.detekt")
    id("org.jlleitschuh.gradle.ktlint")
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.layout.projectDirectory.file("config/detekt/detekt.yml"))
    // 既定の対象はmainとtestだけなので、debugやcarのソースも含める
    source.setFrom(layout.projectDirectory.dir("src"))
}

ktlint {
    version = catalog.version("ktlint")
}
