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

dependencies {
    api(libs.kotlinx.coroutines.core)
    // UseCaseをHiltで組み立てるための注釈だけ。Androidにもdaggerにも依存しない
    implementation(libs.javax.inject)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
