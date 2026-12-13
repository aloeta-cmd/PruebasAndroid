package io.github.aloetacmd.pruebasandroid.feature.habitos

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.animation.animateColorAsState
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.aloetacmd.pruebasandroid.core.ui.R
import io.github.aloetacmd.pruebasandroid.core.ui.ClavesCompartidas
import io.github.aloetacmd.pruebasandroid.core.ui.IconoHabito
import io.github.aloetacmd.pruebasandroid.core.ui.Vibraciones
import io.github.aloetacmd.pruebasandroid.core.ui.colorHabito
import io.github.aloetacmd.pruebasandroid.core.ui.compartido
import io.github.aloetacmd.pruebasandroid.core.ui.vibracion
import io.github.aloetacmd.pruebasandroid.core.ui.idiomaActual
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import java.time.LocalDate
import java.time.format.TextStyle

/** Tarjeta de un hábito en la lista principal. */
@Composable
fun TarjetaHabito(
    habito: Habito,
    hoy: LocalDate,
    onSumar: () -> Unit,
    onRestar: () -> Unit,
    onAbrir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val color = colorHabito(habito.color)
    val cuenta = habito.cuenta(hoy)
    val cumplido = habito.cumplido(hoy)
    val progreso = habito.progreso(hoy)
    val racha = habito.rachaActual(hoy)
    val vibracion = vibracion()

    // Al cumplirlo, la tarjeta se tiñe suavemente del color del hábito.
    val base = MaterialTheme.colorScheme.surfaceContainerLow
    val fondo by animateColorAsState(
        if (cumplido) color.copy(alpha = 0.12f).compositeOver(base) else base,
        label = "fondo",
    )
    Card(
        onClick = onAbrir,
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = fondo),
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            // Emoji dentro de una forma expresiva + anillo de progreso del día.
            // "compartido" = este icono vuela hasta la cabecera al abrir el detalle.
            IconoHabito(
                emoji = habito.emoji,
                color = color,
                progreso = progreso,
                cumplido = cumplido,
                modifier = Modifier.compartido(ClavesCompartidas.icono(habito.id)),
            )
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    habito.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.compartido(ClavesCompartidas.nombre(habito.id)),
                )
                Text(
                    textoDelDia(habito, cuenta, cumplido) + if (racha > 0) "  ·  🔥 $racha" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                UltimosSieteDias(habito, hoy, color)
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                FilledIconButton(
                    onClick = {
                        if (habito.meta == 1 && cumplido) {
                            Vibraciones.desmarcar(vibracion)
                            onRestar() // con meta 1 el botón funciona como casilla
                        } else {
                            // Un toque normal en cada +1; uno más firme justo al llegar a la meta.
                            if (cuenta + 1 == habito.meta) Vibraciones.cumplir(vibracion) else Vibraciones.sumar(vibracion)
                            onSumar()
                        }
                    },
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = color, contentColor = Color.White),
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        if (cumplido && habito.meta == 1) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = stringResource(
                            if (cumplido && habito.meta == 1) R.string.desmarcar else R.string.sumar_uno,
                        ),
                    )
                }
                if (habito.meta > 1 && cuenta > 0) {
                    val restar = stringResource(R.string.restar_uno)
                    FilledTonalIconButton(
                        onClick = { Vibraciones.restar(vibracion); onRestar() },
                        modifier = Modifier.size(36.dp).semantics { contentDescription = restar },
                    ) {
                        Text("−", fontSize = 18.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun textoDelDia(habito: Habito, cuenta: Int, cumplido: Boolean): String = when {
    habito.meta == 1 -> stringResource(if (cumplido) R.string.hecho_hoy else R.string.pendiente_hoy)
    cumplido -> stringResource(R.string.cuenta_de_meta, cuenta, habito.meta) + " ✓"
    else -> stringResource(R.string.cuenta_hoy, cuenta, habito.meta)
}

/** Siete puntos (de hace 6 días a hoy): lleno = cumplido, tenue = empezado, borde = nada. */
@Composable
private fun UltimosSieteDias(habito: Habito, hoy: LocalDate, color: Color) {
    val idioma = idiomaActual()
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (atras in 6 downTo 0) {
            val dia = hoy.minusDays(atras.toLong())
            val fondo = when {
                habito.cumplido(dia) -> color
                habito.cuenta(dia) > 0 -> color.copy(alpha = 0.35f)
                else -> Color.Transparent
            }
            val inicial = dia.dayOfWeek.getDisplayName(TextStyle.NARROW, idioma).uppercase(idioma)
            val descripcion = stringResource(
                if (habito.cumplido(dia)) R.string.dia_cumplido else R.string.dia_no_cumplido,
                dia.dayOfWeek.getDisplayName(TextStyle.FULL, idioma),
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.semantics { contentDescription = descripcion },
            ) {
                Box(
                    Modifier
                        .size(14.dp)
                        .background(fondo, CircleShape)
                        .border(1.5.dp, color.copy(alpha = if (atras == 0) 1f else 0.7f), CircleShape),
                )
                Text(
                    inicial,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (atras == 0) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}
