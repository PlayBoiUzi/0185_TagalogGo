package com.example.tagaloggo.data.local.session

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Data sesi akun aktif yang disimpan terenkripsi di perangkat.
 */
data class StoredSession(
    val uid: String,
    val email: String,
    val idToken: String,
    val refreshToken: String,
    val updatedAtMillis: Long
)

/**
 * Pengelola enkripsi token sesi autentikasi menggunakan kunci kriptografi AES-256-GCM
 * di dalam Android Keystore sesuai SRS REQ-07, REQ-15, REQ-17, dan Bab 5.3.
 */
class EncryptedSessionManager(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext.getSharedPreferences(
        PREFS_NAME,
        Context.MODE_PRIVATE
    )

    @Synchronized
    fun saveSession(session: StoredSession) {
        prefs.edit()
            .putString(KEY_UID, encrypt(session.uid))
            .putString(KEY_EMAIL, encrypt(session.email))
            .putString(KEY_ID_TOKEN, encrypt(session.idToken))
            .putString(KEY_REFRESH_TOKEN, encrypt(session.refreshToken))
            .putLong(KEY_UPDATED_AT, session.updatedAtMillis)
            .apply()
    }

    @Synchronized
    fun getSession(): StoredSession? {
        val encUid = prefs.getString(KEY_UID, null) ?: return null
        val encEmail = prefs.getString(KEY_EMAIL, null) ?: return null
        val encIdToken = prefs.getString(KEY_ID_TOKEN, null) ?: return null
        val encRefresh = prefs.getString(KEY_REFRESH_TOKEN, null) ?: ""

        return try {
            val uid = decrypt(encUid)
            val email = decrypt(encEmail)
            val idToken = decrypt(encIdToken)
            val refreshToken = if (encRefresh.isNotEmpty()) decrypt(encRefresh) else ""
            val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
            if (uid.isBlank() || idToken.isBlank()) null
            else StoredSession(
                uid = uid,
                email = email,
                idToken = idToken,
                refreshToken = refreshToken,
                updatedAtMillis = updatedAt
            )
        } catch (_: Exception) {
            clearSession()
            null
        }
    }

    @Synchronized
    fun updateIdToken(newIdToken: String) {
        val current = getSession() ?: return
        saveSession(
            current.copy(
                idToken = newIdToken,
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    @Synchronized
    fun clearSession() {
        prefs.edit().clear().apply()
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
        if (existing != null) {
            return existing.secretKey
        }

        val keyGenerator = KeyGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_AES,
            ANDROID_KEYSTORE
        )
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()

        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val cipherBytes = cipher.doFinal(plainText.toByteArray(StandardCharsets.UTF_8))
        val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
        val dataB64 = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
        return "$ivB64:$dataB64"
    }

    private fun decrypt(payload: String): String {
        val parts = payload.split(":", limit = 2)
        require(parts.size == 2) { "Format payload terenkripsi tidak sah." }
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            getOrCreateSecretKey(),
            GCMParameterSpec(GCM_TAG_BITS, iv)
        )
        return String(cipher.doFinal(cipherBytes), StandardCharsets.UTF_8)
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "tagaloggo_session_aes_key"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128
        private const val PREFS_NAME = "tagaloggo_encrypted_session"

        private const val KEY_UID = "enc_uid"
        private const val KEY_EMAIL = "enc_email"
        private const val KEY_ID_TOKEN = "enc_id_token"
        private const val KEY_REFRESH_TOKEN = "enc_refresh_token"
        private const val KEY_UPDATED_AT = "updated_at"
    }
}
