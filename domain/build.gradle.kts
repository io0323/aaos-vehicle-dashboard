plugins {
    id("dashboard.jvm-library")
    id("org.jetbrains.kotlinx.kover")
}

kover {
    reports {
        verify {
            rule("行カバレッジ") {
                minBound(90)
            }
        }
    }
}
