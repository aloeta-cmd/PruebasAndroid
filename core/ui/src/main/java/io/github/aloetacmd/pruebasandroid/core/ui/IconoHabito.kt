package io.github.aloetacmd.pruebasandroid.core.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * El objeto de un hábito (o su emoji, si no tiene objeto). Al cumplirlo cae sobre la tarjeta como un
 * sello: llega grande, golpea y se queda un poco girado. Es decorativo: lo que importa va en texto.
 */
@Composable
fun IconoHabito(
    emoji: String,
    cumplido: Boolean,
    modifier: Modifier = Modifier,
    tamano: Dp = 56.dp,
) {
    val escala = remember { Animatable(1f) }
    val giro = remember { Animatable(if (cumplido) GIRO_SELLO else 0f) }
    // Solo se anima si cambia estando en pantalla; al abrir la app ya aparece en su sitio.
    var anterior by remember { mutableStateOf(cumplido) }
    LaunchedEffect(cumplido) {
        if (cumplido == anterior) return@LaunchedEffect
        anterior = cumplido
        if (cumplido) {
            giro.snapTo(0f)
            escala.snapTo(1.45f)
        }
        val muelle = spring<Float>(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow)
        // Los dos a la vez: el giro en su propia corrutina.
        coroutineScope {
            launch { giro.animateTo(if (cumplido) GIRO_SELLO else 0f, muelle) }
            escala.animateTo(1f, muelle)
        }
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(tamano)
            .graphicsLayer {
                scaleX = escala.value
                scaleY = escala.value
                rotationZ = giro.value
            }
            .clearAndSetSemantics { },
    ) {
        Dibujo(emoji, tamano)
    }
}

private const val GIRO_SELLO = -10f

/** El objeto quieto, para listas y selectores. */
@Composable
fun Dibujo(emoji: String, tamano: Dp, modifier: Modifier = Modifier) {
    val objeto = objetoDe(emoji)
    if (objeto != null) {
        Image(painterResource(objeto), contentDescription = null, modifier = modifier.size(tamano))
    } else {
        Box(modifier.size(tamano), contentAlignment = Alignment.Center) { Text(emoji, fontSize = (tamano.value * 0.62f).sp) }
    }
}

/** Una llama pequeña y, al lado, un texto: "🔥 17 días" sin emoji. */
@Composable
fun ConLlama(texto: String, modifier: Modifier = Modifier, estilo: TextStyle = LocalTextStyle.current, color: Color = Color.Unspecified) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Image(painterResource(R.drawable.objeto_llama), contentDescription = null, modifier = Modifier.size((estilo.fontSize.value * 1.15f).dp))
        Spacer(Modifier.width(3.dp))
        Text(texto, style = estilo, color = color, maxLines = 1)
    }
}
