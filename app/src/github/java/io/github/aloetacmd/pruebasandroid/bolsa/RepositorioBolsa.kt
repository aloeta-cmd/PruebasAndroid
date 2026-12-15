package io.github.aloetacmd.pruebasandroid.bolsa

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.aloetacmd.pruebasandroid.core.model.AvisoBolsa
import io.github.aloetacmd.pruebasandroid.core.model.ListaVigilancia
import io.github.aloetacmd.pruebasandroid.core.model.ProblemaBolsa
import io.github.aloetacmd.pruebasandroid.core.model.QuoteSource
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Guarda la lista de vigilancia y la revisa contra la [QuoteSource]. */
class RepositorioBolsa(
    private val datos: DataStore<Preferences>,
    private val fuente: QuoteSource,
    private val ahora: () -> Instant = Instant::now,
) {
    /** [problema] null = todo bien; [consultado] false = la bolsa está cerrada y ya se sabía cómo acabó. */
    data class Revision(val avisos: List<AvisoBolsa>, val problema: ProblemaBolsa?, val consultado: Boolean)

    private val revisando = Mutex()

    val lista: Flow<ListaVigilancia> = datos.data.map(::leer)

    suspend fun anadir(texto: String): ListaVigilancia.Alta {
        var alta = ListaVigilancia.Alta.NO_VALIDO
        cambiar { lista -> lista.anadir(texto).let { (nueva, resultado) -> alta = resultado; nueva } }
        return alta
    }

    suspend fun quitar(simbolo: String) = cambiar { it.quitar(simbolo) }

    suspend fun alertas(simbolo: String, objetivo: Double?, porcentaje: Double?) = cambiar { it.alertas(simbolo, objetivo, porcentaje) }

    /** Pide precios y devuelve los avisos que hay que enseñar. Con [forzar], aunque la bolsa esté cerrada. */
    suspend fun revisar(forzar: Boolean = false): Revision = revisando.withLock {
        val antes = lista.first()
        val momento = ahora()
        val ultima = antes.ultimaConsulta?.let(Instant::ofEpochMilli)
        if (antes.valores.isEmpty() || (!forzar && !fuente.mercado.tocaConsultar(momento, ultima, fuente.retraso))) {
            return@withLock Revision(emptyList(), null, consultado = false)
        }
        val respuesta = fuente.cotizaciones(antes.valores.map { it.simbolo })
        var avisos = emptyList<AvisoBolsa>()
        // Sobre la lista de AHORA: el usuario pudo cambiarla mientras llegaban los precios.
        cambiar { actual ->
            val (nueva, suyos) = actual.recibir(respuesta.cotizaciones, fuente.mercado, ahora())
            avisos = suyos
            // Si falló, no cuenta como consulta: así se repite la del cierre en vez de perderse.
            if (respuesta.problema == null) nueva.copy(ultimaConsulta = momento.toEpochMilli()) else nueva
        }
        Revision(avisos, respuesta.problema, consultado = true)
    }

    private suspend fun cambiar(como: (ListaVigilancia) -> ListaVigilancia) {
        datos.edit { it[LISTA] = como(leer(it)).aTexto() }
    }

    private fun leer(p: Preferences): ListaVigilancia = p[LISTA]?.let(ListaVigilancia::deTexto) ?: ListaVigilancia()

    private companion object {
        val LISTA = stringPreferencesKey("lista")
    }
}
