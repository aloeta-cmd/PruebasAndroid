package io.github.aloetacmd.pruebasandroid.core.ui

import android.animation.ValueAnimator
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import io.github.aloetacmd.pruebasandroid.core.model.Animo

/*
 * El pingüino explorador. Está modelado en Blender; aquí solo hay imágenes WebP ya dibujadas.
 * Para regenerarlas: python3 herramientas/mascota.py <carpeta de la mascota>
 */

/** La imagen fija de cada ánimo (también la usan los widgets, que no pueden animar). */
@DrawableRes
fun poseDe(animo: Animo): Int = when (animo) {
    Animo.SALUDA -> R.drawable.mascota_saluda
    Animo.PIENSA -> R.drawable.mascota_piensa
    Animo.CELEBRA -> R.drawable.mascota_celebra
    Animo.SE_ANIMA -> R.drawable.mascota_se_anima
    Animo.SE_PREOCUPA -> R.drawable.mascota_se_preocupa
    Animo.ABRAZA_LLAMA -> R.drawable.mascota_abraza_llama
    Animo.DUERME -> R.drawable.mascota_duerme
    Animo.TRISTE -> R.drawable.mascota_triste
}

/**
 * El pingüino con el ánimo indicado, animado (ver [Clips]). Con las animaciones del sistema quitadas, o
 * antes de Android 9, es la pose fija. Cambiar [pulso] repite el gesto aunque el ánimo sea el mismo
 * (cada hábito marcado), y con [entrar] llega de un salto la primera vez que se ve.
 * Es decorativo: lo que "dice" va en texto a su lado, así que los lectores de pantalla lo saltan.
 */
@Composable
fun Pinguino(animo: Animo, modifier: Modifier = Modifier, pulso: Int = 0, entrar: Boolean = false) {
    // "Quitar animaciones" en los ajustes de accesibilidad → siempre la pose fija.
    val animar = remember { Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && ValueAnimator.areAnimatorsEnabled() }
    // Guardado: al volver de otra pantalla (o girar el teléfono) ya no repite la entrada.
    var entro by rememberSaveable { mutableStateOf(!entrar) }
    AnimatedContent(
        targetState = animo to pulso,
        transitionSpec = {
            if (animar) {
                // Los clips ya traen el movimiento: basta un fundido corto.
                fadeIn(tween(140)) togetherWith fadeOut(tween(200))
            } else {
                (fadeIn() + scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), 0.88f, TransformOrigin(0.5f, 0.95f)))
                    .togetherWith(fadeOut())
            }
        },
        label = "pinguino",
        modifier = modifier.clearAndSetSemantics { },
    ) { (a, _) ->
        if (animar && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val guion = remember { if (entro) guionDe(a) else listOf(Paso(R.raw.clip_aparece)) + guionDe(a) }
            LaunchedEffect(Unit) { entro = true }
            Clips(guion, poseDe(a), Modifier.fillMaxSize())
        } else {
            Image(painterResource(poseDe(a)), contentDescription = null, modifier = Modifier.fillMaxSize())
        }
    }
}
