package io.github.aloetacmd.pruebasandroid.core.ui

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/*
 * Transiciones compartidas ("shared elements"): el icono de la tarjeta "vuela" hasta la cabecera
 * del detalle. Las pantallas viven en módulos distintos y no se conocen: :app abre el escenario
 * (SharedTransitionLayout) y lo pasa hacia abajo con un CompositionLocal. Cada pantalla solo marca
 * qué elemento comparte, con una clave común.
 */

@OptIn(ExperimentalSharedTransitionApi::class)
class EscenaCompartida(val transicion: SharedTransitionScope, val visibilidad: AnimatedVisibilityScope)

val LocalEscenaCompartida = compositionLocalOf<EscenaCompartida?> { null }

@Composable
fun ConEscenaCompartida(escena: EscenaCompartida, contenido: @Composable () -> Unit) =
    CompositionLocalProvider(LocalEscenaCompartida provides escena, content = contenido)

/** Claves comunes entre pantallas. */
object ClavesCompartidas {
    fun icono(id: Long) = "icono-$id"
    fun nombre(id: Long) = "nombre-$id"
}

/** Marca un elemento como compartido. Si no hay escena (previews, tests), no hace nada. */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.compartido(clave: String): Modifier {
    val escena = LocalEscenaCompartida.current ?: return this
    return with(escena.transicion) {
        this@compartido.sharedBounds(
            rememberSharedContentState(clave),
            animatedVisibilityScope = escena.visibilidad,
            // Por defecto se ESCALA el contenido durante el vuelo (el texto no se re-parte en líneas).
        )
    }
}

/**
 * Vibraciones con significado. Siempre las mismas para el mismo tipo de acción: así el tacto
 * "aprende" qué pasó sin mirar.
 */
object Vibraciones {
    fun sumar(h: HapticFeedback) = h.performHapticFeedback(HapticFeedbackType.SegmentTick)
    fun restar(h: HapticFeedback) = h.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
    fun cumplir(h: HapticFeedback) = h.performHapticFeedback(HapticFeedbackType.Confirm)
    fun desmarcar(h: HapticFeedback) = h.performHapticFeedback(HapticFeedbackType.ToggleOff)
    fun elegir(h: HapticFeedback) = h.performHapticFeedback(HapticFeedbackType.ContextClick)
}

@Composable
fun vibracion(): HapticFeedback = LocalHapticFeedback.current
