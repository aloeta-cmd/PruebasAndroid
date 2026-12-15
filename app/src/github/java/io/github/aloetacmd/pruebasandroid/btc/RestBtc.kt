package io.github.aloetacmd.pruebasandroid.btc

import io.github.aloetacmd.pruebasandroid.core.model.MensajesBtc
import io.github.aloetacmd.pruebasandroid.core.model.ParBtc
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** Las últimas 24 h en velas de 15 minutos: para la gráfica y, con la pantalla apagada, para el precio. */
class RestBtc(
    private val cliente: OkHttpClient = ClienteHttp,
    private val binance: String = "https://api.binance.com",
    private val coinbase: String = "https://api.exchange.coinbase.com",
    private val kraken: String = "https://api.kraken.com",
) {
    /** Los cierres, del más viejo al más nuevo; vacía si no responde ninguno. */
    suspend fun velas(par: ParBtc): List<Double> = withContext(Dispatchers.IO) {
        (if (par == ParBtc.USDT) pedir("$binance/api/v3/klines?symbol=BTCUSDT&interval=15m&limit=${MensajesBtc.VELAS_DIA}") else null)
            ?.let(MensajesBtc::velasBinance)?.ifEmpty { null }
            ?: pedir("$coinbase/products/BTC-${par.moneda}/candles?granularity=900")?.let(MensajesBtc::velasCoinbase)?.ifEmpty { null }
            ?: pedir("$kraken/0/public/OHLC?pair=XBT${par.moneda}&interval=15")?.let(MensajesBtc::velasKraken)
            ?: emptyList()
    }

    private fun pedir(url: String): String? = try {
        cliente.newCall(Request.Builder().url(url).build()).execute().use { if (it.isSuccessful) it.body.string() else null }
    } catch (_: IOException) {
        null
    }
}
