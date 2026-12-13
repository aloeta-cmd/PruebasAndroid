package io.github.aloetacmd.pruebasandroid.feature.logros

import android.content.Context
import android.util.Log
import io.github.aloetacmd.pruebasandroid.core.model.Logro
import io.github.aloetacmd.pruebasandroid.core.model.Logros
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lee `assets/catalogo/logros.json`. Si no es válido, la app sigue funcionando (sin logros). */
suspend fun cargarLogros(context: Context): List<Logro> = withContext(Dispatchers.IO) {
    val texto = runCatching {
        context.assets.open("catalogo/logros.json").bufferedReader().use { it.readText() }
    }.getOrNull() ?: return@withContext emptyList()
    when (val r = Logros.leer(texto)) {
        is Logros.Resultado.Ok -> r.catalogo.logros
        is Logros.Resultado.Errores -> {
            Log.w("Logros", "logros.json no válido: ${r.errores}")
            emptyList()
        }
    }
}
