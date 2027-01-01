import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

@DisableCachingByDefault(because = "すぐに終わる検査なので、キャッシュする利点がない")
abstract class VerifyNoInternetPermissionTask : DefaultTask() {
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val mergedManifest: RegularFileProperty

    @TaskAction
    fun verify() {
        val file = mergedManifest.get().asFile
        val document =
            DocumentBuilderFactory
                .newInstance()
                .apply { isNamespaceAware = true }
                .newDocumentBuilder()
                .parse(file)
        val elements = document.getElementsByTagName("*")
        val found =
            (0 until elements.length)
                .map { elements.item(it) as Element }
                // uses-permission-sdk-23でも権限は付くため、両方を調べる
                .filter { it.tagName.startsWith("uses-permission") }
                .any { it.getAttributeNS(ANDROID_NAMESPACE, "name") == INTERNET }
        if (found) throw GradleException("統合後のマニフェストに $INTERNET があります: $file")
    }

    private companion object {
        const val ANDROID_NAMESPACE = "http://schemas.android.com/apk/res/android"
        const val INTERNET = "android.permission.INTERNET"
    }
}
