package io.github.aloetacmd.pruebasandroid.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.LocalDate

/**
 * Logros: metas a largo plazo que se desbloquean solas. Se definen en un JSON (contenido), y aquí
 * solo vive el "motor": cómo se mide cada TIPO. Añadir un logro nuevo de un tipo existente no
 * requiere tocar código; añadir un TIPO nuevo, sí (un caso más en [Logros.valor]).
 */
@Serializable
data class CatalogoLogros(val esquema: Int, val logros: List<Logro>)

@Serializable
data class Logro(
    val id: String,
    val nombre: Map<String, String>,
    val descripcion: Map<String, String>,
    val emoji: String,
    val tipo: TipoLogro,
    val objetivo: Int,
) {
    fun nombreEn(idioma: String) = nombre[idioma] ?: nombre.getValue(IDIOMA_BASE)
    fun descripcionEn(idioma: String) = descripcion[idioma] ?: descripcion.getValue(IDIOMA_BASE)
}

@Serializable
enum class TipoLogro {
    /** Mejor racha de cualquier hábito (días seguidos). */
    @SerialName("racha") RACHA,

    /** Días cumplidos sumando todos los hábitos. */
    @SerialName("dias_cumplidos") DIAS_CUMPLIDOS,

    /** Cuántos hábitos tienes a la vez. */
    @SerialName("habitos") HABITOS,

    /** Días en los que cumpliste TODOS tus hábitos actuales (con al menos uno). */
    @SerialName("dias_perfectos") DIAS_PERFECTOS,

    /** Veces registradas en total (cada +1 cuenta). */
    @SerialName("veces") VECES,
}

/** Estado de un logro para mostrarlo: cuánto llevas y si está conseguido. */
data class EstadoLogro(val logro: Logro, val valor: Int) {
    val conseguido: Boolean get() = valor >= logro.objetivo
    val progreso: Float get() = (valor.toFloat() / logro.objetivo).coerceIn(0f, 1f)
}

object Logros {
    const val ESQUEMA_ACTUAL = 1
    private val json = Json { ignoreUnknownKeys = false }

    /** Lo que mide cada tipo, con los datos actuales. */
    fun valor(tipo: TipoLogro, habitos: List<Habito>): Int = when (tipo) {
        TipoLogro.RACHA -> habitos.maxOfOrNull { it.mejorRacha() } ?: 0
        TipoLogro.DIAS_CUMPLIDOS -> habitos.sumOf { it.diasCumplidos().size }
        TipoLogro.HABITOS -> habitos.size
        TipoLogro.DIAS_PERFECTOS -> diasPerfectos(habitos)
        TipoLogro.VECES -> habitos.sumOf { it.totalVeces() }
    }

    fun evaluar(logros: List<Logro>, habitos: List<Habito>): List<EstadoLogro> {
        // Cada tipo se calcula una sola vez aunque haya varios logros del mismo tipo.
        val cache = mutableMapOf<TipoLogro, Int>()
        return logros.map { EstadoLogro(it, cache.getOrPut(it.tipo) { valor(it.tipo, habitos) }) }
    }

    private fun diasPerfectos(habitos: List<Habito>): Int {
        if (habitos.isEmpty()) return 0
        val candidatos: Set<LocalDate> = habitos.first().diasCumplidos().toSet()
        return candidatos.count { dia -> habitos.all { it.cumplido(dia) } }
    }

    sealed interface Resultado {
        data class Ok(val catalogo: CatalogoLogros) : Resultado
        data class Errores(val errores: List<String>) : Resultado
    }

    fun leer(texto: String): Resultado {
        val catalogo = try {
            json.decodeFromString<CatalogoLogros>(texto)
        } catch (e: SerializationException) {
            return Resultado.Errores(listOf("JSON no válido: ${e.message?.lineSequence()?.first()}"))
        } catch (e: IllegalArgumentException) {
            return Resultado.Errores(listOf("JSON no válido: ${e.message?.lineSequence()?.first()}"))
        }
        val errores = validar(catalogo)
        return if (errores.isEmpty()) Resultado.Ok(catalogo) else Resultado.Errores(errores)
    }

    fun validar(c: CatalogoLogros): List<String> = buildList {
        if (c.esquema != ESQUEMA_ACTUAL) add("esquema ${c.esquema} no soportado (se espera $ESQUEMA_ACTUAL)")
        c.logros.groupBy { it.id }.filterValues { it.size > 1 }.keys.forEach { add("id repetido: $it") }
        for (l in c.logros) {
            val donde = "logro '${l.id}'"
            if (!Regex("[a-z0-9_]+").matches(l.id)) add("$donde: el id solo admite a-z, 0-9 y _")
            for ((campo, textos, max) in listOf(Triple("nombre", l.nombre, 30), Triple("descripcion", l.descripcion, 80))) {
                if (IDIOMA_BASE !in textos) add("$donde: falta $campo en inglés (\"$IDIOMA_BASE\")")
                textos.forEach { (idioma, t) ->
                    if (t.isBlank()) add("$donde: $campo vacío en \"$idioma\"")
                    if (t.length > max) add("$donde: $campo de más de $max letras en \"$idioma\"")
                }
            }
            if (l.nombre.keys != l.descripcion.keys) add("$donde: nombre y descripción deben tener los mismos idiomas")
            if (l.emoji.isBlank()) add("$donde: falta el emoji")
            if (l.objetivo !in 1..10_000) add("$donde: objetivo ${l.objetivo} fuera de 1..10000")
        }
        // Dos logros del mismo tipo con el mismo objetivo se desbloquearían a la vez: seguramente es un error.
        c.logros.groupBy { it.tipo to it.objetivo }.filterValues { it.size > 1 }.values.forEach { repetidos ->
            add("logros con el mismo tipo y objetivo: ${repetidos.joinToString { it.id }}")
        }
    }
}
