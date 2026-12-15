package io.github.aloetacmd.pruebasandroid.btc

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.os.PowerManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.glance.appwidget.updateAll
import io.github.aloetacmd.pruebasandroid.core.model.CondicionesBtc
import io.github.aloetacmd.pruebasandroid.core.model.MensajesBtc
import io.github.aloetacmd.pruebasandroid.core.model.PrecioBtc
import io.github.aloetacmd.pruebasandroid.core.model.Ritmo
import io.github.aloetacmd.pruebasandroid.core.model.cruza
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** [EN_PAUSA]: pantalla apagada o ahorro de batería. [APAGADO]: el usuario no tiene activado «en vivo». */
enum class Conexion { APAGADO, EN_PAUSA, CONECTANDO, EN_VIVO, SIN_CONEXION }

/** Todo lo que enseñan el widget, la notificación y la pantalla. */
data class EstadoBtc(
    val precio: PrecioBtc? = null,
    val velas: List<Double> = emptyList(),
    val conexion: Conexion = Conexion.APAGADO,
) {
    /** La línea de 24 horas, terminando en el precio de ahora. */
    val serie: List<Double> get() = if (precio == null) velas else velas + precio.valor
}

private val Context.almacenBtc: DataStore<Preferences> by preferencesDataStore("btc")

/**
 * El centro del «BTC en vivo»: guarda el último precio, escucha a [ConexionBtc] y avisa a quien lo enseña.
 * Lo usan el servicio (en vivo), el trabajo periódico (pantalla apagada) y la pantalla del gráfico.
 */
class MotorBtc private constructor(private val app: Context) {
    private val actual = MutableStateFlow(EstadoBtc())

    /** Cada precio, según llega: para la pantalla abierta. */
    val estado: StateFlow<EstadoBtc> = actual.asStateFlow()

    private val enWidget = MutableStateFlow(EstadoBtc())

    /** Lo mismo, pero al ritmo del widget: como mucho cada 3 segundos y solo si cambia lo que se ve. */
    val paraWidget: StateFlow<EstadoBtc> = enWidget.asStateFlow()

    private val nivel = MutableStateFlow<Double?>(null)

    /** Avisar una vez cuando el precio cruce este nivel (null = sin alerta). */
    val alerta: StateFlow<Double?> = nivel.asStateFlow()

    private val rest = RestBtc()
    private val candado = Mutex()
    private var cargado = false

    /** Recupera lo último que se supo. Hay que llamarlo antes de enseñar nada (solo trabaja la primera vez). */
    suspend fun cargar() = candado.withLock {
        if (cargado) return@withLock
        val p = app.almacenBtc.data.first()
        val valor = p[VALOR]
        val apertura = p[APERTURA]
        val velas = p[VELAS].orEmpty().split(',').mapNotNull { it.toDoubleOrNull() }
        actual.value = EstadoBtc(if (valor != null && apertura != null) PrecioBtc(valor, apertura, p[HORA] ?: 0) else null, velas)
        enWidget.value = actual.value
        nivel.value = p[ALERTA]
        cargado = true
    }

    /** ¿Quiere el usuario el modo en vivo? (Sobrevive a reinicios.) */
    suspend fun quiereEnVivo(): Boolean = app.almacenBtc.data.first()[EN_VIVO] ?: false

    suspend fun recordarEnVivo(si: Boolean) { app.almacenBtc.edit { it[EN_VIVO] = si } }

    suspend fun fijarAlerta(valor: Double?) {
        nivel.value = valor
        app.almacenBtc.edit { if (valor == null) it.remove(ALERTA) else it[ALERTA] = valor }
    }

    /**
     * Se queda conectado hasta que lo cancelan.
     * [alPintar] se llama al mismo ritmo que el widget (lo usa la notificación).
     */
    suspend fun escuchar(alPintar: suspend (EstadoBtc) -> Unit = {}): Unit = coroutineScope {
        cargar()
        val ritmo = Ritmo()
        suspend fun mostrar() { pintar(); alPintar(actual.value) }
        cambiarConexion(Conexion.CONECTANDO)
        mostrar()
        launch {
            while (true) {
                refrescarVelas()
                delay(15.minutes)
            }
        }
        launch {
            // Por si Android cierra la app de golpe: así el último precio guardado no es muy viejo.
            while (true) {
                delay(1.minutes)
                guardar()
            }
        }
        ConexionBtc(hayRed = avisosDeRed(app)).eventos().collect { evento ->
            when (evento) {
                is EventoBtc.Precio -> {
                    val volvia = actual.value.conexion != Conexion.EN_VIVO
                    recibir(evento.precio, Conexion.EN_VIVO)
                    if (ritmo.toca(evento.precio.visible, evento.precio.hora) || volvia) mostrar()
                }
                EventoBtc.SinConexion -> if (actual.value.conexion != Conexion.SIN_CONEXION) {
                    cambiarConexion(Conexion.SIN_CONEXION)
                    mostrar()
                }
            }
        }
    }

    /** Deja de estar en vivo: guarda el último precio y lo enseña con su hora. */
    suspend fun parar(estado: Conexion) {
        ClienteHttp.connectionPool.evictAll() // que no quede ni una conexión en reposo gastando batería
        cambiarConexion(estado)
        guardar()
        pintar()
    }

    /** Una sola consulta, sin quedarse conectado (trabajo periódico). Devuelve si hubo respuesta. */
    suspend fun consultar(): Boolean {
        cargar()
        val velas = rest.velas()
        if (velas.isEmpty()) return false
        actual.update { it.copy(velas = velas) }
        recibir(PrecioBtc(velas.last(), velas.first(), System.currentTimeMillis()), actual.value.conexion)
        guardar()
        pintar()
        return true
    }

    suspend fun refrescarVelas() {
        val velas = rest.velas()
        if (velas.isNotEmpty()) actual.update { it.copy(velas = velas.takeLast(MensajesBtc.VELAS_DIA)) }
    }

    private suspend fun recibir(precio: PrecioBtc, conexion: Conexion) {
        val antes = actual.value.precio
        actual.update { it.copy(precio = precio, conexion = conexion) }
        val n = nivel.value
        if (n != null && antes != null && cruza(antes.valor, precio.valor, n)) {
            fijarAlerta(null) // avisa una vez; si no, un precio que baila sobre el nivel avisaría sin parar
            NotificacionesBtc.alerta(app, precio, n)
        }
    }

    private fun cambiarConexion(c: Conexion) = actual.update { it.copy(conexion = c) }

    private suspend fun pintar() {
        enWidget.value = actual.value
        WidgetBtc().updateAll(app)
    }

    private suspend fun guardar() {
        val e = actual.value
        val precio = e.precio ?: return
        app.almacenBtc.edit {
            it[VALOR] = precio.valor
            it[APERTURA] = precio.apertura
            it[HORA] = precio.hora
            it[VELAS] = e.velas.joinToString(",")
        }
    }

    companion object {
        private val VALOR = doublePreferencesKey("valor")
        private val APERTURA = doublePreferencesKey("apertura")
        private val HORA = longPreferencesKey("hora")
        private val VELAS = stringPreferencesKey("velas")
        private val EN_VIVO = booleanPreferencesKey("en_vivo")
        private val ALERTA = doublePreferencesKey("alerta")

        @SuppressLint("StaticFieldLeak") // guarda el contexto de la aplicación, que vive lo mismo que el proceso
        @Volatile private var unico: MotorBtc? = null

        fun de(context: Context): MotorBtc = unico ?: synchronized(this) {
            unico ?: MotorBtc(context.applicationContext).also { unico = it }
        }
    }
}

fun condicionesAhora(context: Context): CondicionesBtc = context.getSystemService(PowerManager::class.java).let {
    CondicionesBtc(pantalla = it.isInteractive, ahorro = it.isPowerSaveMode)
}

/** Avisa cada vez que VUELVE la red. Si ya la había al empezar a mirar, ese primer aviso no cuenta. */
private fun avisosDeRed(context: Context): Flow<Unit> = callbackFlow {
    val redes = context.getSystemService(ConnectivityManager::class.java)
    var yaHabia = redes.activeNetwork != null
    val aviso = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            if (yaHabia) yaHabia = false else trySend(Unit)
        }
    }
    redes.registerDefaultNetworkCallback(aviso)
    awaitClose { redes.unregisterNetworkCallback(aviso) }
}
