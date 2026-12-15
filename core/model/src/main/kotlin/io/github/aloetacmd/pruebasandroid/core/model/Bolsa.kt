package io.github.aloetacmd.pruebasandroid.core.model

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.Locale
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.log10
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Lo que vale un símbolo. [hora] es la del dato según la fuente (ms), no la de cuando lo pedimos. */
@Serializable
data class Cotizacion(val simbolo: String, val precio: Double, val cierreAnterior: Double, val hora: Long) {
    /** Cambio desde el cierre de ayer, en %. En criptomonedas, [cierreAnterior] es el precio de hace 24 horas. */
    val cambio: Double get() = if (cierreAnterior > 0) (precio / cierreAnterior - 1) * 100 else 0.0
}

/** "45,852.66", "0.0474" o "0.00000319": dos decimales, o los que hagan falta para que se note un cambio. En dólares, con su «$». */
fun textoPrecio(simbolo: String, precio: Double): String {
    val decimales = if (precio >= 1 || precio <= 0) 2 else (2 - floor(log10(precio)).toInt()).coerceAtMost(10)
    return (if (simbolo.endsWith("-USDT")) "" else "$") + String.format(Locale.US, "%,.${decimales}f", precio)
}

/** "▲ 1.23 %" */
fun textoCambio(cambio: Double): String = (if (cambio >= 0) "▲ " else "▼ ") + String.format(Locale.US, "%.2f %%", abs(cambio))

/** "+1.23 %" o "−2.87 %", para frases en las que una flecha no pega. */
fun textoCambioConSigno(cambio: Double): String = (if (cambio >= 0) "+" else "−") + String.format(Locale.US, "%.2f %%", abs(cambio))

/** «Avísame cuando llegue a [nivel]». [subiendo] dice desde qué lado viene; null = aún no hemos visto un precio. */
@Serializable
data class Objetivo(val nivel: Double, val subiendo: Boolean? = null)

/** Un símbolo de la lista, con sus alertas (las dos son opcionales) y lo último que se supo de él. */
@Serializable
data class Vigilado(
    val simbolo: String,
    val objetivo: Objetivo? = null,
    val porcentaje: Double? = null,
    /** Último día de bolsa (aaaa-mm-dd) en que ya avisó por [porcentaje]. */
    val avisadoEl: String? = null,
    val ultima: Cotizacion? = null,
)

sealed interface AvisoBolsa {
    val cotizacion: Cotizacion

    data class LlegoAlObjetivo(override val cotizacion: Cotizacion, val nivel: Double) : AvisoBolsa
    data class SeMovio(override val cotizacion: Cotizacion, val umbral: Double) : AvisoBolsa
}

/**
 * Compara un precio nuevo con las alertas. [hoy] es el día en la zona de la bolsa y [diaDelDato], el del precio:
 * si no coinciden (festivo, fin de semana, datos atascados) se guarda el precio, pero no se avisa de nada.
 */
fun Vigilado.recibir(c: Cotizacion, diaDelDato: LocalDate, hoy: LocalDate): Pair<Vigilado, List<AvisoBolsa>> {
    if (c.simbolo != simbolo || c.precio <= 0 || (ultima != null && c.hora < ultima.hora)) return this to emptyList()
    val avisos = mutableListOf<AvisoBolsa>()
    var nuevo = copy(ultima = c)
    val fresco = diaDelDato == hoy

    if (objetivo != null) {
        val llego = when (objetivo.subiendo) {
            true -> c.precio >= objetivo.nivel
            false -> c.precio <= objetivo.nivel
            null -> c.precio == objetivo.nivel
        }
        if (llego && fresco) {
            avisos += AvisoBolsa.LlegoAlObjetivo(c, objetivo.nivel)
            nuevo = nuevo.copy(objetivo = null) // avisa una vez y se desarma
        } else if (objetivo.subiendo == null && !llego) {
            nuevo = nuevo.copy(objetivo = objetivo.copy(subiendo = c.precio < objetivo.nivel))
        }
    }
    if (porcentaje != null && fresco && avisadoEl != hoy.toString() && abs(c.cambio) >= porcentaje) {
        avisos += AvisoBolsa.SeMovio(c, porcentaje)
        nuevo = nuevo.copy(avisadoEl = hoy.toString())
    }
    return nuevo to avisos
}

/** La lista de vigilancia. Es inmutable: cada cambio devuelve una lista nueva. */
@Serializable
data class ListaVigilancia(val valores: List<Vigilado> = emptyList(), /** Por fuente, en ms. */ val consultas: Map<String, Long> = emptyMap()) {
    enum class Alta { HECHO, YA_ESTABA, LLENA, NO_VALIDO, NO_EXISTE, SIN_RESPUESTA }

    val conAlertas: Boolean get() = valores.any { it.objetivo != null || it.porcentaje != null }

    /**
     * [simbolo] ya normalizado por su fuente. Una criptomoneda sale una sola vez: si estaba en dólares y se añade en
     * USDT (o al revés), cambia de par en su sitio y conserva las alertas.
     */
    fun anadir(simbolo: String): Pair<ListaVigilancia, Alta> {
        val otroPar = valores.find { Cripto.es(simbolo) && Cripto.es(it.simbolo) && Cripto.nombre(it.simbolo) == Cripto.nombre(simbolo) }
        return when {
            valores.any { it.simbolo == simbolo } -> this to Alta.YA_ESTABA
            // Sin precio ni lado: los del otro par no valen, y podrían disparar un aviso falso.
            otroPar != null -> copy(
                valores = valores.map { v ->
                    if (v != otroPar) v else v.copy(simbolo = simbolo, ultima = null, objetivo = v.objetivo?.copy(subiendo = null))
                },
            ) to Alta.HECHO
            valores.size >= MAXIMO -> this to Alta.LLENA
            else -> copy(valores = valores + Vigilado(simbolo)) to Alta.HECHO
        }
    }

    fun quitar(simbolo: String) = copy(valores = valores.filter { it.simbolo != simbolo })

    /** Cambia las alertas. Solo se rearma lo que de verdad cambia: guardar sin tocar nada no repite avisos. */
    fun alertas(simbolo: String, objetivo: Double?, porcentaje: Double?) = cambiar(simbolo) { v ->
        val o = objetivo?.takeIf { it.isFinite() && it > 0 }
        val p = porcentaje?.takeIf { it.isFinite() && it > 0 }
        v.copy(
            // El lado sale del precio que se está viendo al crearla: si veo 100 y pido 110, espero que suba.
            objetivo = if (o == v.objetivo?.nivel) v.objetivo else o?.let { n -> Objetivo(n, v.ultima?.precio?.takeIf { it != n }?.let { it < n }) },
            porcentaje = p,
            avisadoEl = if (p == v.porcentaje) v.avisadoEl else null,
        )
    }

    fun recibir(cotizaciones: Collection<Cotizacion>, mercado: Mercado, ahora: Instant): Pair<ListaVigilancia, List<AvisoBolsa>> {
        val hoy = mercado.dia(ahora)
        val porSimbolo = cotizaciones.associateBy { it.simbolo }
        val avisos = mutableListOf<AvisoBolsa>()
        val nuevos = valores.map { v ->
            val c = porSimbolo[v.simbolo] ?: return@map v
            val (nuevo, suyos) = v.recibir(c, mercado.dia(Instant.ofEpochMilli(c.hora)), hoy)
            avisos += suyos
            nuevo
        }
        return copy(valores = nuevos) to avisos
    }

    fun aTexto(): String = FORMATO.encodeToString(serializer(), this)

    private fun cambiar(simbolo: String, como: (Vigilado) -> Vigilado) = copy(valores = valores.map { if (it.simbolo == simbolo) como(it) else it })

    companion object {
        const val MAXIMO = 20
        private val FORMATO = Json { ignoreUnknownKeys = true }
        private val VALIDO = Regex("[A-Z0-9][A-Z0-9.&*-]{0,14}")

        /** Lo contrario de [aTexto]; una lista vacía si no se entiende. */
        fun deTexto(texto: String): ListaVigilancia =
            runCatching { FORMATO.decodeFromString(serializer(), texto) }.getOrDefault(ListaVigilancia())

        /** Para acciones: " brk.b " → "BRK.B"; null si no parece un símbolo. */
        fun normalizar(texto: String): String? = texto.trim().uppercase(Locale.ROOT).takeIf(VALIDO::matches)
    }
}

/** Por qué no llegaron todos los precios. */
enum class ProblemaBolsa { FALTA_CLAVE, CLAVE_RECHAZADA, LIMITE, SIN_CONEXION, RESPUESTA_RARA }

/** Lo que se pudo averiguar: puede traer unos precios y, además, el [problema] que impidió el resto. */
data class RespuestaBolsa(val cotizaciones: List<Cotizacion>, val problema: ProblemaBolsa? = null)

/** De dónde salen los precios. Todo lo demás (lista, alertas, pantalla) solo conoce esto, no al proveedor. */
interface QuoteSource {
    /** Identifica a la fuente; con este nombre se guarda su clave. */
    val id: String
    val mercado: Mercado

    /** Cómo se guarda lo que escribió el usuario («eth» → «ETH-USD»); null si no puede ser un símbolo de esta fuente. */
    fun normalizar(texto: String): String?

    /** ¿Es de esta fuente este símbolo, ya normalizado? */
    fun atiende(simbolo: String): Boolean

    /** Cuánto tarda el dato en estar disponible. */
    val retraso: Duration

    suspend fun cotizaciones(simbolos: List<String>): RespuestaBolsa
}
