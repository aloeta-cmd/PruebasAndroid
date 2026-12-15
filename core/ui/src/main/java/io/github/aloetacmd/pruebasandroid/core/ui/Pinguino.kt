package io.github.aloetacmd.pruebasandroid.core.ui

import android.animation.ValueAnimator
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.aloetacmd.pruebasandroid.core.model.Animo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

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

private const val MS_FOTOGRAMA = 83L // 24 fotogramas en 2 s
private const val VUELTAS = 2
private const val MS_DESCANSO = 4_000L

/**
 * El pingüino con el ánimo indicado. Saludar y celebrar tienen animación; el resto son poses fijas.
 * Es decorativo: lo que "dice" va en texto a su lado, así que los lectores de pantalla lo saltan.
 */
@Composable
fun Pinguino(animo: Animo, modifier: Modifier = Modifier) {
    AnimatedContent(
        targetState = animo,
        transitionSpec = {
            (fadeIn() + scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMediumLow), 0.88f, TransformOrigin(0.5f, 0.95f)))
                .togetherWith(fadeOut())
        },
        label = "pinguino",
        modifier = modifier.clearAndSetSemantics { },
    ) { a ->
        // "Quitar animaciones" en los ajustes de accesibilidad → siempre la pose fija.
        val animar = remember { ValueAnimator.areAnimatorsEnabled() }
        val fotogramas = when (a) {
            Animo.SALUDA -> FotogramasSaludo
            Animo.CELEBRA -> FotogramasCelebracion
            else -> null
        }
        Box {
            if (fotogramas != null && animar) {
                Animacion(fotogramas)
            } else {
                Image(painterResource(poseDe(a)), contentDescription = null, modifier = Modifier.fillMaxSize())
            }
        }
    }
}

/**
 * Reproductor de fotogramas ligero: en memoria solo hay dos imágenes (la que se ve y la siguiente),
 * que se van reciclando. Con las 24 cargadas a la vez serían unos 18 MB. Hace [VUELTAS] vueltas,
 * descansa y repite; se para del todo si la app no está delante, para no gastar batería.
 */
@Composable
private fun Animacion(fotogramas: IntArray) {
    val recursos = LocalResources.current
    val ciclo = LocalLifecycleOwner.current
    val imagen by produceState<ImageBitmap?>(null, fotogramas, recursos, ciclo) {
        val reciclables = arrayOfNulls<Bitmap>(2)
        var turno = 0
        suspend fun mostrar(id: Int) {
            val bmp = withContext(Dispatchers.Default) { decodificar(recursos, id, reciclables[turno]) } ?: return
            reciclables[turno] = bmp
            turno = 1 - turno
            value = bmp.asImageBitmap() // envoltorio nuevo cada vez: así Compose sabe que cambió
        }
        ciclo.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                repeat(VUELTAS) {
                    for (id in fotogramas) {
                        mostrar(id)
                        delay(MS_FOTOGRAMA)
                    }
                }
                mostrar(fotogramas.first())
                delay(MS_DESCANSO)
            }
        }
    }
    val actual = imagen
    if (actual == null) {
        Image(painterResource(fotogramas.first()), contentDescription = null, modifier = Modifier.fillMaxSize())
    } else {
        Image(actual, contentDescription = null, modifier = Modifier.fillMaxSize())
    }
}

private fun decodificar(recursos: Resources, id: Int, reciclar: Bitmap?): Bitmap? =
    BitmapFactory.decodeResource(recursos, id, BitmapFactory.Options().apply {
        inMutable = true
        inBitmap = reciclar
    })
