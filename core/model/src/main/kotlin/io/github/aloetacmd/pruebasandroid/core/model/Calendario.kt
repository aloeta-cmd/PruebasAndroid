package io.github.aloetacmd.pruebasandroid.core.model

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters

/** Cálculos de fechas para el historial (puros, testeables). */
object Calendario {
    /**
     * Las últimas [cuantas] semanas (de lunes a domingo), la última es la semana de [hoy].
     * Los días que aún no han llegado se devuelven como null.
     */
    fun semanas(hoy: LocalDate, cuantas: Int): List<List<LocalDate?>> {
        val lunesActual = hoy.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        return (cuantas - 1 downTo 0).map { atras ->
            val lunes = lunesActual.minusWeeks(atras.toLong())
            (0L..6L).map { d -> lunes.plusDays(d).takeIf { !it.isAfter(hoy) } }
        }
    }

    /** Cuántos hábitos se cumplieron hoy, y cuántos hay en total. */
    fun resumen(habitos: List<Habito>, hoy: LocalDate): Pair<Int, Int> =
        habitos.count { it.cumplido(hoy) } to habitos.size

    /** Un mes en filas de lunes a domingo; los huecos de antes del día 1 y después del último son null. */
    fun mes(mes: YearMonth): List<List<LocalDate?>> {
        val huecos = mes.atDay(1).dayOfWeek.value - 1
        val dias = List<LocalDate?>(huecos) { null } + (1..mes.lengthOfMonth()).map { mes.atDay(it) }
        return dias.chunked(7).map { it + List(7 - it.size) { null } }
    }

    /**
     * Cómo se une cada día de una fila con sus vecinos para dibujar la racha como una banda continua.
     * null = ese día no se cumplió. Las bandas se cortan al final de la fila.
     */
    fun bandas(fila: List<LocalDate?>, cumplido: (LocalDate) -> Boolean): List<Banda?> {
        val hecho = fila.map { it != null && cumplido(it) }
        return hecho.mapIndexed { i, si ->
            if (si) Banda(unidaAntes = hecho.getOrElse(i - 1) { false }, unidaDespues = hecho.getOrElse(i + 1) { false }) else null
        }
    }
}

/** Un día cumplido dentro de una banda: ¿sigue hacia la izquierda?, ¿y hacia la derecha? */
data class Banda(val unidaAntes: Boolean, val unidaDespues: Boolean)
