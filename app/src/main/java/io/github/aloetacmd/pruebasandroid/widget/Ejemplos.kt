package io.github.aloetacmd.pruebasandroid.widget

import io.github.aloetacmd.pruebasandroid.core.model.Habito
import java.time.LocalDate
import kotlin.random.Random

/**
 * Hábitos de ejemplo para la vista previa del selector de widgets (Android 15+ la genera a partir del
 * propio widget). Así el usuario ve cómo luce con datos, aunque todavía no tenga ninguno.
 * La semilla fija hace que la vista previa sea siempre la misma.
 */
object Ejemplos {
    fun habitos(hoy: LocalDate): List<Habito> {
        val azar = Random(42)
        fun historia(meta: Int, constancia: Float, rachaHoy: Int, hechoHoy: Int): Map<String, Int> {
            val m = mutableMapOf<String, Int>()
            for (atras in 1..150) {
                val dia = hoy.minusDays(atras.toLong())
                val n = if (atras <= rachaHoy || azar.nextFloat() < constancia) meta else azar.nextInt(0, meta + 1)
                if (n > 0) m[dia.toString()] = n
            }
            if (hechoHoy > 0) m[hoy.toString()] = hechoHoy
            return m
        }
        return listOf(
            Habito(1, "Beber agua", "💧", color = 1, meta = 8, registros = historia(8, 0.6f, 3, 6)),
            Habito(2, "Leer 20 páginas", "📚", color = 0, registros = historia(1, 0.7f, 12, 1)),
            Habito(3, "Meditar", "🧘", color = 2, registros = historia(1, 0.55f, 5, 1)),
            Habito(4, "Salir a correr", "🏃", color = 4, registros = historia(1, 0.4f, 0, 0)),
            Habito(5, "Hilo dental", "🦷", color = 6, registros = historia(1, 0.8f, 30, 1)),
            Habito(6, "Sin pantallas", "📵", color = 3, registros = historia(1, 0.35f, 1, 1)),
        )
    }
}
