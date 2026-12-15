package io.github.aloetacmd.pruebasandroid.core.model

import java.util.Locale
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/**
 * Criptomonedas en dólares. Se guardan como «ETH-USD» (así las llama Coinbase), para no confundirlas con una
 * acción: «ETH» a secas también es una empresa de muebles de la bolsa de Nueva York.
 */
object Cripto {
    private const val FIN = "-USD"
    private val VALIDA = Regex("[A-Z0-9]{2,10}")

    /** "eth", "ETH/USD" o "eth-usd" → "ETH-USD"; null si no parece una moneda. */
    fun normalizar(texto: String): String? =
        texto.trim().uppercase(Locale.ROOT).replace('/', '-').removeSuffix(FIN).takeIf { VALIDA.matches(it) && it != "USD" }?.plus(FIN)

    fun es(simbolo: String) = simbolo.endsWith(FIN)

    /** "ETH-USD" → "ETH" */
    fun nombre(simbolo: String) = simbolo.removeSuffix(FIN)

    /** Estadísticas de 24 h de Coinbase: {"open":"1449.2","last":"1403.94",…} */
    fun coinbase(texto: String, simbolo: String, ahora: Long): Cotizacion? {
        val m = runCatching { Json.parseToJsonElement(texto) }.getOrNull() as? JsonObject ?: return null
        fun numero(clave: String) = (m[clave] as? JsonPrimitive)?.doubleOrNull
        return cotizacion(simbolo, numero("last"), numero("open"), ahora)
    }

    /** Velas de Kraken de las últimas 24 h: el primer cierre y el último. */
    fun kraken(texto: String, simbolo: String, ahora: Long): Cotizacion? =
        MensajesBtc.velasKraken(texto).let { cotizacion(simbolo, it.lastOrNull(), it.firstOrNull(), ahora) }

    private fun cotizacion(simbolo: String, precio: Double?, antes: Double?, ahora: Long) =
        if (precio == null || antes == null || precio <= 0 || antes <= 0) null else Cotizacion(simbolo, precio, antes, ahora)
}
