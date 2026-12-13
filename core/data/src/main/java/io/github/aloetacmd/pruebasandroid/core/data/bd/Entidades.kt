package io.github.aloetacmd.pruebasandroid.core.data.bd

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import io.github.aloetacmd.pruebasandroid.core.model.Habito

/**
 * Tabla `habitos`: una fila por hábito.
 * `orden` guarda la posición en la lista (antes la daba el orden del JSON).
 */
@Entity(tableName = "habitos")
data class HabitoEntidad(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nombre: String,
    val emoji: String,
    val color: Int,
    val meta: Int,
    val recordatorio: String?,
    val orden: Int,
)

/**
 * Tabla `registros`: cuántas veces se hizo un hábito un día. Antes era un mapa dentro del JSON;
 * como tabla aparte se puede consultar y actualizar un día sin reescribir todo el historial.
 * Al borrar un hábito, sus registros se borran solos (CASCADE).
 */
@Entity(
    tableName = "registros",
    primaryKeys = ["habitoId", "dia"],
    foreignKeys = [
        ForeignKey(
            entity = HabitoEntidad::class,
            parentColumns = ["id"],
            childColumns = ["habitoId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("habitoId")],
)
data class RegistroEntidad(
    val habitoId: Long,
    val dia: String, // fecha ISO, "2026-12-13"
    val veces: Int,
)

/** Un hábito con todos sus registros (Room hace las dos consultas y las junta). */
data class HabitoConRegistros(
    @Embedded val habito: HabitoEntidad,
    @Relation(parentColumn = "id", entityColumn = "habitoId")
    val registros: List<RegistroEntidad>,
)

fun HabitoConRegistros.aModelo(): Habito = Habito(
    id = habito.id,
    nombre = habito.nombre,
    emoji = habito.emoji,
    color = habito.color,
    meta = habito.meta,
    registros = registros.filter { it.veces > 0 }.associate { it.dia to it.veces },
    recordatorio = habito.recordatorio,
)

fun Habito.aEntidad(orden: Int): HabitoEntidad =
    HabitoEntidad(id, nombre, emoji, color, meta, recordatorio, orden)

fun Habito.aRegistros(): List<RegistroEntidad> =
    registros.filterValues { it > 0 }.map { (dia, veces) -> RegistroEntidad(id, dia, veces) }
