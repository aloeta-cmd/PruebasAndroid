package io.github.aloetacmd.pruebasandroid.core.model

import java.time.LocalDateTime
import java.time.LocalTime

/** Cálculos de los recordatorios (puros, testeables). Programarlos de verdad lo hace `recordatorios/Alarmas`. */
object Avisos {
    /** El próximo momento en que debe sonar un aviso diario a [hora]: hoy si aún no pasó, si no mañana. */
    fun proximoDisparo(ahora: LocalDateTime, hora: LocalTime): LocalDateTime {
        val hoy = ahora.toLocalDate().atTime(hora)
        return if (ahora.isBefore(hoy)) hoy else hoy.plusDays(1)
    }

    /** Qué alarmas hay que cancelar (ids) y qué hábitos hay que (re)programar tras un cambio en la lista. */
    data class Cambios(val cancelar: Set<Long>, val programar: List<Habito>)

    fun cambios(antes: List<Habito>, despues: List<Habito>): Cambios {
        val horaAntes = antes.associate { it.id to it.horaRecordatorio() }
        val conAviso = despues.filter { it.horaRecordatorio() != null }
        val idsConAviso = conAviso.map { it.id }.toSet()
        return Cambios(
            cancelar = horaAntes.filterValues { it != null }.keys - idsConAviso,
            programar = conAviso.filter { horaAntes[it.id] != it.horaRecordatorio() },
        )
    }
}
