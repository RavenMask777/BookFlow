import com.android.build.api.dsl.ApplicationExtension
import org.gradle.api.GradleException
import java.io.File
import java.util.Properties

fun firstNonBlank(vararg candidates: String?): String? =
    candidates.firstOrNull { !it.isNullOrBlank() }?.trim()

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
    val cleaned = rawPath?.trim()
    if (cleaned.isNullOrEmpty()) return null
    val candidates = listOf(
        project.file(cleaned),
        rootProject.file(cleaned),
        rootProject.file("../$cleaned")
    )
    return candidates.firstOrNull { it.exists() } ?: project.file(cleaned)
}

val resolvedStoreFile = resolveStoreFile(
    firstNonBlank(System.getenv("ANDROID_KEYSTORE_PATH"), signingProps.getProperty("storeFile"))
)
val resolvedStorePassword = firstNonBlank(
    System.getenv("ANDROID_KEYSTORE_PASSWORD"),
    signingProps.getProperty("storePassword")
)
val resolvedKeyAlias = firstNonBlank(
    System.getenv("ANDROID_KEY_ALIAS"),
    signingProps.getProperty("keyAlias")
)
val resolvedKeyPassword = firstNonBlank(
    System.getenv("ANDROID_KEY_PASSWORD"),
    signingProps.getProperty("keyPassword"),
    resolvedStorePassword
)

val hasCompleteReleaseSigning =
    resolvedStoreFile != null &&
    resolvedStoreFile.exists() &&
    !resolvedStorePassword.isNullOrBlank() &&
    !resolvedKeyAlias.isNullOrBlank() &&
    !resolvedKeyPassword.isNullOrBlank()

fun validatePermanentReleaseSigning() {
    if (!hasCompleteReleaseSigning) {
        throw GradleException(
            "Missing permanent BookFlow Android release signing configuration. " +
                "Release builds cannot fall back to debug or unsigned output. " +
                "Set ANDROID_KEYSTORE_PATH, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD " +
                "or create a git-ignored keystore.properties file."
        )
    }
    val androidExt = extensions.getByType(ApplicationExtension::class.java)
    val configuredSigning = androidExt.buildTypes.getByName("release").signingConfig
    if (configuredSigning == null || configuredSigning.name != "release") {
        throw GradleException(
            "Release buildType must use permanent 'release' signingConfig (found: ${configuredSigning?.name})."
        )
    }
}

val isReleaseBuildRequested = gradle.startParameter.taskNames.any {
    val lower = it.lowercase()
    lower.contains("release") || lower.contains("bundle")
}

extensions.configure<ApplicationExtension>("android") {
    signingConfigs {
        maybeCreate("release").apply {
            if (hasCompleteReleaseSigning) {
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
    validatePermanentReleaseSigning()
}

gradle.taskGraph.whenReady {
    val schedulesReleaseTask = allTasks.any { task ->
        val lower = task.name.lowercase()
        task.project == project &&
            lower.contains("release") &&
            (lower.startsWith("assemble") ||
                lower.startsWith("bundle") ||
                lower.startsWith("package") ||
                lower.startsWith("sign") ||
                lower.startsWith("publish") ||
                lower.startsWith("install"))
    }
    if (schedulesReleaseTask) {
        validatePermanentReleaseSigning()
    }
}

