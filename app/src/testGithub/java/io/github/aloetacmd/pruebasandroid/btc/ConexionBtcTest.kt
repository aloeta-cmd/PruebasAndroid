package io.github.aloetacmd.pruebasandroid.btc

import io.github.aloetacmd.pruebasandroid.core.model.MensajesBtc
import io.github.aloetacmd.pruebasandroid.core.model.ParBtc
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** La conexión en vivo contra un servidor WebSocket FALSO: ni internet ni Coinbase. */
class ConexionBtcTest {
    private val servidor = MockWebServer()
    private val cliente = OkHttpClient()

    @Before fun arrancar() = servidor.start()

    @After fun parar() {
        cliente.dispatcher.executorService.shutdownNow()
        servidor.close()
    }

    private fun fuente(ruta: String) = FuenteBtc(servidor.url(ruta).toString(), "hola $ruta") { t, ahora -> MensajesBtc.coinbase(ParBtc.USD, t, ahora) }
    private fun ticker(precio: Int) = """{"type":"ticker","product_id":"BTC-USD","price":"$precio","open_24h":"100"}"""

    /** Al recibir la suscripción, responde con [precios]; después cierra si [cortar]. */
    private fun responder(vararg precios: Int, cortar: Boolean = true) = MockResponse().withWebSocketUpgrade(object : WebSocketListener() {
        override fun onMessage(webSocket: WebSocket, text: String) {
            webSocket.send("""{"type":"subscriptions"}""") // ruido: debe ignorarse
            precios.forEach { webSocket.send(ticker(it)) }
            if (cortar) webSocket.close(1001, "adiós")
        }
        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(code, reason) }
        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = Unit
    })

    private fun conexion(
        vararg rutas: String,
        silencio: Duration = 5.seconds,
        red: MutableSharedFlow<Unit> = MutableSharedFlow(),
        espera: (Int) -> Long = { 1 },
    ) = ConexionBtc(rutas.map(::fuente), cliente, red, silencio, espera, reloj = { 0 })

    private fun eventos(c: ConexionBtc, cuantos: Int): List<String> = runBlocking {
        withTimeout(10.seconds) {
            c.eventos().take(cuantos).toList().map { if (it is EventoBtc.Precio) it.precio.valor.toInt().toString() else "corte" }
        }
    }

    @Test fun reconectaTrasUnCorteYSigueConLaMismaFuente() {
        servidor.enqueue(responder(101, 102))
        servidor.enqueue(responder(103, cortar = false))
        assertEquals(listOf("101", "102", "corte", "103"), eventos(conexion("/a", "/b"), 4))
        assertEquals("/a", servidor.takeRequest().path)
        assertEquals("/a", servidor.takeRequest().path)
    }

    @Test fun siLaPrimeraNoRespondeUsaLaDeRespaldo() {
        servidor.enqueue(MockResponse().setResponseCode(503))
        servidor.enqueue(responder(200, cortar = false))
        assertEquals(listOf("corte", "200"), eventos(conexion("/a", "/b"), 2))
        assertEquals("/a", servidor.takeRequest().path)
        assertEquals("/b", servidor.takeRequest().path)
    }

    /** Así responde Binance desde un país donde no da servicio. */
    @Test fun siBinanceRechazaElPaisEntraElRespaldo() = runBlocking {
        servidor.enqueue(MockResponse().setResponseCode(451))
        servidor.enqueue(responder(200, cortar = false))
        val sinSuscripcion = FuenteBtc(servidor.url("/binance").toString(), null, MensajesBtc::binance)
        val c = ConexionBtc(listOf(sinSuscripcion, fuente("/b")), cliente, espera = { 1 })
        val e = withTimeout(10.seconds) { c.eventos().first { it is EventoBtc.Precio } }
        assertEquals(200.0, (e as EventoBtc.Precio).precio.valor, 0.0)

        servidor.enqueue(MockResponse().setResponseCode(451))
        servidor.enqueue(MockResponse().setBody("[[1,2,3,4,20.5,6]]"))
        val raiz = servidor.url("/").toString().trimEnd('/')
        assertEquals(listOf(20.5), RestBtc(cliente, raiz, raiz, raiz).velas(ParBtc.USDT))
        repeat(2) { servidor.takeRequest() }
        assertEquals("/api/v3/klines?symbol=BTCUSDT&interval=15m&limit=96", servidor.takeRequest().path)
        assertEquals("/products/BTC-USDT/candles?granularity=900", servidor.takeRequest().path)
    }

    private fun latidos(primero: String?) = MockResponse().withWebSocketUpgrade(object : WebSocketListener() {
        override fun onMessage(webSocket: WebSocket, text: String) {
            primero?.let(webSocket::send)
            Thread { repeat(40) { webSocket.send("""{"type":"heartbeat"}"""); Thread.sleep(50) }; webSocket.send(ticker(7)) }.start()
        }
        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = Unit
    })

    @Test fun conLatidosEsperaAunqueNadieCompre() {
        servidor.enqueue(latidos(ticker(5)))
        assertEquals(listOf("5", "7"), eventos(conexion("/a", silencio = 500.milliseconds), 2))
    }

    @Test fun conLatidosPeroSinNingunPrecioPasaALaSiguiente() {
        servidor.enqueue(latidos(null))
        servidor.enqueue(responder(300, cortar = false))
        assertEquals(listOf("corte", "300"), eventos(conexion("/a", "/b", silencio = 500.milliseconds), 2))
    }

    @Test fun unaConexionMudaSeDaPorMuerta() {
        servidor.enqueue(responder(cortar = false))
        servidor.enqueue(responder(300, cortar = false))
        assertEquals(listOf("corte", "300"), eventos(conexion("/a", "/b", silencio = 300.milliseconds), 2))
    }

    @Test fun laEsperaCreceYVuelveAEmpezarAlRecibirUnPrecio() {
        val intentos = mutableListOf<Int>()
        repeat(3) { servidor.enqueue(MockResponse().setResponseCode(500)) }
        servidor.enqueue(responder(1))
        servidor.enqueue(responder(2, cortar = false))
        eventos(conexion("/a", "/b", espera = { intentos += it; 1 }), 6)
        assertEquals(listOf(0, 1, 2, 0), intentos)
    }

    @Test fun alVolverLaRedNoAgotaLaEspera() = runBlocking {
        servidor.enqueue(MockResponse().setResponseCode(500))
        servidor.enqueue(responder(5, cortar = false))
        val red = MutableSharedFlow<Unit>()
        val avisador = launch { red.subscriptionCount.first { it > 0 }; red.emit(Unit) }
        val e = withTimeout(10.seconds) { conexion("/a", "/b", red = red, espera = { 600_000 }).eventos().first { it is EventoBtc.Precio } }
        assertNotNull(e)
        avisador.join()
    }

    @Test fun alDejarDeEscucharSeCierraLaConexion() {
        val cerrada = java.util.concurrent.CountDownLatch(1)
        servidor.enqueue(MockResponse().withWebSocketUpgrade(object : WebSocketListener() {
            override fun onMessage(webSocket: WebSocket, text: String) { webSocket.send(ticker(1)) }
            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = cerrada.countDown()
        }))
        eventos(conexion("/a"), 1)
        assertTrue("sigue abierta", cerrada.await(5, TimeUnit.SECONDS))
    }

    @Test fun lasVelasVienenDeKrakenSiCoinbaseFalla() = runBlocking {
        servidor.enqueue(MockResponse().setResponseCode(500))
        servidor.enqueue(MockResponse().setBody("""{"error":[],"result":{"XXBTZUSD":[[1,"1","2","3","10.5","5","6",7]],"last":1}}"""))
        val raiz = servidor.url("/").toString().trimEnd('/')
        assertEquals(listOf(10.5), RestBtc(cliente, raiz, raiz, raiz).velas(ParBtc.USD))
    }
}
