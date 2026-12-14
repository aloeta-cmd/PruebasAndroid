// Módulo de pruebas "macro": instala la app de verdad en un emulador/teléfono y la controla desde fuera.
// Sirve para dos cosas:
//  1. Generar el Baseline Profile (qué código se usa al arrancar) → ./gradlew :app:generateBaselineProfile
//  2. Medir el arranque en frío con y sin perfil           → ./gradlew :baselineprofile:connectedBenchmarkReleaseAndroidTest
plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.baselineprofile)
}

android {
    namespace = "io.github.aloetacmd.pruebasandroid.baselineprofile"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        minSdk = 28 // Macrobenchmark necesita Android 9+
        targetSdk = 37
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        // Macrobenchmark se niega a medir en emulador (los tiempos absolutos no son fiables).
        // Aquí lo permitimos porque comparamos con/sin perfil en la misma máquina: la diferencia sí vale.
        testInstrumentationRunnerArguments["androidx.benchmark.suppressErrors"] = "EMULATOR"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    targetProjectPath = ":app"

    // Los mismos sabores que :app, para poder medir/generar el perfil del que se quiera.
    flavorDimensions += "distribucion"
    productFlavors {
        create("github") { dimension = "distribucion" }
        create("play") { dimension = "distribucion" }
    }
}

// Usa el emulador o teléfono conectado (no crea uno propio).
baselineProfile {
    useConnectedDevices = true
}

dependencies {
    implementation(libs.androidx.test.ext.junit)
    implementation(libs.androidx.test.runner)
    implementation(libs.androidx.benchmark.macro.junit4)
}
