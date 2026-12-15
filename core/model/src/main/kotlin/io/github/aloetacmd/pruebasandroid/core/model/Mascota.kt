package io.github.aloetacmd.pruebasandroid.core.model

import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** Las poses del pingüino explorador (una imagen por cada una en core:ui). */
enum class Animo { SALUDA, PIENSA, CELEBRA, SE_ANIMA, SE_PREOCUPA, ABRAZA_LLAMA, DUERME, TRISTE }

/** Parte del día, para saludar. */
enum class Momento { MANANA, TARDE, NOCHE }

/**
 * Qué hace y qué dice el pingüino en «Hoy».
 * @property pendientes cuántos hábitos faltan hoy.
 * @property habito de cuál habla: el que propone para empezar o el que tiene la racha en peligro.
 * @property racha los días seguidos de ese hábito (solo si peligra; si no, 0).
 */
data class Compania(
    val animo: Animo,
    val momento: Momento,
    val pendientes: Int,
    val habito: Habito? = null,
    val racha: Int = 0,
)

/**
 * El "cerebro" del pingüino: decide su ánimo a partir de los hábitos, el día y la hora.
 * Función pura: se prueba en la JVM, y la usan igual la app y los widgets.
 */
object Mascota {
    /** Desde esta hora, una racha sin hacer "peligra". */
    val HORA_PELIGRO: LocalTime = LocalTime.of(17, 0)

    /** Tras estos días sin cumplir nada, el pingüino se duerme: los hábitos están en pausa. */
    const val DIAS_PAUSA = 4L

    /** Un hábito suelto solo preocupa si su racha ya vale la pena (1 día no es una racha). */
    private const val RACHA_VALIOSA = 2

    fun momento(hora: LocalTime): Momento = when (hora.hour) {
        in 5..11 -> Momento.MANANA
        in 12..19 -> Momento.TARDE
        else -> Momento.NOCHE
    }

    /** Desde [HORA_PELIGRO], el hábito pendiente con la racha más larga (null si no hay ninguna que cuidar). */
    fun enPeligro(habitos: List<Habito>, hoy: LocalDate, hora: LocalTime): Habito? =
        if (hora < HORA_PELIGRO) null else {
            habitos.filter { !it.cumplido(hoy) && it.rachaActual(hoy) >= RACHA_VALIOSA }.maxByOrNull { it.rachaActual(hoy) }
        }

    /** El ánimo en «Hoy». Con [recienMarcado] (acaba de tocar un +1) se anima unos segundos. */
    fun hoy(habitos: List<Habito>, hoy: LocalDate, hora: LocalTime, recienMarcado: Boolean = false): Compania {
        val momento = momento(hora)
        val pendientes = habitos.filterNot { it.cumplido(hoy) }
        val enPeligro = enPeligro(habitos, hoy, hora)
        val general = deRacha(habitos, hoy, hora)
        val animo = when {
            habitos.isEmpty() -> Animo.SALUDA
            pendientes.isEmpty() -> Animo.CELEBRA
            recienMarcado -> Animo.SE_ANIMA
            enPeligro != null -> Animo.SE_PREOCUPA
            general != Animo.ABRAZA_LLAMA -> general // triste, dormido, preocupado o (sin historia) saluda
            pendientes.size < habitos.size -> Animo.SE_ANIMA
            else -> Animo.SALUDA
        }
        val deQuien = if (animo == Animo.SE_PREOCUPA) enPeligro else pendientes.firstOrNull()
        return Compania(animo, momento, pendientes.size, deQuien, if (animo == Animo.SE_PREOCUPA) enPeligro?.rachaActual(hoy) ?: 0 else 0)
    }

    /**
     * El ánimo según la racha de [habitos] juntos (para el de un solo hábito, pasa una lista con él):
     * abraza la llama si está viva, se preocupa si peligra, triste si se acaba de romper y dormido si
     * lleva [DIAS_PAUSA] días o más parada.
     */
    fun deRacha(habitos: List<Habito>, hoy: LocalDate, hora: LocalTime): Animo {
        val ultimo = habitos.flatMap { it.diasCumplidos() }.filterNot { it.isAfter(hoy) }.maxOrNull() ?: return Animo.SALUDA
        return when (ChronoUnit.DAYS.between(ultimo, hoy)) {
            0L -> Animo.ABRAZA_LLAMA
            1L -> if (hora < HORA_PELIGRO) Animo.ABRAZA_LLAMA else Animo.SE_PREOCUPA
            in 2L until DIAS_PAUSA -> Animo.TRISTE
            else -> Animo.DUERME
        }
    }
}
