package io.github.aloetacmd.pruebasandroid.core.data.bd

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Consultas a la base de datos. Room escribe el código SQL a partir de estas anotaciones. */
@Dao
interface HabitosDao {
    /** Se vuelve a emitir cada vez que cambian `habitos` o `registros`. */
    @Transaction
    @Query("SELECT * FROM habitos ORDER BY orden, id")
    fun observar(): Flow<List<HabitoConRegistros>>

    @Transaction
    @Query("SELECT * FROM habitos ORDER BY orden, id")
    suspend fun todos(): List<HabitoConRegistros>

    @Transaction
    @Query("SELECT * FROM habitos WHERE id = :id")
    suspend fun uno(id: Long): HabitoConRegistros?

    @Query("SELECT COUNT(*) FROM habitos")
    suspend fun cuantos(): Int

    @Query("SELECT COALESCE(MAX(orden), -1) + 1 FROM habitos")
    suspend fun siguienteOrden(): Int

    @Insert
    suspend fun insertar(habito: HabitoEntidad): Long

    @Update
    suspend fun actualizar(habito: HabitoEntidad)

    @Query("DELETE FROM habitos WHERE id = :id")
    suspend fun borrar(id: Long)

    @Query("DELETE FROM habitos")
    suspend fun borrarTodos()

    @Upsert
    suspend fun guardarRegistro(registro: RegistroEntidad)

    @Insert
    suspend fun insertarRegistros(registros: List<RegistroEntidad>)

    @Query("DELETE FROM registros WHERE habitoId = :habitoId AND dia = :dia")
    suspend fun borrarRegistro(habitoId: Long, dia: String)

    @Query("UPDATE habitos SET orden = :orden WHERE id = :id")
    suspend fun cambiarOrden(id: Long, orden: Int)
}
