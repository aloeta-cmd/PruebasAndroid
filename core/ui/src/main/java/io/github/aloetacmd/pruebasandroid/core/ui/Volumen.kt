package io.github.aloetacmd.pruebasandroid.core.ui

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/*
 * Piezas con "volumen": tarjetas y botones que parecen de juguete, como el pingüino.
 * El truco es un canto: la misma forma, 3 dp más abajo y más oscura. Al pulsar, el botón baja y lo tapa.
 */

private val Canto = 3.dp

@Composable
private fun colorCanto(): Color = with(MaterialTheme.colorScheme) {
    if (background.luminance() > 0.5f) Color(0xFFD9E7F2) else Color(0xFF0A1520)
}

/** Superficie con sombra suave y canto inferior. */
@Composable
fun Modifier.volumen(forma: Shape, fondo: Color = MaterialTheme.colorScheme.surfaceContainerLow): Modifier {
    val sombra = Color(0xFF2B5C82)
    return shadow(6.dp, forma, ambientColor = sombra.copy(alpha = 0.5f), spotColor = sombra.copy(alpha = 0.5f))
        .background(colorCanto(), forma)
        .padding(bottom = Canto)
        .clip(forma)
        .background(fondo)
}

/** Tarjeta blanca con volumen. Con [onClick], entera es un botón. */
@Composable
fun TarjetaVolumen(
    modifier: Modifier = Modifier,
    forma: Shape = MaterialTheme.shapes.large,
    fondo: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    onClick: (() -> Unit)? = null,
    contenido: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier.volumen(forma, fondo).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        content = contenido,
    )
}

/**
 * El botón redondo de cada hábito.
 * - Pendiente: hueco. Con contador (2 de 8): un «+» rodeado por el anillo de avance.
 * - Cumplido: relleno del color del hábito, con ✓.
 * Un toque llama a [onClick]; mantener pulsado, a [onMantener] (para corregir un toque de más).
 */
@Composable
fun BotonMarcar(
    progreso: Float,
    cumplido: Boolean,
    contador: Boolean,
    tonos: Tonos,
    descripcion: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    descripcionMantener: String? = null,
    onMantener: (() -> Unit)? = null,
) {
    val interaccion = remember { MutableInteractionSource() }
    val pulsado by interaccion.collectIsPressedAsState()
    val bajada by animateDpAsState(if (pulsado) Canto else 0.dp, label = "bajada")
    val lleno by animateFloatAsState(if (cumplido) 1f else 0f, spring(0.45f, Spring.StiffnessMedium), label = "lleno")
    val anillo by animateFloatAsState(progreso, label = "anillo")
    val esquema = MaterialTheme.colorScheme
    val cara = esquema.surfaceContainerLow
    val borde = esquema.outlineVariant
    val oscuro = tonos.profundo
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(56.dp)
            .clip(CircleShape)
            .combinedClickable(
                interactionSource = interaccion,
                indication = null, // el propio botón ya reacciona bajando
                role = Role.Button,
                onLongClickLabel = descripcionMantener,
                onLongClick = onMantener,
                onClick = onClick,
            )
            .semantics { contentDescription = descripcion }
            .drawBehind {
                val r = size.minDimension / 2 - 4.dp.toPx()
                val centro = Offset(size.width / 2, size.height / 2 - Canto.toPx() / 2 + bajada.toPx())
                val abajo = Offset(size.width / 2, size.height / 2 + Canto.toPx() / 2)
                drawCircle(lerp(borde, lerp(oscuro, Color.Black, 0.15f), lleno.coerceIn(0f, 1f)), r, abajo)
                drawCircle(cara, r, centro)
                if (contador) {
                    val g = 4.dp.toPx()
                    val lado = (r - g / 2) * 2
                    val esquina = Offset(centro.x - lado / 2, centro.y - lado / 2)
                    drawCircle(tonos.fondo, r - g / 2, centro, style = Stroke(g))
                    drawArc(tonos.fuerte, -90f, 360f * anillo, false, esquina, Size(lado, lado), style = Stroke(g, cap = StrokeCap.Round))
                } else {
                    drawCircle(borde, r - 1.dp.toPx(), centro, style = Stroke(2.dp.toPx()))
                }
                if (lleno > 0.01f) {
                    drawCircle(
                        Brush.verticalGradient(listOf(lerp(tonos.fuerte, oscuro, 0.2f), oscuro), centro.y - r, centro.y + r),
                        r * lleno.coerceAtMost(1f),
                        centro,
                    )
                }
            },
    ) {
        val alto = Modifier.offset { IntOffset(0, (bajada - Canto / 2).roundToPx()) }.size(26.dp)
        when {
            cumplido -> Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = alto.graphicsLayer { scaleX = lleno; scaleY = lleno })
            contador -> Icon(Icons.Default.Add, contentDescription = null, tint = tonos.texto, modifier = alto)
        }
    }
}

enum class Pestana { HOY, LOGROS }

/** Barra inferior: Hoy (el campamento), crear y Logros (las cumbres). El icono se rellena al elegirlo. */
@Composable
fun BarraInferior(actual: Pestana, onElegir: (Pestana) -> Unit, onCrear: () -> Unit, modifier: Modifier = Modifier) {
    val esquema = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(esquema.surfaceContainerLow)
            .navigationBarsPadding()
            .height(72.dp),
    ) {
        Boton(R.drawable.ic_campamento, R.drawable.ic_campamento_lleno, stringResource(R.string.hoy), actual == Pestana.HOY) { onElegir(Pestana.HOY) }
        val nuevo = stringResource(R.string.nuevo_habito)
        val interaccion = remember { MutableInteractionSource() }
        val pulsado by interaccion.collectIsPressedAsState()
        val escala by animateFloatAsState(if (pulsado) 0.9f else 1f, spring(0.5f, Spring.StiffnessMedium), label = "pulsar")
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .graphicsLayer { scaleX = escala; scaleY = escala }
                .clip(RoundedCornerShape(20.dp))
                .background(esquema.primary)
                .clickable(interaccion, indication = null, role = Role.Button, onClick = onCrear)
                .semantics { contentDescription = nuevo }
                .testTag("nuevo"),
        ) {
            Icon(Icons.Default.Add, null, tint = esquema.onPrimary, modifier = Modifier.size(28.dp))
        }
        Boton(R.drawable.ic_cumbres, R.drawable.ic_cumbres_lleno, stringResource(R.string.logros_titulo), actual == Pestana.LOGROS) { onElegir(Pestana.LOGROS) }
    }
}

@Composable
private fun Boton(@DrawableRes icono: Int, @DrawableRes lleno: Int, nombre: String, elegido: Boolean, onClick: () -> Unit) {
    val color = if (elegido) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .selectable(elegido, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = nombre }
            .widthIn(min = 88.dp)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Icon(painterResource(if (elegido) lleno else icono), null, tint = color, modifier = Modifier.size(28.dp))
        Text(nombre, style = MaterialTheme.typography.labelMedium, color = color, maxLines = 1, modifier = Modifier.clearAndSetSemantics { })
    }
}
