import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.provider.ListProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.CacheableTask
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.OutputFile
import org.gradle.api.tasks.TaskAction

@CacheableTask
abstract class VerifyModuleDependenciesTask : DefaultTask() {
    @get:Input
    abstract val modulePath: Property<String>

    /** 「構成の名前 -> 依存先のパス」の形。どの宣言が原因かを、失敗の文に出すため。 */
    @get:Input
    abstract val siblingDependencies: ListProperty<String>

    @get:OutputFile
    abstract val report: RegularFileProperty

    @TaskAction
    fun verify() {
        val violations = siblingDependencies.get()
        report.get().asFile.writeText(violations.joinToString("\n"))
        if (violations.isNotEmpty()) {
            val group = modulePath.get().substringBeforeLast(":")
            throw GradleException(
                "$group:*同士は依存できません（${modulePath.get()}）\n" + violations.joinToString("\n"),
            )
        }
    }
}
