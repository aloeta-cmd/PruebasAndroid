package io.github.aloetacmd.pruebasandroid.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/**
 * Contenido de la app que NO es código: hábitos sugeridos (y, más adelante, logros...).
 * Vive en archivos JSON (`feature/habitos/src/main/assets/catalogo/`) y se valida al cargarlo,
 * así añadir una sugerencia o un idioma no obliga a tocar el motor. Ver docs/ARQUITECTURA.md.
 */
@Serializable
data class Catalogo(
    /** Versión del formato del archivo. Si la app no la entiende, no lo carga. */
    val esquema: Int,
    val sugerencias: List<Plantilla>,
)

/** Un hábito sugerido. `nombre` lleva una traducción por idioma ("en" es obligatorio). */
@Serializable
data class Plantilla(
    val id: String,
    val nombre: Map<String, String>,
    val emoji: String,
    val color: Int,
    val meta: Int = 1,
    @SerialName("recordatorio") val recordatorio: String? = null,
) {
    /** El nombre en ese idioma; si no hay traducción, en inglés. */
    fun nombreEn(idioma: String): String = nombre[idioma] ?: nombre.getValue(IDIOMA_BASE)

    fun aHabito(idioma: String): Habito =
        Habito(id = 0, nombre = nombreEn(idioma), emoji = emoji, color = color, meta = meta, recordatorio = recordatorio)
}

const val IDIOMA_BASE = "en"

object Catalogos {
    const val ESQUEMA_ACTUAL = 1
    const val COLORES = 8 // tamaño de la paleta (core:ui/PaletaHabitos)

    private val json = Json { ignoreUnknownKeys = false } // estricto: un campo mal escrito es un error

    sealed interface Resultado {
        data class Ok(val catalogo: Catalogo) : Resultado
        data class Errores(val errores: List<String>) : Resultado
    }

    /** Lee y valida. Devuelve TODOS los errores encontrados (útil en el test que revisa el archivo real). */
    fun leer(texto: String): Resultado {
        val catalogo = try {
            json.decodeFromString<Catalogo>(texto)
        } catch (e: SerializationException) {
            return Resultado.Errores(listOf("JSON no válido: ${e.message?.lineSequence()?.first()}"))
        } catch (e: IllegalArgumentException) {
            return Resultado.Errores(listOf("JSON no válido: ${e.message?.lineSequence()?.first()}"))
        }
        val errores = validar(catalogo)
        return if (errores.isEmpty()) Resultado.Ok(catalogo) else Resultado.Errores(errores)
    }

    fun validar(c: Catalogo): List<String> = buildList {
        if (c.esquema != ESQUEMA_ACTUAL) add("esquema ${c.esquema} no soportado (se espera $ESQUEMA_ACTUAL)")
        c.sugerencias.groupBy { it.id }.filterValues { it.size > 1 }.keys.forEach { add("id repetido: $it") }
        for (p in c.sugerencias) {
            val donde = "sugerencia '${p.id}'"
            if (!Regex("[a-z0-9_]+").matches(p.id)) add("$donde: el id solo admite a-z, 0-9 y _")
            if (IDIOMA_BASE !in p.nombre) add("$donde: falta el nombre en inglés (\"$IDIOMA_BASE\")")
            p.nombre.forEach { (idioma, texto) ->
                if (texto.isBlank()) add("$donde: nombre vacío en \"$idioma\"")
                if (texto.length > 40) add("$donde: nombre de más de 40 letras en \"$idioma\"")
            }
            if (p.emoji.isBlank()) add("$donde: falta el emoji")
            if (p.color !in 0 until COLORES) add("$donde: color ${p.color} fuera de 0..${COLORES - 1}")
            if (p.meta !in 1..99) add("$donde: meta ${p.meta} fuera de 1..99")
            if (p.recordatorio != null && !Regex("""([01]\d|2[0-3]):[0-5]\d""").matches(p.recordatorio)) {
                add("$donde: recordatorio '${p.recordatorio}' no es una hora HH:mm")
            }
        }
    }
}
