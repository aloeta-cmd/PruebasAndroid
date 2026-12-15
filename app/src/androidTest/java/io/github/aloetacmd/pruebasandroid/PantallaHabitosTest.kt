package io.github.aloetacmd.pruebasandroid

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ComposeTimeoutException
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.model.Ruta
import io.github.aloetacmd.pruebasandroid.core.ui.R
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith

/**
 * Tests de interfaz: abren la app de verdad en un emulador y la usan como una persona
 * (tocar, escribir, comprobar lo que se ve). Se ejecutan con `./gradlew connectedDebugAndroidTest`.
 */
@RunWith(AndroidJUnit4::class)
class PantallaHabitosTest {
    private val contexto: Context = ApplicationProvider.getApplicationContext()
    private val repo = contexto.contenedor.repositorio
    private val preferencias = contexto.contenedor.preferencias

    val app = createAndroidComposeRule<MainActivity>()

    /**
     * Antes de abrir la app: bienvenida ya vista y logros ya anunciados, para que cada test vea
     * directamente la lista. RuleChain asegura el orden (primero esto, luego abrir la actividad).
     */
    @get:Rule
    val reglas: RuleChain = RuleChain.outerRule(object : ExternalResource() {
        override fun before() = runBlocking {
            preferencias.marcarBienvenidaVista(true)
            preferencias.anunciarLogros(setOf("primer_paso", "racha_3", "perfecto_1"))
        }
    }).around(app)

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
        try {
            app.waitUntil(timeoutMillis = 5_000) {
                runCatching { app.onNodeWithText(texto, substring = substring).assertIsDisplayed() }.isSuccess
            }
        } catch (e: ComposeTimeoutException) {
            // Si falla, deja en el log (logcat, etiqueta "ARBOL") lo que SÍ había en pantalla.
            // (puede haber varias "raíces": la app, un panel inferior, un aviso...)
            val nodos = app.onAllNodes(isRoot().not(), useUnmergedTree = true).fetchSemanticsNodes(atLeastOneRootRequired = false)
            for (n in nodos) {
                val textos = n.config.getOrNull(SemanticsProperties.Text)?.joinToString() ?: continue
                Log.i("ARBOL", "raíz ${n.root?.hashCode()} · \"$textos\" en ${n.boundsInRoot}")
            }
            throw AssertionError("No apareció \"$texto\" en 5 s (ver el árbol en logcat: ARBOL)", e)
        }
    }

    private fun esperarDescripcion(texto: String) = app.waitUntil(timeoutMillis = 5_000) {
        runCatching { app.onNodeWithContentDescription(texto).assertIsDisplayed() }.isSuccess
    }

    private fun guardar(habitos: List<Habito>) {
        runBlocking { repo.reemplazarTodo(habitos) }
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
        // Deja que Compose procese el toque y cierre el panel antes de buscar en la lista.
        app.waitForIdle()

        esperarTexto("Estirar")
        esperarDescripcion(texto(R.string.progreso_ruta, 0, 1)) // la cifra del día
    }

    @Test
    fun marcarUnHabitoLoCumple() {
        guardar(listOf(Habito(id = 1, nombre = "Leer")))
        esperarTexto(texto(R.string.pendiente_hoy))

        app.onNodeWithContentDescription(texto(R.string.sumar_uno)).performClick()

        esperarDescripcion(texto(R.string.progreso_ruta, 1, 1))
        esperarTexto(texto(R.string.todo_hecho_hoy))
    }

    @Test
    fun elDetalleMuestraLaRacha() {
        val hoy = LocalDate.now()
        val habito = (0L..2L).fold(Habito(id = 1, nombre = "Meditar")) { h, atras -> h.sumar(hoy.minusDays(atras)) }
        guardar(listOf(habito))

        esperarTexto("Meditar")
        // Acción de abrir, no un toque: en una pantalla pequeña la ficha asoma tras la barra inferior.
        app.onNodeWithText("Meditar").performSemanticsAction(SemanticsActions.OnClick)

        // Cada cifra se lee entera ("Racha actual: 3 días"), y la mejor racha es la misma.
        val tresDias = app.activity.resources.getQuantityString(R.plurals.dias, 3, 3)
        esperarDescripcion(texto(R.string.racha_actual) + ": " + tresDias)
        esperarDescripcion(texto(R.string.mejor_racha) + ": " + tresDias)
    }

    @Test
    fun laBienvenidaSeMuestraLaPrimeraVezYSePuedeSaltar() {
        runBlocking { preferencias.marcarBienvenidaVista(false) }
        esperarTexto(texto(R.string.bienvenida_1_titulo))
        app.onNodeWithText(texto(R.string.bienvenida_siguiente)).performClick()
        esperarTexto(texto(R.string.bienvenida_2_titulo))
        app.onNodeWithText(texto(R.string.bienvenida_saltar)).performClick()
        esperarTexto(texto(R.string.vacio_titulo))
    }

    @Test
    fun losLogrosMuestranElProgreso() {
        val hoy = LocalDate.now()
        val habito = (0L..2L).fold(Habito(id = 1, nombre = "Leer")) { h, atras -> h.sumar(hoy.minusDays(atras)) }
        guardar(listOf(habito))
        esperarTexto("Leer")

        app.onNodeWithContentDescription(texto(R.string.logros_titulo)).performClick()
        // Racha de 3 días: "primer paso", "calentando" y "día perfecto" conseguidos.
        esperarTexto(texto(R.string.cuenta_de_meta, 3, 12))
    }

    @Test
    fun conLaRachaRotaElPinguinoConsuela() {
        val hoy = LocalDate.now()
        guardar(listOf(Habito(id = 1, nombre = "Leer").sumar(hoy.minusDays(2)).sumar(hoy.minusDays(3))))
        val frases = app.activity.resources.getStringArray(R.array.voz_niebla)
        esperarTexto(frases[Ruta.variante(hoy, 0, frases.size)])
        // Al marcarlo, el día queda completo y lo celebra.
        app.onNodeWithContentDescription(texto(R.string.sumar_uno)).performClick()
        esperarTexto(texto(R.string.todo_hecho_hoy))
    }
}
