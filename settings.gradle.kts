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

rootProject.name = "KaliMobile"
include(":app", ":core", ":ui", ":linux-core", ":android-bridge", ":security-toolkit", ":terminal-emulator", ":terminal-view", ":desktop")
