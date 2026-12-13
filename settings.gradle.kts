// De dónde se descargan los plugins de Gradle (AGP, Kotlin...).
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

// De dónde se descargan las librerías que usa la app.
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "PruebasAndroid"
include(":app")
