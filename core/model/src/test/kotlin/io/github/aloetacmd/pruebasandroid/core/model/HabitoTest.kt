package io.github.aloetacmd.pruebasandroid.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class HabitoTest {
    private val hoy = LocalDate.of(2026, 12, 13)
    private val agua = Habito(id = 1, nombre = "Agua", meta = 3)

    /** Hábito con la meta cumplida en los días indicados (días hacia atrás desde hoy). */
    private fun cumplidoHaceDias(vararg atras: Int, meta: Int = 1): Habito {
        var h = Habito(id = 1, nombre = "Leer", meta = meta)
        for (n in atras) h = h.sumar(hoy.minusDays(n.toLong()), meta)
        return h
    }

    @Test
    fun sumarYRestarCuentaPorDia() {
        val h = agua.sumar(hoy).sumar(hoy).sumar(hoy.minusDays(1))
        assertEquals(2, h.cuenta(hoy))
        assertEquals(1, h.cuenta(hoy.minusDays(1)))
        assertEquals(1, h.sumar(hoy, -1).cuenta(hoy))
    }

    @Test
    fun nuncaBajaDeCeroYNoGuardaCeros() {
        val h = agua.sumar(hoy).sumar(hoy, -5)
        assertEquals(0, h.cuenta(hoy))
        assertTrue("un día a 0 no debe guardarse", h.registros.isEmpty())
    }

    @Test
    fun cumplidoSoloAlLlegarALaMeta() {
        assertFalse(agua.sumar(hoy, 2).cumplido(hoy))
        assertTrue(agua.sumar(hoy, 3).cumplido(hoy))
        assertTrue("pasarse también cuenta", agua.sumar(hoy, 5).cumplido(hoy))
    }

    @Test
    fun progresoEntreCeroYUno() {
        assertEquals(0f, agua.progreso(hoy), 0.001f)
        assertEquals(2f / 3, agua.sumar(hoy, 2).progreso(hoy), 0.001f)
        assertEquals(1f, agua.sumar(hoy, 10).progreso(hoy), 0.001f)
    }

    @Test
    fun rachaCuentaDiasSeguidosHastaHoy() {
        assertEquals(3, cumplidoHaceDias(0, 1, 2).rachaActual(hoy))
        assertEquals("un hueco corta la racha", 1, cumplidoHaceDias(0, 2, 3).rachaActual(hoy))
    }

    @Test
    fun rachaSigueVivaSiHoyAunNoSeHizo() {
        assertEquals(2, cumplidoHaceDias(1, 2).rachaActual(hoy))
        assertEquals("si ayer tampoco, se perdió", 0, cumplidoHaceDias(2, 3).rachaActual(hoy))
    }

    @Test
    fun rachaIgnoraDiasEmpezadosSinLlegarALaMeta() {
        val h = cumplidoHaceDias(1, 2, meta = 3).sumar(hoy, 1)
        assertEquals(2, h.rachaActual(hoy))
    }

    @Test
    fun mejorRachaBuscaEnTodaLaHistoria() {
        val h = cumplidoHaceDias(0, 1, 10, 11, 12, 13, 20)
        assertEquals(4, h.mejorRacha())
        assertEquals(0, Habito(id = 1, nombre = "Nada").mejorRacha())
    }

    @Test
    fun mejorRachaCruzaCambiosDeMesYAnio() {
        var h = Habito(id = 1, nombre = "Leer")
        for (dia in listOf("2025-12-30", "2025-12-31", "2026-01-01", "2026-01-02")) {
            h = h.sumar(LocalDate.parse(dia))
        }
        assertEquals(4, h.mejorRacha())
    }

    @Test
    fun constanciaYTotales() {
        val h = cumplidoHaceDias(0, 1, 2, 3, 4, 5, 6, 10)
        assertEquals(1f, h.constancia(hoy, 7), 0.001f)
        assertEquals(8f / 14, h.constancia(hoy, 14), 0.001f)
        assertEquals(8, h.totalVeces())
    }

    @Test(expected = IllegalArgumentException::class)
    fun metaDebeSerPositiva() {
        Habito(id = 1, nombre = "Mal", meta = 0)
    }
}
