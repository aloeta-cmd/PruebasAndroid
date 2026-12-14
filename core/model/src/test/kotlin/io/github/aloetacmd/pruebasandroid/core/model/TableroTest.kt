package io.github.aloetacmd.pruebasandroid.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class TableroTest {

    private val hoy = LocalDate.of(2026, 12, 14) // lunes

    private fun habito(id: Long, meta: Int = 1, vararg dias: Pair<LocalDate, Int>) =
        Habito(id = id, nombre = "h$id", meta = meta, registros = dias.associate { (d, n) -> d.toString() to n })

    private fun dias(vararg atras: Long) = atras.map { hoy.minusDays(it) to 1 }.toTypedArray()

    @Test fun `nivel convierte fracciones en 0 a 4 y cualquier avance cuenta`() {
        assertEquals(0, Tablero.nivel(0f))
        assertEquals(1, Tablero.nivel(0.01f))
        assertEquals(1, Tablero.nivel(0.25f))
        assertEquals(2, Tablero.nivel(0.5f))
        assertEquals(3, Tablero.nivel(0.6f))
        assertEquals(4, Tablero.nivel(1f))
        assertEquals(4, Tablero.nivel(3f))
    }

    @Test fun `mapa de calor global usa la parte de hábitos cumplidos`() {
        val a = habito(1, 1, hoy to 1, hoy.minusDays(1) to 1)
        val b = habito(2, 1, hoy to 1)
        val mapa = Tablero.mapaCalor(listOf(a, b), hoy, semanas = 2)
        assertEquals(2, mapa.size)
        val semanaActual = mapa.last()
        assertEquals(4, semanaActual[0]) // lunes = hoy: 2 de 2
        assertNull(semanaActual[1]) // martes aún no llega
        assertEquals(2, mapa.first()[6]) // domingo anterior: 1 de 2
        assertEquals(0, mapa.first()[0])
    }

    @Test fun `mapa de calor de un hábito usa su progreso del día`() {
        val agua = habito(1, 8, hoy to 2, hoy.minusDays(1) to 8)
        val mapa = Tablero.mapaCalor(listOf(agua), hoy, semanas = 1 + 1, habitoId = 1)
        assertEquals(1, mapa.last()[0]) // 2/8 = 0.25
        assertEquals(4, mapa.first()[6]) // 8/8
    }

    @Test fun `racha global cuenta días con al menos un hábito y perdona hoy`() {
        val a = habito(1, 1, *dias(1, 2, 3))
        val b = habito(2, 1, *dias(4, 6))
        // hoy no hay nada: la racha de ayer sigue viva (1..4 = 4 días); el 5 rompe.
        assertEquals(4, Tablero.rachaGlobal(listOf(a, b), hoy))
        assertEquals(5, Tablero.rachaGlobal(listOf(a, b, habito(3, 1, *dias(0))), hoy))
        assertEquals(0, Tablero.rachaGlobal(emptyList(), hoy))
    }

    @Test fun `mejor racha global une los días de todos los hábitos`() {
        val a = habito(1, 1, *dias(10, 11))
        val b = habito(2, 1, *dias(12, 13, 20))
        assertEquals(4, Tablero.mejorRachaGlobal(listOf(a, b)))
        assertEquals(0, Tablero.mejorRachaGlobal(emptyList()))
    }

    @Test fun `racha de un hábito trae récord y los últimos 7 días`() {
        val a = habito(1, 1, *dias(0, 1, 2, 5))
        val r = Tablero.racha(listOf(a), hoy, habitoId = 1)
        assertEquals(3, r.actual)
        assertEquals(3, r.record)
        assertEquals(listOf(false, true, false, false, true, true, true), r.semana)
    }

    @Test fun `racha global si el widget muestra todos`() {
        val a = habito(1, 1, *dias(0, 1))
        val b = habito(2, 1, *dias(2, 8, 9, 10, 11, 12))
        val r = Tablero.racha(listOf(a, b), hoy, habitoId = null)
        assertEquals(3, r.actual)
        assertEquals(5, r.record)
    }

    @Test fun `elegir usa el hábito configurado o el primero si se borró`() {
        val lista = listOf(habito(1), habito(2))
        assertEquals(2L, Tablero.elegir(lista, 2)!!.id)
        assertEquals(1L, Tablero.elegir(lista, 99)!!.id)
        assertEquals(1L, Tablero.elegir(lista, null)!!.id)
        assertNull(Tablero.elegir(emptyList(), 1))
    }
}
