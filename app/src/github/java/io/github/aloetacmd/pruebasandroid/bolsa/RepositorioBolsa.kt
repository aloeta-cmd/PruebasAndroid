package io.github.aloetacmd.pruebasandroid.bolsa

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.aloetacmd.pruebasandroid.core.model.AvisoBolsa
import io.github.aloetacmd.pruebasandroid.core.model.Cotizacion
import io.github.aloetacmd.pruebasandroid.core.model.ListaVigilancia
import io.github.aloetacmd.pruebasandroid.core.model.ListaVigilancia.Alta
import io.github.aloetacmd.pruebasandroid.core.model.ProblemaBolsa
import io.github.aloetacmd.pruebasandroid.core.model.QuoteSource
import java.time.Instant
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Guarda la lista de vigilancia y la revisa contra las [fuentes]: cada símbolo es de una sola. */
class RepositorioBolsa(
    private val datos: DataStore<Preferences>,
    private val fuentes: List<QuoteSource>,
    private val ahora: () -> Instant = Instant::now,
) {
    /** [problema] null = todo bien; [consultado] false = no hacía falta preguntar (lista vacía o bolsa cerrada). */
    data class Revision(val avisos: List<AvisoBolsa>, val problema: ProblemaBolsa?, val consultado: Boolean)

    private val revisando = Mutex()

    val lista: Flow<ListaVigilancia> = datos.data.map(::leer)

    /** Busca lo que escribió el usuario y, si existe, lo añade con su precio. */
    suspend fun anadir(texto: String): Alta {
        val (fuente, simbolo) = fuentes.firstNotNullOfOrNull { f -> f.normalizar(texto)?.let { f to it } } ?: return Alta.NO_VALIDO
        // Antes de gastar una consulta, ver si cabe.
        lista.first().anadir(simbolo).second.let { if (it != Alta.HECHO) return it }
        val respuesta = fuente.cotizaciones(listOf(simbolo))
        if (respuesta.cotizaciones.isEmpty()) return if (respuesta.problema == null) Alta.NO_EXISTE else Alta.SIN_RESPUESTA
        var alta = Alta.HECHO
        cambiar { actual ->
            val (nueva, resultado) = actual.anadir(simbolo)
            alta = resultado
            if (resultado == Alta.HECHO) nueva.recibir(respuesta.cotizaciones, fuente.mercado, ahora()).first else actual
        }
        return alta
    }

    suspend fun quitar(simbolo: String) = cambiar { it.quitar(simbolo) }

    suspend fun alertas(simbolo: String, objetivo: Double?, porcentaje: Double?) = cambiar { it.alertas(simbolo, objetivo, porcentaje) }

    /** Pide precios y devuelve los avisos que hay que enseñar. Con [forzar], aunque la bolsa esté cerrada. */
    suspend fun revisar(forzar: Boolean = false): Revision = revisando.withLock {
        val antes = lista.first()
        val avisos = mutableListOf<AvisoBolsa>()
        var problema: ProblemaBolsa? = null
        var consultado = false
        for (fuente in fuentes) {
            val suyos = antes.valores.map { it.simbolo }.filter(fuente::atiende)
            val momento = ahora()
            val ultima = antes.consultas[fuente.id]?.let(Instant::ofEpochMilli)
            if (suyos.isEmpty() || (!forzar && !fuente.mercado.tocaConsultar(momento, ultima, fuente.retraso))) continue
            consultado = true
            val respuesta = fuente.cotizaciones(suyos)
            problema = problema ?: respuesta.problema
            avisos += guardar(fuente, respuesta.cotizaciones, momento.takeIf { respuesta.problema == null })
        }
        Revision(avisos, problema, consultado)
    }

    /** [completa]: cuándo se preguntó, si no falló nada. Si falló, la consulta del cierre se repetirá en vez de perderse. */
    private suspend fun guardar(fuente: QuoteSource, cotizaciones: List<Cotizacion>, completa: Instant?): List<AvisoBolsa> {
        var avisos = emptyList<AvisoBolsa>()
        // Sobre la lista de AHORA: el usuario pudo cambiarla mientras llegaban los precios.
        cambiar { actual ->
            val (nueva, suyos) = actual.recibir(cotizaciones, fuente.mercado, ahora())
            avisos = suyos
            if (completa == null) nueva else nueva.copy(consultas = nueva.consultas + (fuente.id to completa.toEpochMilli()))
        }
        return avisos
    }

    private suspend fun cambiar(como: (ListaVigilancia) -> ListaVigilancia) {
        datos.edit { it[LISTA] = como(leer(it)).aTexto() }
    }

    private fun leer(p: Preferences): ListaVigilancia = p[LISTA]?.let(ListaVigilancia::deTexto) ?: ListaVigilancia()

    private companion object {
        val LISTA = stringPreferencesKey("lista")
    }
}
