package com.quranapp.android.study

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * Saved provider API keys (BYOK).
 *
 * Each key is encrypted with AES-256/GCM using a non-exportable Android Keystore key, then stored as
 * Base64 in a private preferences file. If the app's data is
 * restored to another device (backup), the Keystore key is absent, decryption fails, the stale blob
 * is discarded, and the user is simply asked to enter the key again.
 */
class StudySecretStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun key(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").apply {
            init(
                KeyGenParameterSpec.Builder(ALIAS, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .setRandomizedEncryptionRequired(true)
                    .build(),
            )
        }.generateKey()
    }

    /** @return true when the key was encrypted and persisted. */
    fun save(provider: StudyProvider, value: String): Boolean = try {
        val cipher = Cipher.getInstance(TRANSFORM).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val encrypted = cipher.doFinal(value.trim().toByteArray(Charsets.UTF_8))
        preferences.edit().putString(provider.name, Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)).commit()
    } catch (_: Exception) {
        false
    }

    fun read(provider: StudyProvider): String? {
        val encoded = preferences.getString(provider.name, null) ?: return null
        return try {
            val bytes = Base64.decode(encoded, Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORM).apply {
                init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOfRange(0, IV_BYTES)))
            }
            String(cipher.doFinal(bytes.copyOfRange(IV_BYTES, bytes.size)), Charsets.UTF_8)
        } catch (_: Exception) {
            delete(provider) // undecryptable (restored backup / reset Keystore): drop it
            read(provider)
        }
    }

    fun has(provider: StudyProvider): Boolean = read(provider) != null

    fun delete(provider: StudyProvider) {
        preferences.edit().remove(provider.name).apply()
    }

    private companion object {
        const val PREFS = "quranapp_study_keys"
        const val ALIAS = "quranapp_study_byok_v1"
        const val TRANSFORM = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
    }
}

/** Non-secret AI preferences: which provider/model/endpoint to use. */
class StudySettingsStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var provider: StudyProvider
        // Preserve explicit selections on upgrade.
        get() = runCatching { StudyProvider.valueOf(preferences.getString("provider", null) ?: "") }
            .getOrDefault(StudyProvider.ANTHROPIC)
        set(value) { preferences.edit().putString("provider", value.name).apply() }

    var model: String
        get() = preferences.getString("model", "").orEmpty().ifBlank { provider.defaultModel }
        set(value) { preferences.edit().putString("model", value.trim()).apply() }

    var endpoint: String
        get() = preferences.getString("endpoint", "").orEmpty()
        set(value) { preferences.edit().putString("endpoint", value.trim()).apply() }

    private companion object {
        const val PREFS = "quranapp_study_settings"
    }
}
