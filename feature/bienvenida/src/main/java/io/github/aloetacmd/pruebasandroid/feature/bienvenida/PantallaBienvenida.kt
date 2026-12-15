package io.github.aloetacmd.pruebasandroid.feature.bienvenida

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.material3.toPath
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import io.github.aloetacmd.pruebasandroid.core.model.Animo
import io.github.aloetacmd.pruebasandroid.core.ui.Pinguino
import io.github.aloetacmd.pruebasandroid.core.ui.R
import kotlinx.coroutines.launch
import kotlin.math.abs

private class Pagina(val animo: Animo, val titulo: Int, val texto: Int)

private val Paginas = listOf(
    Pagina(Animo.SALUDA, R.string.bienvenida_1_titulo, R.string.bienvenida_1_texto),
    Pagina(Animo.ABRAZA_LLAMA, R.string.bienvenida_2_titulo, R.string.bienvenida_2_texto),
    Pagina(Animo.SE_ANIMA, R.string.bienvenida_3_titulo, R.string.bienvenida_3_texto),
)

/**
 * Bienvenida de 3 páginas la primera vez que se abre la app.
 * Al deslizar, la forma de fondo se transforma poco a poco en la de la página siguiente
 * (galleta → sol → flor), siguiendo el dedo.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PantallaBienvenida(onTerminar: () -> Unit) {
    val estado = rememberPagerState { Paginas.size }
    val corrutinas = rememberCoroutineScope()
    val formas = remember { listOf(MaterialShapes.Cookie9Sided, MaterialShapes.Sunny, MaterialShapes.Flower) }
    val morphs = remember { formas.zipWithNext { a, b -> Morph(a, b) } }
    val ultima = estado.currentPage == Paginas.lastIndex
    val esquema = MaterialTheme.colorScheme

    Surface(color = esquema.surface, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                // "Saltar" siempre ocupa su sitio (invisible en la última página) para que nada salte.
                TextButton(
                    onClick = onTerminar,
                    enabled = !ultima,
                    modifier = Modifier.graphicsLayer { alpha = if (ultima) 0f else 1f },
                ) { Text(stringResource(R.string.bienvenida_saltar)) }
            }

            // Forma de fondo según la posición continua del pager (p. ej. 1,4 = 40 % entre la página 1 y la 2).
            // La posición cambia en cada fotograma del deslizamiento: se lee SOLO al dibujar
            // (graphicsLayer/drawBehind), nunca durante la composición, para no recomponer 60 veces por segundo.
            fun posicion() = (estado.currentPage + estado.currentPageOffsetFraction).coerceIn(0f, Paginas.lastIndex.toFloat())
            val colorForma = esquema.primaryContainer
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxWidth().weight(1f).clearAndSetSemantics { },
            ) {
                Box(
                    Modifier
                        .size(290.dp)
                        .graphicsLayer { rotationZ = posicion() * 40f }
                        .drawBehind {
                            val p = posicion()
                            val tramo = p.toInt().coerceAtMost(morphs.lastIndex)
                            val camino = morphs[tramo].toPath(p - tramo)
                            camino.transform(Matrix().apply { scale(size.width, size.height) })
                            drawPath(camino, colorForma)
                        },
                )
                HorizontalPager(estado, modifier = Modifier.fillMaxSize()) { i ->
                    // Paralaje: el pingüino se mueve un poco más despacio que la página.
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                        Pinguino(
                            Paginas[i].animo,
                            modifier = Modifier.size(280.dp).graphicsLayer {
                                val desplazamiento = (i - estado.currentPage) - estado.currentPageOffsetFraction
                                translationX = desplazamiento * -size.width * 0.35f
                                val s = 1f - 0.25f * abs(desplazamiento).coerceAtMost(1f)
                                scaleX = s
                                scaleY = s
                            },
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = estado.currentPage,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "textos",
            ) { i ->
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(Paginas[i].titulo),
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        stringResource(Paginas[i].texto),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = esquema.onSurfaceVariant,
                        minLines = 3,
                    )
                }
            }
            Spacer(Modifier.height(24.dp))

            val paginaDe = stringResource(R.string.bienvenida_pagina, estado.currentPage + 1, Paginas.size)
            Row(
                Modifier.fillMaxWidth().semantics { contentDescription = paginaDe },
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(Paginas.size) { i ->
                    val ancho by animateDpAsState(if (i == estado.currentPage) 28.dp else 8.dp, label = "punto")
                    Box(
                        Modifier
                            .padding(horizontal = 4.dp)
                            .size(width = ancho, height = 8.dp)
                            .background(
                                if (i == estado.currentPage) esquema.primary else esquema.outlineVariant,
                                CircleShape,
                            ),
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = { if (ultima) onTerminar() else corrutinas.launch { estado.animateScrollToPage(estado.currentPage + 1) } },
                modifier = Modifier.fillMaxWidth().height(56.dp),
                contentPadding = ButtonDefaults.ContentPadding,
            ) {
                Text(
                    stringResource(if (ultima) R.string.bienvenida_empezar else R.string.bienvenida_siguiente),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
        }
    }
}
