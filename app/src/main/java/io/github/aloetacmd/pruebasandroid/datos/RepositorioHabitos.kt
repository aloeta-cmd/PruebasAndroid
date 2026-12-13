package io.github.aloetacmd.pruebasandroid.datos

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.appwidget.updateAll
import io.github.aloetacmd.pruebasandroid.recordatorios.Alarmas
import io.github.aloetacmd.pruebasandroid.widget.WidgetHabitos
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Un único archivo de DataStore por app (lo crea Android en el almacenamiento privado de la app).
private val Context.almacen by preferencesDataStore(name = "habitos")

/**
 * Guarda los hábitos en el teléfono, como JSON dentro de DataStore.
 * Lo usan tanto la app como el widget, así que los dos ven siempre lo mismo.
 */
class RepositorioHabitos(context: Context) {
    private val contexto = context.applicationContext
    private val clave = stringPreferencesKey("habitos_v1")

    /** Emite la lista cada vez que cambia. */
    val habitos: Flow<List<Habito>> = contexto.almacen.data.map { ListaHabitos.desdeJson(it[clave]) }

    /** Cambia la lista de forma atómica (leer + modificar + guardar en un solo paso). */
    suspend fun actualizar(cambio: (List<Habito>) -> List<Habito>) {
        var antes = emptyList<Habito>()
        var despues = emptyList<Habito>()
        contexto.almacen.edit { prefs ->
            antes = ListaHabitos.desdeJson(prefs[clave])
            despues = cambio(antes)
            prefs[clave] = ListaHabitos.aJson(despues)
        }
        // Programa o cancela solo los recordatorios que cambiaron.
        Alarmas.aplicar(contexto, antes, despues)
        // Redibuja los widgets puestos en la pantalla de inicio (si no hay ninguno, no hace nada).
        WidgetHabitos().updateAll(contexto)
    }
}
