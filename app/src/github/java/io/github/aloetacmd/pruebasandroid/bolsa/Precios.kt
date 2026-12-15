package io.github.aloetacmd.pruebasandroid.bolsa

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.core.app.NotificationCompat
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.aloetacmd.pruebasandroid.R
import io.github.aloetacmd.pruebasandroid.btc.NotificacionesBtc
import io.github.aloetacmd.pruebasandroid.core.model.AvisoBolsa
import io.github.aloetacmd.pruebasandroid.core.model.ProblemaBolsa
import io.github.aloetacmd.pruebasandroid.core.model.textoCambioConSigno
import io.github.aloetacmd.pruebasandroid.core.model.textoPrecio
import io.github.aloetacmd.pruebasandroid.core.ui.R as RUi
import io.github.aloetacmd.pruebasandroid.core.ui.enIdiomaDeLaApp
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.first

private val Context.almacenPrecios by preferencesDataStore("precios")

/** Une las piezas de «Precios y alertas»: la lista, las notificaciones, el widget y la consulta periódica. */
class Precios private constructor(private val app: Context) {
    // Aquí se sumarán las fuentes de bolsa cuando existan; la lista y las alertas no cambian.
    val repo = RepositorioBolsa(app.almacenPrecios, listOf(FuenteCripto()))

    /** Pregunta los precios y enseña los avisos. Devuelve el problema, si lo hubo. */
    suspend fun revisar(forzar: Boolean = false): ProblemaBolsa? {
        val revision = repo.revisar(forzar)
        revision.avisos.forEach { avisar(app, it) }
        return revision.problema
    }

    /** Tras cambiar la lista: redibuja el widget y consulta cada 15 min solo si sirve de algo (hay alertas o widget). */
    suspend fun alDia() {
        WidgetPrecios().updateAll(app)
        val lista = repo.lista.first()
        val hayWidget = GlanceAppWidgetManager(app).getGlanceIds(WidgetPrecios::class.java).isNotEmpty()
        if (lista.valores.isNotEmpty() && (lista.conAlertas || hayWidget)) ConsultaPeriodicaPrecios.programar(app) else ConsultaPeriodicaPrecios.cancelar(app)
    }

    companion object {
        @SuppressLint("StaticFieldLeak") // guarda el contexto de la aplicación, que vive lo mismo que el proceso
        @Volatile private var unico: Precios? = null

        fun de(context: Context): Precios = unico ?: synchronized(this) {
            unico ?: Precios(context.applicationContext).also { unico = it }
        }
    }
}

/** Cada 15 minutos, lo mínimo que permite Android; con el teléfono en reposo puede tardar más. */
class ConsultaPeriodicaPrecios(context: Context, parametros: WorkerParameters) : CoroutineWorker(context, parametros) {
    override suspend fun doWork(): Result {
        val precios = Precios.de(applicationContext)
        precios.revisar()
        precios.alDia()
        return Result.success() // si falló, ya tocará dentro de 15 minutos
    }

    companion object {
        private const val NOMBRE = "precios"

        fun programar(context: Context) {
            val trabajo = PeriodicWorkRequestBuilder<ConsultaPeriodicaPrecios>(15, TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(NOMBRE, ExistingPeriodicWorkPolicy.KEEP, trabajo)
        }

        fun cancelar(context: Context) { WorkManager.getInstance(context).cancelUniqueWork(NOMBRE) }
    }
}

private const val CANAL = "precios"

/** El aviso, con el pingüino contento si sube y preocupado si baja. */
private fun avisar(app: Context, aviso: AvisoBolsa) {
    val context = app.enIdiomaDeLaApp()
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(
        NotificationChannel(CANAL, context.getString(R.string.precios_canal), NotificationManager.IMPORTANCE_HIGH),
    )
    val c = aviso.cotizacion
    val nombre = c.simbolo.replace('-', '/')
    val precio = textoPrecio(c.simbolo, c.precio)
    val (titulo, texto, tipo) = when (aviso) {
        is AvisoBolsa.LlegoAlObjetivo -> Triple(
            context.getString(R.string.precios_aviso_objetivo, nombre, textoPrecio(c.simbolo, aviso.nivel)),
            context.getString(R.string.precios_aviso_texto, precio, textoCambioConSigno(c.cambio)),
            "objetivo",
        )
        is AvisoBolsa.SeMovio -> Triple(context.getString(R.string.precios_aviso_cambio, nombre, textoCambioConSigno(c.cambio)), precio, "cambio")
    }
    val abrir = PendingIntent.getActivity(
        context, 2, Intent(context, PantallaPrecios::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE,
    )
    val n = NotificationCompat.Builder(context, CANAL)
        .setSmallIcon(R.drawable.ic_btc)
        .setLargeIcon(BitmapFactory.decodeResource(context.resources, if (c.cambio >= 0) RUi.drawable.mascota_celebra else RUi.drawable.mascota_se_preocupa))
        .setContentTitle(titulo)
        .setContentText(texto)
        .setContentIntent(abrir)
        .setAutoCancel(true)
        .build()
    // Un número por símbolo y tipo: un aviso nuevo de lo mismo sustituye al viejo, y los demás se quedan.
    NotificacionesBtc.mostrar(context, (tipo + c.simbolo).hashCode(), n)
}
