package io.github.aloetacmd.pruebasandroid.widget

import android.content.Context
import android.os.Build
import androidx.core.content.edit
import androidx.glance.appwidget.GlanceAppWidgetManager
import io.github.aloetacmd.pruebasandroid.BuildConfig
import io.github.aloetacmd.pruebasandroid.receptoresDelSabor

/**
 * Vistas previas del selector de widgets.
 * - Android 15+: el sistema guarda una vista previa GENERADA con el propio widget (providePreview de
 *   cada widget, con datos de ejemplo). Hay que publicarla una vez; aquí se hace al abrir la app si la
 *   versión cambió (el sistema limita cuántas veces se puede llamar, así que no se repite sin motivo).
 * - Android 12–14 y anteriores: se usa la imagen fija `previewImage` de cada ficha en res/xml.
 */
suspend fun publicarVistasPrevias(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) return
    val prefs = context.getSharedPreferences("widgets", Context.MODE_PRIVATE)
    val gestor = GlanceAppWidgetManager(context)
    val receptores = listOf(
        ReceptorWidgetHabitos::class, ReceptorWidgetHabito::class, ReceptorWidgetRacha::class,
        ReceptorWidgetCalor::class, ReceptorWidgetProgreso::class,
    ) + receptoresDelSabor
    // Se apunta una a una: si el sistema corta a la mitad por el límite, la próxima vez se sigue donde quedó.
    for (receptor in receptores) {
        val clave = "vista_" + receptor.java.simpleName
        if (prefs.getInt(clave, -1) == BuildConfig.VERSION_CODE) continue
        val bien = runCatching { gestor.setWidgetPreviews(receptor) }.getOrNull() == GlanceAppWidgetManager.SET_WIDGET_PREVIEWS_RESULT_SUCCESS
        if (!bien) return
        prefs.edit { putInt(clave, BuildConfig.VERSION_CODE) }
    }
}
