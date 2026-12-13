package io.github.aloetacmd.pruebasandroid.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class AvisosTest {
    private val nueve = LocalTime.of(9, 0)

    @Test
    fun siLaHoraNoHaPasadoSuenaHoy() {
        val ahora = LocalDateTime.of(2026, 12, 13, 8, 59)
        assertEquals(LocalDateTime.of(2026, 12, 13, 9, 0), Avisos.proximoDisparo(ahora, nueve))
    }

    @Test
    fun siYaPasoOEsJustoAhoraSuenaManana() {
        assertEquals(
            LocalDateTime.of(2026, 12, 14, 9, 0),
            Avisos.proximoDisparo(LocalDateTime.of(2026, 12, 13, 9, 0), nueve),
        )
        assertEquals(
            "cruza fin de año",
            LocalDateTime.of(2027, 1, 1, 9, 0),
            Avisos.proximoDisparo(LocalDateTime.of(2026, 12, 31, 22, 0), nueve),
        )
    }

    @Test
    fun horaInvalidaSeIgnora() {
        assertNull(Habito(id = 1, nombre = "A", recordatorio = "25:99").horaRecordatorio())
        assertEquals(nueve, Habito(id = 1, nombre = "A", recordatorio = "09:00").horaRecordatorio())
    }

    @Test
    fun cambiosDetectaQueProgramarYQueCancelar() {
        val sin = Habito(id = 1, nombre = "Sin aviso")
        val igual = Habito(id = 2, nombre = "Igual", recordatorio = "08:00")
        val cambia = Habito(id = 3, nombre = "Cambia", recordatorio = "08:00")
        val quitaAviso = Habito(id = 4, nombre = "Quita", recordatorio = "10:00")
        val borrado = Habito(id = 5, nombre = "Borrado", recordatorio = "11:00")
        val antes = listOf(sin, igual, cambia, quitaAviso, borrado)

        val nuevo = Habito(id = 6, nombre = "Nuevo", recordatorio = "12:00")
        val despues = listOf(
            sin.sumar(java.time.LocalDate.of(2026, 12, 13)), // marcar no toca las alarmas
            igual,
            cambia.copy(recordatorio = "21:00"),
            quitaAviso.copy(recordatorio = null),
            nuevo,
        )
        val c = Avisos.cambios(antes, despues)
        assertEquals(setOf(4L, 5L), c.cancelar)
        assertEquals(listOf(3L, 6L), c.programar.map { it.id })
    }
}
