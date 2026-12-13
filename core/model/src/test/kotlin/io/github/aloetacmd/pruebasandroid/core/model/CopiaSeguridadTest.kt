package io.github.aloetacmd.pruebasandroid.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class CopiaSeguridadTest {
    private val hoy = LocalDate.of(2026, 12, 13)
    private val ahora = LocalDateTime.of(2026, 12, 13, 20, 30, 15, 123)
    private val habitos = listOf(
        Habito(id = 1, nombre = "Agua", emoji = "💧", meta = 8, recordatorio = "09:00").sumar(hoy, 3),
        Habito(id = 2, nombre = "Leer").sumar(hoy.minusDays(1)),
    )

    @Test
    fun exportarEImportarDevuelveLoMismo() {
        val r = Copias.importar(Copias.exportar(habitos, ahora))
        assertEquals(Copias.Resultado.Ok(habitos), r)
    }

    @Test
    fun elArchivoLlevaCabeceraYFecha() {
        val texto = Copias.exportar(habitos, ahora)
        assertTrue(texto.contains("\"formato\": \"habitos-copia\""))
        assertTrue(texto.contains("\"exportada\": \"2026-12-13T20:30:15\""))
        assertEquals("habitos-2026-12-13.json", Copias.nombreArchivo(hoy))
    }

    @Test
    fun rechazaArchivosQueNoSonCopias() {
        val invalida = Copias.Resultado.Fallo(Copias.Error.INVALIDA)
        assertEquals(invalida, Copias.importar("hola"))
        assertEquals(invalida, Copias.importar("""[{"id":1,"nombre":"A"}]"""))
        assertEquals(invalida, Copias.importar("""{"formato":"otra-app","version":1,"exportada":"x","habitos":[]}"""))
        assertEquals(
            "una meta de 0 no es válida",
            invalida,
            Copias.importar("""{"formato":"habitos-copia","version":1,"exportada":"x","habitos":[{"id":1,"nombre":"A","meta":0}]}"""),
        )
    }

    @Test
    fun avisaSiLaCopiaEsDeUnaVersionMasNueva() {
        assertEquals(
            Copias.Resultado.Fallo(Copias.Error.VERSION_NUEVA),
            Copias.importar("""{"formato":"habitos-copia","version":99,"exportada":"x","habitos":[]}"""),
        )
    }

    @Test
    fun renumeraIdsRepetidos() {
        val texto = """{"formato":"habitos-copia","version":1,"exportada":"x",
            "habitos":[{"id":7,"nombre":"A"},{"id":7,"nombre":"B"}]}"""
        val ok = Copias.importar(texto) as Copias.Resultado.Ok
        assertEquals(listOf(1L, 2L), ok.habitos.map { it.id })
    }

    @Test
    fun datosAntiguosSinRecordatorioSiguenFuncionando() {
        // Así guardaba la v0.3.0 (sin el campo "recordatorio").
        val lista = ListaHabitos.desdeJson("""[{"id":1,"nombre":"A","meta":2,"registros":{"2026-12-13":1}}]""")
        assertEquals(null, lista.single().recordatorio)
        assertEquals(1, lista.single().cuenta(hoy))
    }
}
