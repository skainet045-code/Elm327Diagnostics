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
        maven {
            url = uri("https://maven-central.storage-download.googleapis.com/maven2")
            content {
                includeGroup("com.google.errorprone")
                includeGroup("com.google.code.findbugs")
                includeGroup("org.sonatype.oss")
                includeGroup("com.google.crypto.tink")
            }
        }
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}
rootProject.name = "Elm327Diagnostics"
include(":app")
