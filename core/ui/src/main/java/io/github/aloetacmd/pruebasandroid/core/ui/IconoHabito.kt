package io.github.aloetacmd.pruebasandroid.core.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.Text
import androidx.compose.material3.toPath
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph

/** Una silueta orgánica distinta por color: se distinguen también por la forma (y sin ver bien el color). */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private val Siluetas = listOf(
    MaterialShapes.Cookie9Sided, MaterialShapes.Clover8Leaf, MaterialShapes.Cookie12Sided, MaterialShapes.Cookie4Sided,
    MaterialShapes.Cookie7Sided, MaterialShapes.Cookie6Sided, MaterialShapes.Sunny, MaterialShapes.Cookie9Sided,
)

/**
 * El icono de un hábito: su emoji sobre una silueta pastel. Al cumplirlo, la silueta se transforma
 * (morph) y da un pequeño salto. Así se nota la recompensa aunque no leas el texto.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IconoHabito(
    emoji: String,
    color: Int,
    cumplido: Boolean,
    modifier: Modifier = Modifier,
    tamano: Dp = 56.dp,
) {
    val tonos = tonosHabito(color)
    val morph = remember(color) { Morph(Siluetas[color.mod(Siluetas.size)], MaterialShapes.SoftBurst) }
    val avanceForma by animateFloatAsState(
        if (cumplido) 1f else 0f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "forma",
    )
    // Salto: la escala sigue a la forma, pero con un rebote más marcado.
    val escala by animateFloatAsState(
        if (cumplido) 1f else 0.94f,
        spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow),
        label = "salto",
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(tamano)
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
            .background(tonos.fondo, FormaMorph(morph, avanceForma))
            .clearAndSetSemantics { },
    ) {
        Text(emoji, fontSize = (tamano.value * 0.44f).sp)
    }
}

/** Convierte un Morph (forma intermedia entre dos polígonos) en un Shape de Compose. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private class FormaMorph(private val morph: Morph, private val avance: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        // Las MaterialShapes miden 1×1: se escalan al tamaño real.
        val camino = morph.toPath(avance)
        camino.transform(Matrix().apply { scale(size.width, size.height) })
        return Outline.Generic(camino)
    }
}
