package io.github.aloetacmd.pruebasandroid.btc

import android.annotation.SuppressLint
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.os.PowerManager
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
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
import io.github.aloetacmd.pruebasandroid.core.model.ParBtc
import io.github.aloetacmd.pruebasandroid.core.model.PrecioBtc
import io.github.aloetacmd.pruebasandroid.core.model.Ritmo
import io.github.aloetacmd.pruebasandroid.core.model.cruza
import java.util.Locale
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** [EN_PAUSA]: pantalla apagada o ahorro de batería. [APAGADO]: el usuario no tiene activado «en vivo». */
enum class Conexion { APAGADO, EN_PAUSA, CONECTANDO, EN_VIVO, SIN_CONEXION }

/** Todo lo que enseñan el widget, la notificación y la pantalla. */
data class EstadoBtc(
    val par: ParBtc = ParBtc.INICIAL,
    val precio: PrecioBtc? = null,
    val velas: List<Double> = emptyList(),
    val conexion: Conexion = Conexion.APAGADO,
) {
    /** La línea de 24 horas, terminando en el precio de ahora. */
    val serie: List<Double> get() = if (precio == null) velas else velas + precio.valor

    val textoPrecio: String? get() = precio?.let { par.precio(it.valor) }

    /** Lo que se ve en pantalla: si no cambia, no hace falta redibujar el widget. */
    val visible: String get() = "$textoPrecio ${precio?.textoCambio}"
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

    private val niveles = MutableStateFlow<Map<ParBtc, Double>>(emptyMap())

    /** En cada par, avisar una vez cuando el precio cruce este nivel. */
    val alertas: StateFlow<Map<ParBtc, Double>> = niveles.asStateFlow()

    private val elegido = MutableStateFlow(ParBtc.INICIAL)

    private val rest = RestBtc()
    private val candado = Mutex()
    private var cargado = false

    /** Recupera lo último que se supo. Hay que llamarlo antes de enseñar nada (solo trabaja la primera vez). */
    suspend fun cargar() = candado.withLock {
        if (cargado) return@withLock
        val p = app.almacenBtc.data.first()
        elegido.value = ParBtc.de(p[PAR])
        actual.value = guardado(p, elegido.value)
        enWidget.value = actual.value
        niveles.value = ParBtc.entries.mapNotNull { par -> p[Claves(par).alerta]?.let { par to it } }.toMap()
        cargado = true
    }

    private fun guardado(p: Preferences, par: ParBtc): EstadoBtc = Claves(par).let { c ->
        val valor = p[c.valor]
        val apertura = p[c.apertura]
        val velas = p[c.velas].orEmpty().split(',').mapNotNull { it.toDoubleOrNull() }
        EstadoBtc(par, if (valor != null && apertura != null) PrecioBtc(valor, apertura, p[c.hora] ?: 0) else null, velas)
    }

    /** Cada par conserva su último precio, su gráfica y su alerta. Si estaba en vivo, [escuchar] se reconecta solo. */
    suspend fun elegirPar(par: ParBtc) {
        cargar()
        if (par == elegido.value) return
        guardar()
        val p = app.almacenBtc.edit { it[PAR] = par.name }
        actual.update { guardado(p, par).copy(conexion = it.conexion) }
        elegido.value = par
        pintar()
        if (actual.value.conexion == Conexion.APAGADO) consultar()
    }

    /** ¿Quiere el usuario el modo en vivo? (Sobrevive a reinicios.) */
    suspend fun quiereEnVivo(): Boolean = app.almacenBtc.data.first()[EN_VIVO] ?: false

    suspend fun recordarEnVivo(si: Boolean) { app.almacenBtc.edit { it[EN_VIVO] = si } }

    suspend fun fijarAlerta(par: ParBtc, valor: Double?) {
        apuntarAlerta(par, valor)
        ConsultaPeriodicaBtc.alDia(app)
    }

    private suspend fun apuntarAlerta(par: ParBtc, valor: Double?) {
        niveles.update { if (valor == null) it - par else it + (par to valor) }
        val clave = Claves(par).alerta
        app.almacenBtc.edit { if (valor == null) it.remove(clave) else it[clave] = valor }
    }

    /**
     * Se queda conectado hasta que lo cancelan.
     * [alPintar] se llama al mismo ritmo que el widget (lo usa la notificación).
     */
    suspend fun escuchar(alPintar: suspend (EstadoBtc) -> Unit = {}) {
        cargar()
        elegido.collectLatest { par -> escuchar(par, alPintar) }
    }

    private suspend fun escuchar(par: ParBtc, alPintar: suspend (EstadoBtc) -> Unit): Unit = coroutineScope {
        val ritmo = Ritmo()
        suspend fun mostrar() { pintar(); alPintar(actual.value) }
        cambiarConexion(Conexion.CONECTANDO)
        mostrar()
        launch {
            while (true) {
                refrescarVelas(par)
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
        ConexionBtc(fuentesDe(par), hayRed = avisosDeRed(app)).eventos().collect { evento ->
            when (evento) {
                is EventoBtc.Precio -> {
                    val volvia = actual.value.conexion != Conexion.EN_VIVO
                    recibir(par, evento.precio, Conexion.EN_VIVO)
                    if (ritmo.toca(actual.value.visible, evento.precio.hora) || volvia) mostrar()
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
        val par = elegido.value
        val velas = rest.velas(par)
        if (velas.isEmpty() || par != elegido.value) return false // sin respuesta, o cambió de par mientras llegaba
        actual.update { it.copy(velas = velas) }
        recibir(par, PrecioBtc(velas.last(), velas.first(), System.currentTimeMillis()), actual.value.conexion)
        guardar()
        pintar()
        return true
    }

    /** La alerta del par que no se está viendo también cuenta: se mira cada 15 minutos, sin tocar lo que hay en pantalla. */
    suspend fun revisarElOtroPar() {
        cargar()
        val par = ParBtc.entries.first { it != elegido.value }
        if (par !in niveles.value) return
        val velas = rest.velas(par)
        if (velas.isEmpty() || par == elegido.value) return
        val c = Claves(par)
        val antes = app.almacenBtc.data.first()[c.valor]
        val precio = PrecioBtc(velas.last(), velas.first(), System.currentTimeMillis())
        app.almacenBtc.edit { it.poner(c, precio, velas) }
        avisarSiCruza(par, antes, precio)
    }

    private suspend fun refrescarVelas(par: ParBtc) {
        val velas = rest.velas(par)
        if (velas.isNotEmpty() && par == elegido.value) actual.update { it.copy(velas = velas.takeLast(MensajesBtc.VELAS_DIA)) }
    }

    private suspend fun recibir(par: ParBtc, precio: PrecioBtc, conexion: Conexion) {
        val antes = actual.value.precio
        actual.update { it.copy(precio = precio, conexion = conexion) }
        avisarSiCruza(par, antes?.valor, precio)
    }

    private suspend fun avisarSiCruza(par: ParBtc, antes: Double?, precio: PrecioBtc) {
        val n = niveles.value[par]
        if (n != null && antes != null && cruza(antes, precio.valor, n)) {
            apuntarAlerta(par, null) // avisa una vez; si no, un precio que baila sobre el nivel avisaría sin parar
            NotificacionesBtc.alerta(app, par, precio, n)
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
        app.almacenBtc.edit { it.poner(Claves(e.par), precio, e.velas) }
    }

    private fun MutablePreferences.poner(c: Claves, precio: PrecioBtc, velas: List<Double>) {
        this[c.valor] = precio.valor
        this[c.apertura] = precio.apertura
        this[c.hora] = precio.hora
        this[c.velas] = velas.joinToString(",")
    }

    /** Los nombres con que se guarda cada par. Los de USD son los de la v1.2.0, que solo tenía ese: no se pierde nada al actualizar. */
    private class Claves(par: ParBtc) {
        private val fin = if (par == ParBtc.USD) "" else "_" + par.name.lowercase(Locale.ROOT)
        val valor = doublePreferencesKey("valor$fin")
        val apertura = doublePreferencesKey("apertura$fin")
        val hora = longPreferencesKey("hora$fin")
        val velas = stringPreferencesKey("velas$fin")
        val alerta = doublePreferencesKey("alerta$fin")
    }

    companion object {
        private val PAR = stringPreferencesKey("par")
        private val EN_VIVO = booleanPreferencesKey("en_vivo")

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
