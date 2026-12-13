package io.github.aloetacmd.pruebasandroid.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Until
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.regex.Pattern

/**
 * Genera el Baseline Profile: abre la app y hace el recorrido típico mientras Android anota
 * qué clases y métodos se usan. Ese listado acaba en app/src/release/generated/baselineProfiles/.
 *
 * Ejecutar con un emulador abierto: ./gradlew :app:generateBaselineProfile
 */
@RunWith(AndroidJUnit4::class)
class GeneradorPerfil {
    @get:Rule
    val regla = BaselineProfileRule()

    @Test
    fun generar() = regla.collect(packageName = PAQUETE, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        // La 1.ª vez sale la bienvenida: se recorre (también conviene tenerla en el perfil) y se cierra.
        val saltar = Pattern.compile("Skip|Saltar")
        if (device.wait(Until.hasObject(By.text(saltar)), 3_000)) {
            device.findObject(By.text(Pattern.compile("Next|Siguiente")))?.click()
            device.waitForIdle()
            device.findObject(By.text(saltar))?.click()
            device.waitForIdle()
        }
        // Recorrido típico: tocar "💧" (la 1.ª vez es la sugerencia "Beber agua" y crea el hábito;
        // las siguientes es la tarjeta del hábito y abre su detalle) y volver.
        device.wait(Until.hasObject(By.textContains("💧")), 5_000)
        device.findObject(By.textContains("💧"))?.click()
        device.waitForIdle()
        device.pressBack()
        device.waitForIdle()
    }
}

const val PAQUETE = "io.github.aloetacmd.pruebasandroid"
