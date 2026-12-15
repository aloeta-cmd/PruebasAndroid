package io.github.aloetacmd.pruebasandroid.feature.habitos

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.model.Plantilla
import io.github.aloetacmd.pruebasandroid.core.model.Ruta
import io.github.aloetacmd.pruebasandroid.core.ui.BarraInferior
import io.github.aloetacmd.pruebasandroid.core.ui.CargandoConRetraso
import io.github.aloetacmd.pruebasandroid.core.ui.Dibujo
import io.github.aloetacmd.pruebasandroid.core.ui.Pestana
import io.github.aloetacmd.pruebasandroid.core.ui.R
import io.github.aloetacmd.pruebasandroid.core.ui.coloresRuta
import io.github.aloetacmd.pruebasandroid.core.ui.idiomaActual
import java.time.LocalDateTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * «Hoy», contado como una subida: la cabecera con la montaña, la siguiente parada en grande, el resto
 * de pendientes en fichas y, abajo, lo ya recorrido.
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
    val corrutinas = rememberCoroutineScope()
    // Cada +1 suma uno aquí: el pingüino se anima unos segundos y luego vuelve a su ánimo normal.
    var marcas by remember { mutableIntStateOf(0) }
    var recienMarcado by remember { mutableStateOf(false) }
    LaunchedEffect(marcas) {
        if (marcas == 0) return@LaunchedEffect
        recienMarcado = true
        delay(MS_ANIMADO)
        recienMarcado = false
    }
    // Los que se acaban de cumplir se quedan un momento en su sitio, para ver caer el sello.
    var sellando by remember { mutableStateOf(emptySet<Long>()) }
    fun sumar(h: Habito) {
        if (h.cuenta(hoy) + 1 == h.meta) {
            sellando = sellando + h.id
            corrutinas.launch {
                delay(MS_SELLO)
                sellando = sellando - h.id
            }
        }
        marcas++
        onSumar(h, +1)
    }

    IconosDeEstadoClaros()
    Scaffold(
        snackbarHost = { SnackbarHost(avisos) },
        bottomBar = { BarraInferior(Pestana.HOY, onElegir = { if (it == Pestana.LOGROS) onLogros() }, onCrear = onCrear) },
    ) { padding ->
        // Cargando: casi siempre es instantáneo; el indicador solo aparece si tarda (sin parpadeos).
        if (habitos == null) {
            CargandoConRetraso(Modifier.padding(padding))
            return@Scaffold
        }
        var fijo by remember { mutableStateOf<Long?>(null) }
        val siguiente = habitos.find { it.id == fijo && it.id in sellando } ?: Ruta.siguiente(habitos, hoy, ahora.toLocalTime())
        SideEffect { fijo = siguiente?.id }
        val (hechos, pendientes) = habitos.filter { it.id != siguiente?.id }.partition { it.cumplido(hoy) && it.id !in sellando }

        val fila: LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }
        // Si la última ficha se queda sola en su fila, ocupa todo el ancho.
        fun suelta(cuantos: Int): LazyGridItemSpanScope.(Int) -> GridItemSpan = { i ->
            GridItemSpan(if (i == cuantos - 1 && cuantos % maxLineSpan == 1) maxLineSpan else 1)
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 148.dp),
            contentPadding = PaddingValues(start = MARGEN, end = MARGEN, bottom = padding.calculateBottomPadding() + 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "cabecera", span = fila) {
                Box(Modifier.aSangre()) {
                    CabeceraRuta(habitos, ahora, recienMarcado, marcas, onLogros) {
                        MenuAjustes(habitos.isNotEmpty(), onExportar, onImportar, onAcercaDe)
                    }
                }
            }
            if (habitos.isEmpty()) {
                items(sugerencias, key = { it.emoji }) { Sugerencia(it, onSugerencia, Modifier.animateItem()) }
                return@LazyVerticalGrid
            }
            item(key = "siguiente", span = fila) {
                AnimatedContent(
                    targetState = siguiente,
                    contentKey = { it?.id },
                    transitionSpec = {
                        (slideInHorizontally(spring(0.75f, Spring.StiffnessLow)) { it } + fadeIn()) togetherWith (slideOutHorizontally { -it } + fadeOut())
                    },
                    label = "siguiente",
                    modifier = Modifier.padding(bottom = 8.dp),
                ) { h ->
                    if (h == null) {
                        TarjetaCumbre(onLogros)
                    } else {
                        TarjetaSiguiente(h, hoy, { sumar(h) }, { onSumar(h, -1) }, { onAbrir(h) })
                    }
                }
            }
            itemsIndexed(pendientes, key = { _, h -> h.id }, span = { i, _ -> suelta(pendientes.size)(i) }) { _, h ->
                FichaPendiente(h, hoy, { sumar(h) }, { onSumar(h, -1) }, { onAbrir(h) }, Modifier.animateItem())
            }
            if (hechos.isNotEmpty()) {
                item(key = "recorrido", span = fila) {
                    Text(
                        stringResource(R.string.ya_recorrido),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.animateItem().padding(start = 8.dp, top = 16.dp).semantics { heading() },
                    )
                }
                itemsIndexed(hechos, key = { _, h -> h.id }, span = { i, _ -> suelta(hechos.size)(i) }) { _, h ->
                    FichaHecha(h, hoy, { onSumar(h, -1) }, { onAbrir(h) }, Modifier.animateItem())
                }
            }
        }
        // Al desplazar la lista, la hora y la batería siguen sobre el cielo.
        Box(Modifier.fillMaxWidth().background(coloresRuta().cielo).windowInsetsTopHeight(WindowInsets.statusBars))
    }
}

private val MARGEN = 16.dp
private const val MS_ANIMADO = 4_000L
private const val MS_SELLO = 900L

/** Deja que la cabecera llegue a los bordes aunque la lista tenga margen. */
private fun Modifier.aSangre() = layout { medible, limites ->
    val extra = (MARGEN * 2).roundToPx()
    val pieza = medible.measure(limites.offset(horizontal = extra))
    layout(pieza.width - extra, pieza.height) { pieza.place(-extra / 2, 0) }
}

/** Un hábito de ejemplo para empezar: un toque lo crea. */
@Composable
private fun Sugerencia(p: Plantilla, onElegir: (Habito) -> Unit, modifier: Modifier = Modifier) {
    val idioma = idiomaActual().language
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(role = Role.Button) { onElegir(p.aHabito(idioma)) }
            .padding(16.dp),
    ) {
        Dibujo(p.emoji, 56.dp)
        Text(p.nombreEn(idioma), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
    }
}
