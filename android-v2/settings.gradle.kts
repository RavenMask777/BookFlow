pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "BookFlow2"
include(
    ":app",
    ":core:common",
    ":core:model",
    ":core:epub",
    ":reader:style",
    ":reader:webview",
    ":reader:controller",
    ":migration"
)
