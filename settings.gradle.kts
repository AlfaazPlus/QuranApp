rootProject.name = "QuranApp"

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

include(":androidApp")
include(":shared")

val peaceDesignDir = providers.gradleProperty("peaceDesign.localPath")
    .orNull
    ?.let { file(it) }
    ?.takeIf { it.exists() }
    ?: file("peacedesign")

include(":peacedesign")
project(":peacedesign").projectDir = peaceDesignDir
