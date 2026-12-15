package io.github.aloetacmd.pruebasandroid.bolsa

import io.github.aloetacmd.pruebasandroid.core.model.Cotizacion
import io.github.aloetacmd.pruebasandroid.core.model.Cripto
import io.github.aloetacmd.pruebasandroid.core.model.ListaVigilancia
import io.github.aloetacmd.pruebasandroid.core.model.Mercado
import io.github.aloetacmd.pruebasandroid.core.model.ProblemaBolsa
import io.github.aloetacmd.pruebasandroid.core.model.QuoteSource
import io.github.aloetacmd.pruebasandroid.core.model.RespuestaBolsa
import java.io.IOException
import java.time.Duration
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Lo común a cualquier proveedor con API web: pedir por grupos, poner la clave y traducir los errores.
 * Cada proveedor solo dice cómo es su petición y cómo se lee su respuesta. La clave es del usuario: no hay
 * ninguna en el código, y las direcciones no se escriben en el registro porque algunos proveedores la llevan ahí.
 */
abstract class FuenteHttp(
    override val id: String,
    override val mercado: Mercado,
    override val retraso: Duration,
    /** Cuántos símbolos admite cada petición. */
    private val porPeticion: Int,
    cliente: OkHttpClient,
    private val clave: suspend () -> String?,
) : QuoteSource {
    override fun normalizar(texto: String) = ListaVigilancia.normalizar(texto)?.takeUnless(Cripto::es)
    override fun atiende(simbolo: String) = !Cripto.es(simbolo)

    // Sin seguir redirecciones: la clave no debe acabar en otro servidor.
    private val cliente = cliente.newBuilder().followRedirects(false).followSslRedirects(false).build()

    protected abstract fun peticion(simbolos: List<String>, clave: String): Request

    /** Los símbolos que el proveedor no conozca, simplemente no salen. Si el texto no se entiende, puede lanzar una excepción. */
    protected abstract fun leer(texto: String, simbolos: List<String>): List<Cotizacion>

    final override suspend fun cotizaciones(simbolos: List<String>): RespuestaBolsa = withContext(Dispatchers.IO) {
        if (simbolos.isEmpty()) return@withContext RespuestaBolsa(emptyList())
        val clave = clave() ?: return@withContext RespuestaBolsa(emptyList(), ProblemaBolsa.FALTA_CLAVE)
        val todas = mutableListOf<Cotizacion>()
        var raras = false
        for (grupo in simbolos.chunked(porPeticion)) {
            ensureActive()
            val problema = try {
                cliente.newCall(peticion(grupo, clave)).execute().use { r ->
                    when {
                        r.isSuccessful -> { todas += leer(r.body.string(), grupo); null }
                        r.code == 401 || r.code == 403 -> ProblemaBolsa.CLAVE_RECHAZADA
                        r.code == 429 -> ProblemaBolsa.LIMITE
                        else -> ProblemaBolsa.RESPUESTA_RARA
                    }
                }
            } catch (_: IOException) {
                ProblemaBolsa.SIN_CONEXION
            } catch (e: CancellationException) {
                throw e
            } catch (_: RuntimeException) {
                ProblemaBolsa.RESPUESTA_RARA
            }
            // Una respuesta rara puede ser cosa de un símbolo; con lo demás, insistir solo empeora las cosas.
            if (problema == ProblemaBolsa.RESPUESTA_RARA) raras = true else if (problema != null) return@withContext RespuestaBolsa(todas, problema)
        }
        RespuestaBolsa(todas, if (raras) ProblemaBolsa.RESPUESTA_RARA else null)
    }
}
