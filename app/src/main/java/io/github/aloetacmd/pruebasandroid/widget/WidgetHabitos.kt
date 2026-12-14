package io.github.aloetacmd.pruebasandroid.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.datastore.preferences.core.Preferences
import androidx.glance.currentState
import androidx.glance.state.PreferencesGlanceStateDefinition
import io.github.aloetacmd.pruebasandroid.core.model.ConfigWidget
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.components.CircleIconButton
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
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
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import io.github.aloetacmd.pruebasandroid.MainActivity
import io.github.aloetacmd.pruebasandroid.R
import io.github.aloetacmd.pruebasandroid.contenedor
import io.github.aloetacmd.pruebasandroid.core.model.Calendario
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.ui.colorHabito
import java.time.LocalDate
import io.github.aloetacmd.pruebasandroid.core.ui.R as RUi

/**
 * Widget «Lista de hoy» hecho con Glance ("Compose para widgets"). Es el widget original de la app
 * (por eso conserva el nombre de clase: así los widgets ya puestos siguen funcionando al actualizar).
 * Se adapta a su tamaño: pequeño = un contador grande; normal = la lista con botón para marcar.
 */
class WidgetHabitos : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition

    /** Android elige el diseño más grande que quepa en el tamaño que el usuario le dio al widget. */
    override val sizeMode = SizeMode.Responsive(setOf(COMPACTO, LISTA))
    override val previewSizeMode = SizeMode.Responsive(setOf(COMPACTO, LISTA))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = context.contenedor.repositorio
        provideContent {
            val config = currentState<Preferences>().config()
            val habitos by repo.habitos.collectAsState(initial = null)
            GlanceTheme(colors = ColoresMarca) { Contenido(habitos, LocalDate.now(), config) }
        }
    }

    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        val hoy = LocalDate.now()
        provideContent { GlanceTheme(colors = ColoresMarca) { Contenido(Ejemplos.habitos(hoy), hoy, ConfigWidget()) } }
    }

    companion object {
        val COMPACTO = DpSize(110.dp, 80.dp)
        val LISTA = DpSize(180.dp, 110.dp)
    }
}

/** Lo registra el AndroidManifest: es la "puerta" por la que el sistema habla con el widget. */
class ReceptorWidgetHabitos : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = WidgetHabitos()
}

/** Se ejecuta al pulsar el botón de un hábito en el widget. */
class SumarDesdeWidget : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val id = parameters[ClaveId] ?: return
        // Con meta 1 el botón funciona como casilla (marca/desmarca), igual que en la app.
        context.contenedor.repositorio.alternarOSumar(id, LocalDate.now())
    }

    companion object {
        val ClaveId = ActionParameters.Key<Long>("habito_id")
    }
}

@Composable
private fun Contenido(habitos: List<Habito>?, hoy: LocalDate, config: ConfigWidget) {
    val compacto = LocalSize.current.width < WidgetHabitos.LISTA.width
    Column(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(28.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        if (compacto) Compacto(habitos, hoy, config) else Lista(habitos, hoy, config)
    }
}

/** Tamaño pequeño: "2/3" bien grande y la barra del día. Tocar abre la app. */
@Composable
private fun Compacto(habitos: List<Habito>?, hoy: LocalDate, config: ConfigWidget) {
    val context = LocalContext.current
    val (hechos, total) = Calendario.resumen(habitos.orEmpty(), hoy)
    val todo = total > 0 && hechos == total
    Column(
        GlanceModifier.fillMaxSize().clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            if (todo) "🎉" else "$hechos/$total",
            style = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.primary),
        )
        Text(
            context.getString(if (todo) RUi.string.todo_hecho_hoy else RUi.string.hoy),
            maxLines = 1,
            style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant),
        )
        Spacer(GlanceModifier.height(6.dp))
        BarraDelDia(hechos, total, config)
    }
}

@Composable
private fun BarraDelDia(hechos: Int, total: Int, config: ConfigWidget) {
    val todo = total > 0 && hechos == total
    val color = config.color?.let { colorHabito(it).suave(1f) } ?: GlanceTheme.colors.primary
    LinearProgressIndicator(
        progress = if (total == 0) 0f else hechos.toFloat() / total,
        modifier = GlanceModifier.fillMaxWidth().height(6.dp).cornerRadius(3.dp),
        color = if (todo) GlanceTheme.colors.tertiary else color,
        backgroundColor = GlanceTheme.colors.surfaceVariant,
    )
}

@Composable
private fun Lista(habitos: List<Habito>?, hoy: LocalDate, config: ConfigWidget) {
    val context = LocalContext.current
    val abrirApp = actionStartActivity<MainActivity>()
    val (hechos, total) = Calendario.resumen(habitos.orEmpty(), hoy)
    Column(GlanceModifier.fillMaxWidth().clickable(abrirApp)) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                context.getString(RUi.string.hoy),
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface),
                modifier = GlanceModifier.defaultWeight(),
            )
            if (total > 0) {
                Text(
                    if (hechos == total) context.getString(RUi.string.todo_hecho_hoy) else context.getString(RUi.string.cuenta_de_meta, hechos, total),
                    style = TextStyle(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (hechos == total) GlanceTheme.colors.tertiary else GlanceTheme.colors.primary,
                    ),
                )
            }
        }
        if (total > 0) {
            Spacer(GlanceModifier.height(6.dp))
            BarraDelDia(hechos, total, config)
        }
    }
    Spacer(GlanceModifier.height(6.dp))
    when {
        habitos == null -> Unit
        habitos.isEmpty() -> Text(
            context.getString(RUi.string.widget_vacio),
            style = TextStyle(fontSize = 14.sp, color = GlanceTheme.colors.onSurfaceVariant),
            modifier = GlanceModifier.clickable(abrirApp),
        )
        else -> LazyColumn {
            items(habitos, itemId = { it.id }) { habito -> Fila(habito, hoy) }
        }
    }
}

@Composable
private fun Fila(habito: Habito, hoy: LocalDate) {
    val cumplido = habito.cumplido(hoy)
    val cuenta = habito.cuenta(hoy)
    val color = colorHabito(habito.color)
    val context = LocalContext.current
    Row(
        GlanceModifier.fillMaxWidth().padding(vertical = 4.dp).clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Emoji sobre una "pastilla" del color del hábito (más intensa si está cumplido).
        Box(
            GlanceModifier
                .size(36.dp)
                .cornerRadius(12.dp)
                .background(ColorProvider(color.copy(alpha = if (cumplido) 0.45f else 0.18f))),
            contentAlignment = Alignment.Center,
        ) {
            Text(habito.emoji, style = TextStyle(fontSize = 18.sp))
        }
        Spacer(GlanceModifier.width(10.dp))
        Column(GlanceModifier.defaultWeight()) {
            Text(
                habito.nombre,
                maxLines = 1,
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.onSurface),
            )
            if (habito.meta > 1) {
                // Con meta de varias veces, una barrita fina del color del hábito.
                Spacer(GlanceModifier.height(3.dp))
                LinearProgressIndicator(
                    progress = habito.progreso(hoy),
                    modifier = GlanceModifier.fillMaxWidth().height(4.dp).cornerRadius(2.dp),
                    color = ColorProvider(color),
                    backgroundColor = ColorProvider(color.copy(alpha = 0.2f)),
                )
                Spacer(GlanceModifier.height(2.dp))
            }
            Text(
                when {
                    habito.meta == 1 -> context.getString(if (cumplido) RUi.string.widget_hecho else RUi.string.widget_pendiente)
                    cumplido -> context.getString(RUi.string.cuenta_de_meta, cuenta, habito.meta) + " ✓"
                    else -> context.getString(RUi.string.cuenta_de_meta, cuenta, habito.meta)
                },
                style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant),
            )
        }
        Spacer(GlanceModifier.width(8.dp))
        CircleIconButton(
            imageProvider = ImageProvider(
                if (cumplido && habito.meta == 1) R.drawable.ic_widget_hecho else R.drawable.ic_widget_sumar,
            ),
            contentDescription = context.getString(
                if (cumplido && habito.meta == 1) RUi.string.desmarcar_a else RUi.string.sumar_a,
                habito.nombre,
            ),
            onClick = actionRunCallback<SumarDesdeWidget>(actionParametersOf(SumarDesdeWidget.ClaveId to habito.id)),
            backgroundColor = if (cumplido) ColorProvider(color) else GlanceTheme.colors.secondaryContainer,
            contentColor = if (cumplido) ColorProvider(Color.White) else GlanceTheme.colors.onSecondaryContainer,
            modifier = GlanceModifier.size(40.dp),
        )
    }
}
