package io.github.aloetacmd.pruebasandroid.core.model

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.Month
import java.time.ZoneId
import java.time.temporal.TemporalAdjusters

/** Cuándo tiene sentido preguntar precios, y qué día es para ese mercado. */
interface Mercado {
    fun dia(momento: Instant): LocalDate

    /** [retraso]: lo que tarda la fuente en tener cada dato. */
    fun tocaConsultar(ahora: Instant, ultimaConsulta: Instant?, retraso: Duration = Duration.ZERO): Boolean

    companion object {
        /** Nueva York: 9:30 a 16:00, con sus festivos y los días que cierra a las 13:00. */
        val NUEVA_YORK = BolsaConHorario(ZoneId.of("America/New_York"), LocalTime.of(9, 30)) { dia ->
            when {
                dia.dayOfWeek >= DayOfWeek.SATURDAY || dia in festivosNY(dia.year) -> null
                cierraAntesNY(dia) -> LocalTime.of(13, 0)
                else -> LocalTime.of(16, 0)
            }
        }
    }
}

/** Las criptomonedas no cierran nunca. El día (para avisar una vez al día) es el del teléfono. */
class SiempreAbierto(private val zona: () -> ZoneId = ZoneId::systemDefault) : Mercado {
    override fun dia(momento: Instant): LocalDate = momento.atZone(zona()).toLocalDate()
    override fun tocaConsultar(ahora: Instant, ultimaConsulta: Instant?, retraso: Duration) = true
}

/**
 * Cuándo abre una bolsa. Las horas van en la zona de la propia bolsa, así que el horario de verano sale solo:
 * da igual en qué país esté el teléfono. [cierre] devuelve null los días que no abre.
 */
class BolsaConHorario(val zona: ZoneId, val abre: LocalTime, private val cierre: (LocalDate) -> LocalTime?) : Mercado {
    override fun dia(momento: Instant): LocalDate = momento.atZone(zona).toLocalDate()

    fun abierto(momento: Instant): Boolean {
        val local = momento.atZone(zona)
        val cierra = cierre(local.toLocalDate()) ?: return false
        return local.toLocalTime() >= abre && local.toLocalTime() < cierra
    }

    /** El cierre más reciente, sea de hoy o de días atrás. */
    fun ultimoCierre(momento: Instant): Instant {
        var dia = dia(momento)
        while (true) {
            val fin = cierre(dia)?.let { dia.atTime(it).atZone(zona).toInstant() }
            if (fin != null && fin <= momento) return fin
            dia = dia.minusDays(1)
        }
    }

    /**
     * ¿Merece la pena preguntar los precios? Con la bolsa abierta, sí; cerrada, solo una vez más para saber cómo
     * acabó el día. Si la fuente da los datos con [retraso], todo se corre ese tiempo.
     */
    override fun tocaConsultar(ahora: Instant, ultimaConsulta: Instant?, retraso: Duration): Boolean {
        val momento = ahora - retraso
        return abierto(momento) || ultimaConsulta == null || ultimaConsulta - retraso < ultimoCierre(momento)
    }
}

/** Los festivos de la bolsa de Nueva York. Los cierres extraordinarios (un funeral de Estado…) no se pueden calcular. */
internal fun festivosNY(anio: Int): Set<LocalDate> = setOfNotNull(
    // Si el 1 de enero cae en sábado, no se pasa al viernes: la bolsa abre el 31 de diciembre.
    LocalDate.of(anio, 1, 1).takeIf { it.dayOfWeek != DayOfWeek.SATURDAY }?.let(::observado),
    enesimo(anio, Month.JANUARY, 3, DayOfWeek.MONDAY), // Martin Luther King
    enesimo(anio, Month.FEBRUARY, 3, DayOfWeek.MONDAY), // Presidentes
    domingoDePascua(anio).minusDays(2), // Viernes Santo
    LocalDate.of(anio, 5, 1).with(TemporalAdjusters.lastInMonth(DayOfWeek.MONDAY)), // Memorial Day
    observado(LocalDate.of(anio, 6, 19)), // Juneteenth
    observado(LocalDate.of(anio, 7, 4)), // Independencia
    enesimo(anio, Month.SEPTEMBER, 1, DayOfWeek.MONDAY), // Trabajo
    accionDeGracias(anio),
    observado(LocalDate.of(anio, 12, 25)), // Navidad
)

private fun cierraAntesNY(dia: LocalDate): Boolean = dia == accionDeGracias(dia.year).plusDays(1) ||
    (dia.month == Month.JULY && dia.dayOfMonth == 3) || (dia.month == Month.DECEMBER && dia.dayOfMonth == 24)

private fun accionDeGracias(anio: Int) = enesimo(anio, Month.NOVEMBER, 4, DayOfWeek.THURSDAY)

private fun enesimo(anio: Int, mes: Month, n: Int, dia: DayOfWeek) = LocalDate.of(anio, mes, 1).with(TemporalAdjusters.dayOfWeekInMonth(n, dia))

/** Un festivo en sábado se celebra el viernes; en domingo, el lunes. */
private fun observado(dia: LocalDate): LocalDate = when (dia.dayOfWeek) {
    DayOfWeek.SATURDAY -> dia.minusDays(1)
    DayOfWeek.SUNDAY -> dia.plusDays(1)
    else -> dia
}

/** Domingo de Pascua, con el algoritmo gregoriano anónimo (Meeus/Jones/Butcher). */
internal fun domingoDePascua(anio: Int): LocalDate {
    val a = anio % 19
    val b = anio / 100
    val c = anio % 100
    val h = (19 * a + b - b / 4 - (b - (b + 8) / 25 + 1) / 3 + 15) % 30
    val l = (32 + 2 * (b % 4) + 2 * (c / 4) - h - c % 4) % 7
    val m = (a + 11 * h + 22 * l) / 451
    val n = h + l - 7 * m + 114
    return LocalDate.of(anio, n / 31, n % 31 + 1)
}
