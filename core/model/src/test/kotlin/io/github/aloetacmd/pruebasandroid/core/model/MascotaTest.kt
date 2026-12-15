package io.github.aloetacmd.pruebasandroid.core.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class MascotaTest {
    private val hoy = LocalDate.of(2026, 12, 14)
    private val manana = LocalTime.of(9, 0)
    private val tarde = LocalTime.of(18, 0)

    /** Hábito cumplido hace tantos días como se indique (0 = hoy). */
    private fun habito(id: Long, vararg atras: Long, meta: Int = 1) =
        Habito(id, "h$id", meta = meta, registros = atras.associate { hoy.minusDays(it).toString() to meta })

    private fun animo(hora: LocalTime, vararg h: Habito, recien: Boolean = false) = Mascota.hoy(h.toList(), hoy, hora, recien).animo

    @Test fun `saluda sin hábitos, sin historia y por la mañana con la racha viva`() {
        assertEquals(Animo.SALUDA, animo(manana))
        assertEquals(Animo.SALUDA, animo(tarde, habito(1)))
        assertEquals(Animo.SALUDA, animo(manana, habito(1, 1, 2, 3)))
    }

    @Test fun `se anima al marcar y mientras el día avanza`() {
        assertEquals(Animo.SE_ANIMA, animo(manana, habito(1, 0), habito(2)))
        // Un +1 que todavía no cumple la meta también anima, aunque otra racha peligre.
        assertEquals(Animo.SE_ANIMA, animo(tarde, habito(1), habito(2, 1, 2, 3), recien = true))
    }

    @Test fun `celebra solo con todo hecho`() {
        assertEquals(Animo.CELEBRA, animo(tarde, habito(1, 0), habito(2, 0, 1), recien = true))
    }

    @Test fun `se preocupa por la tarde por la racha más larga pendiente`() {
        val c = Mascota.hoy(listOf(habito(1, 0), habito(2, 1, 2), habito(3, 1, 2, 3, 4)), hoy, tarde)
        assertEquals(Animo.SE_PREOCUPA, c.animo)
        assertEquals(3L, c.habito?.id)
        assertEquals(4, c.racha)
        assertEquals(2, c.pendientes)
    }

    @Test fun `la hora de peligro empieza a las 17 en punto`() {
        assertEquals(Animo.SALUDA, animo(LocalTime.of(16, 59), habito(1, 1, 2)))
        assertEquals(Animo.SE_PREOCUPA, animo(LocalTime.of(17, 0), habito(1, 1, 2)))
    }

    @Test fun `una racha de un día no preocupa si hoy ya se hizo algo`() {
        assertEquals(Animo.SE_ANIMA, animo(tarde, habito(1, 0), habito(2, 1)))
    }

    @Test fun `triste si la racha se acaba de romper y dormido tras varios días`() {
        assertEquals(Animo.TRISTE, animo(manana, habito(1, 2, 3, 4)))
        assertEquals(Animo.TRISTE, animo(tarde, habito(1, 3)))
        assertEquals(Animo.DUERME, animo(manana, habito(1, 4, 5)))
    }

    @Test fun `el ánimo de la racha es el del hábito elegido`() {
        val viva = habito(1, 0, 1)
        val rota = habito(2, 2)
        assertEquals(Animo.ABRAZA_LLAMA, Mascota.deRacha(listOf(viva, rota), hoy, tarde))
        assertEquals(Animo.TRISTE, Mascota.deRacha(listOf(rota), hoy, tarde))
        assertEquals(Animo.SE_PREOCUPA, Mascota.deRacha(listOf(habito(3, 1)), hoy, tarde))
        assertEquals(Animo.ABRAZA_LLAMA, Mascota.deRacha(listOf(habito(3, 1)), hoy, manana))
    }

    @Test fun `los registros futuros no cuentan`() {
        val h = Habito(1, "x", registros = mapOf(hoy.plusDays(1).toString() to 1))
        assertEquals(Animo.SALUDA, Mascota.deRacha(listOf(h), hoy, manana))
    }

    @Test fun `momentos del día`() {
        assertEquals(Momento.NOCHE, Mascota.momento(LocalTime.of(4, 59)))
        assertEquals(Momento.MANANA, Mascota.momento(LocalTime.of(5, 0)))
        assertEquals(Momento.TARDE, Mascota.momento(LocalTime.NOON))
        assertEquals(Momento.NOCHE, Mascota.momento(LocalTime.of(20, 0)))
    }
}
