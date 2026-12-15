package io.github.aloetacmd.pruebasandroid.feature.habitos

import android.text.format.DateFormat
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aloetacmd.pruebasandroid.core.model.Animo
import io.github.aloetacmd.pruebasandroid.core.model.Compania
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.model.Mascota
import io.github.aloetacmd.pruebasandroid.core.model.Momento
import io.github.aloetacmd.pruebasandroid.core.model.Plantilla
import io.github.aloetacmd.pruebasandroid.core.model.Tablero
import io.github.aloetacmd.pruebasandroid.core.ui.Aguamarina
import io.github.aloetacmd.pruebasandroid.core.ui.BarraInferior
import io.github.aloetacmd.pruebasandroid.core.ui.CargandoConRetraso
import io.github.aloetacmd.pruebasandroid.core.ui.Pestana
import io.github.aloetacmd.pruebasandroid.core.ui.Pinguino
import io.github.aloetacmd.pruebasandroid.core.ui.R
import io.github.aloetacmd.pruebasandroid.core.ui.TarjetaVolumen
import io.github.aloetacmd.pruebasandroid.core.ui.idiomaActual
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.delay

/**
 * «Hoy»: el pingüino saluda con el mensaje del día, una barra con el avance y una tarjeta grande por
 * hábito. Nada más: los detalles viven en la pantalla de cada hábito.
 */
@Composable
fun PantallaLista(
    habitos: List<Habito>?,
    ahora: LocalDateTime,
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
    val hoy = ahora.toLocalDate()
    // Cada +1 suma uno aquí: el pingüino se anima unos segundos y luego vuelve a su ánimo normal.
    var marcas by remember { mutableIntStateOf(0) }
    var recienMarcado by remember { mutableStateOf(false) }
    LaunchedEffect(marcas) {
        if (marcas == 0) return@LaunchedEffect
        recienMarcado = true
        delay(MS_ANIMADO)
        recienMarcado = false
    }
    Scaffold(
        topBar = { Cabecera(habitos, hoy, onLogros, onExportar, onImportar, onAcercaDe) },
        snackbarHost = { SnackbarHost(avisos) },
        bottomBar = {
            BarraInferior(Pestana.HOY, onElegir = { if (it == Pestana.LOGROS) onLogros() }, onCrear = onCrear)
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
                    top = padding.calculateTopPadding(),
                    bottom = padding.calculateBottomPadding() + 12.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(key = "pinguino") { MensajeDelDia(Mascota.hoy(habitos, hoy, ahora.toLocalTime(), recienMarcado)) }
                item(key = "avance") { AvanceDelDia(habitos, hoy) }
                items(habitos, key = { it.id }) { habito ->
                    TarjetaHabito(
                        habito = habito,
                        hoy = hoy,
                        onSumar = { onSumar(habito, +1); marcas++ },
                        onRestar = { onSumar(habito, -1) },
                        onAbrir = { onAbrir(habito) },
                        modifier = Modifier.animateItem(),
                    )
                }
            }
        }
    }
}

private const val MS_ANIMADO = 4_000L

/** Arriba: la fecha en pequeño, la racha global (lleva a Logros) y los ajustes. */
@Composable
private fun Cabecera(
    habitos: List<Habito>?,
    hoy: LocalDate,
    onLogros: () -> Unit,
    onExportar: () -> Unit,
    onImportar: () -> Unit,
    onAcercaDe: () -> Unit,
) {
    var menu by remember { mutableStateOf(false) }
    val idioma = idiomaActual()
    // "LUNES, 14 DIC" / "MONDAY, DEC 14": el orden correcto lo decide Android según el idioma.
    val fecha = hoy.format(DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(idioma, "EEEEdMMM"), idioma)).uppercase(idioma)
    val esquema = MaterialTheme.colorScheme
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.background(esquema.background).statusBarsPadding().padding(start = 20.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
    ) {
        Text(
            fecha,
            style = MaterialTheme.typography.labelLarge,
            letterSpacing = 1.sp,
            color = esquema.onSurfaceVariant,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        val racha = remember(habitos, hoy) { Tablero.rachaGlobal(habitos.orEmpty(), hoy) }
        if (racha > 0) {
            val descripcion = stringResource(R.string.dia_de_racha, pluralStringResource(R.plurals.dias, racha, racha))
            TarjetaVolumen(
                forma = CircleShape,
                onClick = onLogros,
                modifier = Modifier.semantics(mergeDescendants = true) { contentDescription = descripcion },
            ) {
                Text(
                    "🔥 $racha",
                    style = MaterialTheme.typography.titleMedium,
                    color = esquema.tertiary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp).clearAndSetSemantics { },
                )
            }
        }
        Box {
            val opciones = stringResource(R.string.mas_opciones)
            TarjetaVolumen(
                forma = CircleShape,
                onClick = { menu = true },
                modifier = Modifier.testTag("menu").semantics(mergeDescendants = true) { contentDescription = opciones },
            ) {
                Icon(Icons.Default.Settings, contentDescription = null, tint = esquema.onSurfaceVariant, modifier = Modifier.padding(10.dp).size(22.dp))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.exportar)) },
                    onClick = { menu = false; onExportar() },
                    enabled = !habitos.isNullOrEmpty(),
                )
                DropdownMenuItem(text = { Text(stringResource(R.string.importar)) }, onClick = { menu = false; onImportar() })
                DropdownMenuItem(text = { Text(stringResource(R.string.ajustes_y_acerca)) }, onClick = { menu = false; onAcercaDe() })
            }
        }
    }
}

/** El pingüino a la izquierda y, a la derecha, lo que dice en un bocadillo. */
@Composable
private fun MensajeDelDia(c: Compania) {
    val (titulo, texto) = mensaje(c)
    val fondo = MaterialTheme.colorScheme.surfaceContainerLow
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        // La imagen trae aire a los lados (para el salto y los brazos abiertos): se deja que sobresalga.
        Box(Modifier.size(176.dp, 208.dp), contentAlignment = Alignment.Center) {
            Pinguino(c.animo, Modifier.requiredSize(226.dp))
        }
        Box(Modifier.weight(1f)) {
            TarjetaVolumen(Modifier.fillMaxWidth().padding(start = 4.dp).animateContentSize(), forma = MaterialTheme.shapes.medium, fondo = fondo) {
                // Los lectores de pantalla leen el mensaje nuevo cuando cambia.
                Column(Modifier.padding(16.dp).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }) {
                    Text(titulo, style = MaterialTheme.typography.titleMedium, color = if (c.animo == Animo.SE_PREOCUPA) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(4.dp))
                    Text(texto, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            // El piquito del bocadillo, que apunta al pingüino.
            Canvas(Modifier.align(Alignment.CenterStart).offset(x = (-6).dp).size(12.dp, 18.dp)) {
                drawPath(
                    Path().apply {
                        moveTo(size.width, 0f)
                        lineTo(0f, size.height / 2)
                        lineTo(size.width, size.height)
                        close()
                    },
                    fondo,
                )
            }
        }
    }
}

/** Título y texto del bocadillo según el ánimo. */
@Composable
private fun mensaje(c: Compania): Pair<String, String> = when (c.animo) {
    Animo.CELEBRA -> stringResource(R.string.todo_hecho_hoy) to stringResource(R.string.mascota_celebra)
    Animo.SE_ANIMA -> stringResource(R.string.mascota_anima) to pluralStringResource(R.plurals.mascota_faltan, c.pendientes, c.pendientes)
    Animo.SE_PREOCUPA -> stringResource(R.string.mascota_a_tiempo) to (
        c.habito?.let { pluralStringResource(R.plurals.mascota_peligra, c.racha, c.racha, it.nombre) }
            ?: stringResource(R.string.mascota_peligra_general)
        )
    Animo.TRISTE -> stringResource(R.string.mascota_triste) to stringResource(R.string.mascota_triste_texto)
    Animo.DUERME -> stringResource(R.string.mascota_duerme) to stringResource(R.string.mascota_duerme_texto)
    else -> stringResource(
        when (c.momento) {
            Momento.MANANA -> R.string.buenos_dias
            Momento.TARDE -> R.string.buenas_tardes
            Momento.NOCHE -> R.string.buenas_noches
        },
    ) to pluralStringResource(R.plurals.mascota_tienes, c.pendientes, c.pendientes, c.habito?.nombre.orEmpty())
}

/** "Hoy · 1 de 4" y una barra redonda. */
@Composable
private fun AvanceDelDia(habitos: List<Habito>, hoy: LocalDate) {
    val cumplidos = habitos.count { it.cumplido(hoy) }
    val avance by animateFloatAsState(cumplidos.toFloat() / habitos.size, spring(Spring.DampingRatioLowBouncy, Spring.StiffnessLow), label = "avance")
    Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp).padding(bottom = 4.dp)) {
        Row {
            Text(stringResource(R.string.hoy), style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            Text(stringResource(R.string.cuenta_de_meta, cumplidos, habitos.size), style = MaterialTheme.typography.titleSmall)
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { avance },
            modifier = Modifier.fillMaxWidth().height(14.dp),
            color = Aguamarina,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            strokeCap = StrokeCap.Round,
            gapSize = (-14).dp, // sin hueco entre el avance y la pista
            drawStopIndicator = {},
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EstadoVacio(sugerencias: List<Plantilla>, onSugerencia: (Habito) -> Unit, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Pinguino(Animo.SALUDA, Modifier.size(220.dp))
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

