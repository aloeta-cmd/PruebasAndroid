package io.github.aloetacmd.pruebasandroid.core.ui

import android.content.res.Resources
import android.graphics.ImageDecoder
import android.graphics.drawable.Animatable2
import android.graphics.drawable.AnimatedImageDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.annotation.RequiresApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import io.github.aloetacmd.pruebasandroid.core.model.Animo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/*
 * Las animaciones del pingüino: WebP animados con transparencia (res/raw/clip_*.webp). Todas empiezan y
 * terminan en el mismo fotograma, así que se encadenan sin saltos: se espera a que acabe una para
 * poner la siguiente.
 */

/** Un clip y cuántas veces seguidas se ve ([SIN_FIN] = para siempre). */
internal class Paso(@param:RawRes val clip: Int, val veces: Int = 1)

internal const val SIN_FIN = Int.MAX_VALUE

/** Qué clips se ven, en orden, para cada ánimo. Los gestos cortos acaban en reposo (respira y parpadea). */
internal fun guionDe(animo: Animo): List<Paso> = when (animo) {
    Animo.SALUDA -> listOf(Paso(R.raw.clip_saluda), Paso(R.raw.clip_idle, SIN_FIN))
    Animo.SE_ANIMA -> listOf(Paso(R.raw.clip_se_anima), Paso(R.raw.clip_idle, SIN_FIN))
    Animo.CELEBRA -> listOf(Paso(R.raw.clip_celebra, 3), Paso(R.raw.clip_idle, SIN_FIN))
    Animo.PIENSA -> listOf(Paso(R.raw.clip_piensa, SIN_FIN))
    Animo.SE_PREOCUPA -> listOf(Paso(R.raw.clip_se_preocupa, SIN_FIN))
    Animo.ABRAZA_LLAMA -> listOf(Paso(R.raw.clip_abraza_llama, SIN_FIN))
    Animo.DUERME -> listOf(Paso(R.raw.clip_duerme, SIN_FIN))
    Animo.TRISTE -> listOf(Paso(R.raw.clip_triste, SIN_FIN))
}

/**
 * Reproduce [guion]. Android descodifica los fotogramas sobre la marcha (no están todos en memoria) y
 * solo mientras se dibujan: con la app detrás o la pantalla apagada no gasta. Si un teléfono no
 * pudiera leerlos, queda la pose [respaldo].
 */
@RequiresApi(Build.VERSION_CODES.P)
@Composable
internal fun Clips(guion: List<Paso>, @DrawableRes respaldo: Int, modifier: Modifier = Modifier) {
    val recursos = LocalResources.current
    val clips by produceState<Result<List<AnimatedImageDrawable>>?>(null, guion, recursos) {
        value = withContext(Dispatchers.Default) { runCatching { guion.map { abrir(recursos, it) } } }
    }
    val listos = clips ?: return Spacer(modifier) // unos milisegundos
    if (listos.isFailure) return Image(painterResource(respaldo), contentDescription = null, modifier = modifier)

    var paso by remember(listos) { mutableIntStateOf(0) }
    var fotograma by remember { mutableIntStateOf(0) }
    val clip = listos.getOrThrow()[paso]
    DisposableEffect(clip) {
        val reloj = Handler(Looper.getMainLooper())
        clip.callback = object : Drawable.Callback {
            override fun invalidateDrawable(who: Drawable) { fotograma++ }
            override fun scheduleDrawable(who: Drawable, what: Runnable, cuando: Long) { reloj.postAtTime(what, who, cuando) }
            override fun unscheduleDrawable(who: Drawable, what: Runnable) = reloj.removeCallbacks(what, who)
        }
        val alTerminar = object : Animatable2.AnimationCallback() {
            override fun onAnimationEnd(drawable: Drawable?) { if (paso < guion.lastIndex) paso++ }
        }
        clip.registerAnimationCallback(alTerminar)
        clip.start()
        onDispose {
            clip.unregisterAnimationCallback(alTerminar)
            clip.stop()
            clip.callback = null
            reloj.removeCallbacksAndMessages(clip)
        }
    }
    Spacer(
        modifier
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawBehind {
                fotograma // leerlo aquí hace que solo se repita el dibujo, sin recomponer
                encuadrar(clip)
                desvanecerSombra()
            },
    )
}

@RequiresApi(Build.VERSION_CODES.P)
private fun abrir(recursos: Resources, paso: Paso): AnimatedImageDrawable {
    val clip = ImageDecoder.decodeDrawable(ImageDecoder.createSource(recursos, paso.clip)) as AnimatedImageDrawable
    clip.repeatCount = if (paso.veces == SIN_FIN) AnimatedImageDrawable.REPEAT_INFINITE else paso.veces - 1
    return clip
}

/** El mismo cuadro con el que herramientas/mascota.py recorta las poses: así ocupan el mismo sitio. */
private fun DrawScope.encuadrar(clip: Drawable) {
    val lado = size.width / 0.97f
    val x = -0.03f * lado
    val y = -0.01f * lado
    clip.setBounds(x.toInt(), y.toInt(), (x + lado).toInt(), (y + lado).toInt())
    drawIntoCanvas { clip.draw(it.nativeCanvas) }
}

/** La sombra del suelo llega al borde de la imagen y se vería cortada: se desvanece hacia los lados. */
private fun DrawScope.desvanecerSombra() {
    val arriba = size.height * 0.62f
    drawRect(
        Brush.horizontalGradient(0.02f to Color.Transparent, 0.22f to Color.Black, 0.80f to Color.Black, 0.98f to Color.Transparent),
        topLeft = Offset(0f, arriba),
        size = Size(size.width, size.height - arriba),
        blendMode = BlendMode.DstIn,
    )
}
