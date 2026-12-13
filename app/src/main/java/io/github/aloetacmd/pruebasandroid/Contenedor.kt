package io.github.aloetacmd.pruebasandroid

import android.app.Application
import android.content.Context
import androidx.glance.appwidget.updateAll
import io.github.aloetacmd.pruebasandroid.core.data.MigracionDesdeDataStore
import io.github.aloetacmd.pruebasandroid.core.data.ObservadorCambios
import io.github.aloetacmd.pruebasandroid.core.data.Preferencias
import io.github.aloetacmd.pruebasandroid.core.data.RepositorioHabitos
import io.github.aloetacmd.pruebasandroid.core.data.RepositorioRoom
import io.github.aloetacmd.pruebasandroid.core.data.bd.BaseDatosHabitos
import io.github.aloetacmd.pruebasandroid.recordatorios.Alarmas
import io.github.aloetacmd.pruebasandroid.widget.WidgetHabitos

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

    /** Lo que pasa después de cada cambio: reprogramar alarmas y redibujar el widget. */
    private val observador = ObservadorCambios { antes, despues ->
        Alarmas.aplicar(app, antes, despues)
        WidgetHabitos().updateAll(app)
    }

    val repositorio: RepositorioHabitos by lazy {
        RepositorioRoom(baseDatos, MigracionDesdeDataStore(app), observador)
    }

    val preferencias: Preferencias by lazy { Preferencias(app) }
}

/** La clase Application vive mientras viva el proceso: el sitio natural para el contenedor. */
class HabitosApp : Application() {
    val contenedor: Contenedor by lazy { Contenedor(this) }
}

/** Atajo para receptores y widget, que solo tienen un Context. */
val Context.contenedor: Contenedor get() = (applicationContext as HabitosApp).contenedor
