package io.github.aloetacmd.pruebasandroid.recordatorios

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.github.aloetacmd.pruebasandroid.MainActivity
import io.github.aloetacmd.pruebasandroid.R
import io.github.aloetacmd.pruebasandroid.datos.Habito
import java.time.LocalDate

/** Crea y muestra las notificaciones de recordatorio. */
object Notificaciones {
    private const val CANAL = "recordatorios"

    /** Android 8+ agrupa las notificaciones en "canales" que el usuario puede silenciar por separado. */
    fun crearCanal(context: Context) {
        val canal = NotificationChannel(
            CANAL,
            context.getString(R.string.canal_recordatorios),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = context.getString(R.string.canal_recordatorios_desc) }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(canal)
    }

    /** En Android 13+ hace falta el permiso POST_NOTIFICATIONS; antes, basta con no tenerlas bloqueadas. */
    fun permitidas(context: Context): Boolean =
        (
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
            ) && NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun mostrar(context: Context, habito: Habito, hoy: LocalDate) {
        if (!permitidas(context)) return
        crearCanal(context)
        val abrirApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val marcar = PendingIntent.getBroadcast(
            context,
            habito.id.toInt(),
            Intent(context, ReceptorAccion::class.java).putExtra(Alarmas.EXTRA_ID, habito.id),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val texto = if (habito.meta == 1) {
            context.getString(R.string.notif_pendiente)
        } else {
            context.getString(R.string.notif_progreso, habito.cuenta(hoy), habito.meta)
        }
        val notificacion = NotificationCompat.Builder(context, CANAL)
            .setSmallIcon(R.drawable.ic_notificacion)
            .setContentTitle("${habito.emoji} ${habito.nombre}")
            .setContentText(texto)
            .setContentIntent(abrirApp)
            .setAutoCancel(true)
            .addAction(
                R.drawable.ic_widget_hecho,
                context.getString(if (habito.meta == 1) R.string.notif_marcar else R.string.notif_sumar),
                marcar,
            )
            .build()
        try {
            NotificationManagerCompat.from(context).notify(habito.id.toInt(), notificacion)
        } catch (e: SecurityException) {
            // El permiso se retiró justo ahora: no pasa nada, simplemente no se muestra.
        }
    }

    fun quitar(context: Context, id: Long) {
        NotificationManagerCompat.from(context).cancel(id.toInt())
    }
}
