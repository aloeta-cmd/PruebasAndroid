package io.github.aloetacmd.pruebasandroid

import org.junit.Assert.assertEquals
import org.junit.Test

/** Tests unitarios: corren en la JVM del ordenador, sin emulador ni teléfono. */
class ContadorTest {

    @Test
    fun incrementarSumaElPaso() {
        assertEquals(1, Contador().incrementar().valor)
        assertEquals(10, Contador(valor = 5, paso = 5).incrementar().valor)
    }

    @Test
    fun decrementarNuncaBajaDeCero() {
        assertEquals(0, Contador(valor = 0).decrementar().valor)
        assertEquals(2, Contador(valor = 3).decrementar().valor)
    }

    @Test
    fun reiniciarVuelveACero() {
        assertEquals(0, Contador(valor = 42).reiniciar().valor)
    }
}
