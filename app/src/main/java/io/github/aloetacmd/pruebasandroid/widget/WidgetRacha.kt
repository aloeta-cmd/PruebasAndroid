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
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.github.aloetacmd.pruebasandroid.MainActivity
import io.github.aloetacmd.pruebasandroid.contenedor
import io.github.aloetacmd.pruebasandroid.core.model.Animo
import io.github.aloetacmd.pruebasandroid.core.model.ConfigWidget
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.model.Mascota
import io.github.aloetacmd.pruebasandroid.core.model.Tablero
import io.github.aloetacmd.pruebasandroid.core.ui.R as RUi
import io.github.aloetacmd.pruebasandroid.core.ui.poseDe
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

/** Widget de racha (2×2): número grande con la llama, el récord y los últimos 7 días. */
class WidgetRacha : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(setOf(CUADRADO, GRANDE, ANCHO, ANCHO_GRANDE))
    override val previewSizeMode = SizeMode.Responsive(setOf(GRANDE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = context.contenedor.repositorio
        provideContent {
            val config = currentState<Preferences>().config()
            val habitos by repo.habitos.collectAsState(initial = null)
            GlanceTheme(colors = ColoresMarca) { ContenidoRacha(habitos, config, LocalDateTime.now()) }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        // A mediodía: en la vista previa el pingüino abraza la llama, sin prisas.
        val ahora = LocalDate.now().atTime(12, 0)
        provideContent { GlanceTheme(colors = ColoresMarca) { ContenidoRacha(Ejemplos.habitos(ahora.toLocalDate()), ConfigWidget(habitoId = 2), ahora) } }
    }

    companion object {
        val CUADRADO = DpSize(110.dp, 110.dp)
        val GRANDE = DpSize(150.dp, 150.dp)
        val ANCHO = DpSize(180.dp, 110.dp)
        val ANCHO_GRANDE = DpSize(250.dp, 150.dp)
    }
}

class ReceptorWidgetRacha : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetRacha()
}

@Composable
private fun ContenidoRacha(habitos: List<Habito>?, config: ConfigWidget, ahora: LocalDateTime) {
    val context = LocalContext.current
    val hoy = ahora.toLocalDate()
    val lista = habitos.orEmpty()
    // Si el hábito configurado ya no existe, se muestra la racha global (no la de otro hábito).
    val habito = config.habitoId?.let { id -> lista.find { it.id == id } }
    val racha = Tablero.racha(lista, hoy, habito?.id)
    val animo = Mascota.deRacha(habito?.let(::listOf) ?: lista, hoy, ahora.toLocalTime())
    val color = acento(config, habito?.color)
    val tam = LocalSize.current
    val ancho = tam.width >= WidgetRacha.ANCHO.width
    val grande = tam.height >= WidgetRacha.GRANDE.height
    val pinguino = if (grande) 106.dp else if (ancho) 84.dp else 62.dp

    Tarjeta(padding = 12.dp) {
        Column(GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>())) {
            // El pingüino va DETRÁS del texto, pegado a la derecha: su imagen trae aire a la izquierda,
            // y así un número de tres cifras cabe sin empujarlo.
            Box(GlanceModifier.fillMaxWidth().height(pinguino), contentAlignment = Alignment.TopEnd) {
                Image(
                    ImageProvider(poseDe(animo)),
                    contentDescription = null, // decorativo: lo que cuenta es el número
                    modifier = GlanceModifier.size(pinguino),
                )
                Column(GlanceModifier.fillMaxSize()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ConLlamaWidget(
                            if (habito == null && (grande || ancho)) context.getString(RUi.string.racha_mayuscula) else "",
                            TextStyle(fontSize = if (habito == null) 12.sp else 15.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.tertiary),
                        )
                        if (habito != null) {
                            Spacer(GlanceModifier.width(3.dp))
                            DibujoWidget(habito.emoji, 20.dp)
                        }
                    }
                    // A más cifras, letra más pequeña.
                    val base = if (grande) 50 else if (ancho) 38 else 34
                    Text(
                        racha.actual.toString(),
                        maxLines = 1,
                        style = TextStyle(
                            fontSize = (if (racha.actual >= 100) base * 0.72f else base.toFloat()).sp,
                            fontWeight = FontWeight.Bold,
                            color = GlanceTheme.colors.onSurface,
                        ),
                    )
                }
            }
            // Con la racha en peligro, el aviso ocupa el sitio de "días seguidos".
            Text(
                context.getString(if (animo == Animo.SE_PREOCUPA) RUi.string.mascota_a_tiempo else RUi.string.widget_dias_seguidos),
                maxLines = 1,
                style = TextStyle(
                    fontSize = if (grande) 14.sp else 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (animo == Animo.SE_PREOCUPA) GlanceTheme.colors.tertiary else GlanceTheme.colors.onSurface,
                ),
            )
            if (grande) {
                Text(
                    context.getString(RUi.string.widget_record, racha.record),
                    maxLines = 1,
                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.onSurfaceVariant),
                )
            }
            Spacer(GlanceModifier.defaultWeight())
            // Los últimos 7 días: lleno = cumplido. El último es hoy (con borde si aún falta).
            // Los 7 puntos tienen que caber en el ancho disponible (menos el margen de 12 dp a cada lado).
            val hueco = if (ancho) 6.dp else 3.dp
            val punto = ((tam.width - 24.dp - hueco * 6) / 7).coerceIn(6.dp, 18.dp)
            // Ojo: en Glance una Row admite como máximo 10 hijos. Con 7 puntos + 6 separadores
            // (13) se perdían los últimos; por eso el hueco va como margen dentro de cada punto.
            Row(GlanceModifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                racha.semana.forEachIndexed { i, hecho ->
                    Column(
                        GlanceModifier.padding(horizontal = hueco / 2),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            GlanceModifier.size(punto).cornerRadius(punto / 2)
                                .background(if (hecho) color.suave(1f) else color.suave(0.18f)),
                        ) {}
                        // Con espacio de sobra, la inicial del día debajo (como en la app).
                        if (grande) {
                            Spacer(GlanceModifier.height(4.dp))
                            Text(
                                inicialDelDia(hoy.minusDays((6 - i).toLong())),
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    fontWeight = if (i == 6) FontWeight.Bold else FontWeight.Normal,
                                    color = GlanceTheme.colors.onSurfaceVariant,
                                ),
                            )
                        }
                    }
                }
            }
            Spacer(GlanceModifier.height(2.dp))
        }
    }
}

/** «L», «M», «X»… según el idioma del teléfono. */
private fun inicialDelDia(dia: LocalDate): String =
    dia.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, Locale.getDefault()).uppercase(Locale.getDefault())
