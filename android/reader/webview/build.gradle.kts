plugins {
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinAndroid)
}

android {
    namespace = "app.bookflow.reader.webview"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation(project(":core:common"))
    implementation(project(":core:model"))
    implementation(project(":core:epub"))
    implementation(project(":reader:style"))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.webkit)
    implementation(libs.kotlinx.coroutines.android)
    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}

// Opt-in build-time runtime bundle task (`-Pbookflow.buildRuntime=true`).
// Offline Android builds continue using the CI-verified reader_runtime.js asset.
val buildReaderRuntimeJs by tasks.registering(Exec::class) {
    group = "build"
    description = "Rebuilds reader_runtime.js from TypeScript sources using Node.js"
    workingDir = rootProject.projectDir.parentFile
    commandLine("node", "android/reader/runtime-js/build.mjs")
    enabled = providers.gradleProperty("bookflow.buildRuntime").orNull == "true"
}

tasks.named("preBuild").configure {
    dependsOn(buildReaderRuntimeJs)
}

