package io.github.aloetacmd.pruebasandroid.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.aloetacmd.pruebasandroid.datos.Habito
import io.github.aloetacmd.pruebasandroid.datos.ListaHabitos
import io.github.aloetacmd.pruebasandroid.datos.RepositorioHabitos
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Puente entre la pantalla y los datos. Sobrevive a giros de pantalla
 * y hace las escrituras en segundo plano (corrutinas).
 */
class HabitosViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = RepositorioHabitos(app)

    /** null mientras se cargan los datos la primera vez. */
    val habitos: StateFlow<List<Habito>?> =
        repo.habitos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private fun cambiar(cambio: (List<Habito>) -> List<Habito>) {
        viewModelScope.launch { repo.actualizar(cambio) }
    }

    fun sumar(id: Long, dia: LocalDate, delta: Int) =
        cambiar { ListaHabitos.modificar(it, id) { h -> h.sumar(dia, delta) } }

    fun crear(habito: Habito) = cambiar { ListaHabitos.agregar(it, habito) }

    /** Aplica lo editado (nombre, emoji, color, meta, recordatorio) sobre la versión actual, sin tocar los registros. */
    fun guardar(editado: Habito) = cambiar {
        ListaHabitos.modificar(it, editado.id) { actual ->
            actual.copy(
                nombre = editado.nombre,
                emoji = editado.emoji,
                color = editado.color,
                meta = editado.meta,
                recordatorio = editado.recordatorio,
            )
        }
    }

    /** Reemplaza todos los hábitos por los de una copia de seguridad. */
    fun reemplazarTodo(nuevos: List<Habito>) = cambiar { nuevos }

    fun borrar(id: Long) = cambiar { ListaHabitos.borrar(it, id) }

    fun mover(id: Long, direccion: Int) = cambiar { ListaHabitos.mover(it, id, direccion) }
}
