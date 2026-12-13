package io.github.aloetacmd.pruebasandroid.core.data

import androidx.room.withTransaction
import io.github.aloetacmd.pruebasandroid.core.data.bd.BaseDatosHabitos
import io.github.aloetacmd.pruebasandroid.core.data.bd.RegistroEntidad
import io.github.aloetacmd.pruebasandroid.core.data.bd.aEntidad
import io.github.aloetacmd.pruebasandroid.core.data.bd.aModelo
import io.github.aloetacmd.pruebasandroid.core.data.bd.aRegistros
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import java.time.LocalDate

/**
 * Todo lo que la app puede hacer con los hábitos guardados.
 *
 * Es una **interfaz**: las pantallas, el widget y las notificaciones dependen de ella y no de Room.
 * Así los tests pueden usar otra implementación, y cambiar de base de datos no toca las pantallas.
 */
interface RepositorioHabitos {
    /** La lista ordenada; se vuelve a emitir con cada cambio. */
    val habitos: Flow<List<Habito>>

    suspend fun todos(): List<Habito>

    /** Crea un hábito (sin registros) al final de la lista y devuelve su id. */
    suspend fun crear(habito: Habito): Long

    /** Cambia nombre, emoji, color, meta y recordatorio. Nunca toca el historial. */
    suspend fun guardar(habito: Habito)

    suspend fun borrar(id: Long)

    /** Mueve un hábito una posición arriba (-1) o abajo (+1). */
    suspend fun mover(id: Long, direccion: Int)

    /** Suma (o resta) veces a un día. Nunca baja de cero. */
    suspend fun sumar(id: Long, dia: LocalDate, delta: Int)

    /** Si la meta es 1 actúa como casilla: marca o desmarca. Si no, suma uno. */
    suspend fun alternarOSumar(id: Long, dia: LocalDate)

    /** Reemplaza todo (al importar una copia de seguridad). */
    suspend fun reemplazarTodo(habitos: List<Habito>)
}

/**
 * Quien quiera enterarse de los cambios (el widget, las alarmas...) implementa esto.
 * Lo conecta `:app`, así `:core:data` no necesita saber que existen widgets ni notificaciones.
 */
fun interface ObservadorCambios {
    suspend fun alCambiar(antes: List<Habito>, despues: List<Habito>)
}

/** Implementación con Room. */
class RepositorioRoom(
    private val bd: BaseDatosHabitos,
    private val migracion: MigracionDesdeDataStore? = null,
    private val observador: ObservadorCambios = ObservadorCambios { _, _ -> },
) : RepositorioHabitos {
    private val dao = bd.dao()

    override val habitos: Flow<List<Habito>> =
        dao.observar()
            .map { lista -> lista.map { it.aModelo() } }
            // Antes de la primera lectura, trae los datos de versiones antiguas (solo pasa una vez).
            .onStart { migracion?.migrarSiHaceFalta(this@RepositorioRoom) }

    override suspend fun todos(): List<Habito> {
        migracion?.migrarSiHaceFalta(this)
        return dao.todos().map { it.aModelo() }
    }

    override suspend fun crear(habito: Habito): Long {
        var id = 0L
        cambiar {
            id = dao.insertar(habito.copy(id = 0).aEntidad(orden = dao.siguienteOrden()))
        }
        return id
    }

    override suspend fun guardar(habito: Habito) = cambiar {
        val actual = dao.uno(habito.id) ?: return@cambiar
        dao.actualizar(
            actual.habito.copy(
                nombre = habito.nombre,
                emoji = habito.emoji,
                color = habito.color,
                meta = habito.meta,
                recordatorio = habito.recordatorio,
            ),
        )
    }

    override suspend fun borrar(id: Long) = cambiar { dao.borrar(id) }

    override suspend fun mover(id: Long, direccion: Int) = cambiar {
        val lista = dao.todos().map { it.habito }
        val i = lista.indexOfFirst { it.id == id }
        val j = i + direccion
        if (i < 0 || j !in lista.indices) return@cambiar
        // Se reescriben los órdenes 0, 1, 2... con los dos intercambiados (así no hay empates).
        val nueva = lista.toMutableList().apply { add(j, removeAt(i)) }
        nueva.forEachIndexed { orden, h -> if (h.orden != orden) dao.cambiarOrden(h.id, orden) }
    }

    override suspend fun sumar(id: Long, dia: LocalDate, delta: Int) = cambiar {
        val habito = dao.uno(id)?.aModelo() ?: return@cambiar
        // La regla "nunca baja de cero" vive en el modelo (Habito.sumar); aquí solo se guarda.
        val veces = habito.sumar(dia, delta).cuenta(dia)
        if (veces > 0) {
            dao.guardarRegistro(
                RegistroEntidad(id, dia.toString(), veces),
            )
        } else {
            dao.borrarRegistro(id, dia.toString())
        }
    }

    override suspend fun alternarOSumar(id: Long, dia: LocalDate) {
        val habito = dao.uno(id)?.aModelo() ?: return
        sumar(id, dia, if (habito.meta == 1 && habito.cumplido(dia)) -1 else +1)
    }

    override suspend fun reemplazarTodo(habitos: List<Habito>) = cambiar { insertarTodo(habitos) }

    /** Usado también por la migración (sin avisar al observador dos veces). */
    internal suspend fun insertarTodo(habitos: List<Habito>) {
        dao.borrarTodos()
        habitos.forEachIndexed { orden, h ->
            val id = dao.insertar(h.aEntidad(orden))
            dao.insertarRegistros(h.copy(id = id).aRegistros())
        }
    }

    internal suspend fun estaVacia(): Boolean = dao.cuantos() == 0

    internal suspend fun <T> enTransaccion(bloque: suspend () -> T): T = bd.withTransaction { bloque() }

    /** Aplica un cambio en una transacción y avisa al observador con el antes y el después. */
    private suspend fun cambiar(cambio: suspend () -> Unit) {
        migracion?.migrarSiHaceFalta(this)
        val (antes, despues) = bd.withTransaction {
            val antes = dao.todos().map { it.aModelo() }
            cambio()
            antes to dao.todos().map { it.aModelo() }
        }
        if (antes != despues) observador.alCambiar(antes, despues)
    }
}
