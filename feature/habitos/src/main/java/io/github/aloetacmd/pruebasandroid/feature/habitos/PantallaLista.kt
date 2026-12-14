package io.github.aloetacmd.pruebasandroid.feature.habitos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import io.github.aloetacmd.pruebasandroid.core.ui.CargandoConRetraso
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.text.format.DateFormat
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.model.Plantilla
import io.github.aloetacmd.pruebasandroid.core.ui.R
import io.github.aloetacmd.pruebasandroid.core.ui.idiomaActual
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Pantalla principal: resumen del día y la lista de hábitos (o el estado vacío con sugerencias). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PantallaLista(
    habitos: List<Habito>?,
    hoy: LocalDate,
    onSumar: (Habito, Int) -> Unit,
    onAbrir: (Habito) -> Unit,
    onCrear: () -> Unit,
    sugerencias: List<Plantilla>,
    onSugerencia: (Habito) -> Unit,
    onAcercaDe: () -> Unit,
    onLogros: () -> Unit,
    onExportar: () -> Unit,
    onImportar: () -> Unit,
    avisos: SnackbarHostState,
) {
    var menu by remember { mutableStateOf(false) }
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeTopAppBar(
                title = { Text(stringResource(R.string.mis_habitos)) },
                actions = {
                    val logros = stringResource(R.string.logros_titulo)
                    IconButton(onClick = onLogros, modifier = Modifier.semantics { contentDescription = logros }) {
                        Text("🏆", fontSize = 22.sp)
                    }
                    IconButton(onClick = { menu = true }, modifier = Modifier.testTag("menu")) {
                        Icon(Icons.Default.MoreVert, contentDescription = stringResource(R.string.mas_opciones))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.exportar)) },
                            onClick = { menu = false; onExportar() },
                            enabled = !habitos.isNullOrEmpty(),
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.importar)) },
                            onClick = { menu = false; onImportar() },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.ajustes_y_acerca)) },
                            onClick = { menu = false; onAcercaDe() },
                        )
                    }
                },
                scrollBehavior = scroll,
            )
        },
        snackbarHost = { SnackbarHost(avisos) },
        floatingActionButton = {
            val nuevo = stringResource(R.string.nuevo_habito)
            ExtendedFloatingActionButton(
                onClick = onCrear,
                // Nombre explícito para lectores de pantalla (el emulador lo marcaba como botón sin nombre).
                modifier = Modifier.semantics { contentDescription = nuevo }.testTag("nuevo"),
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text(nuevo) },
            )
        },
    ) { padding ->
        when {
            // Cargando: casi siempre es instantáneo; el indicador solo aparece si tarda (sin parpadeos).
            habitos == null -> CargandoConRetraso(Modifier.padding(padding))
            habitos.isEmpty() -> EstadoVacio(sugerencias = sugerencias, onSugerencia = onSugerencia, modifier = Modifier.padding(padding))
            else -> LazyColumn(
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 96.dp, // hueco para el botón flotante
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "resumen") { ResumenDelDia(habitos, hoy) }
                items(habitos, key = { it.id }) { habito ->
                    TarjetaHabito(
                        habito = habito,
                        hoy = hoy,
                        onSumar = { onSumar(habito, +1) },
                        onRestar = { onSumar(habito, -1) },
                        onAbrir = { onAbrir(habito) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

/** Tarjeta superior: fecha y cuántos hábitos van cumplidos hoy. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ResumenDelDia(habitos: List<Habito>, hoy: LocalDate) {
    val cumplidos = habitos.count { it.cumplido(hoy) }
    val idioma = idiomaActual()
    // "domingo, 13 de diciembre" / "Sunday, December 13": el orden correcto lo decide Android según el idioma.
    val fecha = hoy.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(idioma, "EEEEdMMMM"), idioma))
        .replaceFirstChar { it.uppercase(idioma) }
    val todo = cumplidos == habitos.size
    val esquema = MaterialTheme.colorScheme
    // Con todo hecho, la tarjeta pasa al coral de "celebración" y aparece un 🎉 con un rebote.
    val fondo by animateColorAsState(if (todo) esquema.tertiaryContainer else esquema.primaryContainer, label = "fondo")
    val texto by animateColorAsState(if (todo) esquema.onTertiaryContainer else esquema.onPrimaryContainer, label = "texto")
    val avance by animateFloatAsState(cumplidos.toFloat() / habitos.size, label = "avance")
    val fiesta by animateFloatAsState(
        if (todo) 1f else 0f,
        spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessLow),
        label = "fiesta",
    )
    Card(
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = fondo, contentColor = texto),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(24.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(fecha, style = MaterialTheme.typography.labelLarge)
                Text(
                    if (todo) stringResource(R.string.todo_hecho_hoy) else stringResource(R.string.resumen_cumplidos, cumplidos, habitos.size),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(Modifier.height(14.dp))
                LinearWavyProgressIndicator(
                    progress = { avance },
                    modifier = Modifier.fillMaxWidth().height(12.dp),
                    color = if (todo) esquema.tertiary else esquema.primary,
                    trackColor = texto.copy(alpha = 0.15f),
                )
            }
            if (fiesta > 0.01f) {
                Text(
                    "🎉",
                    fontSize = 40.sp,
                    modifier = Modifier
                        .padding(start = 16.dp)
                        .graphicsLayer {
                            scaleX = fiesta
                            scaleY = fiesta
                            rotationZ = (1f - fiesta) * -45f
                        },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EstadoVacio(sugerencias: List<Plantilla>, onSugerencia: (Habito) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🌱", fontSize = 64.sp)
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.vacio_titulo), style = MaterialTheme.typography.headlineSmall)
            Text(
                stringResource(R.string.vacio_texto),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                val idioma = idiomaActual().language
                for (p in sugerencias) {
                    val nombre = p.nombreEn(idioma)
                    SuggestionChip(
                        onClick = { onSugerencia(p.aHabito(idioma)) },
                        label = { Text("${p.emoji} $nombre") },
                    )
                }
            }
        }
    }
}

