package io.github.aloetacmd.pruebasandroid.core.model

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MercadoTest {
    private val ny = Mercado.NUEVA_YORK
    private fun utc(texto: String) = Instant.parse(texto)

    @Test fun enInviernoAbreALas1430UTC() {
        assertFalse(ny.abierto(utc("2026-12-15T14:29:59Z")))
        assertTrue(ny.abierto(utc("2026-12-15T14:30:00Z")))
        assertTrue(ny.abierto(utc("2026-12-15T20:59:59Z")))
        assertFalse(ny.abierto(utc("2026-12-15T21:00:00Z")))
    }

    @Test fun enVeranoAbreUnaHoraAntesEnUTC() {
        assertTrue(ny.abierto(utc("2026-07-15T13:30:00Z")))
        assertFalse(ny.abierto(utc("2026-07-15T20:00:00Z")))
    }

    @Test fun elCambioDeHoraSeNotaDeUnViernesAlLunes() {
        // 2026: empieza el domingo 8 de marzo y termina el domingo 1 de noviembre.
        assertFalse(ny.abierto(utc("2026-03-06T13:30:00Z")))
        assertTrue(ny.abierto(utc("2026-03-09T13:30:00Z")))
        assertTrue(ny.abierto(utc("2026-10-30T13:30:00Z")))
        assertFalse(ny.abierto(utc("2026-11-02T13:30:00Z")))
        assertTrue(ny.abierto(utc("2026-11-02T14:30:00Z")))
    }

    /** Calendario oficial: https://www.nyse.com/markets/hours-calendars (leído el 15-dic-2026). */
    @Test fun losFestivosCoincidenConElCalendarioOficial() {
        fun dias(anio: Int, vararg d: String) = d.map { LocalDate.parse("$anio-$it") }.toSet()
        assertEquals(dias(2026, "01-01", "01-19", "02-16", "04-03", "05-25", "06-19", "07-03", "09-07", "11-26", "12-25"), festivosNY(2026))
        assertEquals(dias(2027, "01-01", "01-18", "02-15", "03-26", "05-31", "06-18", "07-05", "09-06", "11-25", "12-24"), festivosNY(2027))
        // En 2028 no hay festivo de Año Nuevo: cae en sábado.
        assertEquals(dias(2028, "01-17", "02-21", "04-14", "05-29", "06-19", "07-04", "09-04", "11-23", "12-25"), festivosNY(2028))
    }

    @Test fun losCierresALaUnaCoincidenConElCalendarioOficial() {
        val cortos = (2026..2028).flatMap { anio ->
            generateSequence(LocalDate.of(anio, 1, 1)) { it.plusDays(1) }.takeWhile { it.year == anio }.filter { dia ->
                ny.abierto(dia.atTime(12, 59).atZone(ny.zona).toInstant()) && !ny.abierto(dia.atTime(13, 0).atZone(ny.zona).toInstant())
            }
        }
        assertEquals(listOf("2026-11-27", "2026-12-24", "2027-11-26", "2028-07-03", "2028-11-24"), cortos.map { it.toString() })
    }

    @Test fun finDeSemanaCerrado() {
        assertFalse(ny.abierto(utc("2026-12-12T16:00:00Z")))
        assertFalse(ny.abierto(utc("2026-12-13T16:00:00Z")))
    }

    @Test fun elUltimoCierreSaltaFestivosYFinesDeSemana() {
        // Lunes 28-dic antes de abrir → jueves 24 a las 13:00 (el viernes 25 fue Navidad).
        assertEquals(utc("2026-12-24T18:00:00Z"), ny.ultimoCierre(utc("2026-12-28T12:00:00Z")))
    }

    @Test fun trasElCierreSeConsultaUnaSolaVez() {
        val antesDelCierre = utc("2026-12-15T20:50:00Z")
        val despues = utc("2026-12-15T21:05:00Z")
        assertTrue(ny.tocaConsultar(despues, antesDelCierre))
        assertFalse(ny.tocaConsultar(utc("2026-12-15T21:20:00Z"), despues))
        assertFalse(ny.tocaConsultar(utc("2026-12-16T14:29:00Z"), despues))
        assertTrue(ny.tocaConsultar(utc("2026-12-16T14:30:00Z"), despues))
        assertTrue(ny.tocaConsultar(utc("2026-12-13T12:00:00Z"), null))
    }

    @Test fun conDatosRetrasadosTodoSeCorre() {
        val retraso = Duration.ofMinutes(20)
        val ayer = utc("2026-12-14T22:00:00Z")
        assertFalse(ny.tocaConsultar(utc("2026-12-15T14:40:00Z"), ayer, retraso))
        assertTrue(ny.tocaConsultar(utc("2026-12-15T14:50:00Z"), ayer, retraso))
        // A las 16:10 aún llegan datos de las 15:50; la del cierre es la de después de las 16:20.
        val diez = utc("2026-12-15T21:10:00Z")
        assertTrue(ny.tocaConsultar(diez, utc("2026-12-15T20:55:00Z"), retraso))
        assertTrue(ny.tocaConsultar(utc("2026-12-15T21:25:00Z"), diez, retraso))
        assertFalse(ny.tocaConsultar(utc("2026-12-15T21:40:00Z"), utc("2026-12-15T21:25:00Z"), retraso))
    }
}
