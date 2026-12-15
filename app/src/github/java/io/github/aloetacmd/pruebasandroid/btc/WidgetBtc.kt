package io.github.aloetacmd.pruebasandroid.btc

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartService
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.aloetacmd.pruebasandroid.HabitosApp
import io.github.aloetacmd.pruebasandroid.R
import io.github.aloetacmd.pruebasandroid.core.model.ParBtc
import io.github.aloetacmd.pruebasandroid.core.model.PrecioBtc
import io.github.aloetacmd.pruebasandroid.widget.Acento
import io.github.aloetacmd.pruebasandroid.widget.TemaWidget
import io.github.aloetacmd.pruebasandroid.widget.Tarjeta
import java.util.Date
import kotlin.math.sin
import kotlinx.coroutines.launch

/** Verde si sube y rojo si baja, con su versión para el modo oscuro (contraste AA en los dos). */
val Sube = Acento(claro = Color(0xFF0B7A4B), oscuro = Color(0xFF5FD9A0))
val Baja = Acento(claro = Color(0xFFC0332B), oscuro = Color(0xFFFF9E94))

/** El precio de BTC: en 2×1, lo justo; en 4×2, con la línea de 24 horas. Al tocarlo se abre el gráfico. */
class WidgetBtc : GlanceAppWidget() {
    override val sizeMode = SizeMode.Responsive(setOf(CHICO, MEDIANO, GRANDE))
    override val previewSizeMode = SizeMode.Responsive(setOf(GRANDE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val motor = MotorBtc.de(context)
        motor.cargar()
        provideContent {
            val estado by motor.paraWidget.collectAsState()
            TemaWidget { ContenidoBtc(estado) }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val velas = List(96) { 60_000 + 900 * sin(it / 9.0) + it * 14 }
        val ejemplo = EstadoBtc(ParBtc.INICIAL, PrecioBtc(61_430.25, 60_000.0, System.currentTimeMillis()), velas, Conexion.EN_VIVO)
        provideContent { TemaWidget { ContenidoBtc(ejemplo) } }
    }

    companion object {
        val CHICO = DpSize(110.dp, 48.dp)
        val MEDIANO = DpSize(110.dp, 72.dp)
        val GRANDE = DpSize(240.dp, 110.dp)
    }
}

class ReceptorWidgetBtc : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetBtc()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        alDia(context)
    }

    /** Se quitó el último: no queda a quién enseñarle el precio, así que se apaga (si queda una alerta, se sigue mirando cada 15 minutos). */
    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        alDia(context)
        ServicioBtc.detener(context)
    }

    private fun alDia(context: Context) {
        (context.applicationContext as HabitosApp).corrutinas.launch { ConsultaPeriodicaBtc.alDia(context) }
    }
}

@Composable
private fun ContenidoBtc(e: EstadoBtc) {
    val context = LocalContext.current
    val grande = LocalSize.current.height >= WidgetBtc.GRANDE.height && LocalSize.current.width >= WidgetBtc.GRANDE.width
    val precio = e.precio
    val color = if (precio?.sube != false) Sube else Baja
    val estiloPrecio = TextStyle(fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface)
    Tarjeta(padding = if (grande) 14.dp else 10.dp) {
        Column(
            GlanceModifier.fillMaxSize().clickable(actionStartActivity<PantallaBtc>()),
            verticalAlignment = if (grande) Alignment.Top else Alignment.CenterVertically,
        ) {
            if (grande) {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        e.par.etiqueta,
                        GlanceModifier.defaultWeight(),
                        TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurfaceVariant),
                    )
                    Indicador(e)
                }
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(e.textoPrecio ?: "—", maxLines = 1, style = estiloPrecio.copy(fontSize = 29.sp))
                    Spacer(GlanceModifier.width(8.dp))
                    Text(precio?.textoCambio.orEmpty(), maxLines = 1, style = TextStyle(fontSize = 15.sp, fontWeight = FontWeight.Bold, color = color.suave(1f)))
                }
                Spacer(GlanceModifier.height(4.dp))
                if (e.serie.size > 1) {
                    Image(
                        ImageProvider(dibujarLinea(e.serie)),
                        contentDescription = context.getString(R.string.btc_grafica),
                        contentScale = ContentScale.FillBounds,
                        colorFilter = color.tinte,
                        modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    )
                }
            } else {
                val mediano = LocalSize.current.height >= WidgetBtc.MEDIANO.height
                val etiqueta = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurfaceVariant)
                if (mediano) Text(e.par.etiqueta, maxLines = 1, style = etiqueta)
                Text(e.textoPrecio ?: "—", maxLines = 1, style = estiloPrecio.copy(fontSize = 18.sp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Punto(e.conexion)
                    Spacer(GlanceModifier.width(5.dp))
                    // Sin sitio para la etiqueta entera, al menos la moneda.
                    if (!mediano) Text(e.par.moneda + " ", maxLines = 1, style = etiqueta)
                    Text(
                        precio?.textoCambio ?: context.getString(textoConexion(e.conexion)),
                        maxLines = 1,
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color.suave(1f)),
                    )
                }
            }
        }
    }
}

/** «En vivo», «Sin conexión» o la hora del último precio. Al tocarlo se enciende o se apaga el modo en vivo. */
@Composable
private fun Indicador(e: EstadoBtc) {
    val context = LocalContext.current
    val texto = when (e.conexion) {
        Conexion.EN_VIVO, Conexion.CONECTANDO, Conexion.SIN_CONEXION -> context.getString(textoConexion(e.conexion))
        else -> e.precio?.let { DateFormat.getTimeFormat(context).format(Date(it.hora)) } ?: context.getString(textoConexion(e.conexion))
    }
    val accion = context.getString(if (e.conexion == Conexion.APAGADO) R.string.btc_encender else R.string.btc_apagar)
    Row(
        GlanceModifier
            .cornerRadius(12.dp)
            .background(GlanceTheme.colors.surfaceVariant)
            .clickable(actionStartService(Intent(context, ServicioBtc::class.java).setAction(ServicioBtc.ALTERNAR), isForegroundService = true))
            .padding(horizontal = 10.dp, vertical = 5.dp)
            .semantics { contentDescription = "$texto. $accion" },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Punto(e.conexion)
        Spacer(GlanceModifier.width(6.dp))
        Text(texto, maxLines = 1, style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.onSurfaceVariant))
    }
}

@Composable
private fun Punto(c: Conexion) {
    val color = when (c) {
        Conexion.EN_VIVO -> Sube.suave(1f)
        Conexion.SIN_CONEXION -> Baja.suave(1f)
        else -> GlanceTheme.colors.outline
    }
    Box(GlanceModifier.size(8.dp).cornerRadius(4.dp).background(color)) {}
}

/**
 * La línea de 24 horas en blanco, para teñirla según suba o baje (ver dibujarAnillo en Comun.kt).
 * Es pequeña a propósito: viaja al launcher cada pocos segundos y allí se estira.
 */
private fun dibujarLinea(serie: List<Double>): Bitmap {
    val ancho = 420
    val alto = 100
    val borde = 4f
    val min = serie.min()
    val rango = (serie.max() - min).coerceAtLeast(1e-9)
    val bmp = createBitmap(ancho, alto)
    val lienzo = Canvas(bmp)
    val linea = Path()
    serie.forEachIndexed { i, v ->
        val x = borde + (ancho - 2 * borde) * i / (serie.size - 1)
        val y = alto - borde - (alto - 2 * borde) * ((v - min) / rango).toFloat()
        if (i == 0) linea.moveTo(x, y) else linea.lineTo(x, y)
    }
    val relleno = Path(linea).apply {
        lineTo(ancho - borde, alto.toFloat())
        lineTo(borde, alto.toFloat())
        close()
    }
    lienzo.drawPath(relleno, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = LinearGradient(0f, 0f, 0f, alto.toFloat(), 0x55FFFFFF, 0x00FFFFFF, Shader.TileMode.CLAMP) })
    lienzo.drawPath(linea, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        style = Paint.Style.STROKE
        strokeWidth = 4f
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    })
    return bmp
}
