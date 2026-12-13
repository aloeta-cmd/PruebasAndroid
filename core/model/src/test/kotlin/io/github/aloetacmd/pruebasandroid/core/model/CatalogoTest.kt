package io.github.aloetacmd.pruebasandroid.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CatalogoTest {
    @Test
    fun elArchivoRealDeSugerenciasEsValido() {
        // Este test protege el contenido: si alguien añade una sugerencia mal escrita, el CI falla.
        val archivo = File("../../feature/habitos/src/main/assets/catalogo/sugerencias.json")
        val r = Catalogos.leer(archivo.readText())
        assertTrue("Errores: $r", r is Catalogos.Resultado.Ok)
        assertTrue((r as Catalogos.Resultado.Ok).catalogo.sugerencias.size >= 5)
    }

    @Test
    fun detectaTodosLosErroresDeUnaVez() {
        val texto = """
            {"esquema":1,"sugerencias":[
              {"id":"a","nombre":{"es":"Sin inglés"},"emoji":"x","color":9,"meta":0},
              {"id":"a","nombre":{"en":""},"emoji":" ","color":0,"recordatorio":"25:00"},
              {"id":"Mal Id","nombre":{"en":"Ok"},"emoji":"x","color":0}
            ]}
        """
        val r = Catalogos.leer(texto) as Catalogos.Resultado.Errores
        val todo = r.errores.joinToString("\n")
        listOf("id repetido: a", "falta el nombre en inglés", "color 9", "meta 0", "nombre vacío",
            "falta el emoji", "no es una hora", "solo admite").forEach {
            assertTrue("Debería avisar de '$it'. Errores:\n$todo", todo.contains(it))
        }
    }

    @Test
    fun rechazaEsquemasDesconocidosYCamposMalEscritos() {
        assertTrue(Catalogos.leer("""{"esquema":2,"sugerencias":[]}""") is Catalogos.Resultado.Errores)
        // "emojii" en vez de "emoji": en modo estricto es un error, no se ignora en silencio.
        assertTrue(Catalogos.leer("""{"esquema":1,"sugerencias":[{"id":"a","nombre":{"en":"A"},"emojii":"x","color":0}]}""")
            is Catalogos.Resultado.Errores)
    }

    @Test
    fun usaElInglesSiFaltaLaTraduccion() {
        val p = Plantilla("agua", mapOf("en" to "Drink water", "es" to "Beber agua"), "💧", 1, 8)
        assertEquals("Beber agua", p.nombreEn("es"))
        assertEquals("Drink water", p.nombreEn("fr"))
        assertEquals(8, p.aHabito("es").meta)
    }
}
