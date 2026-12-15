package io.github.aloetacmd.pruebasandroid.btc

import io.github.aloetacmd.pruebasandroid.core.model.MensajesBtc
import io.github.aloetacmd.pruebasandroid.core.model.ParBtc
import io.github.aloetacmd.pruebasandroid.core.model.PrecioBtc
import io.github.aloetacmd.pruebasandroid.core.model.esperaReconexion
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.channels.trySendBlocking
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.timeout
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener

/** Un sitio que da el precio en vivo por WebSocket: dónde, qué pedirle (si hace falta) y cómo leer lo que responde. */
class FuenteBtc(val url: String, val suscripcion: String?, val leer: (texto: String, ahora: Long) -> PrecioBtc?)

/** Resume el precio una vez por segundo. En algunos países (EE. UU., por ejemplo) rechaza la conexión: entra la siguiente. */
private val Binance = FuenteBtc("wss://stream.binance.com:9443/ws/btcusdt@miniTicker", null, MensajesBtc::binance)

// «heartbeat» late cada segundo: en BTC-USDT puede pasar un buen rato sin que nadie compre, y no es un corte.
private fun coinbase(par: ParBtc) = FuenteBtc(
    "wss://ws-feed.exchange.coinbase.com",
    """{"type":"subscribe","product_ids":["BTC-${par.moneda}"],"channels":["ticker","heartbeat"]}""",
) { texto, ahora -> MensajesBtc.coinbase(par, texto, ahora) }

private fun kraken(par: ParBtc) = FuenteBtc(
    "wss://ws.kraken.com/v2",
    """{"method":"subscribe","params":{"channel":"ticker","symbol":["${par.nombre}"]}}""",
) { texto, ahora -> MensajesBtc.kraken(par, texto, ahora) }

/** Las fuentes de cada par, por orden de preferencia. */
fun fuentesDe(par: ParBtc): List<FuenteBtc> = when (par) {
    ParBtc.USDT -> listOf(Binance, coinbase(par), kraken(par))
    ParBtc.USD -> listOf(coinbase(par), kraken(par))
}

/** Un solo cliente para toda la app: comparte conexiones e hilos. */
val ClienteHttp: OkHttpClient by lazy {
    OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS).pingInterval(20, TimeUnit.SECONDS).build()
}

sealed interface EventoBtc {
    data class Precio(val precio: PrecioBtc) : EventoBtc
    /** Se cortó o no se pudo conectar; ya se está esperando para volver a intentarlo. */
    data object SinConexion : EventoBtc
}

/**
 * El precio en vivo, sin rendirse: si se corta, espera un poco (cada vez más) y vuelve a conectar.
 * Si una fuente no llega a dar ningún precio, prueba con la siguiente. No depende de Android, así que se
 * prueba en la JVM contra un servidor falso.
 */
class ConexionBtc(
    private val fuentes: List<FuenteBtc>,
    private val cliente: OkHttpClient = ClienteHttp,
    /** Avisa cuando vuelve la red, para no agotar la espera. */
    private val hayRed: Flow<Unit> = emptyFlow(),
    /** Sin noticias durante este tiempo, la conexión se da por muerta. */
    private val silencio: Duration = 30.seconds,
    private val espera: (intento: Int) -> Long = { esperaReconexion(it, Random.nextDouble()) },
    private val reloj: () -> Long = System::currentTimeMillis,
) {
    @OptIn(FlowPreview::class)
    fun eventos(): Flow<EventoBtc> = flow {
        var fuente = 0
        var intento = 0
        while (true) {
            var recibido = false
            val desde = TimeSource.Monotonic.markNow()
            try {
                escuchar(fuentes[fuente]).timeout(silencio).collect {
                    if (it == null) {
                        // Late, pero no llega a dar ningún precio: tampoco sirve.
                        if (!recibido && desde.elapsedNow() > silencio) throw IOException("Sin precios")
                        return@collect
                    }
                    recibido = true
                    intento = 0
                    emit(EventoBtc.Precio(it))
                }
            } catch (_: IOException) {
            } catch (_: TimeoutCancellationException) {
            }
            emit(EventoBtc.SinConexion)
            // La que funcionaba se cortó → otra vez la preferida; la que no dio nada → la siguiente.
            fuente = if (recibido) 0 else (fuente + 1) % fuentes.size
            withTimeoutOrNull(espera(intento++).milliseconds) { esperarRed() }
        }
    }

    private suspend fun esperarRed() {
        runCatching { hayRed.first() }.onFailure { if (it is NoSuchElementException) kotlinx.coroutines.awaitCancellation() else throw it }
    }

    /** Una conexión: emite precios, y null con cualquier otro mensaje, hasta que se corta (entonces lanza IOException). Al cancelar, se cierra. */
    private fun escuchar(f: FuenteBtc): Flow<PrecioBtc?> = callbackFlow {
        val ws = cliente.newWebSocket(
            Request.Builder().url(f.url).build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) { f.suscripcion?.let(webSocket::send) }
                override fun onMessage(webSocket: WebSocket, text: String) { trySendBlocking(f.leer(text, reloj())) }
                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { close(IOException("Cerrada: $code")) }
                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) { close(IOException(t)) }
            },
        )
        awaitClose { ws.cancel() }
    }
}
