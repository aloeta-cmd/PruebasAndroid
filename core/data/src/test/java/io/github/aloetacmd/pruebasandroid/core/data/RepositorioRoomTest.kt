package io.github.aloetacmd.pruebasandroid.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.test.core.app.ApplicationProvider
import io.github.aloetacmd.pruebasandroid.core.data.bd.BaseDatosHabitos
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import io.github.aloetacmd.pruebasandroid.core.model.ListaHabitos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/**
 * Tests del repositorio con una base de datos Room de verdad (en memoria).
 * Robolectric simula Android dentro de la JVM: corren en la Mac o en CI sin emulador.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RepositorioRoomTest {
    @get:Rule val carpeta = TemporaryFolder()

    private val hoy = LocalDate.of(2026, 12, 13)
    private lateinit var bd: BaseDatosHabitos
    private lateinit var alcance: CoroutineScope
    private lateinit var almacen: DataStore<Preferences>
    private val cambios = mutableListOf<Pair<List<Habito>, List<Habito>>>()

    @Before
    fun preparar() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        bd = BaseDatosHabitos.enMemoria(context)
        alcance = CoroutineScope(Dispatchers.IO + SupervisorJob())
        almacen = PreferenceDataStoreFactory.create(scope = alcance) { carpeta.newFile("viejo.preferences_pb") }
    }

    @After
    fun cerrar() {
        bd.close()
        alcance.cancel()
    }

    private fun repo(conMigracion: Boolean = true) = RepositorioRoom(
        bd,
        if (conMigracion) MigracionDesdeDataStore(almacen) else null,
        ObservadorCambios { antes, despues -> cambios += antes to despues },
    )

    // ---------- Operaciones ----------

    @Test
    fun crearAnadeAlFinalConIdNuevo() = runBlocking {
        val r = repo()
        val a = r.crear(Habito(id = 99, nombre = "A"))
        val b = r.crear(Habito(id = 99, nombre = "B"))
        assertTrue("los ids los asigna la base de datos", a != b && a != 99L)
        assertEquals(listOf("A", "B"), r.habitos.first().map { it.nombre })
    }

    @Test
    fun guardarCambiaLosDatosPeroNuncaElHistorial() = runBlocking {
        val r = repo()
        val id = r.crear(Habito(id = 0, nombre = "Agua", meta = 8))
        r.sumar(id, hoy, 3)
        // El editor manda un Habito sin registros: no debe borrar el historial.
        r.guardar(Habito(id = id, nombre = "Beber agua", emoji = "💧", meta = 6, recordatorio = "09:00"))
        val h = r.todos().single()
        assertEquals("Beber agua", h.nombre)
        assertEquals(6, h.meta)
        assertEquals("09:00", h.recordatorio)
        assertEquals(3, h.cuenta(hoy))
    }

    @Test
    fun sumarNuncaBajaDeCeroYNoGuardaDiasVacios() = runBlocking {
        val r = repo()
        val id = r.crear(Habito(id = 0, nombre = "Leer"))
        r.sumar(id, hoy, +2)
        r.sumar(id, hoy, -5)
        assertEquals(0, r.todos().single().cuenta(hoy))
        assertTrue("el día a 0 se borra de la tabla", r.todos().single().registros.isEmpty())
    }

    @Test
    fun alternarFuncionaComoCasillaConMetaUno() = runBlocking {
        val r = repo()
        val casilla = r.crear(Habito(id = 0, nombre = "Meditar"))
        val contador = r.crear(Habito(id = 0, nombre = "Agua", meta = 8))
        repeat(2) { r.alternarOSumar(casilla, hoy) }
        repeat(2) { r.alternarOSumar(contador, hoy) }
        val (m, a) = r.todos()
        assertEquals("marcar y desmarcar", 0, m.cuenta(hoy))
        assertEquals(2, a.cuenta(hoy))
    }

    @Test
    fun borrarQuitaTambienSusRegistros() = runBlocking {
        val r = repo()
        val id = r.crear(Habito(id = 0, nombre = "A"))
        r.sumar(id, hoy, 1)
        r.borrar(id)
        assertTrue(r.todos().isEmpty())
        // Si quedaran registros huérfanos, reaparecerían en un hábito nuevo con el mismo id.
        val nuevo = r.crear(Habito(id = 0, nombre = "B"))
        assertEquals(0, r.todos().single { it.id == nuevo }.cuenta(hoy))
    }

    @Test
    fun moverCambiaElOrdenYRespetaLosBordes() = runBlocking {
        val r = repo()
        val (a, b, c) = listOf("A", "B", "C").map { r.crear(Habito(id = 0, nombre = it)) }
        r.mover(c, -1)
        assertEquals(listOf("A", "C", "B"), r.todos().map { it.nombre })
        r.mover(a, -1) // ya es el primero: no hace nada
        r.mover(b, +1) // ya es el último: no hace nada
        assertEquals(listOf("A", "C", "B"), r.todos().map { it.nombre })
    }

    @Test
    fun reemplazarTodoImportaUnaCopiaCompleta() = runBlocking {
        val r = repo()
        r.crear(Habito(id = 0, nombre = "Se borrará"))
        val copia = listOf(
            Habito(id = 1, nombre = "Agua", meta = 8, registros = mapOf("2026-12-12" to 8, "2026-12-13" to 2)),
            Habito(id = 2, nombre = "Leer", recordatorio = "21:00"),
        )
        r.reemplazarTodo(copia)
        assertEquals(copia, r.todos())
    }

    @Test
    fun elObservadorRecibeElAntesYElDespues() = runBlocking {
        val r = repo()
        val id = r.crear(Habito(id = 0, nombre = "A", recordatorio = "08:00"))
        r.guardar(Habito(id = id, nombre = "A", recordatorio = null))
        assertEquals(2, cambios.size)
        val (antes, despues) = cambios.last()
        assertEquals("08:00", antes.single().recordatorio)
        assertNull(despues.single().recordatorio)
        r.mover(id, +1) // no cambia nada: no se avisa
        assertEquals(2, cambios.size)
    }

    // ---------- Migración desde DataStore (v0.5 → v0.6) ----------

    private fun guardarJsonAntiguo(habitos: List<Habito>) = runBlocking {
        almacen.edit { it[MigracionDesdeDataStore.CLAVE] = ListaHabitos.aJson(habitos) }
    }

    @Test
    fun migraLosDatosDeLaVersionAnteriorYBorraElJson() = runBlocking {
        val antiguos = listOf(
            Habito(id = 1, nombre = "Agua", emoji = "💧", color = 1, meta = 8, recordatorio = "09:00",
                registros = mapOf("2026-12-10" to 8, "2026-12-11" to 5)),
            Habito(id = 2, nombre = "Leer", registros = mapOf("2026-12-11" to 1)),
        )
        guardarJsonAntiguo(antiguos)

        val r = repo()
        assertEquals("todo llega igual, en el mismo orden", antiguos, r.habitos.first())
        assertNull("el JSON antiguo se borra", almacen.data.first()[MigracionDesdeDataStore.CLAVE])
        assertTrue("migrar no avisa al observador", cambios.isEmpty())
    }

    @Test
    fun laMigracionSoloOcurreUnaVez() = runBlocking {
        guardarJsonAntiguo(listOf(Habito(id = 1, nombre = "Agua")))
        repo().todos()
        // Otra instancia (como al reiniciar la app): no debe duplicar nada.
        val r = repo()
        r.crear(Habito(id = 0, nombre = "Nuevo"))
        assertEquals(listOf("Agua", "Nuevo"), r.todos().map { it.nombre })
    }

    @Test
    fun siRoomYaTieneDatosGanaRoom() = runBlocking {
        repo(conMigracion = false).crear(Habito(id = 0, nombre = "En Room"))
        guardarJsonAntiguo(listOf(Habito(id = 1, nombre = "Viejo")))
        assertEquals(listOf("En Room"), repo().todos().map { it.nombre })
        assertNull(almacen.data.first()[MigracionDesdeDataStore.CLAVE])
    }

    @Test
    fun unJsonDanadoNoRompeLaApp() = runBlocking {
        almacen.edit { it[MigracionDesdeDataStore.CLAVE] = "{esto no es json" }
        assertTrue(repo().todos().isEmpty())
        assertNull(almacen.data.first()[MigracionDesdeDataStore.CLAVE])
    }
}
