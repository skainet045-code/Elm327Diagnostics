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
        maven {
            url = uri("https://nexus-external.rustore.ru/repository/maven-rustore-exposed")
            content { includeGroup("ru.rustore.sdk") }
        }
        maven {
            url = uri("https://artifactory-external.vkpartner.ru/artifactory/maven")
            content { includeGroup("ru.rustore.sdk") }
        }
        maven { url = uri("https://jitpack.io") }
    }
}
rootProject.name = "Elm327Diagnostics"
include(":app")
