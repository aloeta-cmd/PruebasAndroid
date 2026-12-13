package io.github.aloetacmd.pruebasandroid.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalDateTime

/** Lo que se guarda en el archivo .json de una copia de seguridad. */
@Serializable
data class CopiaSeguridad(
    val formato: String,
    val version: Int,
    val exportada: String,
    val habitos: List<Habito>,
)

/** Exportar e importar copias (lógica pura; leer/escribir el archivo lo hace la pantalla con SAF). */
object Copias {
    const val FORMATO = "habitos-copia"
    const val VERSION = 1

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true // legible si alguien abre el archivo
    }

    fun exportar(habitos: List<Habito>, ahora: LocalDateTime): String =
        json.encodeToString(CopiaSeguridad(FORMATO, VERSION, ahora.withNano(0).toString(), habitos))

    fun nombreArchivo(hoy: LocalDate): String = "habitos-$hoy.json"

    enum class Error { INVALIDA, VERSION_NUEVA }

    sealed interface Resultado {
        data class Ok(val habitos: List<Habito>) : Resultado
        data class Fallo(val error: Error) : Resultado
    }

    fun importar(texto: String): Resultado {
        val copia = try {
            json.decodeFromString<CopiaSeguridad>(texto)
        } catch (e: SerializationException) {
            return Resultado.Fallo(Error.INVALIDA)
        } catch (e: IllegalArgumentException) { // p. ej. una meta de 0 en el archivo
            return Resultado.Fallo(Error.INVALIDA)
        }
        if (copia.formato != FORMATO) return Resultado.Fallo(Error.INVALIDA)
        if (copia.version > VERSION) return Resultado.Fallo(Error.VERSION_NUEVA)
        // Se renumeran los ids (1, 2, 3...) por si el archivo trae ids repetidos.
        return Resultado.Ok(copia.habitos.mapIndexed { i, h -> h.copy(id = i + 1L) })
    }
}
