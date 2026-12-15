package io.github.aloetacmd.pruebasandroid.core.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.min
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull

/** Contra qué se mira el Bitcoin. USDT es una moneda digital que sigue al dólar; los precios casi coinciden, pero no son iguales. */
enum class ParBtc(val moneda: String, private val signo: String) {
    USDT("USDT", ""),
    USD("USD", "$");

    /** "BTC · USDT" */
    val etiqueta: String get() = "BTC · $moneda"

    /** "BTC/USDT" */
    val nombre: String get() = "BTC/$moneda"

    /** "45,852.66" o, en dólares, "$45,852.66": dos decimales, como en los exchanges. */
    fun precio(valor: Double): String = signo + String.format(Locale.US, "%,.2f", valor)

    companion object {
        val INICIAL = USDT
        fun de(texto: String?) = entries.find { it.name == texto } ?: INICIAL
    }
}

/** El precio de 1 BTC. [apertura] es el de hace 24 horas y [hora], cuándo lo recibimos (ms). */
data class PrecioBtc(val valor: Double, val apertura: Double, val hora: Long) {
    /** Cambio en 24 h, en %. */
    val cambio: Double get() = if (apertura > 0) (valor / apertura - 1) * 100 else 0.0
    val sube: Boolean get() = valor >= apertura

    /** "▲ 1.23 %" */
    val textoCambio: String get() = (if (sube) "▲ " else "▼ ") + String.format(Locale.US, "%.2f %%", abs(cambio))
}

/** Entiende los mensajes de Binance, Coinbase y Kraken. Lo que no sea un precio (saludos, latidos…) da null. */
object MensajesBtc {
    /** Solo hay [ParBtc.USDT]. {"e":"24hrMiniTicker","s":"BTCUSDT","c":"45852.66","o":"46789.73",…} (c = ahora, o = hace 24 h) */
    fun binance(texto: String, ahora: Long): PrecioBtc? {
        val m = objeto(texto) ?: return null
        if (m.texto("e") != "24hrMiniTicker" || m.texto("s") != "BTCUSDT") return null
        return precio(m.numero("c"), m.numero("o"), ahora)
    }

    /** {"type":"ticker","product_id":"BTC-USD","price":"44094.39","open_24h":"47309.39",…} */
    fun coinbase(par: ParBtc, texto: String, ahora: Long): PrecioBtc? {
        val m = objeto(texto) ?: return null
        if (m.texto("type") != "ticker" || m.texto("product_id") != "BTC-${par.moneda}") return null
        return precio(m.numero("price"), m.numero("open_24h"), ahora)
    }

    /** {"channel":"ticker","data":[{"symbol":"BTC/USD","last":44094.7,"change":-3320.1,…}]} */
    fun kraken(par: ParBtc, texto: String, ahora: Long): PrecioBtc? {
        val m = objeto(texto) ?: return null
        if (m.texto("channel") != "ticker") return null
        val dato = (m["data"] as? JsonArray)?.firstOrNull() as? JsonObject ?: return null
        if (dato.texto("symbol") != par.nombre) return null
        val ultimo = dato.numero("last") ?: return null
        return precio(ultimo, ultimo - (dato.numero("change") ?: return null), ahora)
    }

    /** REST de Coinbase: [[hora, mínimo, máximo, apertura, cierre, volumen], …], la más nueva primero. */
    fun velasCoinbase(texto: String): List<Double> =
        (leer(texto) as? JsonArray).orEmpty().take(VELAS_DIA).mapNotNull { (it as? JsonArray)?.numero(4) }.reversed()

    /** REST de Binance: [[hora,"apertura","máximo","mínimo","cierre",…], …], la más nueva al final. */
    fun velasBinance(texto: String): List<Double> =
        (leer(texto) as? JsonArray).orEmpty().takeLast(VELAS_DIA).mapNotNull { (it as? JsonArray)?.numero(4) }

    /** REST de Kraken: {"result":{"XXBTZUSD":[[hora,"apertura","máximo","mínimo","cierre",…], …]}}, la más nueva al final. */
    fun velasKraken(texto: String): List<Double> {
        val resultado = objeto(texto)?.get("result") as? JsonObject ?: return emptyList()
        val filas = resultado.values.firstNotNullOfOrNull { it as? JsonArray } ?: return emptyList()
        return filas.takeLast(VELAS_DIA).mapNotNull { (it as? JsonArray)?.numero(4) }
    }

    /** 24 horas en velas de 15 minutos. */
    const val VELAS_DIA = 96

    private fun precio(valor: Double?, apertura: Double?, ahora: Long): PrecioBtc? =
        if (valor == null || apertura == null || valor <= 0 || apertura <= 0) null else PrecioBtc(valor, apertura, ahora)

    private fun leer(texto: String): JsonElement? = runCatching { Json.parseToJsonElement(texto) }.getOrNull()
    private fun objeto(texto: String) = leer(texto) as? JsonObject
    private fun JsonObject.texto(clave: String) = (get(clave) as? JsonPrimitive)?.content
    private fun JsonObject.numero(clave: String) = (get(clave) as? JsonPrimitive)?.doubleOrNull
    private fun JsonArray.numero(i: Int) = (getOrNull(i) as? JsonPrimitive)?.doubleOrNull
}

/** Deja pasar un cambio solo si se nota en pantalla y ya pasó [minimoMs] desde el anterior. */
class Ritmo(private val minimoMs: Long = 3_000) {
    private var ultimo: Long? = null
    private var visible: String? = null

    fun toca(texto: String, ahora: Long): Boolean {
        val u = ultimo
        if (texto == visible || (u != null && ahora - u < minimoMs)) return false
        ultimo = ahora
        visible = texto
        return true
    }
}

/** Cuánto esperar antes de reconectar: 1 s, 2 s, 4 s… hasta 1 minuto, con algo de azar para no coincidir todos. */
fun esperaReconexion(intento: Int, azar: Double): Long {
    val base = min(60_000L, 1_000L shl intento.coerceIn(0, 6))
    return base + (base * 0.2 * azar).toLong()
}

/** Cuándo se puede estar conectado: solo con la pantalla encendida y sin ahorro de batería. */
data class CondicionesBtc(val pantalla: Boolean, val ahorro: Boolean) {
    val conectar: Boolean get() = pantalla && !ahorro
}

/** ¿El precio acaba de pasar por [nivel], hacia arriba o hacia abajo? */
fun cruza(antes: Double, ahora: Double, nivel: Double): Boolean = (antes < nivel && ahora >= nivel) || (antes > nivel && ahora <= nivel)
