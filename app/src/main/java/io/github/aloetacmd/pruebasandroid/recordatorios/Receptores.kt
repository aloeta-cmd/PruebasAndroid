package io.github.aloetacmd.pruebasandroid.recordatorios

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import io.github.aloetacmd.pruebasandroid.datos.ListaHabitos
import io.github.aloetacmd.pruebasandroid.datos.RepositorioHabitos
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Ejecuta [trabajo] en segundo plano desde un BroadcastReceiver.
 * goAsync() le dice a Android "aún no he terminado" (hay unos segundos de margen).
 */
private fun BroadcastReceiver.enSegundoPlano(trabajo: suspend () -> Unit) {
    val pendiente = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
        try {
            trabajo()
        } finally {
            pendiente.finish()
        }
    }
}

/** Suena la alarma de un hábito: muestra el aviso (si hoy aún no se cumplió) y programa el de mañana. */
class ReceptorRecordatorio : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(Alarmas.EXTRA_ID, -1)
        enSegundoPlano {
            val habito = RepositorioHabitos(context).habitos.first().find { it.id == id } ?: return@enSegundoPlano
            if (habito.horaRecordatorio() == null) return@enSegundoPlano
            val hoy = LocalDate.now()
            if (!habito.cumplido(hoy)) Notificaciones.mostrar(context, habito, hoy)
            // +1 minuto de margen para que no vuelva a calcular "hoy" si la alarma llegó justo a la hora.
            Alarmas.programar(context, habito, LocalDateTime.now().plusMinutes(1))
        }
    }
}

/** Botón de la notificación: suma uno hoy; si con eso se cumple la meta, quita la notificación. */
class ReceptorAccion : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(Alarmas.EXTRA_ID, -1)
        enSegundoPlano {
            val hoy = LocalDate.now()
            val repo = RepositorioHabitos(context)
            repo.actualizar { lista -> ListaHabitos.modificar(lista, id) { it.sumar(hoy) } }
            val habito = repo.habitos.first().find { it.id == id }
            if (habito == null || habito.cumplido(hoy)) {
                Notificaciones.quitar(context, id)
            } else {
                Notificaciones.mostrar(context, habito, hoy) // actualiza "Llevas 3 de 8"
            }
        }
    }
}

/** Tras reiniciar el teléfono, actualizar la app o cambiar la hora/zona horaria: reprograma todo. */
class ReceptorArranque : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val acciones = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
        if (intent.action !in acciones) return
        enSegundoPlano { Alarmas.programarTodos(context, RepositorioHabitos(context).habitos.first()) }
    }
}
