package io.github.aloetacmd.pruebasandroid.core.model

import kotlinx.serialization.json.Json

/** Operaciones sobre la lista completa de hábitos (puras, testeables). */
object ListaHabitos {
    private val json = Json { ignoreUnknownKeys = true }

    fun aJson(habitos: List<Habito>): String = json.encodeToString(habitos)

    /** Si el texto está vacío o dañado, devuelve una lista vacía en vez de cerrar la app. */
    fun desdeJson(texto: String?): List<Habito> =
        if (texto.isNullOrBlank()) emptyList()
        else runCatching { json.decodeFromString<List<Habito>>(texto) }.getOrDefault(emptyList())

    fun siguienteId(habitos: List<Habito>): Long = (habitos.maxOfOrNull { it.id } ?: 0L) + 1

    fun agregar(habitos: List<Habito>, nuevo: Habito): List<Habito> =
        habitos + nuevo.copy(id = siguienteId(habitos))

    fun reemplazar(habitos: List<Habito>, habito: Habito): List<Habito> =
        habitos.map { if (it.id == habito.id) habito else it }

    fun borrar(habitos: List<Habito>, id: Long): List<Habito> = habitos.filterNot { it.id == id }

    fun modificar(habitos: List<Habito>, id: Long, cambio: (Habito) -> Habito): List<Habito> =
        habitos.map { if (it.id == id) cambio(it) else it }

    /** Mueve un hábito una posición arriba (-1) o abajo (+1). */
    fun mover(habitos: List<Habito>, id: Long, direccion: Int): List<Habito> {
        val i = habitos.indexOfFirst { it.id == id }
        val j = i + direccion
        if (i < 0 || j !in habitos.indices) return habitos
        return habitos.toMutableList().apply { add(j, removeAt(i)) }
    }
}
