package io.github.aloetacmd.pruebasandroid.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.Duration
import java.time.Instant

/**
 * Versión semántica "MAYOR.MENOR.PARCHE" (https://semver.org), con sufijo opcional ("-dev", "-beta.2").
 * Acepta la "v" de los tags de git: "v1.2.3" == "1.2.3".
 */
data class Semver(val mayor: Int, val menor: Int, val parche: Int, val sufijo: String? = null) : Comparable<Semver> {

    /**
     * Orden de semver: primero los números; a igualdad, una versión CON sufijo (pre-release) es
     * ANTERIOR a la final (1.0.0-beta < 1.0.0). Entre dos sufijos, orden alfabético simple.
     */
    override fun compareTo(other: Semver): Int = compareValuesBy(
        this, other, Semver::mayor, Semver::menor, Semver::parche,
    ).takeIf { it != 0 } ?: when {
        sufijo == other.sufijo -> 0
        sufijo == null -> 1
        other.sufijo == null -> -1
        else -> sufijo.compareTo(other.sufijo)
    }

    override fun toString() = "$mayor.$menor.$parche" + (sufijo?.let { "-$it" } ?: "")

    companion object {
        private val Patron = Regex("""^[vV]?(\d+)\.(\d+)\.(\d+)(?:-([0-9A-Za-z.-]+))?(?:\+.*)?$""")

        /** null si el texto no es una versión (p. ej. un tag "nightly"). */
        fun leer(texto: String): Semver? = Patron.matchEntire(texto.trim())?.destructured?.let { (a, b, c, s) ->
            Semver(a.toInt(), b.toInt(), c.toInt(), s.ifEmpty { null })
        }
    }
}

/** Lo que nos interesa de https://api.github.com/repos/{dueño}/{repo}/releases/latest. */
@Serializable
data class ReleaseGitHub(
    @SerialName("tag_name") val tag: String,
    val name: String? = null,
    val body: String? = null,
    @SerialName("html_url") val url: String = "",
    val draft: Boolean = false,
    val prerelease: Boolean = false,
    val assets: List<Adjunto> = emptyList(),
) {
    @Serializable
    data class Adjunto(
        val name: String,
        @SerialName("browser_download_url") val url: String,
        val size: Long = 0,
    )

    /** El APK que se instala en el teléfono (el .aab es para Google Play). */
    val apk: Adjunto? get() = assets.firstOrNull { it.name.endsWith(".apk", ignoreCase = true) }

    companion object {
        // GitHub devuelve decenas de campos que no usamos: se ignoran.
        private val json = Json { ignoreUnknownKeys = true }

        /** null si la respuesta no es una Release válida (JSON roto, o sin tag). */
        fun leer(texto: String): ReleaseGitHub? = runCatching { json.decodeFromString<ReleaseGitHub>(texto) }.getOrNull()
    }
}

/** Reglas del actualizador, sin red ni Android: cuándo preguntar y qué hacer con la respuesta. */
object Actualizaciones {

    /** Como mucho una comprobación automática cada 12 horas (la API sin token permite 60 por hora e IP). */
    val INTERVALO: Duration = Duration.ofHours(12)

    fun tocaComprobar(ultima: Instant?, ahora: Instant, automatica: Boolean): Boolean =
        automatica && (ultima == null || Duration.between(ultima, ahora) >= INTERVALO || ultima.isAfter(ahora))

    sealed interface Resultado {
        /** Hay una versión más nueva, con APK descargable. */
        data class Nueva(val version: Semver, val release: ReleaseGitHub, val apk: ReleaseGitHub.Adjunto) : Resultado
        data object AlDia : Resultado
        /** El usuario dijo «Más tarde» a esta versión: no se insiste (sí en la comprobación manual). */
        data object Omitida : Resultado
        /** La release no sirve (borrador, pre-release, tag raro o sin APK): se ignora. */
        data object NoAplica : Resultado
    }

    /**
     * Compara la release con la versión instalada.
     * @param omitida tag que el usuario pidió saltar; [manual] = true lo ignora (el usuario sí quiere verla).
     */
    fun evaluar(instalada: String, release: ReleaseGitHub, omitida: String? = null, manual: Boolean = false): Resultado {
        val nueva = Semver.leer(release.tag)
        val apk = release.apk
        if (release.draft || release.prerelease || nueva == null || apk == null) return Resultado.NoAplica
        // Una versión de desarrollo ("0.0.0-dev") se considera la más antigua: cualquier release es nueva.
        val actual = Semver.leer(instalada) ?: Semver(0, 0, 0, "dev")
        return when {
            nueva <= actual -> Resultado.AlDia
            !manual && omitida != null && Semver.leer(omitida) == nueva -> Resultado.Omitida
            else -> Resultado.Nueva(nueva, release, apk)
        }
    }
}
