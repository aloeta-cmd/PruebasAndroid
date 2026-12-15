package io.github.aloetacmd.pruebasandroid.core.model

import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/**
 * Criptomonedas, en USDT si no se dice otra cosa. Se guardan como «ETH-USDT» (así las llama Coinbase), para no
 * confundirlas con una acción: «ETH» a secas también es una empresa de muebles de la bolsa de Nueva York.
 */
object Cripto {
    private val VALIDA = Regex("([A-Z0-9]{2,10}?)(?:-(USDT|USD))?")

    /** "eth" → "ETH-USDT"; "ETH/USD" → "ETH-USD"; null si no parece una moneda. */
    fun normalizar(texto: String): String? {
        val (moneda, contra) = VALIDA.matchEntire(texto.trim().uppercase(Locale.ROOT).replace('/', '-'))?.destructured ?: return null
        return if (moneda == "USDT" || moneda == "USD") null else "$moneda-${contra.ifEmpty { "USDT" }}"
    }

    fun es(simbolo: String) = simbolo.endsWith("-USDT") || simbolo.endsWith("-USD")

    /** "ETH-USDT" → "ETH" */
    fun nombre(simbolo: String) = simbolo.substringBefore('-')

    /** "ETH-USDT" → "USDT" */
    fun contra(simbolo: String) = simbolo.substringAfter('-')

    /** Resumen de 24 h de Binance: {"symbol":"ETHUSDT","openPrice":"1449.2","lastPrice":"1403.94",…} */
    fun binance(texto: String, simbolo: String, ahora: Long): Cotizacion? = leer(texto, simbolo, "lastPrice", "openPrice", ahora)

    /** Estadísticas de 24 h de Coinbase: {"open":"1449.2","last":"1403.94",…} */
    fun coinbase(texto: String, simbolo: String, ahora: Long): Cotizacion? = leer(texto, simbolo, "last", "open", ahora)

    /** Velas de Kraken de las últimas 24 h: el primer cierre y el último. */
    fun kraken(texto: String, simbolo: String, ahora: Long): Cotizacion? =
        MensajesBtc.velasKraken(texto).let { cotizacion(simbolo, it.lastOrNull(), it.firstOrNull(), ahora) }

    private fun leer(texto: String, simbolo: String, ultimo: String, apertura: String, ahora: Long): Cotizacion? {
        val m = runCatching { Json.parseToJsonElement(texto) }.getOrNull() as? JsonObject ?: return null
        fun numero(clave: String) = (m[clave] as? JsonPrimitive)?.doubleOrNull
        return cotizacion(simbolo, numero(ultimo), numero(apertura), ahora)
    }

    private fun cotizacion(simbolo: String, precio: Double?, antes: Double?, ahora: Long) =
        if (precio == null || antes == null || precio <= 0 || antes <= 0) null else Cotizacion(simbolo, precio, antes, ahora)
}
