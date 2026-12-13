package io.github.aloetacmd.pruebasandroid.core.data

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/** DataStore funciona en la JVM pura: este test ni siquiera necesita Robolectric. */
class PreferenciasTest {
    @get:Rule val carpeta = TemporaryFolder()
    private val alcance = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val prefs by lazy {
        Preferencias(PreferenceDataStoreFactory.create(scope = alcance) { carpeta.newFile("ajustes.preferences_pb") })
    }

    @After fun cerrar() = alcance.cancel()

    @Test
    fun laBienvenidaEmpiezaSinVerYSeRecuerda() = runBlocking {
        assertFalse(prefs.bienvenidaVista.first())
        prefs.marcarBienvenidaVista()
        assertTrue(prefs.bienvenidaVista.first())
    }

    @Test
    fun losLogrosAnunciadosSeAcumulan() = runBlocking {
        assertNull("null = nunca se ha anunciado nada (primera vez)", prefs.logrosAnunciados.first())
        prefs.anunciarLogros(setOf("a"))
        prefs.anunciarLogros(setOf("b", "a"))
        assertEquals(setOf("a", "b"), prefs.logrosAnunciados.first())
    }
}
