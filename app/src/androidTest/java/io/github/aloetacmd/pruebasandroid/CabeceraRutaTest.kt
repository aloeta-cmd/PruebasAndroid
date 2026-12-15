package io.github.aloetacmd.pruebasandroid

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.ui.TemaHabitos
import io.github.aloetacmd.pruebasandroid.feature.habitos.PantallaLista
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * La cabecera de «Hoy» en sus estados difíciles: el pingüino se ve entero, por debajo de la barra de
 * estado, y la altura no cambia con la frase. Además guarda una captura de cada caso para revisarla a
 * ojo (no se compara píxel a píxel: la animación y cada versión de Android la cambiarían).
 */
@RunWith(AndroidJUnit4::class)
class CabeceraRutaTest {
    @get:Rule
    val app = createAndroidComposeRule<MainActivity>()

    private val hoy = LocalDate.of(2026, 12, 14)

    private fun habito(id: Long, nombre: String, racha: Int, hecho: Boolean): Habito {
        val h = (1L..racha).fold(Habito(id, nombre)) { acc, atras -> acc.sumar(hoy.minusDays(atras)) }
        return if (hecho) h.sumar(hoy) else h
    }

    /** Pinta «Hoy» y devuelve dónde quedan la cabecera y el pingüino. */
    private fun medir(caso: String, nombre: String, hora: Int, oscuro: Boolean, letra: Float = 1f): Pair<DpRect, DpRect> {
        val habitos = listOf(habito(1, "Leer", 17, true), habito(2, nombre, 151, false), habito(3, "Meditar", 0, false))
        app.runOnUiThread {
            app.activity.setContent {
                val d = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(d.density, letra)) {
                    TemaHabitos(oscuro) {
                        PantallaLista(
                            habitos, LocalDateTime.of(hoy, java.time.LocalTime.of(hora, 30)), { _, _ -> }, {}, {}, emptyList(),
                            {}, {}, {}, {}, {}, remember { SnackbarHostState() },
                        )
                    }
                }
            }
        }
        app.waitForIdle()
        val carpeta = File(app.activity.getExternalFilesDir(null), "cabecera").apply { mkdirs() }
        File(carpeta, "$caso.png").outputStream().use {
            app.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
        return app.onNodeWithTag("cabecera").getUnclippedBoundsInRoot() to app.onNodeWithTag("pinguino").getUnclippedBoundsInRoot()
    }

    private fun barraDeEstado() = app.activity.window.decorView.let { v ->
        val px = ViewCompat.getRootWindowInsets(v)!!.getInsets(WindowInsetsCompat.Type.statusBars()).top
        (px / v.resources.displayMetrics.density).dp
    }

    private fun seVeEntero(caso: String, medidas: Pair<DpRect, DpRect>) {
        val (cabecera, pinguino) = medidas
        assertTrue("$caso: tapado por la barra de estado ($pinguino)", pinguino.top >= barraDeEstado())
        assertTrue("$caso: se sale de la cabecera ($pinguino en $cabecera)", pinguino.bottom <= cabecera.bottom && pinguino.right <= cabecera.right)
        // Encoge en pantallas estrechas, pero siempre con las mismas proporciones.
        assertEquals("$caso: el pingüino no se aplasta", 196f / 172f, pinguino.height / pinguino.width, 0.02f)
    }

    @Test
    fun laCabeceraMideLoMismoYElPinguinoSeVeEntero() {
        val largo = "Salir a correr por el parque con Nubarrón" // más largo que el máximo del editor (40)
        val calma = medir("manana", "Salir a correr", 9, oscuro = false)
        val casos = mapOf(
            "peligro" to medir("peligro", "Salir a correr", 18, oscuro = true),
            "peligro-nombre-largo" to medir("peligro-nombre-largo", largo, 18, oscuro = true),
        )
        seVeEntero("manana", calma)
        for ((caso, medidas) in casos) {
            seVeEntero(caso, medidas)
            assertEquals("$caso: misma altura", calma.first.height.value, medidas.first.height.value, 1f)
        }
        // Con letra grande la cabecera puede crecer, pero sin recortar al pingüino.
        seVeEntero("letra-grande", medir("peligro-letra-grande", largo, 18, oscuro = true, letra = 1.5f))
    }
}
