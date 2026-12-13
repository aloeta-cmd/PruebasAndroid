package io.github.aloetacmd.pruebasandroid

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.aloetacmd.pruebasandroid.datos.Habito
import io.github.aloetacmd.pruebasandroid.datos.RepositorioHabitos
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

/**
 * Tests de interfaz: abren la app de verdad en un emulador y la usan como una persona
 * (tocar, escribir, comprobar lo que se ve). Se ejecutan con `./gradlew connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class PantallaHabitosTest {
    @get:Rule
    val app = createAndroidComposeRule<MainActivity>()

    private val contexto: Context = ApplicationProvider.getApplicationContext()
    private val repo = RepositorioHabitos(contexto)

    /** Los textos se buscan por su recurso: así el test pasa con el emulador en inglés o en español. */
    private fun texto(@StringRes id: Int, vararg args: Any): String = app.activity.getString(id, *args)

    /** Cada test empieza con una lista vacía (sin depender de lo que dejó el anterior). */
    @Before
    fun empezarDeCero() {
        guardar(emptyList())
    }

    /**
     * Espera (hasta 5 s) a que un texto se vea en pantalla. Hace falta porque guardar en DataStore
     * ocurre en segundo plano: la pantalla se actualiza un instante después del toque.
     * Sin esto el test fallaría "a veces" (un test inestable o *flaky*).
     */
    private fun esperarTexto(texto: String, substring: Boolean = false) {
        app.waitUntil(timeoutMillis = 5_000) {
            runCatching { app.onNodeWithText(texto, substring = substring).assertIsDisplayed() }.isSuccess
        }
    }

    private fun guardar(habitos: List<Habito>) {
        runBlocking { repo.actualizar { habitos } }
        app.waitForIdle()
    }

    @Test
    fun sinHabitosMuestraElEstadoVacio() {
        esperarTexto(texto(R.string.vacio_titulo))
    }

    @Test
    fun crearUnHabitoDesdeElEditor() {
        app.onNodeWithTag("nuevo").performClick()
        // Sin nombre no se puede guardar.
        app.onNodeWithTag("guardar").assertIsNotEnabled()
        app.onNodeWithTag("nombre").performTextInput("Estirar")
        app.onNodeWithTag("guardar").assertIsEnabled().performClick()

        esperarTexto("Estirar")
        esperarTexto(texto(R.string.resumen_cumplidos, 0, 1))
    }

    @Test
    fun marcarUnHabitoLoCumple() {
        guardar(listOf(Habito(id = 1, nombre = "Leer")))
        esperarTexto(texto(R.string.pendiente_hoy))

        app.onNodeWithContentDescription(texto(R.string.sumar_uno)).performClick()

        esperarTexto(texto(R.string.hecho_hoy), substring = true)
        esperarTexto(texto(R.string.todo_hecho_hoy))
    }

    @Test
    fun elDetalleMuestraLaRacha() {
        val hoy = LocalDate.now()
        val habito = (0L..2L).fold(Habito(id = 1, nombre = "Meditar")) { h, atras -> h.sumar(hoy.minusDays(atras)) }
        guardar(listOf(habito))

        esperarTexto("Meditar")
        app.onNodeWithText("Meditar").performClick()

        esperarTexto(texto(R.string.racha_actual), substring = true)
        // "3 días" sale dos veces: en la racha actual y en la mejor racha.
        val tresDias = app.activity.resources.getQuantityString(R.plurals.dias, 3, 3)
        app.onAllNodesWithText(tresDias).assertCountEquals(2)
    }
}
