package io.github.aloetacmd.pruebasandroid.bolsa

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import io.github.aloetacmd.pruebasandroid.core.model.AvisoBolsa
import io.github.aloetacmd.pruebasandroid.core.model.ListaVigilancia.Alta
import io.github.aloetacmd.pruebasandroid.core.model.ProblemaBolsa
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** Coinbase y Kraken de mentira, con el formato de los de verdad (copiado de sus respuestas el 15-dic-2026). */
class FuenteCriptoTest {
    @get:Rule val carpeta = TemporaryFolder()
    private val coinbase = MockWebServer()
    private val kraken = MockWebServer()
    private var precio = "1403.94"
    private var coinbaseFunciona = true
    private val fuente by lazy { FuenteCripto(OkHttpClient(), direccion(coinbase), direccion(kraken)) { 1_797_340_000_000 } }

    private fun direccion(s: MockWebServer) = s.url("/").toString().trimEnd('/')
    private fun contestar(s: MockWebServer, como: (String) -> MockResponse) {
        s.dispatcher = object : Dispatcher() { override fun dispatch(request: RecordedRequest) = como(request.path!!) }
        s.start()
    }

    init {
        contestar(coinbase) { ruta ->
            when {
                !coinbaseFunciona -> MockResponse().setResponseCode(503)
                ruta == "/products/ETH-USD/stats" || ruta == "/products/SOL-USD/stats" ->
                    MockResponse().setBody("""{"open":"1449.2","high":"1473.91","low":"1350.19","last":"$precio","volume":"171430.6"}""")
                else -> MockResponse().setResponseCode(404).setBody("""{"message":"NotFound"}""")
            }
        }
        contestar(kraken) { ruta ->
            if ("pair=ETHUSD&" in ruta) {
                MockResponse().setBody("""{"error":[],"result":{"XETHZUSD":[[1797253200,"1449.47","1458.38","1444.15","1450.00","1450.56","2421.5",1575],[1797339600,"1400.1","1410","1399","1405.00","1404","9.1",12]],"last":1797336000}}""")
            } else {
                MockResponse().setBody("""{"error":["EQuery:Unknown asset pair"]}""")
            }
        }
    }

    @After fun parar() { coinbase.close(); kraken.close() }

    @Test fun leeCoinbaseYNoMolestaAKraken() = runBlocking {
        val c = fuente.cotizaciones(listOf("ETH-USD")).cotizaciones.single()
        assertEquals(1403.94, c.precio, 0.0)
        assertEquals(-3.12, c.cambio, 0.01)
        assertEquals(0, kraken.requestCount)
    }

    @Test fun siCoinbaseFallaSigueConKrakenSinInsistir() = runBlocking {
        coinbaseFunciona = false
        val r = fuente.cotizaciones(listOf("ETH-USD", "SOL-USD"))
        assertEquals(1405.0, r.cotizaciones.single().precio, 0.0)
        assertEquals(1450.0, r.cotizaciones.single().cierreAnterior, 0.0)
        assertEquals(ProblemaBolsa.RESPUESTA_RARA, r.problema)
        assertEquals(1, coinbase.requestCount)
    }

    @Test fun sinRedLoDice() = runBlocking {
        coinbase.shutdown(); kraken.shutdown()
        assertEquals(ProblemaBolsa.SIN_CONEXION, fuente.cotizaciones(listOf("ETH-USD")).problema)
    }

    @Test fun deEscribirEthAlAviso() = runBlocking {
        val repo = RepositorioBolsa(PreferenceDataStoreFactory.create { File(carpeta.root, "x.preferences_pb") }, listOf(fuente))
        assertEquals(Alta.HECHO, repo.anadir("eth"))
        assertEquals(Alta.YA_ESTABA, repo.anadir("ETH/USD"))
        assertEquals(Alta.NO_EXISTE, repo.anadir("nada"))
        repo.alertas("ETH-USD", objetivo = 1400.0, porcentaje = null)
        assertTrue(repo.revisar().avisos.isEmpty())
        precio = "1399.00" // ya había bajado de 1400 cuando llegó la primera consulta
        assertTrue(repo.revisar().avisos.single() is AvisoBolsa.LlegoAlObjetivo)
        assertNull(repo.lista.first().valores.single().objetivo)
    }
}
