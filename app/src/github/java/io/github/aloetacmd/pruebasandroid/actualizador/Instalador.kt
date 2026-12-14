package io.github.aloetacmd.pruebasandroid.actualizador

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.content.pm.PackageInstaller
import android.content.pm.PackageManager
import androidx.core.net.toUri
import android.os.Build
import android.provider.Settings
import java.io.File
import java.security.MessageDigest

/** Comprobaciones de seguridad e instalación del APK descargado. */
object Instalador {

    /**
     * ¿El APK descargado está firmado con la MISMA llave que la app instalada?
     * Es la defensa clave: si alguien cambiara el archivo de la Release, su firma no coincidiría y no se
     * instala. (Android también lo rechazaría, pero así se avisa con claridad antes de intentarlo.)
     */
    fun mismaFirma(context: Context, apk: File): Boolean {
        val pm = context.packageManager
        val instalada = firmas(pm.getPackageInfo(context.packageName, banderaFirmas()))
        val info = pm.getPackageArchiveInfo(apk.path, banderaFirmas()) ?: return false
        if (info.packageName != context.packageName) return false
        val descargada = firmas(info)
        // Con rotación de llave, el historial incluye la llave anterior: basta con que compartan una.
        return instalada.isNotEmpty() && descargada.isNotEmpty() && instalada.intersect(descargada).isNotEmpty()
    }

    @Suppress("DEPRECATION")
    private fun banderaFirmas() =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else PackageManager.GET_SIGNATURES

    /** Huella SHA-256 de cada certificado de firma (texto hexadecimal). */
    @Suppress("DEPRECATION")
    private fun firmas(info: PackageInfo): Set<String> {
        val certificados = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val s = info.signingInfo ?: return emptySet()
            if (s.hasMultipleSigners()) s.apkContentsSigners else s.signingCertificateHistory
        } else {
            info.signatures
        }
        return certificados.orEmpty().map { firma ->
            MessageDigest.getInstance("SHA-256").digest(firma.toByteArray()).joinToString("") { "%02x".format(it) }
        }.toSet()
    }

    /** ¿El usuario ya permitió que esta app instale otras («Instalar apps desconocidas»)? */
    fun puedeInstalar(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    /** Abre la pantalla de Ajustes donde se da ese permiso, directamente en esta app. */
    fun pedirPermiso(context: Context) {
        context.startActivity(
            Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, "package:${context.packageName}".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /**
     * Entrega el APK al instalador del sistema con PackageInstaller (el método moderno: no necesita
     * FileProvider). Android muestra su propia pantalla de confirmación; el resultado llega a
     * [ReceptorInstalacion].
     */
    fun instalar(context: Context, apk: File) {
        val instalador = context.packageManager.packageInstaller
        val parametros = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
        }
        val sesionId = instalador.createSession(parametros)
        instalador.openSession(sesionId).use { sesion ->
            sesion.openWrite("app.apk", 0, apk.length()).use { salida ->
                apk.inputStream().use { it.copyTo(salida) }
                sesion.fsync(salida)
            }
            // MUTABLE: el sistema añade al Intent el estado de la instalación.
            val aviso = PendingIntent.getBroadcast(
                context,
                sesionId,
                Intent(context, ReceptorInstalacion::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0),
            )
            sesion.commit(aviso.intentSender)
        }
    }
}

/** Recibe el resultado de la instalación. Lo normal es "falta confirmación del usuario": se la pedimos. */
class ReceptorInstalacion : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirmar = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                confirmar?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit // la app se reinicia sola con la versión nueva
            else -> ActualizadorGitHub.instalacionFallida()
        }
    }
}
