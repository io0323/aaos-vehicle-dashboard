import org.gradle.api.artifacts.ProjectDependency

// 同じ階層のモジュール同士の依存を禁じる階層
val isolatedLayers = setOf(":feature", ":data")

val ownPath = project.path
val layer = ownPath.substringBeforeLast(":")

if (layer in isolatedLayers) {
    val verifyModuleDependencies =
        tasks.register<VerifyModuleDependenciesTask>("verifyModuleDependencies") {
            group = "verification"
            description = "$layer:*同士の依存がないことを調べる"
            modulePath = ownPath
            // テストやバリアント別の構成も含め、宣言したすべての依存を対象にする
            siblingDependencies =
                provider {
                    configurations
                        .flatMap { configuration ->
                            configuration.dependencies
                                .withType<ProjectDependency>()
                                .map { it.path }
                                // AGPはテスト用の構成に、自分自身への依存を加える
                                .filter { it != ownPath && it.startsWith("$layer:") }
                                .map { "${configuration.name} -> $it" }
                        }.sorted()
                }
            report = layout.buildDirectory.file("reports/module-dependencies.txt")
        }
    tasks.named("check") { dependsOn(verifyModuleDependencies) }
}
