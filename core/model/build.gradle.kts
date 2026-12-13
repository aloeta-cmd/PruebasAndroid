// :core:model — Kotlin puro (sin Android): las reglas de los hábitos, rachas, copias y el catálogo.
// Al no depender de Android, sus tests corren en la JVM en segundos.
plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
}

// Genera código para Java 17, igual que los módulos Android (compila con el JDK que haya instalado).
java {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
}
kotlin {
    compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) }
}

dependencies {
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
}
