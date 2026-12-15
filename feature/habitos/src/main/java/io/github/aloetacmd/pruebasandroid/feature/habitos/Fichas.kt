package io.github.aloetacmd.pruebasandroid.feature.habitos

import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.ui.BotonMarcar
import io.github.aloetacmd.pruebasandroid.core.ui.ClavesCompartidas
import io.github.aloetacmd.pruebasandroid.core.ui.ConLlama
import io.github.aloetacmd.pruebasandroid.core.ui.Dibujo
import io.github.aloetacmd.pruebasandroid.core.ui.IconoHabito
import io.github.aloetacmd.pruebasandroid.core.ui.R
import io.github.aloetacmd.pruebasandroid.core.ui.TarjetaVolumen
import io.github.aloetacmd.pruebasandroid.core.ui.Vibraciones
import io.github.aloetacmd.pruebasandroid.core.ui.coloresRuta
import io.github.aloetacmd.pruebasandroid.core.ui.compartido
import io.github.aloetacmd.pruebasandroid.core.ui.tonosHabito
import io.github.aloetacmd.pruebasandroid.core.ui.vibracion
import java.time.LocalDate

/*
 * Tres tamaños para tres importancias:
 * - TarjetaSiguiente: el hábito que toca ahora. Única con color fuerte y volumen.
 * - FichaPendiente: los demás que faltan, en dos columnas.
 * - FichaHecha: lo ya recorrido, en pequeño y teñido del color del hábito.
 */

/** Qué hace el botón de marcar: suma; si ya está cumplido, lo quita. Cada caso vibra distinto. */
private fun alMarcar(habito: Habito, hoy: LocalDate, vibracion: HapticFeedback, onSumar: () -> Unit, onRestar: () -> Unit): () -> Unit = {
    if (habito.cumplido(hoy)) {
        Vibraciones.desmarcar(vibracion)
        onRestar()
    } else {
        // Un toque normal en cada +1; uno más firme justo al llegar a la meta.
        if (habito.cuenta(hoy) + 1 == habito.meta) Vibraciones.cumplir(vibracion) else Vibraciones.sumar(vibracion)
        onSumar()
    }
}

/** Mantener pulsado resta uno, para corregir un toque de más. */
private fun alMantener(habito: Habito, hoy: LocalDate, vibracion: HapticFeedback, onRestar: () -> Unit): (() -> Unit)? =
    if (habito.cuenta(hoy) > 0) { { Vibraciones.restar(vibracion); onRestar() } } else null

@Composable
fun TarjetaSiguiente(
    habito: Habito,
    hoy: LocalDate,
    onSumar: () -> Unit,
    onRestar: () -> Unit,
    onAbrir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colores = coloresRuta()
    val tinta = colores.sobreSol
    val cumplido = habito.cumplido(hoy)
    val vibracion = vibracion()
    TarjetaVolumen(modifier.fillMaxWidth(), forma = RoundedCornerShape(32.dp), fondo = colores.sol, onClick = onAbrir) {
        Box {
            IconoHabito(
                emoji = habito.emoji,
                cumplido = cumplido,
                tamano = 128.dp,
                modifier = Modifier.align(Alignment.CenterEnd).offset(x = (-12).dp).compartido(ClavesCompartidas.icono(habito.id)),
            )
            Column(Modifier.fillMaxWidth().padding(start = 24.dp, end = 152.dp, top = 20.dp, bottom = 20.dp)) {
                Text(stringResource(R.string.siguiente_parada), style = MaterialTheme.typography.labelLarge, color = tinta)
                Text(
                    habito.nombre,
                    style = MaterialTheme.typography.headlineMedium,
                    color = tinta,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.compartido(ClavesCompartidas.nombre(habito.id)),
                )
                Spacer(Modifier.height(4.dp))
                Situacion(habito, hoy, MaterialTheme.typography.bodyLarge, tinta)
                if (habito.meta in 2..10) {
                    Spacer(Modifier.height(8.dp))
                    Piezas(habito.cuenta(hoy), habito.meta, tinta)
                }
                Spacer(Modifier.height(16.dp))
                BotonSiguiente(habito, hoy, alMarcar(habito, hoy, vibracion, onSumar, onRestar), alMantener(habito, hoy, vibracion, onRestar))
            }
        }
    }
}

/** La meta contada por piezas: 6 de 8 vasos = 6 piezas llenas. */
@Composable
private fun Piezas(cuenta: Int, meta: Int, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        repeat(meta) { i ->
            val lleno by animateFloatAsState(if (i < cuenta) 1f else 0.2f, label = "pieza")
            Box(Modifier.weight(1f).height(8.dp).background(color.copy(alpha = lleno), CircleShape))
        }
    }
}

@Composable
private fun BotonSiguiente(habito: Habito, hoy: LocalDate, onClick: () -> Unit, onMantener: (() -> Unit)?) {
    val colores = coloresRuta()
    val cumplido = habito.cumplido(hoy)
    val interaccion = remember { MutableInteractionSource() }
    val pulsado by interaccion.collectIsPressedAsState()
    val escala by animateFloatAsState(if (pulsado) 0.93f else 1f, spring(0.45f, Spring.StiffnessMedium), label = "pulsar")
    val descripcion = stringResource(if (cumplido) R.string.desmarcar else R.string.sumar_uno)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .graphicsLayer { scaleX = escala; scaleY = escala }
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(colores.sobreSol)
            .combinedClickable(
                interactionSource = interaccion,
                indication = null,
                role = Role.Button,
                onLongClickLabel = stringResource(R.string.restar_uno),
                onLongClick = onMantener,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) { contentDescription = descripcion }
            .padding(start = 16.dp, end = 20.dp),
    ) {
        Icon(if (habito.meta > 1 && !cumplido) Icons.Default.Add else Icons.Default.Check, null, tint = colores.sol, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            stringResource(if (cumplido) R.string.hecho_hoy else if (habito.meta > 1) R.string.sumar_uno else R.string.marcar),
            style = MaterialTheme.typography.titleMedium,
            color = colores.sol,
            maxLines = 1,
        )
    }
}

/** Día completo: en lugar de la siguiente parada, la invitación a mirar los logros. */
@Composable
fun TarjetaCumbre(onLogros: () -> Unit, modifier: Modifier = Modifier) {
    val colores = coloresRuta()
    TarjetaVolumen(modifier.fillMaxWidth(), forma = RoundedCornerShape(32.dp), fondo = colores.sol, onClick = onLogros) {
        Row(Modifier.padding(start = 24.dp, end = 16.dp, top = 16.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.todo_hecho_hoy), style = MaterialTheme.typography.headlineSmall, color = colores.sobreSol)
                Text(stringResource(R.string.ver_logros), style = MaterialTheme.typography.titleMedium, color = colores.sobreSol)
            }
            Dibujo("🏅", 80.dp)
        }
    }
}

@Composable
fun FichaPendiente(
    habito: Habito,
    hoy: LocalDate,
    onSumar: () -> Unit,
    onRestar: () -> Unit,
    onAbrir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cumplido = habito.cumplido(hoy) // lo está un instante, mientras cae el sello
    val tonos = tonosHabito(habito.color)
    val vibracion = vibracion()
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(if (cumplido) tonos.fondo else MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable(onClick = onAbrir)
            .padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            IconoHabito(habito.emoji, cumplido, Modifier.compartido(ClavesCompartidas.icono(habito.id)), 56.dp)
            BotonMarcar(
                progreso = habito.progreso(hoy),
                cumplido = cumplido,
                contador = habito.meta > 1,
                tonos = tonos,
                descripcion = stringResource(if (cumplido) R.string.desmarcar else R.string.sumar_uno),
                onClick = alMarcar(habito, hoy, vibracion, onSumar, onRestar),
                descripcionMantener = stringResource(R.string.restar_uno),
                onMantener = alMantener(habito, hoy, vibracion, onRestar),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            habito.nombre,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.compartido(ClavesCompartidas.nombre(habito.id)),
        )
        Situacion(habito, hoy, MaterialTheme.typography.bodyMedium, MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun FichaHecha(habito: Habito, hoy: LocalDate, onRestar: () -> Unit, onAbrir: () -> Unit, modifier: Modifier = Modifier) {
    val tonos = tonosHabito(habito.color)
    val vibracion = vibracion()
    val hecho = stringResource(R.string.hecho_hoy)
    val desmarcar = stringResource(R.string.desmarcar)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(tonos.fondo)
            .clickable(onClick = onAbrir)
            .semantics { stateDescription = hecho }
            .padding(start = 12.dp, top = 4.dp, bottom = 4.dp),
    ) {
        IconoHabito(habito.emoji, true, Modifier.compartido(ClavesCompartidas.icono(habito.id)), 36.dp)
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                habito.nombre,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.compartido(ClavesCompartidas.nombre(habito.id)),
            )
            val racha = habito.rachaActual(hoy)
            Text(pluralStringResource(R.plurals.dias, racha, racha), style = MaterialTheme.typography.bodySmall, color = tonos.texto, maxLines = 1)
        }
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(48.dp, 64.dp)
                .clickable(role = Role.Button) { Vibraciones.desmarcar(vibracion); onRestar() }
                .semantics { contentDescription = desmarcar },
        ) {
            Icon(Icons.Default.Check, null, tint = tonos.texto, modifier = Modifier.size(24.dp))
        }
    }
}

/** "17 días" con su llama y, en los hábitos con contador, "6 de 8". Sin nada que contar: "Pendiente hoy". */
@Composable
private fun Situacion(habito: Habito, hoy: LocalDate, estilo: TextStyle, color: Color) {
    val racha = habito.rachaActual(hoy)
    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
        if (racha > 0) ConLlama(pluralStringResource(R.plurals.dias, racha, racha), estilo = estilo, color = color)
        when {
            habito.meta > 1 -> Text((if (racha > 0) "· " else "") + stringResource(R.string.cuenta_de_meta, habito.cuenta(hoy), habito.meta), style = estilo, color = color, maxLines = 1)
            racha == 0 -> Text(stringResource(R.string.pendiente_hoy), style = estilo, color = color, maxLines = 1)
        }
    }
}
