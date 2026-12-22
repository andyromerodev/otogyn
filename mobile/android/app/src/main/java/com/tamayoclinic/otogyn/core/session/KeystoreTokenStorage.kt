package com.tamayoclinic.otogyn.core.session

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.GeneralSecurityException
import java.security.KeyStore
import java.security.ProviderException
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val KEYSTORE = "AndroidKeyStore"
private const val KEY_ALIAS = "otogyn_session_token"
private const val TRANSFORMATION = "AES/GCM/NoPadding"
private const val TAG_BITS = 128
private const val VALUE_KEY = "token"

/** Stores the token as `iv:ciphertext`, encrypted with a non-exportable Android Keystore key. */
class KeystoreTokenStorage(context: Context, name: String = "otogyn_session") : TokenStorage {
    private val preferences = context.applicationContext.getSharedPreferences(name, Context.MODE_PRIVATE)

    @Synchronized
    override fun read(): String? {
        val stored = preferences.getString(VALUE_KEY, null) ?: return null
        return try {
            decrypt(stored)
        } catch (_: GeneralSecurityException) {
            discard()
        } catch (_: ProviderException) {
            discard()
        } catch (_: IllegalArgumentException) {
            discard()
        }
    }

    @Synchronized
    override fun save(token: String) {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key())
        val encrypted = cipher.doFinal(token.toByteArray())
        preferences.edit().putString(VALUE_KEY, "${encode(cipher.iv)}:${encode(encrypted)}").apply()
    }

    @Synchronized
    override fun clear() {
        preferences.edit().remove(VALUE_KEY).apply()
    }

    private fun discard(): String? {
        clear()
        return null
    }

    private fun decrypt(stored: String): String {
        val parts = stored.split(':')
        require(parts.size == 2)
        val (iv, encrypted) = parts.map { Base64.decode(it, Base64.NO_WRAP) }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(TAG_BITS, iv))
        return String(cipher.doFinal(encrypted))
    }

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun key(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }
}
