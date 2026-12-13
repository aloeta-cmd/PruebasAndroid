package io.github.aloetacmd.pruebasandroid.feature.habitos

import android.content.Context
import android.util.Log
import io.github.aloetacmd.pruebasandroid.core.model.Catalogos
import io.github.aloetacmd.pruebasandroid.core.model.Plantilla
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Lee `assets/catalogo/sugerencias.json`. Si el archivo no es válido, la app sigue (sin sugerencias). */
suspend fun cargarSugerencias(context: Context): List<Plantilla> = withContext(Dispatchers.IO) {
    val texto = runCatching {
        context.assets.open("catalogo/sugerencias.json").bufferedReader().use { it.readText() }
    }.getOrNull() ?: return@withContext emptyList()
    when (val r = Catalogos.leer(texto)) {
        is Catalogos.Resultado.Ok -> r.catalogo.sugerencias
        is Catalogos.Resultado.Errores -> {
            Log.w("Catalogo", "sugerencias.json no válido: ${r.errores}")
            emptyList()
        }
    }
}
