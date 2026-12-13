package io.github.aloetacmd.pruebasandroid

/**
 * Lógica pura del contador (sin Android), para poder probarla con tests unitarios.
 * Es inmutable: cada operación devuelve un Contador nuevo.
 */
data class Contador(val valor: Int = 0, val paso: Int = 1) {
    fun incrementar(): Contador = copy(valor = valor + paso)

    /** Nunca baja de cero. */
    fun decrementar(): Contador = copy(valor = valor - paso) // BUG a propósito (lección 6): falta coerceAtLeast(0)

    fun reiniciar(): Contador = copy(valor = 0)
}
