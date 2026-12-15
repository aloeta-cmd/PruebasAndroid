package io.github.aloetacmd.pruebasandroid.bolsa

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.byteArrayPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import java.io.File
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/** Cifra con AES-GCM. La llave la da [llave]; en el teléfono vive en el Keystore de Android y la app nunca la ve. */
class Cifrador(private val llave: () -> SecretKey) {
    /** Devuelve el vector inicial (12 bytes) seguido del texto cifrado. [para] queda atado: no se puede descifrar como otra cosa. */
    fun cifrar(texto: String, para: String): ByteArray {
        val c = Cipher.getInstance(AES)
        c.init(Cipher.ENCRYPT_MODE, llave())
        c.updateAAD(para.toByteArray())
        return c.iv + c.doFinal(texto.toByteArray())
    }

    fun descifrar(datos: ByteArray, para: String): String {
        if (datos.size <= IV) throw GeneralSecurityException("Datos incompletos")
        val c = Cipher.getInstance(AES)
        c.init(Cipher.DECRYPT_MODE, llave(), GCMParameterSpec(128, datos, 0, IV))
        c.updateAAD(para.toByteArray())
        return String(c.doFinal(datos, IV, datos.size - IV))
    }

    companion object {
        private const val AES = "AES/GCM/NoPadding"
        private const val IV = 12

        /** La llave se crea la primera vez y no puede salir del teléfono. */
        fun delTelefono(alias: String = "claves_bolsa") = Cifrador {
            val almacen = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
            almacen.getKey(alias, null) as? SecretKey ?: KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
                init(
                    KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                        .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                        .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                        .setKeySize(256)
                        .build(),
                )
                generateKey()
            }
        }
    }
}

/** Las claves que pega el usuario, una por fuente, siempre cifradas. */
class AlmacenClaves(private val datos: DataStore<Preferences>, private val cifrador: Cifrador) {
    suspend fun guardar(fuente: String, clave: String) {
        val limpia = clave.trim()
        if (limpia.isEmpty()) return borrar(fuente)
        val cifrada = withContext(Dispatchers.IO) { cifrador.cifrar(limpia, fuente) }
        datos.edit { it[byteArrayPreferencesKey(fuente)] = cifrada }
    }

    /** null si no hay clave, o si ya no se puede descifrar (la llave del teléfono se perdió): habrá que pegarla otra vez. */
    suspend fun leer(fuente: String): String? {
        val cifrada = datos.data.first()[byteArrayPreferencesKey(fuente)] ?: return null
        return try {
            withContext(Dispatchers.IO) { cifrador.descifrar(cifrada, fuente) }
        } catch (_: GeneralSecurityException) {
            null
        } catch (_: ProviderException) { // algunos teléfonos avisan así de que el Keystore falló
            null
        }
    }

    suspend fun borrar(fuente: String) { datos.edit { it.remove(byteArrayPreferencesKey(fuente)) } }

    companion object {
        @Volatile private var unico: AlmacenClaves? = null

        fun de(context: Context): AlmacenClaves = unico ?: synchronized(this) {
            unico ?: AlmacenClaves(
                // noBackupFilesDir: Android no lo incluye en la copia de seguridad ni al pasar a otro teléfono.
                PreferenceDataStoreFactory.create(ReplaceFileCorruptionHandler { emptyPreferences() }) { File(context.applicationContext.noBackupFilesDir, "claves.preferences_pb") },
                Cifrador.delTelefono(),
            ).also { unico = it }
        }
    }
}
