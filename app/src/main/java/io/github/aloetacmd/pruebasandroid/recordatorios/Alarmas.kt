package io.github.aloetacmd.pruebasandroid.recordatorios

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import io.github.aloetacmd.pruebasandroid.core.model.Avisos
import io.github.aloetacmd.pruebasandroid.core.model.Habito
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Programa los recordatorios con AlarmManager.
 *
 * ¿Por qué AlarmManager y no WorkManager?
 * - WorkManager sirve para trabajo que *debe hacerse aunque sea más tarde* (sincronizar, subir datos).
 *   No garantiza la hora: una tarea periódica diaria se va desplazando.
 * - AlarmManager sirve para *"despiértame a tal hora"*. Usamos el modo inexacto (setAndAllowWhileIdle):
 *   puede llegar unos minutos tarde si el teléfono duerme, pero NO necesita el permiso especial de
 *   alarmas exactas (que Android 14 niega por defecto). Para un recordatorio es suficiente.
 *
 * Las alarmas se pierden al reiniciar el teléfono: [ReceptorArranque] las vuelve a programar.
 */
object Alarmas {
    const val EXTRA_ID = "habito_id"

    fun programar(context: Context, habito: Habito, ahora: LocalDateTime = LocalDateTime.now()) {
        val hora = habito.horaRecordatorio() ?: return cancelar(context, habito.id)
        val cuando = Avisos.proximoDisparo(ahora, hora).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        context.getSystemService(AlarmManager::class.java)
            .setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cuando, pendiente(context, habito.id))
    }

    fun cancelar(context: Context, id: Long) {
        context.getSystemService(AlarmManager::class.java).cancel(pendiente(context, id))
    }

    /** Aplica solo lo que cambió entre dos versiones de la lista. */
    fun aplicar(context: Context, antes: List<Habito>, despues: List<Habito>) {
        val cambios = Avisos.cambios(antes, despues)
        cambios.cancelar.forEach { cancelar(context, it) }
        cambios.programar.forEach { programar(context, it) }
    }

    fun programarTodos(context: Context, habitos: List<Habito>) {
        habitos.filter { it.horaRecordatorio() != null }.forEach { programar(context, it) }
    }

    // Un PendingIntent por hábito (requestCode = id): así cada alarma se puede cancelar por separado.
    private fun pendiente(context: Context, id: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        id.toInt(),
        Intent(context, ReceptorRecordatorio::class.java).putExtra(EXTRA_ID, id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}
