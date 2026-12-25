import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.TaskAction
import java.io.File

plugins {
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.kotlinAndroid)
    alias(libs.plugins.kotlinCompose)
}

android {
    namespace = "app.bookflow.reader"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.bookflow.reader"
        minSdk = 26
        targetSdk = 36
        versionCode = providers.environmentVariable("BOOKFLOW_VERSION_CODE").orNull?.trim()?.toIntOrNull() ?: 21001
        versionName = providers.environmentVariable("BOOKFLOW_VERSION_NAME").orNull?.trim()?.takeIf { it.isNotEmpty() } ?: "2.10.1"
    }

    androidResources {
        noCompress += listOf("woff2", "epub")
    }

    signingConfigs {
        maybeCreate("release").apply {
            val ksPath = providers.environmentVariable("ANDROID_KEYSTORE_PATH").orNull?.trim()
            val ksPass = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD").orNull?.trim()
            val keyAliasEnv = providers.environmentVariable("ANDROID_KEY_ALIAS").orNull?.trim()
            val keyPass = providers.environmentVariable("ANDROID_KEY_PASSWORD").orNull?.trim()
            if (!ksPath.isNullOrEmpty() && !ksPass.isNullOrEmpty() && !keyAliasEnv.isNullOrEmpty()) {
                val f = File(ksPath)
                if (f.exists()) {
                    storeFile = f
                    storePassword = ksPass
                    keyAlias = keyAliasEnv
                    keyPassword = keyPass ?: ksPass
                }
            }
        }
    }

    buildTypes {
        getByName("debug") {
            // Side-by-side debug build; uses Android debug signing only.
            applicationIdSuffix = ".debug"
            versionNameSuffix = "-debug"
            isMinifyEnabled = false
        }
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = signingConfigs.getByName("release")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    lint {
        textReport = true
        textOutput = file("stdout")
    }
}

abstract class VerifyReleaseSigningTask : DefaultTask() {
    @get:Input
    abstract val keystorePath: Property<String>

    @get:Input
    abstract val keystorePasswordPresent: Property<Boolean>

    @get:Input
    abstract val keyAliasPresent: Property<Boolean>

    @TaskAction
    fun verify() {
        val ksPath = keystorePath.get().trim()
        if (ksPath.isEmpty() || !keystorePasswordPresent.get() || !keyAliasPresent.get() || !File(ksPath).exists()) {
            throw GradleException(
                "Release builds require permanent BookFlow release signing env vars " +
                    "(ANDROID_KEYSTORE_PATH, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD)."
            )
        }
    }
}

val releaseKeystorePath = providers.environmentVariable("ANDROID_KEYSTORE_PATH")
val releaseKeystorePass = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD")
val releaseKeyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS")

val verifyReleaseSigning = tasks.register<VerifyReleaseSigningTask>("verifyReleaseSigning") {
    keystorePath.set(releaseKeystorePath.orNull?.trim().orEmpty())
    keystorePasswordPresent.set(!releaseKeystorePass.orNull.isNullOrBlank())
    keyAliasPresent.set(!releaseKeyAlias.orNull.isNullOrBlank())
    doNotTrackState("Checks live keystore file presence on disk.")
}

tasks.configureEach {
    val taskNameLower = name.lowercase()
    val isReleasePackageTask = taskNameLower.contains("release") &&
        (taskNameLower.startsWith("assemble") || taskNameLower.startsWith("bundle") ||
            (taskNameLower.startsWith("package") && !taskNameLower.endsWith("resources")))
    if (isReleasePackageTask) {
        dependsOn(verifyReleaseSigning)
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:model"))
    implementation(project(":core:book"))
    implementation(project(":core:epub"))
    implementation(project(":reader:style"))
    implementation(project(":reader:webview"))
    implementation(project(":reader:controller"))
    implementation(project(":migration"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.kotlinx.coroutines.android)

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
