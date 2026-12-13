package io.github.aloetacmd.pruebasandroid.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.ajustes by preferencesDataStore(name = "ajustes")

/**
 * Ajustes pequeños de la app (no son datos del usuario: no van en Room ni en la copia de seguridad).
 * DataStore es perfecto para esto: pares clave-valor, asíncrono y seguro.
 */
class Preferencias(private val almacen: DataStore<Preferences>) {
    constructor(context: Context) : this(context.applicationContext.ajustes)

    /** ¿Ya vio la bienvenida? */
    val bienvenidaVista: Flow<Boolean> =
        almacen.data.map { it[BIENVENIDA] ?: false }.distinctUntilChanged()

    suspend fun marcarBienvenidaVista(vista: Boolean = true) {
        almacen.edit { it[BIENVENIDA] = vista }
    }

    /** Logros que ya se anunciaron (para no repetir el aviso cada vez que se abre la app). */
    val logrosAnunciados: Flow<Set<String>?> =
        almacen.data.map { it[LOGROS] }.distinctUntilChanged()

    suspend fun anunciarLogros(ids: Set<String>) {
        almacen.edit { it[LOGROS] = (it[LOGROS] ?: emptySet()) + ids }
    }

    private companion object {
        val BIENVENIDA = booleanPreferencesKey("bienvenida_vista")
        val LOGROS = stringSetPreferencesKey("logros_anunciados")
    }
}
