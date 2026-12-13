package io.github.aloetacmd.pruebasandroid.core.data.bd

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * La base de datos SQLite de la app.
 *
 * Si algún día cambia el esquema (una columna nueva, por ejemplo), se sube `version` y se añade una
 * migración (`AutoMigration` o `Migration`). Room compara con los JSON de `core/data/schemas/` y
 * nunca se pierden los datos del usuario.
 */
@Database(
    entities = [HabitoEntidad::class, RegistroEntidad::class],
    version = 1,
    exportSchema = true,
)
abstract class BaseDatosHabitos : RoomDatabase() {
    abstract fun dao(): HabitosDao

    companion object {
        const val NOMBRE = "habitos.db"

        fun crear(context: Context): BaseDatosHabitos =
            Room.databaseBuilder(context.applicationContext, BaseDatosHabitos::class.java, NOMBRE).build()

        /** Para tests: vive en memoria y desaparece al cerrarla. */
        fun enMemoria(context: Context): BaseDatosHabitos =
            Room.inMemoryDatabaseBuilder(context, BaseDatosHabitos::class.java).build()
    }
}
