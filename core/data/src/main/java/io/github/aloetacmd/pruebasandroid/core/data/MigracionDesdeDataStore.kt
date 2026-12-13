package io.github.aloetacmd.pruebasandroid.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import io.github.aloetacmd.pruebasandroid.core.model.ListaHabitos
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

// El mismo archivo de DataStore que usaban las versiones 0.2 a 0.5 de la app.
private val Context.almacenAntiguo by preferencesDataStore(name = "habitos")

/**
 * Pasa los datos de la v0.5 (un JSON dentro de DataStore) a la base de datos Room de la v0.6.
 *
 * - Se ejecuta antes de la primera lectura o escritura, y solo hace algo si queda el JSON antiguo.
 * - Primero copia y **después** borra el JSON: si la app se cerrara a mitad, se repetiría entera
 *   la próxima vez (la copia empieza vaciando Room, así que no se duplica nada).
 * - Si Room ya tenía datos (no debería pasar), gana Room y el JSON solo se borra.
 */
class MigracionDesdeDataStore(private val almacen: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.almacenAntiguo)

    private val mutex = Mutex()
    @Volatile private var hecha = false

    suspend fun migrarSiHaceFalta(repo: RepositorioRoom) {
        if (hecha) return
        mutex.withLock {
            if (hecha) return
            val json = almacen.data.first()[CLAVE]
            if (json != null) {
                val antiguos = ListaHabitos.desdeJson(json)
                repo.enTransaccion {
                    if (repo.estaVacia()) repo.insertarTodo(antiguos)
                }
                almacen.edit { it.remove(CLAVE) }
            }
            hecha = true
        }
    }

    companion object {
        val CLAVE = stringPreferencesKey("habitos_v1")
    }
}
