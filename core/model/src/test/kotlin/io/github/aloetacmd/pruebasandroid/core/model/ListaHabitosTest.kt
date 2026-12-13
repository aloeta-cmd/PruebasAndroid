package io.github.aloetacmd.pruebasandroid.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class ListaHabitosTest {
    private val a = Habito(id = 1, nombre = "A")
    private val b = Habito(id = 2, nombre = "B", emoji = "📚", color = 3, meta = 2)
    private val c = Habito(id = 5, nombre = "C")

    @Test
    fun jsonIdaYVuelta() {
        val conDatos = b.sumar(LocalDate.of(2026, 12, 13), 2)
        val lista = listOf(a, conDatos)
        assertEquals(lista, ListaHabitos.desdeJson(ListaHabitos.aJson(lista)))
    }

    @Test
    fun jsonVacioODanadoDaListaVacia() {
        assertTrue(ListaHabitos.desdeJson(null).isEmpty())
        assertTrue(ListaHabitos.desdeJson("").isEmpty())
        assertTrue(ListaHabitos.desdeJson("{esto no es json").isEmpty())
    }

    @Test
    fun jsonIgnoraCamposDesconocidos() {
        // Una versión futura de la app podría guardar campos nuevos.
        val texto = """[{"id":1,"nombre":"A","campoNuevo":true}]"""
        assertEquals(listOf(a), ListaHabitos.desdeJson(texto))
    }

    @Test
    fun agregarAsignaIdNuevo() {
        val lista = ListaHabitos.agregar(listOf(a, c), Habito(id = 0, nombre = "Nuevo"))
        assertEquals(6L, lista.last().id)
        assertEquals(1L, ListaHabitos.agregar(emptyList(), Habito(id = 0, nombre = "X")).single().id)
    }

    @Test
    fun modificarYBorrarSoloAfectanAlId() {
        val lista = listOf(a, b, c)
        val modificada = ListaHabitos.modificar(lista, 2) { it.copy(nombre = "B2") }
        assertEquals(listOf("A", "B2", "C"), modificada.map { it.nombre })
        assertEquals(listOf(1L, 5L), ListaHabitos.borrar(lista, 2).map { it.id })
    }

    @Test
    fun moverCambiaElOrdenSinSalirseDeLosBordes() {
        val lista = listOf(a, b, c)
        assertEquals(listOf(2L, 1L, 5L), ListaHabitos.mover(lista, 2, -1).map { it.id })
        assertEquals(listOf(1L, 5L, 2L), ListaHabitos.mover(lista, 2, +1).map { it.id })
        assertEquals(lista, ListaHabitos.mover(lista, 1, -1))
        assertEquals(lista, ListaHabitos.mover(lista, 99, +1))
    }
}
