package io.github.aloetacmd.pruebasandroid.btc

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.aloetacmd.pruebasandroid.HabitosApp
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.launch

/** El respaldo: cada 15 minutos (lo mínimo que permite Android), una consulta para que el widget no envejezca. */
class ConsultaPeriodicaBtc(context: Context, parametros: WorkerParameters) : CoroutineWorker(context, parametros) {
    override suspend fun doWork(): Result {
        val motor = MotorBtc.de(applicationContext)
        if (motor.estado.value.conexion != Conexion.EN_VIVO) motor.consultar()
        motor.revisarElOtroPar()
        alDia(applicationContext) // lo último: si ya no hace falta, se cancela a sí mismo
        return Result.success() // si falló, ya tocará dentro de 15 minutos
    }

    companion object {
        private const val NOMBRE = "btc"

        private fun programar(context: Context) {
            val trabajo = PeriodicWorkRequestBuilder<ConsultaPeriodicaBtc>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NOMBRE, ExistingPeriodicWorkPolicy.KEEP, trabajo)
        }

        /** Hace falta mientras haya un widget que enseñar o una alerta que vigilar. */
        suspend fun alDia(context: Context) {
            val motor = MotorBtc.de(context)
            motor.cargar()
            val hayWidget = GlanceAppWidgetManager(context).getGlanceIds(WidgetBtc::class.java).isNotEmpty()
            if (hayWidget || motor.alertas.value.isNotEmpty()) programar(context) else cancelar(context)
        }

        private fun cancelar(context: Context) { WorkManager.getInstance(context).cancelUniqueWork(NOMBRE) }
    }
}

/** Al encender el teléfono o actualizar la app: si el modo en vivo estaba puesto, vuelve a arrancar. */
class ArranqueBtc : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val pendiente = goAsync()
        (context.applicationContext as HabitosApp).corrutinas.launch {
            try {
                if (MotorBtc.de(context).quiereEnVivo()) ServicioBtc.encender(context)
            } finally {
                pendiente.finish()
            }
        }
    }
}
