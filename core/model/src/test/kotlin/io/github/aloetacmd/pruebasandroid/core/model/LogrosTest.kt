package io.github.aloetacmd.pruebasandroid.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate

class LogrosTest {
    private val hoy = LocalDate.of(2026, 12, 13)

    /** Un hábito cumplido los días indicados (0 = hoy, 1 = ayer...). */
    private fun habito(id: Long, vararg diasAtras: Int, meta: Int = 1) = Habito(
        id = id,
        nombre = "h$id",
        meta = meta,
        registros = diasAtras.associate { hoy.minusDays(it.toLong()).toString() to meta },
    )

    private fun logro(tipo: TipoLogro, objetivo: Int, id: String = "x") = Logro(
        id, mapOf("en" to "N"), mapOf("en" to "D"), "⭐", tipo, objetivo,
    )

    @Test
    fun elArchivoRealDeLogrosEsValido() {
        val archivo = File("../../feature/logros/src/main/assets/catalogo/logros.json")
        val r = Logros.leer(archivo.readText())
        assertTrue("logros.json tiene errores: $r", r is Logros.Resultado.Ok)
        val logros = (r as Logros.Resultado.Ok).catalogo.logros
        assertTrue(logros.size >= 10)
        assertTrue("todos traducidos al español", logros.all { "es" in it.nombre })
    }

    @Test
    fun cadaTipoMideLoQueDice() {
        val a = habito(1, 0, 1, 2, 5) // racha actual 3, 4 días
        val b = habito(2, 1, 2) // 2 días
        val lista = listOf(a, b)
        assertEquals(3, Logros.valor(TipoLogro.RACHA, lista))
        assertEquals(6, Logros.valor(TipoLogro.DIAS_CUMPLIDOS, lista))
        assertEquals(2, Logros.valor(TipoLogro.HABITOS, lista))
        assertEquals("ayer y anteayer los cumplió todos", 2, Logros.valor(TipoLogro.DIAS_PERFECTOS, lista))
        assertEquals(6, Logros.valor(TipoLogro.VECES, lista))
    }

    @Test
    fun sinHabitosNoHayNadaConseguido() {
        val estados = Logros.evaluar(TipoLogro.entries.mapIndexed { i, t -> logro(t, 1, "l$i") }, emptyList())
        assertTrue(estados.none { it.conseguido })
        assertTrue(estados.all { it.progreso == 0f })
    }

    @Test
    fun elProgresoSeLimitaAlCienPorCien() {
        val estado = Logros.evaluar(listOf(logro(TipoLogro.VECES, 4)), listOf(habito(1, 0, 1, 2, 3, 4, 5, meta = 1))).single()
        assertTrue(estado.conseguido)
        assertEquals(1f, estado.progreso)
        val medio = Logros.evaluar(listOf(logro(TipoLogro.RACHA, 6)), listOf(habito(1, 0, 1, 2))).single()
        assertFalse(medio.conseguido)
        assertEquals(0.5f, medio.progreso)
    }

    @Test
    fun laValidacionDetectaLosErroresTipicos() {
        val malo = """
            {"esquema": 1, "logros": [
              {"id": "A", "emoji": "", "tipo": "racha", "objetivo": 0,
               "nombre": {"es": "Sin inglés"}, "descripcion": {"es": "x", "en": "y"}},
              {"id": "b", "emoji": "⭐", "tipo": "racha", "objetivo": 3, "nombre": {"en": "B"}, "descripcion": {"en": "B"}},
              {"id": "c", "emoji": "⭐", "tipo": "racha", "objetivo": 3, "nombre": {"en": "C"}, "descripcion": {"en": "C"}}
            ]}
        """.trimIndent()
        val errores = (Logros.leer(malo) as Logros.Resultado.Errores).errores
        listOf("a-z", "nombre en inglés", "mismos idiomas", "emoji", "objetivo 0", "b, c").forEach { esperado ->
            assertTrue("falta un error sobre '$esperado' en $errores", errores.any { esperado in it })
        }
    }

    @Test
    fun unTipoDesconocidoEsUnError() {
        val r = Logros.leer("""{"esquema":1,"logros":[{"id":"x","emoji":"⭐","tipo":"saltos","objetivo":1,"nombre":{"en":"x"},"descripcion":{"en":"x"}}]}""")
        assertTrue(r is Logros.Resultado.Errores)
    }
}
