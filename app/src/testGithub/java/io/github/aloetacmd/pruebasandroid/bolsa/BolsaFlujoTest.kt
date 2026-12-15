package io.github.aloetacmd.pruebasandroid.bolsa

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.byteArrayPreferencesKey
import androidx.datastore.preferences.core.edit
import io.github.aloetacmd.pruebasandroid.core.model.AvisoBolsa
import io.github.aloetacmd.pruebasandroid.core.model.Cotizacion
import io.github.aloetacmd.pruebasandroid.core.model.ListaVigilancia
import io.github.aloetacmd.pruebasandroid.core.model.ProblemaBolsa
import java.io.File
import java.time.Instant
import javax.crypto.KeyGenerator
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** De la lista al aviso, contra una bolsa de mentira: ni internet, ni proveedores, ni claves de verdad. */
class BolsaFlujoTest {
    @get:Rule val carpeta = TemporaryFolder()
    private val bolsa = BolsaSimulada()
    private var clave: String? = "clave-buena"
    private var ahora = Instant.parse("2026-12-15T15:00:00Z") // martes, 10:00 en Nueva York
    private val fuente = FuenteSimulada(bolsa.servidor.url("/")) { clave }
    private val repo by lazy { RepositorioBolsa(almacen("bolsa"), listOf(fuente)) { ahora } }

    @After fun parar() = bolsa.servidor.close()

    private fun almacen(nombre: String) = PreferenceDataStoreFactory.create { File(carpeta.root, "$nombre.preferences_pb") }
    private fun poner(simbolo: String, precio: Double) { bolsa.precios[simbolo] = Cotizacion(simbolo, precio, 100.0, ahora.toEpochMilli()) }

    @Test fun delPrecioAlAvisoYUnaSolaVez() = runBlocking {
        poner("AAPL", 105.0)
        repo.anadir("aapl")
        repo.alertas("AAPL", objetivo = 110.0, porcentaje = null)
        assertTrue(repo.revisar().avisos.isEmpty())
        ahora = ahora.plusSeconds(900)
        poner("AAPL", 111.0)
        assertTrue(repo.revisar().avisos.single() is AvisoBolsa.LlegoAlObjetivo)
        ahora = ahora.plusSeconds(900)
        poner("AAPL", 112.0)
        assertTrue(repo.revisar().avisos.isEmpty())
        assertNull(repo.lista.first().valores.single().objetivo)
    }

    @Test fun pidePorGruposYElDesconocidoNoEstorba() = runBlocking {
        listOf("A", "B", "C", "D", "E").forEach { poner(it, 101.0); repo.anadir(it) }
        bolsa.precios.remove("C") // dejó de cotizar
        ahora = ahora.plusSeconds(900)
        listOf("A", "B", "D", "E").forEach { poner(it, 102.0) }
        val antes = bolsa.servidor.requestCount
        assertNull(repo.revisar().problema)
        assertEquals(3, bolsa.servidor.requestCount - antes)
        assertEquals(listOf(102.0, 102.0, 101.0, 102.0, 102.0), repo.lista.first().valores.map { it.ultima!!.precio })
    }

    @Test fun soloSeAnadeLoQueExiste() = runBlocking {
        assertEquals(ListaVigilancia.Alta.NO_EXISTE, repo.anadir("NOEXISTE"))
        assertEquals(ListaVigilancia.Alta.NO_VALIDO, repo.anadir("a b"))
        clave = null
        assertEquals(ListaVigilancia.Alta.SIN_RESPUESTA, repo.anadir("A"))
        assertTrue(repo.lista.first().valores.isEmpty())
    }

    @Test fun conLaBolsaCerradaSoloPreguntaUnaVez() = runBlocking {
        poner("A", 101.0); repo.anadir("A")
        repo.revisar()
        ahora = Instant.parse("2026-12-15T21:10:00Z")
        assertTrue(repo.revisar().consultado)
        ahora = ahora.plusSeconds(900)
        assertFalse(repo.revisar().consultado)
        assertTrue(repo.revisar(forzar = true).consultado)
        assertEquals(4, bolsa.servidor.requestCount)
    }

    @Test fun siFallaLaDelCierreSeRepite() = runBlocking {
        poner("A", 101.0); repo.anadir("A")
        repo.revisar()
        ahora = Instant.parse("2026-12-15T21:10:00Z")
        bolsa.respuestaFija = MockResponse().setResponseCode(503)
        assertEquals(ProblemaBolsa.RESPUESTA_RARA, repo.revisar().problema)
        bolsa.respuestaFija = null
        ahora = ahora.plusSeconds(900)
        assertTrue(repo.revisar().consultado)
    }

    @Test fun cadaErrorTieneSuNombre() = runBlocking {
        suspend fun problema() = fuente.cotizaciones(listOf("A")).problema
        clave = null
        assertEquals(ProblemaBolsa.FALTA_CLAVE, problema())
        assertEquals(0, bolsa.servidor.requestCount)
        clave = "mala"
        assertEquals(ProblemaBolsa.CLAVE_RECHAZADA, problema())
        clave = "clave-buena"
        bolsa.respuestaFija = MockResponse().setBody("<html>mantenimiento</html>")
        assertEquals(ProblemaBolsa.RESPUESTA_RARA, problema())
        bolsa.servidor.shutdown()
        assertEquals(ProblemaBolsa.SIN_CONEXION, problema())
    }

    @Test fun alLlegarAlLimiteSeQuedaConLoQueTiene() = runBlocking {
        listOf("A", "B", "C").forEach { poner(it, 101.0) }
        bolsa.peticionesPermitidas = 1
        val r = fuente.cotizaciones(listOf("A", "B", "C"))
        assertEquals(listOf("A", "B"), r.cotizaciones.map { it.simbolo })
        assertEquals(ProblemaBolsa.LIMITE, r.problema)
    }

    @Test fun laClaveNoSigueUnaRedireccion() = runBlocking {
        val otro = BolsaSimulada()
        bolsa.respuestaFija = MockResponse().setResponseCode(302).setHeader("Location", otro.servidor.url("/"))
        assertEquals(ProblemaBolsa.RESPUESTA_RARA, fuente.cotizaciones(listOf("A")).problema)
        assertEquals(0, otro.servidor.requestCount)
        otro.servidor.close()
    }

    @Test fun laListaGuardadaSobrevive() = runBlocking {
        val datos = almacen("lista")
        poner("SPY", 690.0)
        RepositorioBolsa(datos, listOf(fuente)).run { anadir("SPY"); alertas("SPY", 700.0, 2.5) }
        val v = RepositorioBolsa(datos, listOf(fuente)).lista.first().valores.single()
        assertEquals(700.0, v.objetivo!!.nivel, 0.0)
        assertEquals(ListaVigilancia.Alta.YA_ESTABA, RepositorioBolsa(datos, listOf(fuente)).anadir("spy"))
    }

    @Test fun lasClavesSeGuardanCifradasYCadaUnaEnLoSuyo() = runBlocking {
        var llave = KeyGenerator.getInstance("AES").generateKey()
        val datos = almacen("claves")
        val claves = AlmacenClaves(datos, Cifrador { llave })
        claves.guardar("una", "  secreto-123 ")
        assertEquals("secreto-123", claves.leer("una"))
        assertFalse(File(carpeta.root, "claves.preferences_pb").readText(Charsets.ISO_8859_1).contains("secreto"))

        // Cambiarla de sitio no sirve: va atada a su fuente.
        datos.edit { it[byteArrayPreferencesKey("otra")] = it[byteArrayPreferencesKey("una")]!! }
        assertNull(claves.leer("otra"))

        llave = KeyGenerator.getInstance("AES").generateKey() // como si el teléfono hubiera perdido la llave
        assertNull(claves.leer("una"))
        claves.guardar("una", "nueva")
        assertEquals("nueva", claves.leer("una"))
        claves.guardar("una", " ")
        assertNull(claves.leer("una"))
    }
}
