package io.github.aloetacmd.pruebasandroid.actualizador

import io.github.aloetacmd.pruebasandroid.core.model.Actualizaciones
import kotlinx.coroutines.flow.StateFlow

/**
 * Actualizador de la app desde GitHub Releases (repo público, sin token).
 *
 * Es una interfaz porque cada sabor trae lo suyo (ver app/build.gradle.kts):
 * - src/github: la implementación real ([crearActualizador] devuelve un ActualizadorGitHub).
 * - src/play:   ninguna ([crearActualizador] devuelve null). La interfaz oculta las opciones.
 */
interface Actualizador {
    val estado: StateFlow<Estado>

    /** Al abrir la app: pregunta a GitHub si toca (cada 12 h como mucho y si está activado). */
    suspend fun comprobarAlAbrir()

    /** Botón «Buscar actualizaciones»: pregunta siempre, incluso por una versión omitida. */
    suspend fun comprobarAhora()

    /** «Actualizar»: descarga el APK, comprueba la firma y abre el instalador del sistema. */
    suspend fun actualizar()

    /** «Más tarde»: no volver a ofrecer esta versión automáticamente. */
    suspend fun omitir()

    /** Volver a intentar la instalación (p. ej. al regresar de dar el permiso). */
    suspend fun reintentarInstalacion()

    /** ¿Ya tiene el permiso «Instalar apps desconocidas»? */
    fun puedeInstalar(): Boolean

    /** Abre Ajustes en la pantalla de ese permiso. */
    fun abrirPermiso()

    /** Cierra el diálogo actual sin hacer nada. */
    fun descartar()

    sealed interface Estado {
        data object Inactivo : Estado
        data object Comprobando : Estado
        data object AlDia : Estado
        data class Disponible(val nueva: Actualizaciones.Resultado.Nueva) : Estado
        /** [progreso] de 0 a 1, o null si el servidor no dijo el tamaño. */
        data class Descargando(val progreso: Float?) : Estado
        /** Falta el permiso «Instalar apps desconocidas» para esta app. */
        data object FaltaPermiso : Estado
        data object Instalando : Estado
        data class Error(val tipo: TipoError) : Estado
    }

    enum class TipoError { SIN_CONEXION, FIRMA_DISTINTA, DESCARGA, INSTALACION }
}
