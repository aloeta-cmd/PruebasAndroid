package io.github.aloetacmd.pruebasandroid.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.components.CircleIconButton
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.lazy.LazyColumn
import androidx.glance.appwidget.lazy.items
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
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
import io.github.aloetacmd.pruebasandroid.MainActivity
import io.github.aloetacmd.pruebasandroid.R
import io.github.aloetacmd.pruebasandroid.datos.Calendario
import io.github.aloetacmd.pruebasandroid.datos.Habito
import io.github.aloetacmd.pruebasandroid.datos.ListaHabitos
import io.github.aloetacmd.pruebasandroid.datos.RepositorioHabitos
import java.time.LocalDate
import androidx.glance.LocalContext

/**
 * Widget de pantalla de inicio hecho con Glance ("Compose para widgets").
 * Muestra los hábitos de hoy y un botón para marcar cada uno sin abrir la app.
 * GlanceTheme usa los colores dinámicos del sistema en Android 12+.
 */
class WidgetHabitos : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val repo = RepositorioHabitos(context)
        provideContent {
            val habitos by repo.habitos.collectAsState(initial = null)
            GlanceTheme { Contenido(habitos, LocalDate.now()) }
        }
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
        val hoy = LocalDate.now()
        RepositorioHabitos(context).actualizar { lista ->
            // Con meta 1 el botón funciona como casilla (marca/desmarca), igual que en la app.
            ListaHabitos.modificar(lista, id) { h -> h.sumar(hoy, if (h.meta == 1 && h.cumplido(hoy)) -1 else +1) }
        }
    }

    companion object {
        val ClaveId = ActionParameters.Key<Long>("habito_id")
    }
}

@Composable
private fun Contenido(habitos: List<Habito>?, hoy: LocalDate) {
    val abrirApp = actionStartActivity<MainActivity>()
    Column(
        GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(GlanceTheme.colors.widgetBackground)
            .cornerRadius(24.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        val (hechos, total) = Calendario.resumen(habitos.orEmpty(), hoy)
        val context = LocalContext.current
        Row(
            GlanceModifier.fillMaxWidth().clickable(abrirApp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                context.getString(R.string.hoy),
                style = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Bold, color = GlanceTheme.colors.onSurface),
                modifier = GlanceModifier.defaultWeight(),
            )
            if (total > 0) {
                Text(
                    if (hechos == total) context.getString(R.string.todo_hecho_hoy) else context.getString(R.string.cuenta_de_meta, hechos, total),
                    style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.primary),
                )
            }
        }
        Spacer(GlanceModifier.height(6.dp))
        when {
            habitos == null -> Unit
            habitos.isEmpty() -> Text(
                context.getString(R.string.widget_vacio),
                style = TextStyle(fontSize = 14.sp, color = GlanceTheme.colors.onSurfaceVariant),
                modifier = GlanceModifier.clickable(abrirApp),
            )
            else -> LazyColumn {
                items(habitos, itemId = { it.id }) { habito -> Fila(habito, hoy) }
            }
        }
    }
}

@Composable
private fun Fila(habito: Habito, hoy: LocalDate) {
    val cumplido = habito.cumplido(hoy)
    val cuenta = habito.cuenta(hoy)
    val context = LocalContext.current
    Row(
        GlanceModifier.fillMaxWidth().padding(vertical = 4.dp).clickable(actionStartActivity<MainActivity>()),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(habito.emoji, style = TextStyle(fontSize = 20.sp))
        Spacer(GlanceModifier.width(10.dp))
        Column(GlanceModifier.defaultWeight()) {
            Text(
                habito.nombre,
                maxLines = 1,
                style = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium, color = GlanceTheme.colors.onSurface),
            )
            Text(
                when {
                    habito.meta == 1 -> context.getString(if (cumplido) R.string.widget_hecho else R.string.widget_pendiente)
                    cumplido -> context.getString(R.string.cuenta_de_meta, cuenta, habito.meta) + " ✓"
                    else -> context.getString(R.string.cuenta_de_meta, cuenta, habito.meta)
                },
                style = TextStyle(fontSize = 12.sp, color = GlanceTheme.colors.onSurfaceVariant),
            )
        }
        CircleIconButton(
            imageProvider = ImageProvider(
                if (cumplido && habito.meta == 1) R.drawable.ic_widget_hecho else R.drawable.ic_widget_sumar,
            ),
            contentDescription = context.getString(
                if (cumplido && habito.meta == 1) R.string.desmarcar_a else R.string.sumar_a,
                habito.nombre,
            ),
            onClick = actionRunCallback<SumarDesdeWidget>(actionParametersOf(SumarDesdeWidget.ClaveId to habito.id)),
            backgroundColor = if (cumplido) GlanceTheme.colors.primary else GlanceTheme.colors.secondaryContainer,
            contentColor = if (cumplido) GlanceTheme.colors.onPrimary else GlanceTheme.colors.onSecondaryContainer,
            modifier = GlanceModifier.size(40.dp),
        )
    }
}
