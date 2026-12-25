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

rootProject.name = "BookFlow"
include(
    ":app",
    ":core:common",
    ":core:model",
    ":core:book",
    ":core:epub",
    ":reader:style",
    ":reader:webview",
    ":reader:controller",
    ":migration"
)
