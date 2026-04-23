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

rootProject.name = "OTTixAndroid"
include(
    ":app",
    ":core-network",
    ":core-ui-theme",
    ":data",
    ":domain",
    ":presentation",
    ":feature:auth",
    ":feature:tenant",
    ":feature:home",
    ":feature:live",
    ":feature:favorites",
    ":feature:account"
)
include(":app-tv")
