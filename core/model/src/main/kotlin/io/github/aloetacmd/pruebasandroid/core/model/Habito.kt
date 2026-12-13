package io.github.aloetacmd.pruebasandroid.core.model

import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.LocalTime

/**
 * Un hábito que se quiere repetir cada día (p. ej. "Beber agua", 8 veces).
 * Lógica pura, sin Android, para poder probarla con tests unitarios.
 *
 * @property meta cuántas veces al día hay que hacerlo para "cumplir" ese día.
 * @property registros veces hechas por día, con la fecha en formato ISO ("2026-12-13").
 *   Los días con 0 no se guardan.
 * @property recordatorio hora del aviso diario ("20:00"), o null si no tiene.
 */
@Serializable
data class Habito(
    val id: Long,
    val nombre: String,
    val emoji: String = "✅",
    val color: Int = 0,
    val meta: Int = 1,
    val registros: Map<String, Int> = emptyMap(),
    val recordatorio: String? = null,
) {
    init {
        require(meta >= 1) { "La meta debe ser al menos 1" }
    }

    /** La hora del recordatorio, o null si no tiene (o si el texto guardado no es una hora válida). */
    fun horaRecordatorio(): LocalTime? = recordatorio?.let { runCatching { LocalTime.parse(it) }.getOrNull() }

    fun cuenta(dia: LocalDate): Int = registros[dia.toString()] ?: 0

    fun cumplido(dia: LocalDate): Boolean = cuenta(dia) >= meta

    /** Progreso del día entre 0 y 1 (para la barra o el anillo). */
    fun progreso(dia: LocalDate): Float = (cuenta(dia).toFloat() / meta).coerceIn(0f, 1f)

    /** Suma (o resta, con delta negativo) veces a un día. Nunca baja de cero. */
    fun sumar(dia: LocalDate, delta: Int = 1): Habito {
        val nuevo = (cuenta(dia) + delta).coerceAtLeast(0)
        val clave = dia.toString()
        return copy(registros = if (nuevo == 0) registros - clave else registros + (clave to nuevo))
    }

    /**
     * Días seguidos cumpliendo la meta, terminando hoy.
     * Si hoy todavía no se cumplió, la racha de ayer sigue "viva" (el día no ha terminado).
     */
    fun rachaActual(hoy: LocalDate): Int {
        var dia = if (cumplido(hoy)) hoy else hoy.minusDays(1)
        var racha = 0
        while (cumplido(dia)) {
            racha++
            dia = dia.minusDays(1)
        }
        return racha
    }

    /** La racha más larga de toda la historia. */
    fun mejorRacha(): Int {
        val dias = diasCumplidos().sorted()
        var mejor = 0
        var actual = 0
        var anterior: LocalDate? = null
        for (dia in dias) {
            actual = if (anterior != null && anterior.plusDays(1) == dia) actual + 1 else 1
            mejor = maxOf(mejor, actual)
            anterior = dia
        }
        return mejor
    }

    /** Todos los días en los que se cumplió la meta. */
    fun diasCumplidos(): List<LocalDate> =
        registros.filterValues { it >= meta }.keys.map(LocalDate::parse)

    /** Total de veces registradas en toda la historia. */
    fun totalVeces(): Int = registros.values.sum()

    /** Porcentaje (0..1) de días cumplidos en los últimos [dias] días, incluido hoy. */
    fun constancia(hoy: LocalDate, dias: Int): Float {
        val cumplidos = (0 until dias).count { cumplido(hoy.minusDays(it.toLong())) }
        return cumplidos.toFloat() / dias
    }
}
