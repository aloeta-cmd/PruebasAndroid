package io.github.aloetacmd.pruebasandroid.bolsa

import io.github.aloetacmd.pruebasandroid.core.model.Cotizacion
import io.github.aloetacmd.pruebasandroid.core.model.Mercado
import java.time.Duration
import java.util.concurrent.ConcurrentHashMap
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest

/** Un proveedor de bolsa de mentira, con formato propio: pide clave, tiene límite y no conoce todos los símbolos. */
class BolsaSimulada : Dispatcher() {
    val precios = ConcurrentHashMap<String, Cotizacion>()
    var clave = "clave-buena"
    var peticionesPermitidas = Int.MAX_VALUE
    var respuestaFija: MockResponse? = null
    val servidor = MockWebServer().also { it.dispatcher = this; it.start() }

    override fun dispatch(request: RecordedRequest): MockResponse {
        respuestaFija?.let { return it }
        if (request.getHeader("X-Clave") != clave) return MockResponse().setResponseCode(401)
        if (peticionesPermitidas-- <= 0) return MockResponse().setResponseCode(429)
        val pedidos = request.requestUrl!!.queryParameter("s")!!.split(',')
        return MockResponse().setBody(pedidos.mapNotNull(precios::get).joinToString("\n") { "${it.simbolo};${it.precio};${it.cierreAnterior};${it.hora}" })
    }
}

/** El adaptador del proveedor de mentira: un ejemplo de lo poco que hay que escribir para uno de verdad. */
class FuenteSimulada(private val url: HttpUrl, porPeticion: Int = 2, retraso: Duration = Duration.ZERO, clave: suspend () -> String?) :
    FuenteHttp("simulada", Mercado.NUEVA_YORK, retraso, porPeticion, OkHttpClient(), clave) {
    override fun peticion(simbolos: List<String>, clave: String) = Request.Builder()
        .url(url.newBuilder().addQueryParameter("s", simbolos.joinToString(",")).build()).header("X-Clave", clave).build()

    override fun leer(texto: String, simbolos: List<String>): List<Cotizacion> =
        texto.lines().filter { it.isNotEmpty() }.map { linea -> linea.split(';').let { Cotizacion(it[0], it[1].toDouble(), it[2].toDouble(), it[3].toLong()) } }
}
