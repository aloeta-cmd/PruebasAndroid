package io.github.aloetacmd.pruebasandroid.core.model

import java.time.LocalDate
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RutaTest {
    private val hoy = LocalDate.of(2026, 12, 15)
    private val manana = LocalTime.of(9, 0)
    private val tarde = LocalTime.of(18, 0)
    private val noche = LocalTime.of(22, 0)

    private fun habito(id: Long, racha: Int, hechoHoy: Boolean = false): Habito {
        val h = (1L..racha).fold(Habito(id, "h$id")) { acc, atras -> acc.sumar(hoy.minusDays(atras)) }
        return if (hechoHoy) h.sumar(hoy) else h
    }

    private fun situacion(hora: LocalTime, vararg h: Habito) =
        Ruta.situacion(Mascota.hoy(h.toList(), hoy, hora), h.count { it.cumplido(hoy) })

    @Test fun `la siguiente parada es el primer pendiente en el orden del usuario`() {
        val lista = listOf(habito(1, 5, hechoHoy = true), habito(2, 1), habito(3, 30))
        assertEquals(2L, Ruta.siguiente(lista, hoy, manana)?.id)
    }

    @Test fun `por la tarde pasa delante la racha más larga en peligro`() {
        val lista = listOf(habito(1, 0), habito(2, 4), habito(3, 30))
        assertEquals(3L, Ruta.siguiente(lista, hoy, tarde)?.id)
    }

    @Test fun `con todo hecho no hay siguiente parada`() {
        assertNull(Ruta.siguiente(listOf(habito(1, 2, hechoHoy = true)), hoy, tarde))
    }

    @Test fun `la situación depende de la hora y del progreso`() {
        assertEquals(Situacion.SALIDA_MANANA, situacion(manana, habito(1, 1), habito(2, 1)))
        assertEquals(Situacion.SALIDA_NOCHE, situacion(noche, habito(1, 0), habito(2, 0)))
        assertEquals(Situacion.RUTA_MANANA, situacion(manana, habito(1, 1, true), habito(2, 0), habito(3, 0)))
        assertEquals(Situacion.RUTA_TARDE, situacion(tarde, habito(1, 1, true), habito(2, 0), habito(3, 0)))
        assertEquals(Situacion.ULTIMA, situacion(manana, habito(1, 1, true), habito(2, 0)))
        assertEquals(Situacion.CUMBRE, situacion(manana, habito(1, 1, true)))
        assertEquals(Situacion.PELIGRO, situacion(tarde, habito(1, 1, true), habito(2, 6)))
    }

    @Test fun `tras una pausa habla de niebla y, si es larga, del campamento`() {
        fun parado(dias: Long) = Habito(1, "h").sumar(hoy.minusDays(dias))
        assertEquals(Situacion.NIEBLA, situacion(manana, parado(2)))
        assertEquals(Situacion.CAMPAMENTO, situacion(manana, parado(8)))
    }

    @Test fun `la frase cambia al avanzar y al día siguiente, pero no sola`() {
        for (n in 2..5) {
            assertEquals(Ruta.variante(hoy, 1, n), Ruta.variante(hoy, 1, n))
            assertNotEquals(Ruta.variante(hoy, 1, n), Ruta.variante(hoy, 2, n))
            assertNotEquals(Ruta.variante(hoy, 1, n), Ruta.variante(hoy.plusDays(1), 1, n))
        }
    }

    @Test fun `el perfil de la semana termina hoy`() {
        val perfil = Tablero.perfilSemana(listOf(habito(1, 1, hechoHoy = true), habito(2, 1)), hoy)
        assertEquals(listOf(0f, 0f, 0f, 0f, 0f, 1f, 0.5f), perfil)
    }
}
