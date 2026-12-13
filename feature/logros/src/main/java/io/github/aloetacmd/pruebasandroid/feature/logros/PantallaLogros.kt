package io.github.aloetacmd.pruebasandroid.feature.logros

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aloetacmd.pruebasandroid.core.model.EstadoLogro
import io.github.aloetacmd.pruebasandroid.core.ui.R
import io.github.aloetacmd.pruebasandroid.core.ui.idiomaActual

/**
 * Pantalla de logros. No guarda estado ni sabe de dónde salen los datos: recibe la lista ya
 * evaluada (null = cargando) y avisa al volver.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PantallaLogros(estados: List<EstadoLogro>?, onVolver: () -> Unit) {
    val scroll = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        topBar = {
            LargeFlexibleTopAppBar(
                title = { Text(stringResource(R.string.logros_titulo)) },
                subtitle = estados?.let { e ->
                    { Text(stringResource(R.string.logros_resumen, e.count { it.conseguido }, e.size)) }
                },
                navigationIcon = {
                    IconButton(onClick = onVolver) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.volver))
                    }
                },
                scrollBehavior = scroll,
            )
        },
    ) { padding ->
        if (estados == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                ContainedLoadingIndicator()
            }
            return@Scaffold
        }
        // Primero los conseguidos; luego los pendientes, del más cercano al más lejano.
        val ordenados = estados.sortedWith(compareBy<EstadoLogro> { !it.conseguido }.thenByDescending { it.progreso })
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 160.dp),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 32.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(padding),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) { BarraTotal(estados) }
            items(ordenados, key = { it.logro.id }) { TarjetaLogro(it, Modifier.animateItem()) }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun BarraTotal(estados: List<EstadoLogro>) {
    val total = if (estados.isEmpty()) 0f else estados.count { it.conseguido }.toFloat() / estados.size
    val animado by animateFloatAsState(total, label = "total")
    Column(Modifier.padding(bottom = 8.dp)) {
        LinearWavyProgressIndicator(
            progress = { animado },
            modifier = Modifier.fillMaxWidth().height(14.dp),
            color = MaterialTheme.colorScheme.tertiary,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TarjetaLogro(estado: EstadoLogro, modifier: Modifier = Modifier) {
    val idioma = idiomaActual().language
    val logro = estado.logro
    val nombre = logro.nombreEn(idioma)
    val descripcion = logro.descripcionEn(idioma)
    val conseguido = estado.conseguido
    val esquema = MaterialTheme.colorScheme
    val textoEstado = if (conseguido) {
        stringResource(R.string.logro_conseguido)
    } else {
        stringResource(R.string.logro_progreso, estado.valor.coerceAtMost(logro.objetivo), logro.objetivo)
    }

    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = if (conseguido) esquema.tertiaryContainer else esquema.surfaceContainerLow,
            contentColor = if (conseguido) esquema.onTertiaryContainer else esquema.onSurface,
        ),
        // TalkBack lee la tarjeta entera de una vez: "Una semana entera. Mantén... 3 de 7".
        modifier = modifier.semantics(mergeDescendants = true) {
            contentDescription = "$nombre. $descripcion. $textoEstado"
        },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Conseguido: el emoji en una "explosión" (forma Burst). Pendiente: trébol apagado + candado.
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp).clearAndSetSemantics { }) {
                Box(
                    Modifier
                        .size(72.dp)
                        .background(
                            if (conseguido) esquema.tertiary.copy(alpha = 0.22f) else esquema.surfaceVariant,
                            (if (conseguido) MaterialShapes.SoftBurst else MaterialShapes.Clover4Leaf).toShape(),
                        ),
                )
                Text(logro.emoji, fontSize = 32.sp, modifier = Modifier.alpha(if (conseguido) 1f else 0.35f))
                if (!conseguido) {
                    Icon(
                        Icons.Default.Lock,
                        contentDescription = null,
                        tint = esquema.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.BottomEnd).size(20.dp),
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(nombre, style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Center)
            Text(
                descripcion,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
                color = if (conseguido) esquema.onTertiaryContainer.copy(alpha = 0.8f) else esquema.onSurfaceVariant,
                minLines = 2,
            )
            Spacer(Modifier.height(10.dp))
            if (conseguido) {
                Text(textoEstado, style = MaterialTheme.typography.labelMedium, color = esquema.tertiary)
            } else {
                LinearProgressIndicator(
                    progress = { estado.progreso },
                    modifier = Modifier.fillMaxWidth(),
                    gapSize = 0.dp,
                    drawStopIndicator = {},
                )
                Spacer(Modifier.height(4.dp))
                Text(textoEstado, style = MaterialTheme.typography.labelSmall, color = esquema.onSurfaceVariant)
            }
        }
    }
}
