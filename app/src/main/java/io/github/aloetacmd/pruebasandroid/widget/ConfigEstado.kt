package io.github.aloetacmd.pruebasandroid.widget

import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import io.github.aloetacmd.pruebasandroid.core.model.ConfigWidget

/*
 * Configuración por widget: cada widget puesto en la pantalla tiene su propio "estado" de Glance
 * (unas Preferences pequeñas). Aquí solo se traduce ConfigWidget ⇄ Preferences.
 * Está en un archivo aparte, sin nada de Android, para poder probarlo con un test JVM normal.
 */

private val CLAVE_HABITO = longPreferencesKey("habito_id")
private val CLAVE_COLOR = intPreferencesKey("color")
private const val TODOS = -1L
private const val AUTOMATICO = -1

fun Preferences.config() = ConfigWidget(
    habitoId = this[CLAVE_HABITO]?.takeIf { it != TODOS },
    color = this[CLAVE_COLOR]?.takeIf { it != AUTOMATICO },
)

fun ConfigWidget.guardarEn(prefs: MutablePreferences) {
    prefs[CLAVE_HABITO] = habitoId ?: TODOS
    prefs[CLAVE_COLOR] = color ?: AUTOMATICO
}
