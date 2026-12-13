plugins {
    // AGP 9 ya incluye soporte de Kotlin; solo falta el plugin del compilador de Compose.
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

// Hash corto del commit actual (ej. "7eb79e5"), para mostrarlo en la app.
val gitSha: String = providers.exec {
    commandLine("git", "rev-parse", "--short", "HEAD")
    isIgnoreExitValue = true
}.standardOutput.asText.get().trim().ifEmpty { "desconocido" }

android {
    namespace = "io.github.aloetacmd.pruebasandroid"
    // Versión del API de Android contra la que se compila (37.2 = Android 17, revisión menor 2).
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "io.github.aloetacmd.pruebasandroid"
        minSdk = 26
        targetSdk = 37
        // Lección 3: estos dos valores saldrán del tag de git y de GitHub Actions.
        versionCode = 1
        versionName = "0.1.0"

        buildConfigField("String", "GIT_SHA", "\"$gitSha\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(libs.junit)
}
