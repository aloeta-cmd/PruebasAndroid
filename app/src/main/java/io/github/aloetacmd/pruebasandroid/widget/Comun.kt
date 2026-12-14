package io.github.aloetacmd.pruebasandroid.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Box
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.material3.ColorProviders
import androidx.glance.unit.ColorProvider
import io.github.aloetacmd.pruebasandroid.core.model.ConfigWidget
import io.github.aloetacmd.pruebasandroid.core.model.Tablero
import io.github.aloetacmd.pruebasandroid.core.ui.EsquemaClaro
import io.github.aloetacmd.pruebasandroid.core.ui.EsquemaOscuro
import io.github.aloetacmd.pruebasandroid.core.ui.colorHabito
import kotlin.math.max
import kotlin.math.roundToInt

/*
 * Piezas comunes del catálogo de widgets.
 *
 * Re-tematizar: todos los widgets toman sus colores de [ColoresMarca] (los mismos esquemas claro/oscuro
 * de la app, en core:ui) y del color de cada hábito. Cambiar esos dos sitios cambia todos los widgets.
 */

/** Colores de la marca en claro y oscuro (Glance elige según el modo del sistema). */
val ColoresMarca = ColorProviders(light = EsquemaClaro, dark = EsquemaOscuro)

/** Todos los widgets del catálogo. Al cambiar un hábito se redibujan todos (ver Contenedor). */
fun catalogoWidgets(): List<GlanceAppWidget> =
    listOf(WidgetHabitos(), WidgetHabito(), WidgetRacha(), WidgetCalor(), WidgetProgreso())

suspend fun actualizarWidgets(context: Context) {
    catalogoWidgets().forEach { it.updateAll(context) }
}

// --- Configuración por widget (se guarda en el "estado" de Glance de cada instancia) ---

private val CLAVE_HABITO = longPreferencesKey("habito_id")
private val CLAVE_COLOR = intPreferencesKey("color")
private const val TODOS = -1L
private const val AUTOMATICO = -1

fun Preferences.config() = ConfigWidget(
    habitoId = this[CLAVE_HABITO]?.takeIf { it != TODOS },
    color = this[CLAVE_COLOR]?.takeIf { it != AUTOMATICO },
)

fun ConfigWidget.guardarEn(prefs: androidx.datastore.preferences.core.MutablePreferences) {
    prefs[CLAVE_HABITO] = habitoId ?: TODOS
    prefs[CLAVE_COLOR] = color ?: AUTOMATICO
}

/** El acento de un widget: el color elegido; si no, el del hábito; si no, el de la marca. */
fun acento(config: ConfigWidget, colorDelHabito: Int?): Color = when {
    config.color != null -> colorHabito(config.color!!)
    colorDelHabito != null -> colorHabito(colorDelHabito)
    else -> EsquemaClaro.primary
}

/** Fondo redondeado común a todos los widgets (respeta el radio del launcher en Android 12+). */
@Composable
fun Tarjeta(padding: Dp = 12.dp, contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(24.dp)
            .padding(padding),
        content = contenido,
    )
}

/** Color con transparencia como ColorProvider (se ve bien sobre fondo claro y oscuro). */
fun Color.suave(alfa: Float) = ColorProvider(copy(alpha = alfa))

// --- Dibujos con Canvas: Glance no sabe dibujar arcos ni rejillas, así que se pintan como imagen ---

/**
 * Anillo de progreso como imagen. La pista es el mismo color con transparencia, así funciona
 * en modo claro y oscuro sin pintar dos versiones.
 */
fun dibujarAnillo(context: Context, tam: Dp, grosor: Dp, progreso: Float, color: Color): Bitmap {
    val d = context.resources.displayMetrics.density
    val px = max(1, (tam.value * d).roundToInt())
    val g = grosor.value * d
    val bmp = createBitmap(px, px)
    val lienzo = Canvas(bmp)
    val pincel = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = g
        strokeCap = Paint.Cap.ROUND
    }
    val caja = RectF(g / 2, g / 2, px - g / 2, px - g / 2)
    pincel.color = color.copy(alpha = 0.22f).toArgb()
    lienzo.drawArc(caja, 0f, 360f, false, pincel)
    val p = progreso.coerceIn(0f, 1f)
    if (p > 0f) {
        pincel.color = color.toArgb()
        lienzo.drawArc(caja, -90f, 360f * p, false, pincel)
    }
    return bmp
}

/** Intensidad de cada nivel del mapa de calor (0 = vacío … 4 = todo). */
private val AlfaNivel = floatArrayOf(0.12f, 0.35f, 0.55f, 0.78f, 1f)

/**
 * Mapa de calor como imagen: columnas = semanas, filas = lunes…domingo. El tamaño de celda se calcula
 * para llenar [alto]; el número de semanas lo decide quien llama según el ancho disponible.
 */
fun dibujarMapa(context: Context, niveles: List<List<Int?>>, alto: Dp, color: Color): Bitmap {
    val d = context.resources.displayMetrics.density
    val altoPx = max(7, (alto.value * d).roundToInt())
    val paso = altoPx / 7f // celda + hueco
    val celda = paso * 0.8f
    val ancho = max(1, (paso * niveles.size).roundToInt())
    val bmp = createBitmap(ancho, altoPx)
    val lienzo = Canvas(bmp)
    val pincel = Paint(Paint.ANTI_ALIAS_FLAG)
    val radio = celda * 0.28f
    niveles.forEachIndexed { x, semana ->
        semana.forEachIndexed { y, nivel ->
            if (nivel != null) {
                pincel.color = color.copy(alpha = AlfaNivel[nivel.coerceIn(0, Tablero.NIVEL_MAX)]).toArgb()
                val l = x * paso
                val t = y * paso
                lienzo.drawRoundRect(RectF(l, t, l + celda, t + celda), radio, radio, pincel)
            }
        }
    }
    return bmp
}

/** Caja vacía centrada (para estados "sin hábitos"). */
@Composable
fun Centrado(contenido: @Composable () -> Unit) {
    Box(GlanceModifier.fillMaxSize(), contentAlignment = androidx.glance.layout.Alignment.Center) { contenido() }
}
