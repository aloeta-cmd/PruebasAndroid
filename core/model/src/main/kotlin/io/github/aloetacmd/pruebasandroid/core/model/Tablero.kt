package io.github.aloetacmd.pruebasandroid.core.model

import java.time.LocalDate
import kotlin.math.ceil

/**
 * Cálculos que necesitan los widgets (y que podrían usar otras pantallas).
 * Son funciones puras: reciben los hábitos y "hoy", y devuelven números. Por eso se prueban en la JVM
 * sin emulador, y el widget solo tiene que dibujar el resultado.
 */
object Tablero {

    /** Intensidad máxima de una celda del mapa de calor (0 = nada, 4 = todo hecho). */
    const val NIVEL_MAX = 4

    /**
     * Mapa de calor estilo GitHub: [semanas] columnas de lunes a domingo; la última es la semana de [hoy].
     * Cada celda es un nivel de 0 a [NIVEL_MAX], o null si ese día aún no llega.
     * - Con [habitoId]: cuánto se avanzó ese hábito ese día (2 de 8 vasos → nivel 1).
     * - Sin [habitoId] (todos): qué parte de los hábitos se cumplió ese día.
     */
    fun mapaCalor(habitos: List<Habito>, hoy: LocalDate, semanas: Int, habitoId: Long? = null): List<List<Int?>> {
        val habito = habitoId?.let { id -> habitos.find { it.id == id } }
        return Calendario.semanas(hoy, semanas).map { semana ->
            semana.map { dia ->
                dia?.let { nivel(if (habito != null) habito.progreso(it) else fraccionCumplida(habitos, it)) }
            }
        }
    }

    /** Convierte una fracción (0..1) en un nivel: 0 solo si no se hizo nada; cualquier avance cuenta. */
    fun nivel(fraccion: Float): Int =
        if (fraccion <= 0f) 0 else ceil(fraccion.coerceAtMost(1f) * NIVEL_MAX).toInt().coerceIn(1, NIVEL_MAX)

    /** Qué parte (0..1) de los hábitos se cumplió en [dia]. */
    fun fraccionCumplida(habitos: List<Habito>, dia: LocalDate): Float =
        if (habitos.isEmpty()) 0f else habitos.count { it.cumplido(dia) }.toFloat() / habitos.size

    /** Los últimos 7 días (el último es [hoy]): qué parte de los hábitos se cumplió cada uno. */
    fun perfilSemana(habitos: List<Habito>, hoy: LocalDate): List<Float> =
        (6L downTo 0L).map { fraccionCumplida(habitos, hoy.minusDays(it)) }

    /** Un día "activo" es uno en el que se cumplió al menos un hábito. */
    private fun activo(habitos: List<Habito>, dia: LocalDate) = habitos.any { it.cumplido(dia) }

    /**
     * Racha global: días activos seguidos que terminan hoy. Como con cada hábito, si hoy todavía no se
     * hizo nada la racha de ayer sigue viva (el día no ha terminado).
     */
    fun rachaGlobal(habitos: List<Habito>, hoy: LocalDate): Int {
        var dia = if (activo(habitos, hoy)) hoy else hoy.minusDays(1)
        var racha = 0
        while (activo(habitos, dia)) {
            racha++
            dia = dia.minusDays(1)
        }
        return racha
    }

    /** La racha global más larga de toda la historia. */
    fun mejorRachaGlobal(habitos: List<Habito>): Int {
        val dias = habitos.flatMap { it.diasCumplidos() }.toSortedSet()
        var mejor = 0
        var actual = 0
        var anterior: LocalDate? = null
        for (dia in dias) {
            actual = if (anterior?.plusDays(1) == dia) actual + 1 else 1
            mejor = maxOf(mejor, actual)
            anterior = dia
        }
        return mejor
    }

    /** Racha y récord de un hábito o, si [habitoId] es null, globales. */
    fun racha(habitos: List<Habito>, hoy: LocalDate, habitoId: Long?): Racha {
        val h = habitoId?.let { id -> habitos.find { it.id == id } }
        return if (h != null) {
            Racha(h.rachaActual(hoy), maxOf(h.mejorRacha(), h.rachaActual(hoy)), (0..6L).map { h.cumplido(hoy.minusDays(6 - it)) })
        } else {
            Racha(
                rachaGlobal(habitos, hoy),
                maxOf(mejorRachaGlobal(habitos), rachaGlobal(habitos, hoy)),
                (0..6L).map { activo(habitos, hoy.minusDays(6 - it)) },
            )
        }
    }

    /**
     * El hábito que muestra un widget configurado para [id]. Si se borró (o aún no se eligió),
     * usa el primero de la lista para que el widget no quede vacío.
     */
    fun elegir(habitos: List<Habito>, id: Long?): Habito? = habitos.find { it.id == id } ?: habitos.firstOrNull()
}

/**
 * @property actual días seguidos hasta hoy.
 * @property record la racha más larga (nunca menor que la actual).
 * @property semana los últimos 7 días, del más antiguo a hoy: ¿se cumplió?
 */
data class Racha(val actual: Int, val record: Int, val semana: List<Boolean>)

/**
 * Lo que el usuario eligió al añadir un widget. Se guarda por widget (cada uno puede ser distinto).
 * @property habitoId qué hábito muestra; null = todos (en los widgets que lo permiten).
 * @property color índice en la paleta; null = el color del propio hábito (o el de la marca).
 */
data class ConfigWidget(val habitoId: Long? = null, val color: Int? = null)
