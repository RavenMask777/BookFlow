import org.gradle.api.GradleException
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
        targetSdk = 35
        versionCode = providers.environmentVariable("BOOKFLOW_VERSION_CODE").orNull?.trim()?.toIntOrNull() ?: 20022
        versionName = providers.environmentVariable("BOOKFLOW_VERSION_NAME").orNull?.trim()?.takeIf { it.isNotEmpty() } ?: "2.0.22"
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
}

val releaseKeystorePath = providers.environmentVariable("ANDROID_KEYSTORE_PATH")
val releaseKeystorePass = providers.environmentVariable("ANDROID_KEYSTORE_PASSWORD")
val releaseKeyAlias = providers.environmentVariable("ANDROID_KEY_ALIAS")

tasks.configureEach {
    val taskNameLower = name.lowercase()
    val isReleasePackageTask = taskNameLower.contains("release") &&
        (taskNameLower.startsWith("assemble") || taskNameLower.startsWith("bundle") || taskNameLower.startsWith("package"))
    if (isReleasePackageTask) {
        doFirst {
            val ksPath = releaseKeystorePath.orNull?.trim().orEmpty()
            val ksPass = releaseKeystorePass.orNull?.trim().orEmpty()
            val keyAliasVal = releaseKeyAlias.orNull?.trim().orEmpty()
            if (ksPath.isEmpty() || ksPass.isEmpty() || keyAliasVal.isEmpty() || !File(ksPath).exists()) {
                throw GradleException(
                    "Release builds require permanent BookFlow release signing env vars " +
                        "(ANDROID_KEYSTORE_PATH, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS, ANDROID_KEY_PASSWORD)."
                )
            }
        }
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:model"))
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
