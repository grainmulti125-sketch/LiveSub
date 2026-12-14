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

rootProject.name = "LiveSub"
include(":app")
include(":core:model")
include(":core:data")
include(":feature:audio")
include(":feature:stt")
include(":feature:translation")
include(":feature:overlay")
