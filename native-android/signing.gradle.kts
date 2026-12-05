import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.GradleException
import java.io.File
import java.util.Properties

val signingProps = Properties().apply {
    val candidates = listOf(
        rootProject.file("keystore.properties"),
        project.file("keystore.properties"),
        rootProject.file("../keystore.properties")
    )
    val existing = candidates.firstOrNull { it.exists() }
    if (existing != null) {
        existing.inputStream().use { load(it) }
    }
}

fun resolveStoreFile(rawPath: String?): File? {
    if (rawPath.isNullOrBlank()) return null
    val candidates = listOf(
        project.file(rawPath),
        rootProject.file(rawPath),
        rootProject.file("../$rawPath")
    )
    return candidates.firstOrNull { it.exists() } ?: project.file(rawPath)
}

val resolvedStoreFile = resolveStoreFile(
    System.getenv("ANDROID_KEYSTORE_PATH") ?: signingProps.getProperty("storeFile")
)
val resolvedStorePassword =
    System.getenv("ANDROID_KEYSTORE_PASSWORD") ?: signingProps.getProperty("storePassword")
val resolvedKeyAlias =
    System.getenv("ANDROID_KEY_ALIAS") ?: signingProps.getProperty("keyAlias")
val resolvedKeyPassword =
    System.getenv("ANDROID_KEY_PASSWORD") ?: signingProps.getProperty("keyPassword") ?: resolvedStorePassword

val isReleaseBuildRequested = gradle.startParameter.taskNames.any {
    val lower = it.lowercase()
    lower.contains("release") || lower.contains("bundle")
}

extensions.configure<ApplicationExtension>("android") {
    signingConfigs {
        create("release") {
            if (
                resolvedStoreFile != null &&
                resolvedStoreFile.exists() &&
                !resolvedStorePassword.isNullOrBlank() &&
                !resolvedKeyAlias.isNullOrBlank() &&
                !resolvedKeyPassword.isNullOrBlank()
            ) {
                storeFile = resolvedStoreFile
                storePassword = resolvedStorePassword
                keyAlias = resolvedKeyAlias
                keyPassword = resolvedKeyPassword
                enableV1Signing = true
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        getByName("release") {
            signingConfig = signingConfigs.getByName("release")
        }
    }
}

if (isReleaseBuildRequested) {
    if (
        resolvedStoreFile == null ||
        !resolvedStoreFile.exists() ||
        resolvedStorePassword.isNullOrBlank() ||
        resolvedKeyAlias.isNullOrBlank() ||
        resolvedKeyPassword.isNullOrBlank()
    ) {
        throw GradleException(
            "Missing permanent BookFlow Android release signing configuration. " +
                "Set ANDROID_KEYSTORE_PATH, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD " +
                "or create a git-ignored keystore.properties file."
        )
    }
}
