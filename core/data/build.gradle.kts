// :core:data — dónde y cómo se guardan los hábitos (Room) y el repositorio que usa el resto de la app.
plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.ksp)   // genera el código de Room en tiempo de compilación
    alias(libs.plugins.room)
}

android {
    namespace = "io.github.aloetacmd.pruebasandroid.core.data"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }
    defaultConfig {
        minSdk = 26
        consumerProguardFiles("consumer-rules.pro")
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests.isIncludeAndroidResources = true // lo necesita Robolectric
    }
}

// Room guarda aquí un JSON con el esquema de cada versión de la base de datos.
// Se sube al repo: sirve para escribir y probar migraciones cuando cambie el esquema.
room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    api(project(":core:model"))
    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    // Solo para leer los datos antiguos (v0.5 y anteriores) y migrarlos a Room.
    implementation(libs.androidx.datastore.preferences)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.androidx.room.testing)
}
