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
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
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
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.size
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
import java.time.LocalDate
import io.github.aloetacmd.pruebasandroid.core.ui.R as RUi

/** Widget de racha (2×2): número grande con la llama, el récord y los últimos 7 días. */
class WidgetRacha : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(setOf(CUADRADO, ANCHO))
    override val previewSizeMode = SizeMode.Responsive(setOf(CUADRADO, ANCHO))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = context.contenedor.repositorio
        provideContent {
            val config = currentState<Preferences>().config()
            val habitos by repo.habitos.collectAsState(initial = null)
            GlanceTheme(colors = ColoresMarca) { ContenidoRacha(habitos, config, LocalDate.now()) }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val hoy = LocalDate.now()
        provideContent { GlanceTheme(colors = ColoresMarca) { ContenidoRacha(Ejemplos.habitos(hoy), ConfigWidget(habitoId = 2), hoy) } }
    }

    companion object {
        val CUADRADO = DpSize(110.dp, 110.dp)
        val ANCHO = DpSize(180.dp, 110.dp)
    }
}

class ReceptorWidgetRacha : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetRacha()
}

@Composable
private fun ContenidoRacha(habitos: List<Habito>?, config: ConfigWidget, hoy: LocalDate) {
    val context = LocalContext.current
    val lista = habitos.orEmpty()
    // Si el hábito configurado ya no existe, se muestra la racha global (no la de otro hábito).
    val habito = config.habitoId?.let { id -> lista.find { it.id == id } }
    val racha = Tablero.racha(lista, hoy, habito?.id)
    val color = acento(config, habito?.color)
    val ancho = LocalSize.current.width >= WidgetRacha.ANCHO.width

    Tarjeta(padding = 12.dp) {
        Column(GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>())) {
            Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("🔥" + (habito?.emoji?.let { " $it" } ?: ""), style = TextStyle(fontSize = 16.sp))
                Spacer(GlanceModifier.defaultWeight())
                Text(
                    context.getString(RUi.string.widget_record, racha.record),
                    maxLines = 1,
                    style = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurfaceVariant),
                )
            }
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    racha.actual.toString(),
                    style = TextStyle(fontSize = if (ancho) 40.sp else 36.sp, fontWeight = FontWeight.Bold, color = color.suave(1f)),
                )
                if (ancho) {
                    Spacer(GlanceModifier.width(6.dp))
                    Text(
                        context.getString(RUi.string.widget_dias_seguidos),
                        maxLines = 1,
                        style = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.onSurface),
                        modifier = GlanceModifier.defaultWeight(),
                    )
                }
            }
            if (!ancho) {
                Text(
                    context.getString(RUi.string.widget_dias_seguidos),
                    maxLines = 1,
                    style = TextStyle(fontSize = 11.sp, color = GlanceTheme.colors.onSurface),
                )
            }
            Spacer(GlanceModifier.defaultWeight())
            // Los últimos 7 días: lleno = cumplido. El último es hoy (con borde si aún falta).
            val punto = if (ancho) 16.dp else 9.dp
            Row(GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                racha.semana.forEachIndexed { i, hecho ->
                    if (i > 0) Spacer(GlanceModifier.width(if (ancho) 6.dp else 3.dp))
                    Box(
                        GlanceModifier.size(punto).cornerRadius(punto / 2)
                            .background(if (hecho) color.suave(1f) else color.suave(0.18f)),
                    ) {}
                }
            }
            Spacer(GlanceModifier.height(2.dp))
        }
    }
}
