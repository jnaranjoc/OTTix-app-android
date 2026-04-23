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

rootProject.name = "OTTixTVOnly"

include(
    ":app-tv",
    ":core-network",
    ":data",
    ":domain",
)

project(":app-tv").projectDir = file("../app-tv")
project(":core-network").projectDir = file("../core-network")
project(":data").projectDir = file("../data")
project(":domain").projectDir = file("../domain")
