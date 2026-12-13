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
}
