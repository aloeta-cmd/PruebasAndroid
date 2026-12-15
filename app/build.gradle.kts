plugins {
    // AGP 9 ya incluye soporte de Kotlin; solo falta el plugin del compilador de Compose.
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    // Lección 10: incluye en el APK/AAB el Baseline Profile generado por el módulo :baselineprofile.
    alias(libs.plugins.baselineprofile)
}

// Hash corto del commit actual (ej. "7eb79e5"), para mostrarlo en la app.
val gitSha: String = providers.exec {
    commandLine("git", "rev-parse", "--short", "HEAD")
    isIgnoreExitValue = true
}.standardOutput.asText.get().trim().ifEmpty { "desconocido" }

// --- Lección 3: versionado ---
// versionName llega desde fuera: ./gradlew assembleRelease -PversionName=1.2.3
// (el workflow de release lo saca del tag v1.2.3). Sin él, es una versión de desarrollo.
val appVersionName: String = providers.gradleProperty("versionName").getOrElse("0.0.0-dev")

// versionCode se calcula a partir del nombre: 1.2.3 -> 1*10000 + 2*100 + 3 = 10203.
// Así cada versión nueva tiene un código mayor (Android lo exige para actualizar)
// y el mismo tag siempre da el mismo código. Versiones de desarrollo: código 1.
val appVersionCode: Int = Regex("""(\d+)\.(\d+)\.(\d+)""").matchEntire(appVersionName)
    ?.destructured
    ?.let { (major, minor, patch) ->
        require(minor.toInt() < 100 && patch.toInt() < 100) {
            "minor y patch deben ser menores que 100 (versión: $appVersionName)"
        }
        major.toInt() * 10_000 + minor.toInt() * 100 + patch.toInt()
    }
    ?: 1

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
        // Quién ejecuta los tests de app/src/androidTest en el emulador.
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        versionCode = appVersionCode
        versionName = appVersionName

        buildConfigField("String", "GIT_SHA", "\"$gitSha\"")
    }

    // --- Lección 4: firma de release ---
    // Los datos llegan por variables de entorno (en GitHub Actions, desde los Secrets).
    // Nunca se escriben en el código ni se sube el keystore al repo.
    val keystoreFile = providers.environmentVariable("KEYSTORE_FILE").orNull
    signingConfigs {
        if (keystoreFile != null) {
            create("release") {
                storeFile = file(keystoreFile)
                storePassword = providers.environmentVariable("KEYSTORE_PASSWORD").get()
                keyAlias = providers.environmentVariable("KEY_ALIAS").get()
                keyPassword = providers.environmentVariable("KEY_PASSWORD").get()
            }
        }
    }

    buildTypes {
        release {
            // R8: quita el código y los recursos que no se usan y compacta el resto (APK mucho más pequeño).
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Sin keystore (p. ej. en local) el APK release sale sin firmar.
            signingConfig = signingConfigs.findByName("release")
        }
    }

    // --- v0.9: dos "sabores" (flavors) de la misma app ---
    // github: la que se descarga desde GitHub Releases. Trae el actualizador (busca versiones nuevas).
    // play:   la de Google Play. Play prohíbe que una app se actualice sola fuera de la tienda, así que
    //         este sabor NO incluye el actualizador ni sus permisos (INTERNET, instalar paquetes).
    // El código común vive en src/main; lo propio de cada sabor, en src/github y src/play.
    flavorDimensions += "distribucion"
    productFlavors {
        create("github") {
            dimension = "distribucion"
            isDefault = true // el que usa Android Studio y los tests por defecto
        }
        create("play") {
            dimension = "distribucion"
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // Idioma por app (Android 13+, Ajustes > Apps > Hábitos > Idioma): genera la lista a partir de values-xx.
    androidResources {
        generateLocaleConfig = true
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
    implementation(libs.androidx.compose.material.icons.core)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    // Módulos propios (ver docs/ARQUITECTURA.md)
    implementation(project(":core:model"))
    implementation(project(":core:data"))
    implementation(project(":core:ui"))
    implementation(project(":feature:habitos"))
    implementation(project(":feature:estadisticas"))
    implementation(project(":feature:logros"))
    implementation(project(":feature:bienvenida"))
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.androidx.glance.material3)
    implementation(libs.androidx.datastore.preferences) // estado (configuración) de cada widget
    implementation(libs.androidx.work.runtime) // ver comentario en libs.versions.toml
    "githubImplementation"(libs.okhttp) // WebSocket del widget «BTC en vivo»: el sabor play no lo lleva
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Instala el Baseline Profile en el teléfono al instalar la app (también fuera de Google Play).
    implementation(libs.androidx.profileinstaller)
    baselineProfile(project(":baselineprofile"))

    testImplementation(libs.junit)
    // Servidor HTTP falso para probar el actualizador sin internet ni releases de verdad.
    testImplementation(libs.okhttp.mockwebserver)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
