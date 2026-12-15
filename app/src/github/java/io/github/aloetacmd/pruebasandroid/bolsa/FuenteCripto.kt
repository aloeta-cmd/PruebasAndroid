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

/** Criptomonedas con las API públicas de Coinbase y, si no responde, de Kraken. No piden cuenta ni clave. */
class FuenteCripto(
    private val cliente: OkHttpClient = ClienteHttp,
    private val coinbase: String = "https://api.exchange.coinbase.com",
    private val kraken: String = "https://api.kraken.com",
    private val reloj: () -> Long = System::currentTimeMillis,
) : QuoteSource {
    override val id = "cripto"
    override val mercado = SiempreAbierto()
    override val retraso: Duration = Duration.ZERO

    override fun normalizar(texto: String) = Cripto.normalizar(texto)
    override fun atiende(simbolo: String) = Cripto.es(simbolo)

    override suspend fun cotizaciones(simbolos: List<String>): RespuestaBolsa = withContext(Dispatchers.IO) {
        val todas = mutableListOf<Cotizacion>()
        var problema: ProblemaBolsa? = null
        var sirveCoinbase = true
        for (simbolo in simbolos) {
            ensureActive()
            if (sirveCoinbase) {
                val (codigo, texto) = pedir("$coinbase/products/$simbolo/stats")
                val c = texto?.let { Cripto.coinbase(it, simbolo, reloj()) }
                if (c != null) todas += c
                if (c != null || codigo == 404) continue // 404: esa moneda no existe, no es un fallo
                sirveCoinbase = false // no perder tiempo volviendo a intentarlo con cada moneda
            }
            val desde = reloj() / 1000 - 24 * 3600
            val (codigo, texto) = pedir("$kraken/0/public/OHLC?pair=${Cripto.nombre(simbolo)}USD&interval=60&since=$desde")
            val c = texto?.let { Cripto.kraken(it, simbolo, reloj()) }
            when {
                c != null -> todas += c
                codigo == null -> return@withContext RespuestaBolsa(todas, ProblemaBolsa.SIN_CONEXION)
                // Kraken puede no tener una moneda que Coinbase sí tiene: no se puede asegurar que no exista.
                else -> problema = ProblemaBolsa.RESPUESTA_RARA
            }
        }
        RespuestaBolsa(todas, problema)
    }

    /** El código HTTP (null si no hubo conexión) y el texto, solo si fue bien. */
    private fun pedir(url: String): Pair<Int?, String?> = try {
        cliente.newCall(Request.Builder().url(url).build()).execute().use { it.code to if (it.isSuccessful) it.body.string() else null }
    } catch (_: IOException) {
        null to null
    }
}
