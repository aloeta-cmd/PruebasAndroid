package io.github.aloetacmd.pruebasandroid.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class CalendarioTest {
    private val domingo = LocalDate.of(2026, 12, 13)
    private val miercoles = LocalDate.of(2026, 12, 9)

    @Test
    fun cadaSemanaEmpiezaEnLunesYTieneSieteDias() {
        val semanas = Calendario.semanas(domingo, 4)
        assertEquals(4, semanas.size)
        semanas.forEach { semana ->
            assertEquals(7, semana.size)
            assertEquals(DayOfWeek.MONDAY, semana.first()!!.dayOfWeek)
        }
    }

    @Test
    fun laUltimaSemanaContieneHoy() {
        val ultima = Calendario.semanas(domingo, 3).last()
        assertEquals(domingo, ultima.last())
        assertEquals(LocalDate.of(2026, 12, 7), ultima.first())
    }

    @Test
    fun losDiasFuturosSonNull() {
        val ultima = Calendario.semanas(miercoles, 2).last()
        assertEquals(miercoles, ultima[2])
        assertNull(ultima[3]) // jueves
        assertNull(ultima[6]) // domingo
    }

    @Test
    fun lasSemanasSonConsecutivas() {
        val semanas = Calendario.semanas(domingo, 5)
        for (i in 1 until semanas.size) {
            assertEquals(semanas[i - 1].first()!!.plusWeeks(1), semanas[i].first())
        }
    }

    @Test
    fun resumenCuentaLosCumplidosDeHoy() {
        val hecho = Habito(id = 1, nombre = "A").sumar(domingo)
        val aMedias = Habito(id = 2, nombre = "B", meta = 3).sumar(domingo)
        val nada = Habito(id = 3, nombre = "C")
        assertEquals(1 to 3, Calendario.resumen(listOf(hecho, aMedias, nada), domingo))
        assertEquals(0 to 0, Calendario.resumen(emptyList(), domingo))
    }

    @Test fun `el mes empieza en lunes y rellena los huecos`() {
        val dic = Calendario.mes(java.time.YearMonth.of(2026, 12)) // el 1 es martes
        assertEquals(5, dic.size)
        assertEquals(listOf(null, 1, 2, 3, 4, 5, 6), dic.first().map { it?.dayOfMonth })
        assertEquals(listOf(28, 29, 30, 31, null, null, null), dic.last().map { it?.dayOfMonth })
        assertEquals(4, Calendario.mes(java.time.YearMonth.of(2027, 2)).size) // febrero justo: 28 días desde un lunes
    }

    @Test fun `las bandas unen días seguidos dentro de la fila`() {
        val fila = Calendario.mes(java.time.YearMonth.of(2026, 12))[1] // 7 al 13
        val hechos = setOf(7, 9, 10, 11)
        val b = Calendario.bandas(fila) { it.dayOfMonth in hechos }
        assertEquals(Banda(false, false), b[0])
        assertEquals(null, b[1])
        assertEquals(Banda(false, true), b[2])
        assertEquals(Banda(true, true), b[3])
        assertEquals(Banda(true, false), b[4])
    }
}
