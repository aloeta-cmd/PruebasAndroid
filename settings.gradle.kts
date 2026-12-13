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
// v0.6.0: arquitectura por módulos (ver docs/ARQUITECTURA.md)
include(":core:model")             // lógica pura en Kotlin: hábitos, rachas, copias, catálogo
include(":core:data")              // base de datos Room + repositorio
include(":core:ui")                // tema, paleta, textos en inglés/español
include(":feature:habitos")        // lista, tarjeta y editor de hábitos
include(":feature:estadisticas")   // pantalla de detalle y estadísticas
include(":feature:logros")         // logros (definidos en JSON)
include(":feature:bienvenida")     // bienvenida la primera vez que se abre la app
include(":baselineprofile") // lección 10: genera el Baseline Profile y mide el arranque
