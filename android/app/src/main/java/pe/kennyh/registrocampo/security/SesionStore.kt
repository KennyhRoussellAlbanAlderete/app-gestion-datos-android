package pe.kennyh.registrocampo.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class Sesion(val token: String, val username: String, val nombreCompleto: String, val expiraEn: Long)

/**
 * Guarda la sesión en SharedPreferences con el token cifrado (AES-256/GCM).
 * La clave se genera y permanece dentro del Android Keystore: nunca sale del hardware seguro.
 */
class SesionStore(context: Context) {

    private val prefs = context.getSharedPreferences("sesion", Context.MODE_PRIVATE)

    fun guardar(s: Sesion) {
        prefs.edit()
            .putString(K_TOKEN, cifrar(s.token))
            .putString(K_USUARIO, s.username)
            .putString(K_NOMBRE, s.nombreCompleto)
            .putLong(K_EXPIRA, s.expiraEn)
            .apply()
    }

    /** Devuelve la sesión si existe y no ha expirado. */
    fun actual(): Sesion? {
        val cifrado = prefs.getString(K_TOKEN, null) ?: return null
        val expira = prefs.getLong(K_EXPIRA, 0)
        if (System.currentTimeMillis() >= expira) return null
        val token = runCatching { descifrar(cifrado) }.getOrNull() ?: return null
        return Sesion(token, prefs.getString(K_USUARIO, "")!!, prefs.getString(K_NOMBRE, "")!!, expira)
    }

    fun token(): String? = actual()?.token

    /** Usuario de la última sesión, aunque haya expirado. */
    fun ultimoUsuario(): String? = prefs.getString(K_USUARIO, null)

    var ultimaSincronizacion: Long
        get() = prefs.getLong(K_ULTIMA_SYNC, 0)
        set(valor) = prefs.edit().putLong(K_ULTIMA_SYNC, valor).apply()

    fun cerrar() {
        prefs.edit().clear().apply()
    }

    private fun clave(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generador = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generador.init(
            KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generador.generateKey()
    }

    private fun cifrar(texto: String): String {
        val cipher = Cipher.getInstance(TRANSFORMACION).apply { init(Cipher.ENCRYPT_MODE, clave()) }
        val datos = cipher.iv + cipher.doFinal(texto.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(datos, Base64.NO_WRAP)
    }

    private fun descifrar(base64: String): String {
        val datos = Base64.decode(base64, Base64.NO_WRAP)
        val iv = datos.copyOfRange(0, IV_BYTES)
        val cipher = Cipher.getInstance(TRANSFORMACION)
            .apply { init(Cipher.DECRYPT_MODE, clave(), GCMParameterSpec(128, iv)) }
        return String(cipher.doFinal(datos, IV_BYTES, datos.size - IV_BYTES), Charsets.UTF_8)
    }

    private companion object {
        const val KEYSTORE = "AndroidKeyStore"
        const val ALIAS = "registro_campo_sesion"
        const val TRANSFORMACION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val K_TOKEN = "token"
        const val K_USUARIO = "usuario"
        const val K_NOMBRE = "nombre"
        const val K_EXPIRA = "expira"
        const val K_ULTIMA_SYNC = "ultima_sync"
    }
}
