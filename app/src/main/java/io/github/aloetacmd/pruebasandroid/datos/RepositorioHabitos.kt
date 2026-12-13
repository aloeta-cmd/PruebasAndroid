package io.github.aloetacmd.pruebasandroid.datos

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
        contexto.almacen.edit { prefs ->
            prefs[clave] = ListaHabitos.aJson(cambio(ListaHabitos.desdeJson(prefs[clave])))
        }
    }
}
