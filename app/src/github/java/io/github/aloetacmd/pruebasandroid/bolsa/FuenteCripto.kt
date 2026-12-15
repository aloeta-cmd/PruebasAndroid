package io.github.aloetacmd.pruebasandroid.bolsa

import io.github.aloetacmd.pruebasandroid.btc.ClienteHttp
import io.github.aloetacmd.pruebasandroid.core.model.Cotizacion
import io.github.aloetacmd.pruebasandroid.core.model.Cripto
import io.github.aloetacmd.pruebasandroid.core.model.ProblemaBolsa
import io.github.aloetacmd.pruebasandroid.core.model.QuoteSource
import io.github.aloetacmd.pruebasandroid.core.model.RespuestaBolsa
import io.github.aloetacmd.pruebasandroid.core.model.SiempreAbierto
import java.io.IOException
import java.time.Duration
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** Criptomonedas con las API públicas de Binance (solo USDT), Coinbase y Kraken, por ese orden. No piden cuenta ni clave. */
class FuenteCripto(
    private val cliente: OkHttpClient = ClienteHttp,
    private val binance: String = "https://api.binance.com",
    private val coinbase: String = "https://api.exchange.coinbase.com",
    private val kraken: String = "https://api.kraken.com",
    private val reloj: () -> Long = System::currentTimeMillis,
) : QuoteSource {
    override val id = "cripto"
    override val mercado = SiempreAbierto()
    override val retraso: Duration = Duration.ZERO

    override fun normalizar(texto: String) = Cripto.normalizar(texto)
    override fun atiende(simbolo: String) = Cripto.es(simbolo)

    private enum class Sitio { BINANCE, COINBASE, KRAKEN }

    /** [precio] null y [existe] false: respondió, y no tiene esa moneda. [codigo] null: no hubo conexión. */
    private class Respuesta(val precio: Cotizacion?, val existe: Boolean, val codigo: Int?)

    override suspend fun cotizaciones(simbolos: List<String>): RespuestaBolsa = withContext(Dispatchers.IO) {
        val todas = mutableListOf<Cotizacion>()
        val caidos = mutableMapOf<Sitio, Respuesta>() // los que fallan no se vuelven a intentar con cada moneda
        var problema: ProblemaBolsa? = null
        for (simbolo in simbolos) {
            var precio: Cotizacion? = null
            var dudas = false
            for (sitio in Sitio.entries) {
                if (sitio == Sitio.BINANCE && Cripto.contra(simbolo) != "USDT") continue
                ensureActive()
                val r = caidos[sitio] ?: preguntar(sitio, simbolo)
                precio = r.precio
                if (precio != null) break
                if (r.existe) { caidos[sitio] = r; dudas = true }
            }
            if (caidos.size == Sitio.entries.size && caidos.values.all { it.codigo == null }) return@withContext RespuestaBolsa(todas, ProblemaBolsa.SIN_CONEXION)
            if (precio != null) todas += precio
            // Si todos contestaron que no la tienen, no existe. Si alguno falló, no se puede asegurar.
            else if (dudas) problema = if (caidos.values.all { it.codigo == null }) ProblemaBolsa.SIN_CONEXION else ProblemaBolsa.RESPUESTA_RARA
        }
        RespuestaBolsa(todas, problema)
    }

    private fun preguntar(sitio: Sitio, simbolo: String): Respuesta {
        val nombre = Cripto.nombre(simbolo)
        val contra = Cripto.contra(simbolo)
        val ahora = reloj()
        val (codigo, texto) = pedir(
            when (sitio) {
                Sitio.BINANCE -> "$binance/api/v3/ticker/24hr?symbol=$nombre$contra&type=MINI"
                Sitio.COINBASE -> "$coinbase/products/$simbolo/stats"
                Sitio.KRAKEN -> "$kraken/0/public/OHLC?pair=$nombre$contra&interval=60&since=${ahora / 1000 - 24 * 3600}"
            },
        )
        val precio = when (sitio) {
            Sitio.BINANCE -> Cripto.binance(texto, simbolo, ahora)
            Sitio.COINBASE -> Cripto.coinbase(texto, simbolo, ahora)
            Sitio.KRAKEN -> Cripto.kraken(texto, simbolo, ahora)
        }
        val noLaTiene = when (sitio) {
            Sitio.BINANCE -> codigo == 400 && "-1121" in texto
            Sitio.COINBASE -> codigo == 404
            Sitio.KRAKEN -> "Unknown asset pair" in texto
        }
        return Respuesta(precio, existe = !noLaTiene, codigo)
    }

    /** El código HTTP (null si no hubo conexión) y el texto. */
    private fun pedir(url: String): Pair<Int?, String> = try {
        cliente.newCall(Request.Builder().url(url).build()).execute().use { it.code to it.body.string() }
    } catch (_: IOException) {
        null to ""
    }
}
