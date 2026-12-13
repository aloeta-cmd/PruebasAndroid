package io.github.aloetacmd.pruebasandroid.tienda

import android.app.LocaleManager
import android.app.UiModeManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.os.LocaleList
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.view.KeyEvent
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.aloetacmd.pruebasandroid.MainActivity
import io.github.aloetacmd.pruebasandroid.contenedor
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.ui.R
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.LocalDate
import kotlin.random.Random

/**
 * Genera las imágenes para la ficha de Google Play: capturas con titular (1080×1920) y la imagen
 * destacada (1024×500), en inglés y en español. NO es un test de verdad: se ejecuta a mano.
 *
 *   ./gradlew :app:connectedDebugAndroidTest \
 *     -Pandroid.testInstrumentationRunnerArguments.class=io.github.aloetacmd.pruebasandroid.tienda.RecursosTienda \
 *     -Pandroid.testInstrumentationRunnerArguments.tienda=true
 *   adb pull /sdcard/Android/data/io.github.aloetacmd.pruebasandroid/files/tienda docs/
 *
 * Sin el argumento `tienda=true` se salta (así el CI no lo ejecuta).
 *
 * ¿Por qué con titular y no la captura tal cual? Play exige que el lado largo no pase del doble del corto:
 * una pantalla de 1080×2400 (2,22:1) no vale. Además, un titular corto vende mejor la idea.
 */
@RunWith(AndroidJUnit4::class)
class RecursosTienda {
    @get:Rule
    val app = createAndroidComposeRule<MainActivity>()

    private val instr = InstrumentationRegistry.getInstrumentation()
    private val ctx: Context = instr.targetContext
    private val carpeta = File(ctx.getExternalFilesDir(null), "tienda").apply { mkdirs() }
    private val hoy = LocalDate.now()

    @Before
    fun preparar() {
        assumeTrue("Solo a mano: añade -P...tienda=true", InstrumentationRegistry.getArguments().getString("tienda") == "true")
        // Barra de estado "de catálogo": hora fija, batería llena, sin notificaciones.
        listOf(
            "settings put global sysui_demo_allowed 1",
            "am broadcast -a com.android.systemui.demo -e command enter",
            "am broadcast -a com.android.systemui.demo -e command clock -e hhmm 0941",
            "am broadcast -a com.android.systemui.demo -e command battery -e level 100 -e plugged false",
            "am broadcast -a com.android.systemui.demo -e command network -e wifi show -e level 4",
            "am broadcast -a com.android.systemui.demo -e command notifications -e visible false",
        ).forEach { shell(it) }
        runBlocking {
            ctx.contenedor.preferencias.marcarBienvenidaVista(true)
            ctx.contenedor.preferencias.anunciarLogros(
                setOf("primer_paso", "racha_3", "racha_7", "racha_21", "perfecto_1", "habitos_3", "dias_50", "veces_100"),
            )
        }
    }

    @After
    fun limpiar() {
        shell("am broadcast -a com.android.systemui.demo -e command exit")
        ctx.getSystemService(UiModeManager::class.java).setApplicationNightMode(UiModeManager.MODE_NIGHT_AUTO)
    }

    @Test
    fun generar() {
        for (idioma in listOf("es", "en")) {
            cambiarIdioma(idioma)
            runBlocking { ctx.contenedor.repositorio.reemplazarTodo(datosDemo(idioma)) }
            val t = Textos.de(idioma)

            esperar(t.lista)
            guardarMarco("${idioma}_1_lista", t.titular1)

            app.onNodeWithText(t.meditar).performClick()
            esperar(texto(R.string.racha_actual), substring = true)
            Thread.sleep(800) // que termine la transición compartida
            guardarMarco("${idioma}_2_detalle", t.titular2)
            atras()

            esperar(t.lista)
            app.onNodeWithContentDescription(texto(R.string.logros_titulo)).performClick()
            esperar(texto(R.string.logro_conseguido))
            guardarMarco("${idioma}_3_logros", t.titular3)
            atras()

            runBlocking { ctx.contenedor.preferencias.marcarBienvenidaVista(false) }
            esperar(texto(R.string.bienvenida_1_titulo))
            guardarMarco("${idioma}_4_bienvenida", t.titular4)
            runBlocking { ctx.contenedor.preferencias.marcarBienvenidaVista(true) }

            ponerOscuro(true)
            esperar(t.lista)
            guardarMarco("${idioma}_5_oscuro", t.titular5, oscuro = true)
            ponerOscuro(false)
            esperar(t.lista)

            guardar("${idioma}_destacada", imagenDestacada(t))
        }
    }

    // ---------- Datos de ejemplo (realistas, siempre los mismos gracias a la semilla) ----------

    private fun datosDemo(idioma: String): List<Habito> {
        val t = Textos.de(idioma)
        val azar = Random(2026)
        fun historial(dias: Int, probabilidad: Double, meta: Int, rachaFinal: Int, hoyVeces: Int): Map<String, Int> =
            buildMap {
                for (atras in 1..dias) {
                    val cumplido = atras <= rachaFinal || azar.nextDouble() < probabilidad
                    if (cumplido) put(hoy.minusDays(atras.toLong()).toString(), meta)
                    else if (meta > 1 && azar.nextDouble() < 0.5) put(hoy.minusDays(atras.toLong()).toString(), azar.nextInt(1, meta))
                }
                if (hoyVeces > 0) put(hoy.toString(), hoyVeces)
            }
        return listOf(
            Habito(1, t.agua, "💧", color = 1, meta = 8, registros = historial(80, 0.7, 8, 9, 5)),
            Habito(2, t.meditar, "🧘", color = 2, meta = 1, recordatorio = "08:00", registros = historial(110, 0.8, 1, 23, 1)),
            Habito(3, t.leer, "📚", color = 5, meta = 1, recordatorio = "22:00", registros = historial(60, 0.6, 1, 4, 1)),
            Habito(4, t.caminar, "🚶", color = 0, meta = 1, registros = historial(70, 0.65, 1, 2, 0)),
            Habito(5, t.fruta, "🍎", color = 4, meta = 2, registros = historial(40, 0.5, 2, 1, 1)),
        )
    }

    // ---------- Marco con titular (1080×1920) ----------

    private val nunito: Typeface by lazy { ResourcesCompat.getFont(ctx, R.font.nunito)!! }
    private val verde = Color.parseColor("#1F6B57")
    private val menta = Color.parseColor("#B4F0D8")
    private val coral = Color.parseColor("#FFB4A1")

    private fun guardarMarco(nombre: String, titular: String, oscuro: Boolean = false) {
        app.waitForIdle()
        Thread.sleep(400)
        val pantalla = instr.uiAutomation.takeScreenshot()
        guardar(nombre, marco(pantalla, titular, oscuro))
    }

    private fun marco(pantalla: Bitmap, titular: String, oscuro: Boolean): Bitmap {
        val ancho = 1080
        val alto = 1920
        val bmp = createBitmap(ancho, alto)
        val c = Canvas(bmp)
        c.drawColor(if (oscuro) Color.parseColor("#0D2A22") else verde)
        decoracion(c, ancho, alto)

        // Titular: Nunito ExtraBold, blanco, centrado, como mucho 2 líneas.
        val pintura = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = nunito
            fontVariationSettings = "'wght' 850"
            textSize = 84f
            color = Color.WHITE
        }
        val capa = StaticLayout.Builder.obtain(titular, 0, titular.length, pintura, ancho - 160)
            .setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(2).setLineSpacing(0f, 1.05f).build()
        c.save()
        c.translate(80f, 150f + (220f - capa.height) / 2)
        capa.draw(c)
        c.restore()

        // La captura, escalada, con esquinas redondeadas y una sombra suave; se corta por abajo a propósito.
        val anchoCaptura = 800f
        val escala = anchoCaptura / pantalla.width
        val izq = (ancho - anchoCaptura) / 2
        val arriba = 470f
        val rect = RectF(izq, arriba, izq + anchoCaptura, arriba + pantalla.height * escala)
        val sombra = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(90, 0, 0, 0)
            setShadowLayer(40f, 0f, 16f, Color.argb(120, 0, 0, 0))
        }
        c.drawRoundRect(rect, 56f, 56f, sombra)
        c.save()
        c.clipPath(Path().apply { addRoundRect(rect, 56f, 56f, Path.Direction.CW) })
        c.drawBitmap(pantalla, Matrix().apply { setScale(escala, escala); postTranslate(izq, arriba) }, Paint(Paint.FILTER_BITMAP_FLAG))
        c.restore()
        return bmp
    }

    /** Formas expresivas translúcidas de fondo, las mismas de la app (galleta, flor, sol). */
    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    private fun decoracion(c: Canvas, ancho: Int, alto: Int) {
        fun forma(p: RoundedPolygon, x: Float, y: Float, tam: Float, giro: Float, color: Int) {
            val camino = p.toPath()
            camino.transform(Matrix().apply { setScale(tam, tam); postRotate(giro, tam / 2, tam / 2); postTranslate(x, y) })
            c.drawPath(camino, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color })
        }
        forma(MaterialShapes.Cookie9Sided, -180f, -120f, 520f, 10f, Color.argb(28, 255, 255, 255))
        forma(MaterialShapes.Flower, ancho - 300f, 60f, 420f, 20f, Color.argb(22, 255, 255, 255))
        forma(MaterialShapes.Sunny, ancho - 420f, alto - 520f, 640f, 0f, Color.argb(26, 255, 180, 161))
        forma(MaterialShapes.Clover4Leaf, -200f, alto - 700f, 560f, 30f, Color.argb(20, 180, 240, 216))
    }

    // ---------- Imagen destacada (1024×500) ----------

    @OptIn(ExperimentalMaterial3ExpressiveApi::class)
    private fun imagenDestacada(t: Textos): Bitmap {
        val bmp = createBitmap(1024, 500)
        val c = Canvas(bmp)
        c.drawColor(verde)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        fun forma(pol: RoundedPolygon, x: Float, y: Float, tam: Float, color: Int, emoji: String? = null) {
            val camino = pol.toPath()
            camino.transform(Matrix().apply { setScale(tam, tam); postTranslate(x, y) })
            c.drawPath(camino, p.apply { this.color = color })
            if (emoji != null) {
                val e = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = tam * 0.42f; textAlign = Paint.Align.CENTER }
                c.drawText(emoji, x + tam / 2, y + tam / 2 - (e.ascent() + e.descent()) / 2, e)
            }
        }
        // Composición a la derecha: tres iconos de hábito en sus formas (pendiente / cumplido).
        forma(MaterialShapes.Cookie12Sided, 600f, -90f, 330f, Color.argb(30, 255, 255, 255))
        forma(MaterialShapes.Sunny, 650f, 150f, 260f, coral, "🧘")
        forma(MaterialShapes.Cookie9Sided, 860f, 40f, 170f, menta, "💧")
        forma(MaterialShapes.Flower, 860f, 300f, 170f, Color.parseColor("#FFDBD1"), "📚")

        // Icono de la app (fondo verde + anillo coral y marca blanca) sobre una "píldora" menta.
        val icono = ctx.packageManager.getApplicationIcon(ctx.packageName).toBitmap(150, 150)
        c.drawBitmap(icono, 70f, 70f, null)

        val titulo = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = nunito; fontVariationSettings = "'wght' 900"; textSize = 96f; color = Color.WHITE
        }
        c.drawText(t.nombreApp, 66f, 320f, titulo)
        val lema = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = nunito; fontVariationSettings = "'wght' 700"; textSize = 38f; color = menta
        }
        c.drawText(t.lema, 70f, 390f, lema)
        return bmp
    }

    // ---------- Utilidades ----------

    private fun guardar(nombre: String, bmp: Bitmap) {
        File(carpeta, "$nombre.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun texto(id: Int): String = app.activity.getString(id)

    private fun esperar(texto: String, substring: Boolean = false) {
        app.waitUntil(timeoutMillis = 10_000) {
            // "Mis hábitos" sale dos veces (título grande y pequeño de la barra): basta con que haya alguno.
            app.onAllNodesWithText(texto, substring = substring).fetchSemanticsNodes(false).isNotEmpty()
        }
    }

    private fun cambiarIdioma(idioma: String) {
        instr.runOnMainSync {
            ctx.getSystemService(LocaleManager::class.java).applicationLocales = LocaleList.forLanguageTags(idioma)
        }
        Thread.sleep(1500) // la actividad se recrea con el idioma nuevo
        app.waitForIdle()
    }

    private fun ponerOscuro(oscuro: Boolean) {
        instr.runOnMainSync {
            ctx.getSystemService(UiModeManager::class.java)
                .setApplicationNightMode(if (oscuro) UiModeManager.MODE_NIGHT_YES else UiModeManager.MODE_NIGHT_NO)
        }
        Thread.sleep(1500)
        app.waitForIdle()
    }

    private fun atras() {
        instr.sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        app.waitForIdle()
    }

    private fun shell(comando: String) {
        instr.uiAutomation.executeShellCommand(comando).close()
    }

    private class Textos(
        val lista: String, val agua: String, val meditar: String, val leer: String, val caminar: String, val fruta: String,
        val titular1: String, val titular2: String, val titular3: String, val titular4: String, val titular5: String,
        val nombreApp: String, val lema: String,
    ) {
        companion object {
            fun de(idioma: String) = if (idioma == "es") {
                Textos(
                    "Mis hábitos", "Beber agua", "Meditar", "Leer 20 minutos", "Caminar", "Comer fruta",
                    "Tus hábitos, de un vistazo", "Mira crecer tus rachas", "Desbloquea logros por el camino",
                    "Empieza en un minuto", "Bonita de día y de noche",
                    "Hábitos", "Pequeños pasos, grandes cambios",
                )
            } else {
                Textos(
                    "My habits", "Drink water", "Meditate", "Read 20 minutes", "Walk", "Eat fruit",
                    "Your habits at a glance", "Watch your streaks grow", "Unlock achievements along the way",
                    "Get started in a minute", "Beautiful by day and night",
                    "Habits", "Small steps, big changes",
                )
            }
        }
    }
}
