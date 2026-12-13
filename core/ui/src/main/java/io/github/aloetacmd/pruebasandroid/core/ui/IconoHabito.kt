package io.github.aloetacmd.pruebasandroid.core.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.graphics.shapes.Morph

/**
 * El icono de un hábito: su emoji dentro de una "forma expresiva" de Material 3, rodeado por el
 * anillo de progreso del día.
 *
 * Pendiente es una galleta de 9 lados. Al cumplirlo, la forma se transforma (morph) en un sol y da un
 * pequeño salto. Así se nota la recompensa aunque no leas el texto.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun IconoHabito(
    emoji: String,
    color: Color,
    progreso: Float,
    cumplido: Boolean,
    modifier: Modifier = Modifier,
    tamano: Dp = 60.dp,
    conAnillo: Boolean = true,
) {
    val morph = remember { Morph(MaterialShapes.Cookie9Sided, MaterialShapes.Sunny) }
    val avanceForma by animateFloatAsState(
        if (cumplido) 1f else 0f,
        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "forma",
    )
    // Salto: la escala sigue a la forma, pero con un rebote más marcado.
    val escala by animateFloatAsState(
        if (cumplido) 1f else 0.92f,
        spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMediumLow),
        label = "salto",
    )
    val anillo by animateFloatAsState(progreso, spring(stiffness = Spring.StiffnessMediumLow), label = "anillo")
    val giro by animateFloatAsState(if (cumplido) 360f / 9 else 0f, spring(stiffness = Spring.StiffnessVeryLow), label = "giro")

    Box(contentAlignment = Alignment.Center, modifier = modifier.size(tamano).clearAndSetSemantics { }) {
        if (conAnillo) {
            CircularProgressIndicator(
                progress = { anillo },
                modifier = Modifier.fillMaxSize(),
                color = color,
                trackColor = color.copy(alpha = 0.16f),
                strokeWidth = tamano * 0.075f,
                strokeCap = StrokeCap.Round,
                gapSize = 0.dp,
            )
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxSize()
                .padding(if (conAnillo) tamano * 0.14f else 0.dp)
                .graphicsLayer {
                    scaleX = escala
                    scaleY = escala
                    rotationZ = giro
                }
                .background(
                    // Pendiente: un velo del color. Cumplido: el color más intenso.
                    color.copy(alpha = 0.20f + 0.25f * avanceForma),
                    FormaMorph(morph, avanceForma),
                ),
        ) {
            Text(emoji, fontSize = (tamano.value * 0.40f).sp, modifier = Modifier.graphicsLayer { rotationZ = -giro })
        }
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
