package io.github.aloetacmd.pruebasandroid

import android.app.Application
import android.content.Context
import io.github.aloetacmd.pruebasandroid.actualizador.Actualizador
import io.github.aloetacmd.pruebasandroid.actualizador.crearActualizador
import io.github.aloetacmd.pruebasandroid.core.data.MigracionDesdeDataStore
import io.github.aloetacmd.pruebasandroid.core.data.ObservadorCambios
import io.github.aloetacmd.pruebasandroid.core.data.Preferencias
import io.github.aloetacmd.pruebasandroid.core.data.RepositorioHabitos
import io.github.aloetacmd.pruebasandroid.core.data.RepositorioRoom
import io.github.aloetacmd.pruebasandroid.core.data.bd.BaseDatosHabitos
import io.github.aloetacmd.pruebasandroid.recordatorios.Alarmas
import io.github.aloetacmd.pruebasandroid.widget.actualizarWidgets
import io.github.aloetacmd.pruebasandroid.widget.publicarVistasPrevias
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Inyección de dependencias "a mano": aquí se crea cada pieza una sola vez y se conectan entre sí.
 *
 * ¿Por qué no Hilt? Hilt automatiza esto con anotaciones, y en apps grandes (decenas de pantallas y
 * servicios) compensa. Aquí hay un repositorio y una base de datos: con Hilt habría que añadir un
 * plugin de Gradle, un procesador de anotaciones (más tiempo de compilación en cada build de CI) y
 * "magia" difícil de seguir para alguien que aprende. Este archivo hace lo mismo en 30 líneas
 * legibles. Si la app creciera, migrar a Hilt sería mover estas líneas a módulos `@Provides`.
 */
class Contenedor(context: Context) {
    private val app = context.applicationContext

    private val baseDatos: BaseDatosHabitos by lazy { BaseDatosHabitos.crear(app) }

    /** Lo que pasa después de cada cambio: reprogramar alarmas y redibujar todos los widgets. */
    private val observador = ObservadorCambios { antes, despues ->
        Alarmas.aplicar(app, antes, despues)
        actualizarWidgets(app)
    }

    val repositorio: RepositorioHabitos by lazy {
        RepositorioRoom(baseDatos, MigracionDesdeDataStore(app), observador)
    }

    val preferencias: Preferencias by lazy { Preferencias(app) }

    /** Solo existe en la versión de GitHub; en la de Play es null (ver actualizador/Actualizador.kt). */
    val actualizador: Actualizador? by lazy { crearActualizador(app) }
}

/** La clase Application vive mientras viva el proceso: el sitio natural para el contenedor. */
class HabitosApp : Application() {
    val contenedor: Contenedor by lazy { Contenedor(this) }

    /** Trabajo en segundo plano que vive lo que vive la app (no depende de ninguna pantalla). */
    val corrutinas = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        corrutinas.launch { publicarVistasPrevias(this@HabitosApp) }
    }
}

/** Atajo para receptores y widget, que solo tienen un Context. */
val Context.contenedor: Contenedor get() = (applicationContext as HabitosApp).contenedor
