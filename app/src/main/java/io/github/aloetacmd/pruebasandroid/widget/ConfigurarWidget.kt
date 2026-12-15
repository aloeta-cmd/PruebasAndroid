package io.github.aloetacmd.pruebasandroid.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.Preferences
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.state.getAppWidgetState
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.lifecycle.lifecycleScope
import io.github.aloetacmd.pruebasandroid.contenedor
import io.github.aloetacmd.pruebasandroid.core.model.ConfigWidget
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.ui.Dibujo
import io.github.aloetacmd.pruebasandroid.core.ui.PaletaHabitos
import io.github.aloetacmd.pruebasandroid.core.ui.R as RUi
import io.github.aloetacmd.pruebasandroid.core.ui.TemaHabitos
import kotlinx.coroutines.launch

/**
 * Pantalla que Android abre al añadir un widget (y al mantenerlo pulsado → «Configurar» en Android 12+).
 * Pregunta qué hábito muestra y de qué color. Si el usuario sale sin confirmar, el widget no se añade.
 */
class ConfigurarWidget : ComponentActivity() {

    /** Qué puede elegirse en cada tipo de widget. */
    enum class Tipo(val eligeHabito: Boolean, val permiteTodos: Boolean) {
        HABITO(true, false), RACHA(true, true), CALOR(true, true), LISTA(false, false), PROGRESO(false, false)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Por defecto "cancelado": si se cierra con atrás, el sistema descarta el widget.
        val idWidget = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            ?: AppWidgetManager.INVALID_APPWIDGET_ID
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, idWidget))
        if (idWidget == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }
        val proveedor = AppWidgetManager.getInstance(this).getAppWidgetInfo(idWidget)?.provider?.className
        val (tipo, widget) = tipoDe(proveedor)
        val glanceId = GlanceAppWidgetManager(this).getGlanceIdBy(idWidget)

        enableEdgeToEdge()
        lifecycleScope.launch {
            // Si ya estaba configurado (reconfigurar), se parte de lo que había.
            val actual = getAppWidgetState<Preferences>(this@ConfigurarWidget, PreferencesGlanceStateDefinition, glanceId).config()
            setContent {
                TemaHabitos {
                    val habitos by contenedor.repositorio.habitos.collectAsState(initial = null)
                    PantallaConfig(tipo, habitos, actual) { config ->
                        lifecycleScope.launch {
                            updateAppWidgetState(this@ConfigurarWidget, PreferencesGlanceStateDefinition, glanceId) {
                                it.toMutablePreferences().apply { config.guardarEn(this) }
                            }
                            widget.update(this@ConfigurarWidget, glanceId)
                            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, idWidget))
                            finish()
                        }
                    }
                }
            }
        }
    }

    private fun tipoDe(clase: String?): Pair<Tipo, GlanceAppWidget> = when (clase) {
        ReceptorWidgetHabito::class.java.name -> Tipo.HABITO to WidgetHabito()
        ReceptorWidgetRacha::class.java.name -> Tipo.RACHA to WidgetRacha()
        ReceptorWidgetCalor::class.java.name -> Tipo.CALOR to WidgetCalor()
        ReceptorWidgetProgreso::class.java.name -> Tipo.PROGRESO to WidgetProgreso()
        else -> Tipo.LISTA to WidgetHabitos()
    }
}

@Composable
private fun PantallaConfig(
    tipo: ConfigurarWidget.Tipo,
    habitos: List<Habito>?,
    inicial: ConfigWidget,
    onListo: (ConfigWidget) -> Unit,
) {
    // El widget de un hábito necesita uno concreto: si no hay elegido, se propone el primero.
    var habitoId by remember(habitos) {
        mutableStateOf(inicial.habitoId ?: if (tipo.permiteTodos) null else habitos?.firstOrNull()?.id)
    }
    var color by remember { mutableStateOf(inicial.color) }

    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.safeDrawingPadding().padding(20.dp)) {
            Text(stringResource(RUi.string.config_titulo), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(16.dp))
            if (tipo.eligeHabito) {
                Text(stringResource(RUi.string.config_habito), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                if (habitos != null && habitos.isEmpty()) {
                    Text(stringResource(RUi.string.config_sin_habitos), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LazyColumn(Modifier.weight(1f)) {
                    if (tipo.permiteTodos) {
                        item { OpcionHabito("🏔️", stringResource(RUi.string.widget_todos), habitoId == null) { habitoId = null } }
                    }
                    items(habitos.orEmpty(), key = { it.id }) { h ->
                        OpcionHabito(h.emoji, h.nombre, habitoId == h.id) { habitoId = h.id }
                    }
                }
            } else {
                Spacer(Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(RUi.string.config_color), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            SelectorColor(color) { color = it }
            Spacer(Modifier.height(20.dp))
            Button(
                onClick = { onListo(ConfigWidget(habitoId, color)) },
                modifier = Modifier.fillMaxWidth().height(56.dp).testTag("config_listo"),
            ) { Text(stringResource(RUi.string.config_listo), style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
private fun OpcionHabito(emoji: String, nombre: String, elegido: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .selectable(selected = elegido, onClick = onClick, role = Role.RadioButton)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = elegido, onClick = null)
        Spacer(Modifier.width(8.dp))
        Dibujo(emoji, 28.dp)
        Spacer(Modifier.width(10.dp))
        Text(nombre, style = MaterialTheme.typography.bodyLarge)
    }
}

/** «Automático» (color del hábito o de la marca) y los 8 colores de la paleta. */
@Composable
private fun SelectorColor(elegido: Int?, onElegir: (Int?) -> Unit) {
    val auto = stringResource(RUi.string.config_color_auto)
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Muestra(
                fondo = MaterialTheme.colorScheme.surfaceVariant,
                elegida = elegido == null,
                descripcion = auto,
                onClick = { onElegir(null) },
            ) { Text("A", fontWeight = FontWeight.Black, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(PaletaHabitos.size) { i ->
            Muestra(PaletaHabitos[i], elegido == i, "${i + 1}", { onElegir(i) }) {}
        }
    }
}

@Composable
private fun Muestra(
    fondo: androidx.compose.ui.graphics.Color,
    elegida: Boolean,
    descripcion: String,
    onClick: () -> Unit,
    contenido: @Composable () -> Unit,
) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(fondo)
            .border(if (elegida) 3.dp else 0.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
            .clickable(onClick = onClick)
            .semantics { contentDescription = descripcion; selected = elegida },
        contentAlignment = Alignment.Center,
    ) { contenido() }
}
