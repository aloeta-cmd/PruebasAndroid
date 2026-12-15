package io.github.aloetacmd.pruebasandroid.btc

import android.annotation.SuppressLint
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.PowerManager
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import io.github.aloetacmd.pruebasandroid.HabitosApp
import io.github.aloetacmd.pruebasandroid.core.model.CondicionesBtc
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Mantiene la conexión en vivo con la app cerrada. Tiene que ser un servicio «en primer plano» (con su
 * notificación fija): es la única forma que permite Android de seguir trabajando sin la app abierta.
 *
 * Tipo specialUse y no dataSync: desde Android 15, dataSync se corta a las 6 horas al día y no puede
 * arrancar al encender el teléfono. Con la pantalla apagada o el ahorro de batería, se desconecta.
 */
class ServicioBtc : Service() {
    private val corrutinas = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val motor by lazy { MotorBtc.de(this) }
    private lateinit var condiciones: MutableStateFlow<CondicionesBtc>

    private val oyente = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) { condiciones.value = condicionesAhora(context) }
    }

    override fun onCreate() {
        super.onCreate()
        NotificacionesBtc.crearCanales(this)
        condiciones = MutableStateFlow(condicionesAhora(this))
        // SCREEN_ON y SCREEN_OFF solo llegan a quien se apunta estando en marcha, no desde el manifiesto.
        val filtro = IntentFilter(Intent.ACTION_SCREEN_ON).apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED)
        }
        ContextCompat.registerReceiver(this, oyente, filtro, ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Siempre lo primero: Android cierra la app si el servicio no enseña su notificación enseguida.
        if (!ensenarNotificacion()) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action == PARAR || (intent?.action == ALTERNAR && enMarcha.value)) {
            apagar()
            return START_NOT_STICKY
        }
        if (!enMarcha.value) {
            enMarcha.value = true
            corrutinas.launch { motor.recordarEnVivo(true) }
            corrutinas.launch { trabajar() }
        }
        return START_STICKY // si Android lo cierra por falta de memoria, lo vuelve a abrir
    }

    /** Devuelve false si Android no lo permite ahora (por ejemplo, al reabrir el servicio con la app cerrada). */
    @SuppressLint("InlinedApi") // en versiones sin «specialUse», ServiceCompat lo ignora
    private fun ensenarNotificacion(): Boolean = try {
        ServiceCompat.startForeground(
            this, NotificacionesBtc.ID_VIVO, NotificacionesBtc.vivo(this, motor.estado.value), ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
        )
        true
    } catch (e: IllegalStateException) {
        Log.w(ETIQUETA, "Sin permiso para el primer plano: $e")
        false
    }

    private suspend fun trabajar() = condiciones.map { it.conectar }.distinctUntilChanged().collectLatest { conectar ->
        fun avisar(e: EstadoBtc) = NotificacionesBtc.mostrar(this, NotificacionesBtc.ID_VIVO, NotificacionesBtc.vivo(this, e))
        if (conectar) {
            Log.i(ETIQUETA, "conectar")
            motor.escuchar(alPintar = ::avisar)
        } else {
            Log.i(ETIQUETA, "en pausa")
            motor.parar(Conexion.EN_PAUSA)
            avisar(motor.estado.value)
        }
    }

    private fun apagar() {
        enMarcha.value = false
        corrutinas.cancel()
        val motor = motor
        // En la aplicación y no en el servicio, que está a punto de desaparecer.
        (application as HabitosApp).corrutinas.launch {
            motor.recordarEnVivo(false)
            motor.parar(Conexion.APAGADO)
        }
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        enMarcha.value = false
        corrutinas.cancel()
        unregisterReceiver(oyente)
        super.onDestroy()
    }

    override fun onBind(intent: Intent?) = null

    companion object {
        const val PARAR = "parar"
        const val ALTERNAR = "alternar"
        private const val ETIQUETA = "BtcEnVivo"
        private val enMarcha = MutableStateFlow(false)

        /** ¿Está el servicio en marcha? (Aunque esté en pausa por la pantalla.) */
        val activo: StateFlow<Boolean> = enMarcha.asStateFlow()

        /** Android no siempre deja arrancarlo con la app cerrada; entonces queda la consulta periódica. */
        fun encender(context: Context) {
            runCatching { ContextCompat.startForegroundService(context, Intent(context, ServicioBtc::class.java)) }
                .onFailure { Log.w(ETIQUETA, "No se pudo arrancar: $it") }
        }

        fun detener(context: Context) {
            if (activo.value) context.startService(Intent(context, ServicioBtc::class.java).setAction(PARAR))
        }
    }
}
