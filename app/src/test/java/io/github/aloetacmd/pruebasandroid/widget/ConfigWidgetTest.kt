package io.github.aloetacmd.pruebasandroid.widget

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import io.github.aloetacmd.pruebasandroid.core.model.ConfigWidget
import org.junit.Assert.assertEquals
import org.junit.Test

/** La configuración de cada widget se guarda en su estado de Glance y se vuelve a leer igual. */
class ConfigWidgetTest {
    @Test
    fun guardaYLeeHabitoYColor() {
        val prefs = mutablePreferencesOf()
        ConfigWidget(habitoId = 7, color = 3).guardarEn(prefs)
        assertEquals(ConfigWidget(habitoId = 7, color = 3), prefs.config())
    }

    @Test
    fun todosLosHabitosYColorAutomaticoSeLeenComoNull() {
        val prefs = mutablePreferencesOf()
        ConfigWidget(habitoId = null, color = null).guardarEn(prefs)
        assertEquals(ConfigWidget(), prefs.config())
    }

    @Test
    fun unWidgetSinConfigurarUsaLoPredeterminado() {
        assertEquals(ConfigWidget(), emptyPreferences().config())
    }
}
