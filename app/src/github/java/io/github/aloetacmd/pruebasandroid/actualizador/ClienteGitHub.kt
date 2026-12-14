package io.github.aloetacmd.pruebasandroid.actualizador

import io.github.aloetacmd.pruebasandroid.core.model.Actualizaciones
import io.github.aloetacmd.pruebasandroid.core.model.ReleaseGitHub
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/**
 * Habla con GitHub por HTTPS. Sin librerías extra (HttpURLConnection viene con Android) y sin Android:
 * así se prueba en la JVM contra un servidor falso (MockWebServer).
 *
 * @param api raíz de la API; en los tests, la del servidor falso.
 */
class ClienteGitHub(
    private val api: String = "https://api.github.com",
    private val repo: String = "aloeta-cmd/PruebasAndroid",
) {
    /** La última Release publicada, o null si la respuesta no se entiende. Lanza IOException sin red. */
    @Throws(IOException::class)
    fun ultimaRelease(): ReleaseGitHub? {
        val conexion = abrir("$api/repos/$repo/releases/latest").apply {
            // GitHub pide identificar al cliente; el formato recomienda pedir JSON de la v3 de la API.
            setRequestProperty("Accept", "application/vnd.github+json")
        }
        try {
            return when (conexion.responseCode) {
                HttpURLConnection.HTTP_OK -> ReleaseGitHub.leer(conexion.inputStream.bufferedReader().use { it.readText() })
                HttpURLConnection.HTTP_NOT_FOUND -> null // el repo aún no tiene releases
                else -> throw IOException("GitHub respondió ${conexion.responseCode}")
            }
        } finally {
            conexion.disconnect()
        }
    }

    /**
     * Descarga [url] en [destino], avisando el avance con [progreso] (bytes leídos, total o -1).
     * Escribe primero en un ".parcial" y lo renombra al terminar: nunca queda un APK a medias.
     */
    @Throws(IOException::class)
    fun descargar(url: String, destino: File, progreso: (leidos: Long, total: Long) -> Unit) {
        val conexion = abrir(url) // GitHub redirige a su CDN; HttpURLConnection sigue la redirección
        try {
            if (conexion.responseCode != HttpURLConnection.HTTP_OK) throw IOException("Descarga: HTTP ${conexion.responseCode}")
            val total = conexion.contentLengthLong
            val parcial = File(destino.parentFile, destino.name + ".parcial")
            destino.parentFile?.mkdirs()
            conexion.inputStream.use { entrada ->
                parcial.outputStream().use { salida ->
                    val buffer = ByteArray(64 * 1024)
                    var leidos = 0L
                    while (true) {
                        if (Thread.currentThread().isInterrupted) throw IOException("Cancelada")
                        val n = entrada.read(buffer)
                        if (n < 0) break
                        salida.write(buffer, 0, n)
                        leidos += n
                        progreso(leidos, total)
                    }
                    if (total > 0 && leidos != total) throw IOException("Descarga incompleta ($leidos de $total)")
                }
            }
            if (!parcial.renameTo(destino.also { it.delete() })) throw IOException("No se pudo guardar el APK")
        } finally {
            conexion.disconnect()
        }
    }

    private fun abrir(url: String) = (URL(url).openConnection() as HttpURLConnection).apply {
        connectTimeout = 15_000
        readTimeout = 30_000
        instanceFollowRedirects = true
        setRequestProperty("User-Agent", "PruebasAndroid-actualizador")
    }
}

/**
 * El flujo completo sin Android: preguntar a GitHub → decidir → descargar el APK.
 * Es lo que prueba ActualizadorFlujoTest con MockWebServer.
 */
class Comprobador(private val cliente: ClienteGitHub) {

    /** null si GitHub no tiene una release válida. Lanza IOException sin conexión. */
    @Throws(IOException::class)
    fun comprobar(instalada: String, omitida: String?, manual: Boolean): Actualizaciones.Resultado? =
        cliente.ultimaRelease()?.let {
            Actualizaciones.evaluar(instalada, it, omitida, manual)
        }

    /** Descarga el APK de [nueva] en [carpeta] y devuelve el archivo. [progreso] va de 0 a 1 (o null). */
    @Throws(IOException::class)
    fun descargar(
        nueva: Actualizaciones.Resultado.Nueva,
        carpeta: File,
        progreso: (Float?) -> Unit,
    ): File {
        // Se borra lo de descargas anteriores: solo guardamos un APK a la vez.
        carpeta.listFiles()?.forEach { it.delete() }
        val destino = File(carpeta, "Habitos-${nueva.release.tag}.apk")
        cliente.descargar(nueva.apk.url, destino) { leidos, total ->
            progreso(if (total > 0) leidos.toFloat() / total else null)
        }
        return destino
    }
}
