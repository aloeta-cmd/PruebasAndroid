package io.github.aloetacmd.pruebasandroid.btc

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.aloetacmd.pruebasandroid.R
import io.github.aloetacmd.pruebasandroid.core.model.ParBtc
import io.github.aloetacmd.pruebasandroid.core.model.PrecioBtc
import io.github.aloetacmd.pruebasandroid.core.ui.enIdiomaDeLaApp
import io.github.aloetacmd.pruebasandroid.core.ui.notificacionesPermitidas

object NotificacionesBtc {
    const val ID_VIVO = 900_001
    private const val ID_ALERTA = 900_002
    private const val CANAL_VIVO = "btc_vivo"
    private const val CANAL_ALERTA = "btc_alerta"

    fun crearCanales(app: Context) {
        val context = app.enIdiomaDeLaApp()
        val gestor = context.getSystemService(NotificationManager::class.java)
        // LOW: sin sonido ni vibración, que el precio cambia cada pocos segundos.
        gestor.createNotificationChannel(
            NotificationChannel(CANAL_VIVO, context.getString(R.string.btc_canal_vivo), NotificationManager.IMPORTANCE_LOW).apply {
                description = context.getString(R.string.btc_canal_vivo_desc)
                setShowBadge(false)
            },
        )
        gestor.createNotificationChannel(
            NotificationChannel(CANAL_ALERTA, context.getString(R.string.btc_canal_alerta), NotificationManager.IMPORTANCE_HIGH),
        )
    }

    /** La notificación fija del servicio: el precio y el cambio en 24 h, en silencio. */
    fun vivo(app: Context, e: EstadoBtc): Notification {
        val context = app.enIdiomaDeLaApp()
        val p = e.precio
        val parar = PendingIntent.getService(
            context, 1, Intent(context, ServicioBtc::class.java).setAction(ServicioBtc.PARAR), PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(context, CANAL_VIVO)
            .setSmallIcon(R.drawable.ic_btc)
            .setContentTitle(if (p == null) context.getString(R.string.btc_titulo) else "${e.par.nombre} ${e.textoPrecio}  ${p.textoCambio}")
            .setContentText(context.getString(textoConexion(e.conexion)))
            .setContentIntent(abrir(context))
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .addAction(0, context.getString(R.string.btc_detener), parar)
            .build()
    }

    fun alerta(app: Context, par: ParBtc, precio: PrecioBtc, nivel: Double) {
        val context = app.enIdiomaDeLaApp()
        crearCanales(context)
        val n = NotificationCompat.Builder(context, CANAL_ALERTA)
            .setSmallIcon(R.drawable.ic_btc)
            .setContentTitle(context.getString(R.string.btc_alerta_titulo, par.nombre, par.precio(nivel)))
            .setContentText("${par.precio(precio.valor)}  ${precio.textoCambio}")
            .setContentIntent(abrir(context))
            .setAutoCancel(true)
            .build()
        mostrar(context, ID_ALERTA + par.ordinal, n)
    }

    fun mostrar(context: Context, id: Int, n: Notification) {
        if (!notificacionesPermitidas(context)) return
        try {
            NotificationManagerCompat.from(context).notify(id, n)
        } catch (_: SecurityException) {
            // El permiso se retiró justo ahora.
        }
    }

    private fun abrir(context: Context) = PendingIntent.getActivity(
        context, 0, Intent(context, PantallaBtc::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE,
    )
}

fun textoConexion(c: Conexion): Int = when (c) {
    Conexion.EN_VIVO -> R.string.btc_en_vivo
    Conexion.CONECTANDO -> R.string.btc_conectando
    Conexion.SIN_CONEXION -> R.string.btc_sin_conexion
    Conexion.EN_PAUSA -> R.string.btc_en_pausa
    Conexion.APAGADO -> R.string.btc_apagado
}
