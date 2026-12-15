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

/** Binance, Coinbase y Kraken de mentira, con el formato de los de verdad (copiado de sus respuestas el 15-dic-2026). */
class FuenteCriptoTest {
    @get:Rule val carpeta = TemporaryFolder()
    private val binance = MockWebServer()
    private val coinbase = MockWebServer()
    private val kraken = MockWebServer()
    private var precio = "1403.94"
    private var codigoBinance = 200
    private var coinbaseFunciona = true
    private val fuente by lazy { FuenteCripto(OkHttpClient(), direccion(binance), direccion(coinbase), direccion(kraken)) { 1_797_340_000_000 } }

    private fun direccion(s: MockWebServer) = s.url("/").toString().trimEnd('/')
    private fun contestar(s: MockWebServer, como: (String) -> MockResponse) {
        s.dispatcher = object : Dispatcher() { override fun dispatch(request: RecordedRequest) = como(request.path!!) }
        s.start()
    }

    init {
        contestar(binance) { ruta ->
            when {
                codigoBinance != 200 -> MockResponse().setResponseCode(codigoBinance)
                "symbol=ETHUSDT&" in ruta -> MockResponse().setBody("""{"symbol":"ETHUSDT","openPrice":"1449.20000000","highPrice":"1474.0","lowPrice":"1350.0","lastPrice":"$precio","volume":"1.0"}""")
                else -> MockResponse().setResponseCode(400).setBody("""{"code":-1121,"msg":"Invalid symbol."}""")
            }
        }
        contestar(coinbase) { ruta ->
            when {
                !coinbaseFunciona -> MockResponse().setResponseCode(503)
                ruta.startsWith("/products/ETH-USD") || ruta == "/products/SOL-USDT/stats" ->
                    MockResponse().setBody("""{"open":"1449.2","high":"1473.91","low":"1350.19","last":"$precio","volume":"171430.6"}""")
                else -> MockResponse().setResponseCode(404).setBody("""{"message":"NotFound"}""")
            }
        }
        contestar(kraken) { ruta ->
            if ("pair=ETHUSD" in ruta) {
                MockResponse().setBody("""{"error":[],"result":{"XETHZUSD":[[1797253200,"1449.47","1458.38","1444.15","1450.00","1450.56","2421.5",1575],[1797339600,"1400.1","1410","1399","1405.00","1404","9.1",12]],"last":1797336000}}""")
            } else {
                MockResponse().setBody("""{"error":["EQuery:Unknown asset pair"]}""")
            }
        }
    }

    @After fun parar() { binance.close(); coinbase.close(); kraken.close() }

    @Test fun enUsdtPreguntaABinanceYNoMolestaALosDemas() = runBlocking {
        val c = fuente.cotizaciones(listOf("ETH-USDT")).cotizaciones.single()
        assertEquals(1403.94, c.precio, 0.0)
        assertEquals(-3.12, c.cambio, 0.01)
        assertEquals(0, coinbase.requestCount + kraken.requestCount)
    }

    @Test fun enDolaresPreguntaACoinbase() = runBlocking {
        assertEquals("ETH-USD", fuente.cotizaciones(listOf("ETH-USD")).cotizaciones.single().simbolo)
        assertEquals(0, binance.requestCount + kraken.requestCount)
    }

    @Test fun siBinanceNoLaTieneLaBuscaEnCoinbase() = runBlocking {
        val r = fuente.cotizaciones(listOf("SOL-USDT", "ETH-USDT"))
        assertEquals(listOf("SOL-USDT", "ETH-USDT"), r.cotizaciones.map { it.simbolo })
        assertNull(r.problema)
        assertEquals(2, binance.requestCount) // no la tiene, pero funciona: con la siguiente se vuelve a preguntar
    }

    @Test fun siBinanceRechazaElPaisNoInsiste() = runBlocking {
        codigoBinance = 451
        val r = fuente.cotizaciones(listOf("ETH-USDT", "SOL-USDT"))
        assertEquals(2, r.cotizaciones.size)
        assertNull(r.problema)
        assertEquals(1, binance.requestCount)
    }

    @Test fun conUnoCaidoNoSePuedeAsegurarQueNoExista() = runBlocking {
        assertNull(fuente.cotizaciones(listOf("NADA-USDT")).problema)
        codigoBinance = 451
        assertEquals(ProblemaBolsa.RESPUESTA_RARA, fuente.cotizaciones(listOf("NADA-USDT")).problema)
    }

    @Test fun siTambienFallaCoinbaseSigueConKrakenSinInsistir() = runBlocking {
        codigoBinance = 503
        coinbaseFunciona = false
        val r = fuente.cotizaciones(listOf("ETH-USDT", "SOL-USDT"))
        assertEquals(1405.0, r.cotizaciones.single().precio, 0.0)
        assertEquals(1450.0, r.cotizaciones.single().cierreAnterior, 0.0)
        assertEquals(ProblemaBolsa.RESPUESTA_RARA, r.problema)
        assertEquals(1, coinbase.requestCount)
    }

    @Test fun sinRedLoDice() = runBlocking {
        binance.shutdown(); coinbase.shutdown(); kraken.shutdown()
        assertEquals(ProblemaBolsa.SIN_CONEXION, fuente.cotizaciones(listOf("ETH-USDT")).problema)
    }

    @Test fun deEscribirEthAlAviso() = runBlocking {
        val repo = RepositorioBolsa(PreferenceDataStoreFactory.create { File(carpeta.root, "x.preferences_pb") }, listOf(fuente))
        assertEquals(Alta.HECHO, repo.anadir("eth"))
        assertEquals(Alta.YA_ESTABA, repo.anadir("ETH/USDT"))
        assertEquals(Alta.NO_EXISTE, repo.anadir("nada"))
        assertEquals(Alta.HECHO, repo.anadir("eth/usd")) // solo si se pide a mano
        assertEquals(Alta.HECHO, repo.anadir("eth"))
        assertEquals(listOf("ETH-USDT"), repo.lista.first().valores.map { it.simbolo })
        repo.alertas("ETH-USDT", objetivo = 1400.0, porcentaje = null)
        assertTrue(repo.revisar().avisos.isEmpty())
        precio = "1399.00" // ya había bajado de 1400 cuando llegó la primera consulta
        assertTrue(repo.revisar().avisos.single() is AvisoBolsa.LlegoAlObjetivo)
        assertNull(repo.lista.first().valores.single().objetivo)
    }
}
