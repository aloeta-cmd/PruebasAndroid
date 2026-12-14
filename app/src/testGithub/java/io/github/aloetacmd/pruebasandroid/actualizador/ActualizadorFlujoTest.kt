package io.github.aloetacmd.pruebasandroid.actualizador

import io.github.aloetacmd.pruebasandroid.core.model.Actualizaciones
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.SocketPolicy
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

/**
 * Flujo completo del actualizador contra un servidor HTTP FALSO (MockWebServer): ni internet ni
 * releases de verdad. El JSON de ejemplo imita la respuesta real de la API de GitHub.
 */
class ActualizadorFlujoTest {

    @get:Rule val carpeta = TemporaryFolder()
    private val servidor = MockWebServer()
    private lateinit var comprobador: Comprobador

    /** El JSON de ejemplo, con las URLs de descarga apuntando al servidor falso. */
    private fun releaseJson(tag: String = "v1.2.0"): String =
        javaClass.getResource("/release-ejemplo.json")!!.readText()
            .replace("https://github.com/aloeta-cmd/PruebasAndroid/releases/download/", servidor.url("/descargas/").toString())
            .replace("v1.2.0", tag)

    @Before fun arrancar() {
        servidor.start()
        comprobador = Comprobador(ClienteGitHub(api = servidor.url("/").toString().trimEnd('/')))
    }

    @After fun parar() = servidor.shutdown()

    @Test fun `pregunta por la última release con las cabeceras correctas`() {
        servidor.enqueue(MockResponse().setBody(releaseJson()))
        comprobador.comprobar("0.9.0", omitida = null, manual = false)
        val peticion = servidor.takeRequest()
        assertEquals("/repos/aloeta-cmd/PruebasAndroid/releases/latest", peticion.path)
        assertEquals("application/vnd.github+json", peticion.getHeader("Accept"))
        assertTrue(peticion.getHeader("User-Agent")!!.isNotBlank())
        assertNull("sin token: el repo es público", peticion.getHeader("Authorization"))
    }

    @Test fun `versión nueva, descarga con progreso y el archivo llega entero`() {
        val apkFalso = ByteArray(300_000) { (it % 251).toByte() }
        servidor.enqueue(MockResponse().setBody(releaseJson()))
        servidor.enqueue(MockResponse().setBody(Buffer().write(apkFalso)))

        val res = comprobador.comprobar("0.9.0", omitida = null, manual = false)
        assertTrue(res is Actualizaciones.Resultado.Nueva)
        val avances = mutableListOf<Float?>()
        val apk = comprobador.descargar(res as Actualizaciones.Resultado.Nueva, carpeta.root) { avances += it }

        servidor.takeRequest() // la consulta
        assertEquals("/descargas/v1.2.0/PruebasAndroid-v1.2.0.apk", servidor.takeRequest().path)
        assertArrayEquals(apkFalso, apk.readBytes())
        assertEquals("Habitos-v1.2.0.apk", apk.name)
        assertEquals(1f, avances.last()!!, 0f)
        assertTrue("el progreso solo sube", avances.filterNotNull().zipWithNext().all { (a, b) -> b >= a })
        assertEquals("no quedan archivos a medias", listOf(apk.name), carpeta.root.list()!!.toList())
    }

    @Test fun `al día si la release es la misma versión`() {
        servidor.enqueue(MockResponse().setBody(releaseJson("v0.9.0")))
        assertEquals(Actualizaciones.Resultado.AlDia, comprobador.comprobar("0.9.0", null, manual = true))
    }

    @Test fun `repo sin releases (404) no es un error`() {
        servidor.enqueue(MockResponse().setResponseCode(404).setBody("""{"message":"Not Found"}"""))
        assertNull(comprobador.comprobar("0.9.0", null, manual = false))
    }

    @Test fun `límite de la API (403) o sin conexión lanzan IOException`() {
        servidor.enqueue(MockResponse().setResponseCode(403).setBody("""{"message":"API rate limit exceeded"}"""))
        try { comprobador.comprobar("0.9.0", null, false); fail() } catch (_: IOException) { }
        servidor.enqueue(MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AT_START))
        try { comprobador.comprobar("0.9.0", null, false); fail() } catch (_: IOException) { }
    }

    @Test fun `descarga cortada a la mitad falla y no deja un apk incompleto`() {
        servidor.enqueue(MockResponse().setBody(releaseJson()))
        servidor.enqueue(
            MockResponse().setBody(Buffer().write(ByteArray(200_000))).setSocketPolicy(SocketPolicy.DISCONNECT_DURING_RESPONSE_BODY),
        )
        val res = comprobador.comprobar("0.9.0", null, false) as Actualizaciones.Resultado.Nueva
        try { comprobador.descargar(res, carpeta.root) { }; fail("debía fallar") } catch (_: IOException) { }
        assertTrue(carpeta.root.listFiles()!!.none { it.name.endsWith(".apk") })
    }

    @Test fun `las notas de la release se leen sin símbolos de markdown`() {
        assertEquals("Novedades\n• Más widgets\n• Actualizador", notasLegibles("## Novedades\n- **Más** widgets\n- Actualizador").replace("Más", "Más"))
        assertEquals("Ver PR", notasLegibles("[Ver PR](https://github.com/x)"))
        assertEquals("", notasLegibles(null))
    }
}
