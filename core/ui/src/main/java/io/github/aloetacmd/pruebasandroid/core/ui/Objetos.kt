package io.github.aloetacmd.pruebasandroid.core.ui

import androidx.annotation.DrawableRes

/*
 * Los «objetos»: el set de iconos propio, con acabado de vinilo como el pingüino.
 * Cada hábito sigue guardando un emoji (así las copias de seguridad antiguas valen y no hay que migrar
 * nada); aquí se traduce a su objeto. Un emoji que no esté en la lista se muestra tal cual.
 */

private val Objetos: Map<String, Int> = mapOf(
    "💧" to R.drawable.objeto_gota,
    "📚" to R.drawable.objeto_libro,
    "🏃" to R.drawable.objeto_zapatilla,
    "🧘" to R.drawable.objeto_piedras,
    "🥗" to R.drawable.objeto_ensalada,
    "😴" to R.drawable.objeto_cama,
    "💪" to R.drawable.objeto_pesa,
    "🚶" to R.drawable.objeto_caminata,
    "🎸" to R.drawable.objeto_musica,
    "✍️" to R.drawable.objeto_pluma,
    "🧹" to R.drawable.objeto_escoba,
    "💊" to R.drawable.objeto_pastilla,
    "🌱" to R.drawable.objeto_brote,
    "🚭" to R.drawable.objeto_sin_humo,
    "📵" to R.drawable.objeto_luna,
    "✅" to R.drawable.objeto_banderin,
    "🍎" to R.drawable.objeto_manzana,
    "🦷" to R.drawable.objeto_muela,
    "🧴" to R.drawable.objeto_crema,
    "🎨" to R.drawable.objeto_paleta,
    "🧠" to R.drawable.objeto_cerebro,
    "🙏" to R.drawable.objeto_manos,
    "📝" to R.drawable.objeto_libreta,
    "🌞" to R.drawable.objeto_sol,
    // Solo en las insignias
    "🔥" to R.drawable.objeto_llama,
    "📅" to R.drawable.objeto_calendario,
    "🏔️" to R.drawable.objeto_montana,
    "👑" to R.drawable.objeto_corona,
    "⭐" to R.drawable.objeto_estrella,
    "🌟" to R.drawable.objeto_estrellas,
    "🎯" to R.drawable.objeto_diana,
    "🏅" to R.drawable.objeto_trofeo,
    "🧩" to R.drawable.objeto_puzle,
    "💯" to R.drawable.objeto_huellas,
)

/** El dibujo de un emoji, o null si no hay (también lo usan los widgets). */
@DrawableRes
fun objetoDe(emoji: String): Int? = Objetos[emoji]
