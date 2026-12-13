package io.github.aloetacmd.pruebasandroid.feature.habitos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.aloetacmd.pruebasandroid.core.data.RepositorioHabitos
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.model.Plantilla
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * Puente entre las pantallas y los datos. Sobrevive a los giros de pantalla.
 *
 * No crea su repositorio: se lo dan (inyección de dependencias). En la app es el de Room;
 * en un test podría ser uno falso en memoria.
 */
class HabitosViewModel(
    private val repo: RepositorioHabitos,
    private val catalogo: suspend () -> List<Plantilla>,
) : ViewModel() {

    /** null mientras se cargan los datos la primera vez. */
    val habitos: StateFlow<List<Habito>?> =
        repo.habitos.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /**
     * Sugerencias para la lista vacía. Carga diferida: el JSON solo se lee si alguien las muestra
     * (y solo una vez), no al arrancar la app.
     */
    val sugerencias: StateFlow<List<Plantilla>> =
        flow { emit(catalogo()) }.stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private fun lanzar(accion: suspend RepositorioHabitos.() -> Unit) {
        viewModelScope.launch { repo.accion() }
    }

    fun sumar(id: Long, dia: LocalDate, delta: Int) = lanzar { sumar(id, dia, delta) }
    fun crear(habito: Habito) = lanzar { crear(habito) }
    fun guardar(editado: Habito) = lanzar { guardar(editado) }
    fun borrar(id: Long) = lanzar { borrar(id) }
    fun mover(id: Long, direccion: Int) = lanzar { mover(id, direccion) }
    fun reemplazarTodo(nuevos: List<Habito>) = lanzar { reemplazarTodo(nuevos) }
}
