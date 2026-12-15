package io.github.aloetacmd.pruebasandroid.bolsa

import androidx.test.ext.junit.runners.AndroidJUnit4
import java.security.GeneralSecurityException
import java.security.KeyStore
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

/** Con el Keystore de verdad, que solo existe en un teléfono o emulador. */
@RunWith(AndroidJUnit4::class)
class CifradorTelefonoTest {
    private val alias = "prueba_cifrador"

    @After fun borrar() = KeyStore.getInstance("AndroidKeyStore").run { load(null); deleteEntry(alias) }

    @Test fun cifraYDescifraConLaLlaveDelTelefono() {
        val datos = Cifrador.delTelefono(alias).cifrar("secreto-123", "fuente")
        assertFalse(String(datos, Charsets.ISO_8859_1).contains("secreto"))
        assertEquals("secreto-123", Cifrador.delTelefono(alias).descifrar(datos, "fuente"))
        assertThrows(GeneralSecurityException::class.java) { Cifrador.delTelefono(alias).descifrar(datos, "otra") }
        val llave = KeyStore.getInstance("AndroidKeyStore").run { load(null); getKey(alias, null) }
        assertNull("La llave no debe poder salir del teléfono", llave.encoded)
    }
}
