package io.github.aloetacmd.pruebasandroid.feature.habitos

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.ui.BotonMarcar
import io.github.aloetacmd.pruebasandroid.core.ui.ClavesCompartidas
import io.github.aloetacmd.pruebasandroid.core.ui.IconoHabito
import io.github.aloetacmd.pruebasandroid.core.ui.R
import io.github.aloetacmd.pruebasandroid.core.ui.TarjetaVolumen
import io.github.aloetacmd.pruebasandroid.core.ui.Vibraciones
import io.github.aloetacmd.pruebasandroid.core.ui.compartido
import io.github.aloetacmd.pruebasandroid.core.ui.tonosHabito
import io.github.aloetacmd.pruebasandroid.core.ui.vibracion
import java.time.LocalDate

/** Tarjeta grande de un hábito en «Hoy»: icono, nombre, cómo va y el botón para marcarlo. */
@Composable
fun TarjetaHabito(
    habito: Habito,
    hoy: LocalDate,
    onSumar: () -> Unit,
    onRestar: () -> Unit,
    onAbrir: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val cuenta = habito.cuenta(hoy)
    val cumplido = habito.cumplido(hoy)
    val racha = habito.rachaActual(hoy)
    val vibracion = vibracion()
    val esquema = MaterialTheme.colorScheme

    TarjetaVolumen(onClick = onAbrir, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(start = 14.dp, end = 12.dp, top = 14.dp, bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            // "compartido" = este icono vuela hasta la cabecera al abrir el detalle.
            IconoHabito(
                emoji = habito.emoji,
                color = habito.color,
                cumplido = cumplido,
                modifier = Modifier.compartido(ClavesCompartidas.icono(habito.id)),
            )
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    habito.nombre,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (cumplido) esquema.onSurfaceVariant else esquema.onSurface,
                    textDecoration = if (cumplido) TextDecoration.LineThrough else null,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.compartido(ClavesCompartidas.nombre(habito.id)),
                )
                Text(
                    (if (racha > 0) "🔥 " + pluralStringResource(R.plurals.dias, racha, racha) + " · " else "") +
                        textoDelDia(habito, cuenta, cumplido),
                    style = MaterialTheme.typography.bodyMedium,
                    color = esquema.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            BotonMarcar(
                progreso = habito.progreso(hoy),
                cumplido = cumplido,
                contador = habito.meta > 1,
                tonos = tonosHabito(habito.color),
                descripcion = stringResource(if (cumplido) R.string.desmarcar else R.string.sumar_uno),
                onClick = {
                    if (cumplido) {
                        Vibraciones.desmarcar(vibracion)
                        onRestar() // cumplido, el botón funciona como una casilla: otro toque lo quita
                    } else {
                        // Un toque normal en cada +1; uno más firme justo al llegar a la meta.
                        if (cuenta + 1 == habito.meta) Vibraciones.cumplir(vibracion) else Vibraciones.sumar(vibracion)
                        onSumar()
                    }
                },
                descripcionMantener = stringResource(R.string.restar_uno),
                onMantener = if (cuenta > 0) { { Vibraciones.restar(vibracion); onRestar() } } else null,
            )
        }
    }
}

@Composable
private fun textoDelDia(habito: Habito, cuenta: Int, cumplido: Boolean): String = when {
    habito.meta == 1 -> stringResource(if (cumplido) R.string.hecho_hoy else R.string.pendiente_hoy)
    else -> stringResource(R.string.cuenta_hoy, cuenta, habito.meta)
}
