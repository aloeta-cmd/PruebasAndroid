package io.github.aloetacmd.pruebasandroid.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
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
import androidx.glance.appwidget.provideContent
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.aloetacmd.pruebasandroid.MainActivity
import io.github.aloetacmd.pruebasandroid.contenedor
import io.github.aloetacmd.pruebasandroid.core.model.ConfigWidget
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.model.Tablero
import io.github.aloetacmd.pruebasandroid.core.ui.R as RUi
import java.time.LocalDate
import kotlin.math.floor

/**
 * Mapa de calor (4×2) estilo GitHub: cada columna es una semana. Cuantas más semanas quepan a lo ancho,
 * más se muestran. Puede ser de un hábito o de todos.
 */
class WidgetCalor : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(setOf(MEDIANO, ANCHO, ALTO, GRANDE))
    override val previewSizeMode = SizeMode.Responsive(setOf(ALTO))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = context.contenedor.repositorio
        provideContent {
            val config = currentState<Preferences>().config()
            val habitos by repo.habitos.collectAsState(initial = null)
            GlanceTheme(colors = ColoresMarca) { ContenidoCalor(habitos, config, LocalDate.now()) }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val hoy = LocalDate.now()
        provideContent { GlanceTheme(colors = ColoresMarca) { ContenidoCalor(Ejemplos.habitos(hoy), ConfigWidget(), hoy) } }
    }

    companion object {
        val MEDIANO = DpSize(180.dp, 100.dp)
        val ANCHO = DpSize(250.dp, 100.dp)
        val ALTO = DpSize(250.dp, 170.dp)
        val GRANDE = DpSize(330.dp, 200.dp)
    }
}

class ReceptorWidgetCalor : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetCalor()
}

@Composable
private fun ContenidoCalor(habitos: List<Habito>?, config: ConfigWidget, hoy: LocalDate) {
    val context = LocalContext.current
    val lista = habitos.orEmpty()
    val habito = config.habitoId?.let { id -> lista.find { it.id == id } }
    val color = acento(config, habito?.color)
    val tam = LocalSize.current
    val relleno = 12.dp
    // Alto disponible para la rejilla = alto - márgenes - título. El ancho decide cuántas semanas caben.
    val altoMapa = (tam.height - relleno * 2 - 24.dp).coerceIn(42.dp, 120.dp)
    val paso = altoMapa.value / 7f
    val semanas = floor((tam.width - relleno * 2).value / paso).toInt().coerceIn(4, 26)
    val niveles = Tablero.mapaCalor(lista, hoy, semanas, habito?.id)
    val bmp = dibujarMapa(context, niveles, altoMapa)

    Tarjeta(padding = relleno) {
        Column(GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>())) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (habito != null) {
                    DibujoWidget(habito.emoji, 18.dp)
                    Spacer(GlanceModifier.width(4.dp))
                }
                Text(
                    habito?.nombre ?: context.getString(RUi.string.widget_todos),
                    maxLines = 1,
                    style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface),
                    modifier = GlanceModifier.defaultWeight(),
                )
                val racha = Tablero.racha(lista, hoy, habito?.id).actual
                if (racha > 0) {
                    ConLlamaWidget("$racha", TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.tertiary))
                }
            }
            Spacer(GlanceModifier.height(6.dp))
            // Fit: la imagen crece hasta llenar el hueco real del widget sin deformarse
            // (en modo Responsive, LocalSize es el tamaño "de referencia", no el exacto).
            Image(
                ImageProvider(bmp),
                contentDescription = context.getString(RUi.string.widget_calor_nombre),
                contentScale = ContentScale.Fit,
                colorFilter = color.tinte,
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
            )
        }
    }
}
