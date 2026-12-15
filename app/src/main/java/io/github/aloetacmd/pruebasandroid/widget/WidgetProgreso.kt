package io.github.aloetacmd.pruebasandroid.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.GlanceId
import io.github.aloetacmd.pruebasandroid.core.ui.poseDe
import io.github.aloetacmd.pruebasandroid.core.model.Mascota
import androidx.glance.layout.padding
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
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
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import io.github.aloetacmd.pruebasandroid.MainActivity
import io.github.aloetacmd.pruebasandroid.contenedor
import io.github.aloetacmd.pruebasandroid.core.model.Calendario
import io.github.aloetacmd.pruebasandroid.core.model.ConfigWidget
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import java.time.LocalDate
import java.time.LocalDateTime
import io.github.aloetacmd.pruebasandroid.core.ui.R as RUi

/** Progreso del día (2×2): un anillo con «4/6 hoy». En ancho, además, qué hábitos faltan. */
class WidgetProgreso : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(setOf(CUADRADO, GRANDE, ANCHO, ANCHO_GRANDE))
    override val previewSizeMode = SizeMode.Responsive(setOf(CUADRADO, ANCHO))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = context.contenedor.repositorio
        provideContent {
            val config = currentState<Preferences>().config()
            val habitos by repo.habitos.collectAsState(initial = null)
            GlanceTheme(colors = ColoresMarca) { ContenidoProgreso(habitos, config, LocalDateTime.now()) }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val ahora = LocalDate.now().atTime(12, 0)
        provideContent { GlanceTheme(colors = ColoresMarca) { ContenidoProgreso(Ejemplos.habitos(ahora.toLocalDate()), ConfigWidget(), ahora) } }
    }

    companion object {
        val CUADRADO = DpSize(110.dp, 110.dp)
        val GRANDE = DpSize(150.dp, 150.dp)
        val ANCHO = DpSize(180.dp, 110.dp)
        val ANCHO_GRANDE = DpSize(250.dp, 150.dp)
    }
}

class ReceptorWidgetProgreso : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetProgreso()
}

@Composable
private fun ContenidoProgreso(habitos: List<Habito>?, config: ConfigWidget, ahora: LocalDateTime) {
    val context = LocalContext.current
    val hoy = ahora.toLocalDate()
    val lista = habitos.orEmpty()
    val (hechos, total) = Calendario.resumen(lista, hoy)
    val todo = total > 0 && hechos == total
    val animo = Mascota.hoy(lista, hoy, ahora.toLocalTime()).animo
    val color = acento(config, null)
    val tam = LocalSize.current
    // "Ancho" = sobra espacio a la derecha del anillo para la lista de pendientes.
    val ancho = tam.width >= tam.height * 1.5f
    val anillo = (min(tam.width, tam.height) - 24.dp).coerceIn(56.dp, 136.dp)
    val progreso = if (total == 0) 0f else hechos.toFloat() / total

    Tarjeta(padding = 12.dp) {
        Row(
            GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(GlanceModifier.size(anillo), contentAlignment = Alignment.Center) {
                Image(
                    ImageProvider(dibujarAnillo(context, anillo, (anillo.value / 10).dp, progreso)),
                    contentDescription = context.getString(RUi.string.widget_hoy_cuenta, hechos, total),
                    colorFilter = color.tinte,
                    modifier = GlanceModifier.size(anillo),
                )
                // El pingüino dentro del anillo y, encima de sus pies, la cuenta.
                Image(ImageProvider(poseDe(animo)), contentDescription = null, modifier = GlanceModifier.size(anillo * 0.94f))
                if (!ancho) {
                    Column(GlanceModifier.size(anillo), verticalAlignment = Alignment.Bottom, horizontalAlignment = Alignment.CenterHorizontally) {
                        Cuenta("$hechos/$total")
                    }
                }
            }
            if (ancho) {
                Spacer(GlanceModifier.width(10.dp))
                val faltan = lista.filterNot { it.cumplido(hoy) }
                Column(GlanceModifier.defaultWeight()) {
                    Text(
                        context.getString(RUi.string.widget_hoy_cuenta, hechos, total),
                        maxLines = 1,
                        style = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface),
                    )
                    // Debajo, qué falta (o la celebración).
                    Text(
                        when {
                            total == 0 -> context.getString(RUi.string.widget_vacio)
                            todo -> context.getString(RUi.string.todo_hecho_hoy)
                            else -> context.getString(RUi.string.widget_pendientes, "")
                        },
                        maxLines = 3,
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.onSurfaceVariant),
                    )
                    if (!todo && faltan.isNotEmpty()) {
                        Text(
                            faltan.joinToString(" ") { it.emoji },
                            maxLines = 2,
                            style = TextStyle(fontSize = 20.sp, textAlign = TextAlign.Start),
                        )
                    }
                }
            }
        }
    }
}

/** «4/6» en una píldora del color de la marca. */
@Composable
private fun Cuenta(texto: String) {
    Box(GlanceModifier.background(GlanceTheme.colors.primary).cornerRadius(12.dp).padding(horizontal = 9.dp, vertical = 2.dp)) {
        Text(texto, maxLines = 1, style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onPrimary))
    }
}
