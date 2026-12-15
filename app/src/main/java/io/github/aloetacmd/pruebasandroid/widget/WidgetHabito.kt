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
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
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

/**
 * Widget de UN hábito (1×1 o 2×1): su emoji dentro de un anillo de progreso. Tocar el anillo lo marca
 * (o suma una vez si la meta es de varias veces), igual que el botón de la app.
 */
class WidgetHabito : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(setOf(ICONO, MEDIO, CUADRADO, ANCHO, ANCHO_ALTO))
    override val previewSizeMode = SizeMode.Responsive(setOf(MEDIO))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = context.contenedor.repositorio
        provideContent {
            val config = currentState<Preferences>().config()
            val habitos by repo.habitos.collectAsState(initial = null)
            GlanceTheme(colors = ColoresMarca) { ContenidoHabito(habitos, config, LocalDate.now()) }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val hoy = LocalDate.now()
        provideContent {
            GlanceTheme(colors = ColoresMarca) { ContenidoHabito(Ejemplos.habitos(hoy), ConfigWidget(habitoId = 2), hoy) }
        }
    }

    companion object {
        val ICONO = DpSize(48.dp, 48.dp)
        // Una celda 1×1 típica mide unos 70–100 dp: sin este tamaño el anillo se quedaba en 40 dp.
        val MEDIO = DpSize(72.dp, 72.dp)
        val CUADRADO = DpSize(100.dp, 100.dp)
        val ANCHO = DpSize(120.dp, 48.dp)
        val ANCHO_ALTO = DpSize(180.dp, 100.dp)
    }
}

class ReceptorWidgetHabito : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetHabito()
}

@Composable
private fun ContenidoHabito(habitos: List<Habito>?, config: ConfigWidget, hoy: LocalDate) {
    val context = LocalContext.current
    val habito = habitos?.let { Tablero.elegir(it, config.habitoId) }
    val tam = LocalSize.current
    val ancho = tam.width >= tam.height * 1.6f
    // En horizontal se deja aire alrededor del anillo para que el texto no quede apretado.
    val anillo = (min(tam.height, tam.width) - if (ancho) 24.dp else 8.dp).coerceAtLeast(32.dp)
    val abrirApp = actionStartActivity<MainActivity>()

    Tarjeta(padding = 4.dp) {
        if (habito == null) {
            Centrado {
                Text(
                    if (habitos == null) "…" else "＋",
                    style = TextStyle(fontSize = 22.sp, color = GlanceTheme.colors.primary),
                    modifier = GlanceModifier.clickable(abrirApp),
                )
            }
            return@Tarjeta
        }
        val color = acento(config, habito.color)
        val marcar = actionRunCallback<SumarDesdeWidget>(actionParametersOf(SumarDesdeWidget.ClaveId to habito.id))
        val descripcion = context.getString(
            if (habito.cumplido(hoy) && habito.meta == 1) RUi.string.desmarcar_a else RUi.string.sumar_a,
            habito.nombre,
        )
        Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally) {
            AnilloConEmoji(habito, hoy, color, anillo, marcar, descripcion)
            if (ancho) {
                Spacer(GlanceModifier.width(8.dp))
                Column(GlanceModifier.defaultWeight().clickable(abrirApp)) {
                    Text(
                        habito.nombre,
                        maxLines = 1,
                        style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface),
                    )
                    val racha = habito.rachaActual(hoy)
                    val estilo = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant)
                    if (habito.meta == 1 && racha > 0) ConLlamaWidget("$racha", estilo) else Text(
                        when {
                            habito.meta > 1 -> context.getString(RUi.string.cuenta_de_meta, habito.cuenta(hoy), habito.meta)
                            else -> context.getString(if (habito.cumplido(hoy)) RUi.string.widget_hecho else RUi.string.widget_pendiente)
                        },
                        maxLines = 1,
                        style = estilo,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnilloConEmoji(
    habito: Habito,
    hoy: LocalDate,
    color: Acento,
    tam: androidx.compose.ui.unit.Dp,
    accion: Action,
    descripcion: String,
) {
    val context = LocalContext.current
    val hecho = habito.cumplido(hoy)
    Box(
        GlanceModifier.size(tam).clickable(accion).semantics { contentDescription = descripcion },
        contentAlignment = Alignment.Center,
    ) {
        Image(
            ImageProvider(dibujarAnillo(context, tam, (tam.value / 9).dp, habito.progreso(hoy))),
            contentDescription = null,
            colorFilter = color.tinte,
            modifier = GlanceModifier.size(tam),
        )
        // Relleno suave detrás del emoji cuando ya se cumplió: se nota "hecho" de un vistazo.
        Box(
            GlanceModifier.size(tam * 0.62f).cornerRadius(tam * 0.31f)
                .background(color.suave(if (hecho) 0.35f else 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            DibujoWidget(habito.emoji, tam * 0.44f)
        }
    }
}
