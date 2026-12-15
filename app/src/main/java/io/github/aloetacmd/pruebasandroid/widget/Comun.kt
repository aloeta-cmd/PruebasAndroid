package io.github.aloetacmd.pruebasandroid.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ColumnScope
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.aloetacmd.pruebasandroid.core.model.ConfigWidget
import io.github.aloetacmd.pruebasandroid.core.model.Tablero
import io.github.aloetacmd.pruebasandroid.core.ui.Aguamarina
import io.github.aloetacmd.pruebasandroid.core.ui.EsquemaClaro
import io.github.aloetacmd.pruebasandroid.core.ui.EsquemaOscuro
import io.github.aloetacmd.pruebasandroid.core.ui.R as RUi
import io.github.aloetacmd.pruebasandroid.core.ui.colorHabito
import io.github.aloetacmd.pruebasandroid.core.ui.enIdiomaDeLaApp
import io.github.aloetacmd.pruebasandroid.core.ui.objetoDe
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

/** Lo que envuelve a todos los widgets: los colores de la marca y los textos en el idioma de la app. */
@Composable
fun TemaWidget(contenido: @Composable () -> Unit) {
    CompositionLocalProvider(LocalContext provides LocalContext.current.enIdiomaDeLaApp()) {
        GlanceTheme(colors = ColoresMarca, content = contenido)
    }
}

/** Todos los widgets del catálogo. Al cambiar un hábito se redibujan todos (ver Contenedor). */
fun catalogoWidgets(): List<GlanceAppWidget> =
    listOf(WidgetHabitos(), WidgetHabito(), WidgetRacha(), WidgetCalor(), WidgetProgreso())

suspend fun actualizarWidgets(context: Context) {
    catalogoWidgets().forEach { it.updateAll(context) }
}

/**
 * Color de acento de un widget, con su versión para modo claro y para modo oscuro.
 * Quien cambia de uno a otro es el launcher, sin redibujar el widget.
 */
class Acento(private val claro: Color, private val oscuro: Color = claro) {
    /** El acento con transparencia [alfa] (0 = invisible, 1 = opaco). */
    fun suave(alfa: Float): ColorProvider =
        androidx.glance.color.ColorProvider(day = claro.copy(alpha = alfa), night = oscuro.copy(alpha = alfa))

    /** Tinte para las imágenes dibujadas como "máscara" blanca (ver [dibujarAnillo] y [dibujarMapa]). */
    val tinte get() = ColorFilter.tint(suave(1f))
}

/** El acento de un widget: el color elegido; si no, el del hábito; si no, el aguamarina de la marca. */
fun acento(config: ConfigWidget, colorDelHabito: Int?): Acento = when {
    config.color != null -> Acento(colorHabito(config.color!!))
    colorDelHabito != null -> Acento(colorHabito(colorDelHabito))
    else -> Acento(Aguamarina)
}

/** Blanco de día y azul marino de noche, como las tarjetas de la app (Glance propone otro, más teñido). */
val FondoWidget: ColorProvider =
    androidx.glance.color.ColorProvider(day = EsquemaClaro.surfaceContainerLow, night = EsquemaOscuro.surfaceContainerLow)

/** Fondo redondeado común a todos los widgets (respeta el radio del launcher en Android 12+). */
@Composable
fun Tarjeta(padding: Dp = 12.dp, contenido: @Composable ColumnScope.() -> Unit) {
    Column(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(FondoWidget)
            .cornerRadius(24.dp)
            .padding(padding),
        content = contenido,
    )
}

/** Color con transparencia como ColorProvider (se ve bien sobre fondo claro y oscuro). */
fun Color.suave(alfa: Float) = ColorProvider(copy(alpha = alfa))

// --- Dibujos con Canvas: Glance no sabe dibujar arcos ni rejillas, así que se pintan como imagen ---

/*
 * Truco para el modo oscuro: los dibujos se pintan en BLANCO (con más o menos transparencia) y el
 * widget les aplica un tinte con `colorFilter = acento.tinte`. El tinte conserva la transparencia de
 * cada píxel y, como es un color "día/noche", el launcher lo cambia solo al pasar a modo oscuro.
 * Si pintáramos el color directamente en el bitmap, se quedaría fijo con el de modo claro.
 */
private val Mascara = Color.White

/** Anillo de progreso como imagen (máscara blanca: la pista al 22 %, el arco opaco). */
fun dibujarAnillo(context: Context, tam: Dp, grosor: Dp, progreso: Float): Bitmap {
    val color = Mascara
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
fun dibujarMapa(context: Context, niveles: List<List<Int?>>, alto: Dp): Bitmap {
    val color = Mascara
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

/** El objeto de un hábito; si su emoji no tiene objeto, el emoji. */
@Composable
internal fun DibujoWidget(emoji: String, tam: Dp) {
    val objeto = objetoDe(emoji)
    if (objeto != null) {
        Image(ImageProvider(objeto), contentDescription = null, modifier = GlanceModifier.size(tam))
    } else {
        Text(emoji, style = TextStyle(fontSize = (tam.value * 0.62f).sp))
    }
}

/** Una llama pequeña y el texto a su lado. */
@Composable
internal fun ConLlamaWidget(texto: String, estilo: TextStyle) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(ImageProvider(RUi.drawable.objeto_llama), contentDescription = null, modifier = GlanceModifier.size(((estilo.fontSize?.value ?: 12f) * 1.15f).dp))
        if (texto.isNotEmpty()) {
            Spacer(GlanceModifier.width(3.dp))
            Text(texto, maxLines = 1, style = estilo)
        }
    }
}
