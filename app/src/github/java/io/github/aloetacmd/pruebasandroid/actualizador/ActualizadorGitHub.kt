package io.github.aloetacmd.pruebasandroid.actualizador

import android.content.Context
import io.github.aloetacmd.pruebasandroid.BuildConfig
import io.github.aloetacmd.pruebasandroid.actualizador.Actualizador.Estado
import io.github.aloetacmd.pruebasandroid.actualizador.Actualizador.TipoError
import io.github.aloetacmd.pruebasandroid.core.data.Preferencias
import io.github.aloetacmd.pruebasandroid.core.model.Actualizaciones
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.time.Instant

/** Sabor «github»: el actualizador de verdad. */
fun crearActualizador(context: Context): Actualizador? =
    ActualizadorGitHub(context.applicationContext, Preferencias(context), Comprobador(ClienteGitHub()))

class ActualizadorGitHub(
    private val context: Context,
    private val preferencias: Preferencias,
    private val comprobador: Comprobador,
    private val instalada: String = BuildConfig.VERSION_NAME,
) : Actualizador {

    override val estado: StateFlow<Estado> = Compartido.estado
    private var apkListo: File? = null

    override suspend fun comprobarAlAbrir() {
        // Las versiones de desarrollo (las de CI o Android Studio) no molestan solas: solo a mano.
        if (instalada.contains("-dev")) return
        val auto = preferencias.comprobarActualizaciones.first()
        val ultima = preferencias.ultimaComprobacion.first()?.let(Instant::ofEpochMilli)
        if (!Actualizaciones.tocaComprobar(ultima, Instant.now(), auto)) return
        comprobar(manual = false)
    }

    override suspend fun comprobarAhora() = comprobar(manual = true)

    private suspend fun comprobar(manual: Boolean) {
        if (manual) Compartido.estado.value = Estado.Comprobando
        val omitida = preferencias.versionOmitida.first()
        val resultado = try {
            withContext(Dispatchers.IO) { comprobador.comprobar(instalada, omitida, manual) }
        } catch (_: IOException) {
            // Sin conexión: en silencio si fue automático; con aviso si el usuario lo pidió.
            Compartido.estado.value = if (manual) Estado.Error(TipoError.SIN_CONEXION) else Estado.Inactivo
            return
        }
        preferencias.marcarComprobacion(System.currentTimeMillis())
        Compartido.estado.value = when (resultado) {
            is Actualizaciones.Resultado.Nueva -> Estado.Disponible(resultado)
            else -> if (manual) Estado.AlDia else Estado.Inactivo
        }
    }

    override suspend fun actualizar() {
        val nueva = (estado.value as? Estado.Disponible)?.nueva ?: return
        Compartido.estado.value = Estado.Descargando(0f)
        val apk = try {
            withContext(Dispatchers.IO) {
                comprobador.descargar(nueva, File(context.cacheDir, "actualizacion")) { p ->
                    Compartido.estado.value = Estado.Descargando(p)
                }
            }
        } catch (_: IOException) {
            Compartido.estado.value = Estado.Error(TipoError.DESCARGA)
            return
        }
        if (!withContext(Dispatchers.IO) { Instalador.mismaFirma(context, apk) }) {
            apk.delete()
            Compartido.estado.value = Estado.Error(TipoError.FIRMA_DISTINTA)
            return
        }
        apkListo = apk
        reintentarInstalacion()
    }

    override suspend fun reintentarInstalacion() {
        val apk = apkListo ?: return
        if (!Instalador.puedeInstalar(context)) {
            Compartido.estado.value = Estado.FaltaPermiso
            return
        }
        Compartido.estado.value = Estado.Instalando
        runCatching { withContext(Dispatchers.IO) { Instalador.instalar(context, apk) } }
            .onFailure { Compartido.estado.value = Estado.Error(TipoError.INSTALACION) }
    }

    override suspend fun omitir() {
        (estado.value as? Estado.Disponible)?.let { preferencias.omitirVersion(it.nueva.release.tag) }
        Compartido.estado.value = Estado.Inactivo
    }

    override fun puedeInstalar() = Instalador.puedeInstalar(context)

    override fun abrirPermiso() = Instalador.pedirPermiso(context)

    override fun descartar() {
        Compartido.estado.value = Estado.Inactivo
    }

    companion object {
        /** El receptor de la instalación avisa por aquí si el sistema la rechazó. */
        fun instalacionFallida() {
            Compartido.estado.value = Estado.Error(TipoError.INSTALACION)
        }
    }

    /** Un único estado para toda la app (el receptor no tiene acceso a la instancia). */
    private object Compartido {
        val estado = MutableStateFlow<Estado>(Estado.Inactivo)
    }
}
