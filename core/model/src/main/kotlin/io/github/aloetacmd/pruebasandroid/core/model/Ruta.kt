package io.github.aloetacmd.pruebasandroid.core.model

import java.time.LocalDate
import java.time.LocalTime

/** Sobre qué habla el pingüino. Cada situación tiene varias frases (strings_voz.xml en core:ui). */
enum class Situacion {
    SALIDA_MANANA, SALIDA_TARDE, SALIDA_NOCHE, // todavía no hay nada hecho
    RUTA_MANANA, RUTA_TARDE, RUTA_NOCHE, // en camino
    ULTIMA, // queda una parada
    CUMBRE, // día completo
    PELIGRO, // una racha se puede romper hoy
    NIEBLA, // la racha se rompió hace poco
    CAMPAMENTO, // varios días sin marcar nada
}

/** El día contado como una subida: cada hábito es una parada y completar el día es llegar a la cumbre. */
object Ruta {

    /**
     * La «siguiente parada»: el hábito que ocupa la tarjeta grande. Si ya es tarde y hay rachas en
     * peligro, la más larga; si no, el primero pendiente en el orden del usuario. Null = día completo.
     */
    fun siguiente(habitos: List<Habito>, hoy: LocalDate, hora: LocalTime): Habito? =
        Mascota.enPeligro(habitos, hoy, hora) ?: habitos.firstOrNull { !it.cumplido(hoy) }

    fun situacion(c: Compania, hechos: Int): Situacion = when {
        c.animo == Animo.CELEBRA -> Situacion.CUMBRE
        c.animo == Animo.SE_PREOCUPA && c.habito != null -> Situacion.PELIGRO
        c.animo == Animo.TRISTE -> Situacion.NIEBLA
        c.animo == Animo.DUERME -> Situacion.CAMPAMENTO
        hechos > 0 && c.pendientes == 1 -> Situacion.ULTIMA
        hechos > 0 -> when (c.momento) {
            Momento.MANANA -> Situacion.RUTA_MANANA
            Momento.TARDE -> Situacion.RUTA_TARDE
            Momento.NOCHE -> Situacion.RUTA_NOCHE
        }
        else -> when (c.momento) {
            Momento.MANANA -> Situacion.SALIDA_MANANA
            Momento.TARDE -> Situacion.SALIDA_TARDE
            Momento.NOCHE -> Situacion.SALIDA_NOCHE
        }
    }

    /**
     * Qué frase toca de las [cuantas] de una situación. No es al azar: así no cambia al girar el
     * teléfono, pero sí al avanzar una parada y de un día para otro.
     */
    fun variante(hoy: LocalDate, hechos: Int, cuantas: Int): Int = (hoy.toEpochDay() + hechos).mod(cuantas)
}
