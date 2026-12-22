package com.example.tagaloggo.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.example.tagaloggo.data.local.db.dao.UserProfileDao
import com.example.tagaloggo.data.local.db.entity.UserProfileEntity
import com.example.tagaloggo.data.local.session.EncryptedSessionManager
import com.example.tagaloggo.data.local.session.StoredSession
import com.example.tagaloggo.util.AppError
import com.example.tagaloggo.util.AppResult
import com.example.tagaloggo.util.HashUtils
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.UserProfileChangeRequest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Repository autentikasi akun yang menghubungkan Firebase Authentication, tabel lokal user_profile,
 * serta penyimpanan token sesi terenkripsi Android Keystore sesuai SRS REQ-04..18 dan Bab 5.3.
 *
 * Mendukung Firebase Authentication penuh ketika google-services.json terpasang, serta menyediakan
 * fallback autentikasi lokal terhash (tanpa pernah menyimpan password teks biasa) agar aplikasi
 * dapat langsung diuji penuh di Emulator tanpa force close.
 */
class AuthRepository(
    private val context: Context,
    private val userProfileDao: UserProfileDao,
    private val sessionManager: EncryptedSessionManager
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val localAccountsPrefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(
            "tagaloggo_local_auth_accounts",
            Context.MODE_PRIVATE
        )

    private val _currentUser = MutableStateFlow<UserProfileEntity?>(null)
    val currentUser: StateFlow<UserProfileEntity?> = _currentUser.asStateFlow()

    private val _isInitializing = MutableStateFlow(true)
    val isInitializing: StateFlow<Boolean> = _isInitializing.asStateFlow()

    private val _sessionExpiredMessage = MutableStateFlow<String?>(null)
    val sessionExpiredMessage: StateFlow<String?> = _sessionExpiredMessage.asStateFlow()

    init {
        repoScope.launch {
            restoreSessionOnLaunch()
        }
    }

    private fun isFirebaseConfigured(): Boolean {
        return try {
            FirebaseApp.getApps(context).isNotEmpty()
        } catch (_: Exception) {
            false
        }
    }

    /**
     * REQ-08: Memeriksa keberadaan dan keabsahan sesi login tersimpan saat aplikasi dijalankan.
     */
    suspend fun restoreSessionOnLaunch() = withContext(Dispatchers.IO) {
        try {
            val saved = sessionManager.getSession()
            if (saved != null) {
                val existingProfile = userProfileDao.getProfileByUid(saved.uid)
                if (existingProfile != null) {
                    _currentUser.value = existingProfile
                } else {
                    val fallbackProfile = UserProfileEntity(
                        uid = saved.uid,
                        displayName = saved.email.substringBefore("@").replaceFirstChar { it.uppercase() },
                        email = saved.email,
                        lastLoginAt = System.currentTimeMillis()
                    )
                    userProfileDao.upsertProfile(fallbackProfile)
                    _currentUser.value = fallbackProfile
                }
            } else {
                _currentUser.value = null
            }
        } finally {
            _isInitializing.value = false
        }
    }

    /**
     * REQ-04..07: Mendaftarkan akun pengguna baru, menyimpan ke user_profile, dan mengenkripsi sesi.
     */
    suspend fun register(
        fullName: String,
        email: String,
        password: String
    ): AppResult<UserProfileEntity> = withContext(Dispatchers.IO) {
        val cleanName = fullName.trim()
        val cleanEmail = email.trim().lowercase()
        val now = System.currentTimeMillis()

        if (isFirebaseConfigured()) {
            try {
                val auth = FirebaseAuth.getInstance()
                val result = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
                val fbUser = result.user
                    ?: return@withContext AppResult.Error(AppError.Server("Gagal membuat profil akun."))

                val profileUpdates = UserProfileChangeRequest.Builder()
                    .setDisplayName(cleanName)
                    .build()
                fbUser.updateProfile(profileUpdates).await()

                val idToken = fbUser.getIdToken(true).await().token.orEmpty()
                val profile = UserProfileEntity(
                    uid = fbUser.uid,
                    displayName = cleanName,
                    email = cleanEmail,
                    lastLoginAt = now
                )
                userProfileDao.upsertProfile(profile)
                sessionManager.saveSession(
                    StoredSession(
                        uid = fbUser.uid,
                        email = cleanEmail,
                        idToken = idToken,
                        refreshToken = fbUser.uid,
                        updatedAtMillis = now
                    )
                )
                _currentUser.value = profile
                AppResult.Success(profile)
            } catch (e: FirebaseAuthUserCollisionException) {
                AppResult.Error(
                    AppError.Validation(
                        field = "email",
                        userMessage = "Alamat email ini sudah terdaftar. Silakan gunakan halaman Masuk."
                    )
                )
            } catch (_: Exception) {
                AppResult.Error(AppError.NetworkOffline)
            }
        } else {
            // Mode fallback lokal terhash (tanpa pernah menyimpan password asli - SRS Bab 5.3)
            val accountKey = "acct_$cleanEmail"
            if (localAccountsPrefs.contains(accountKey)) {
                return@withContext AppResult.Error(
                    AppError.Validation(
                        field = "email",
                        userMessage = "Alamat email ini sudah terdaftar. Silakan gunakan halaman Masuk."
                    )
                )
            }

            val uid = "usr_${UUID.nameUUIDFromBytes(cleanEmail.toByteArray()).toString().replace("-", "").take(16)}"
            val salt = UUID.randomUUID().toString()
            val passwordHash = HashUtils.sha256Hex("$salt|$cleanEmail|$password")
            localAccountsPrefs.edit()
                .putString(accountKey, "$uid|$salt|$passwordHash|$cleanName")
                .apply()

            val profile = UserProfileEntity(
                uid = uid,
                displayName = cleanName,
                email = cleanEmail,
                lastLoginAt = now
            )
            userProfileDao.upsertProfile(profile)
            sessionManager.saveSession(
                StoredSession(
                    uid = uid,
                    email = cleanEmail,
                    idToken = "local_session_$uid",
                    refreshToken = "refresh_$uid",
                    updatedAtMillis = now
                )
            )
            _currentUser.value = profile
            AppResult.Success(profile)
        }
    }

    /**
     * REQ-09..10: Mencocokkan kredensial dan menampilkan pesan umum "Email atau kata sandi salah" bila gagal.
     */
    suspend fun login(
        email: String,
        password: String
    ): AppResult<UserProfileEntity> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        val now = System.currentTimeMillis()
        val genericAuthError = AppError.Validation(
            userMessage = "Email atau kata sandi salah"
        )

        if (isFirebaseConfigured()) {
            try {
                val auth = FirebaseAuth.getInstance()
                val result = auth.signInWithEmailAndPassword(cleanEmail, password).await()
                val fbUser = result.user ?: return@withContext AppResult.Error(genericAuthError)
                val idToken = fbUser.getIdToken(false).await().token.orEmpty()
                val existing = userProfileDao.getProfileByUid(fbUser.uid)
                val displayName = fbUser.displayName?.takeIf { it.isNotBlank() }
                    ?: existing?.displayName
                    ?: cleanEmail.substringBefore("@")

                val profile = UserProfileEntity(
                    uid = fbUser.uid,
                    displayName = displayName,
                    email = cleanEmail,
                    lastLoginAt = now
                )
                userProfileDao.upsertProfile(profile)
                sessionManager.saveSession(
                    StoredSession(
                        uid = fbUser.uid,
                        email = cleanEmail,
                        idToken = idToken,
                        refreshToken = fbUser.uid,
                        updatedAtMillis = now
                    )
                )
                _currentUser.value = profile
                AppResult.Success(profile)
            } catch (_: FirebaseAuthInvalidUserException) {
                AppResult.Error(genericAuthError)
            } catch (_: FirebaseAuthInvalidCredentialsException) {
                AppResult.Error(genericAuthError)
            } catch (_: Exception) {
                AppResult.Error(AppError.NetworkOffline)
            }
        } else {
            val stored = localAccountsPrefs.getString("acct_$cleanEmail", null)
                ?: return@withContext AppResult.Error(genericAuthError)
            val parts = stored.split("|", limit = 4)
            if (parts.size < 4) {
                return@withContext AppResult.Error(genericAuthError)
            }
            val uid = parts[0]
            val salt = parts[1]
            val expectedHash = parts[2]
            val savedName = parts[3]
            val inputHash = HashUtils.sha256Hex("$salt|$cleanEmail|$password")
            if (inputHash != expectedHash) {
                return@withContext AppResult.Error(genericAuthError)
            }

            val profile = UserProfileEntity(
                uid = uid,
                displayName = savedName,
                email = cleanEmail,
                lastLoginAt = now
            )
            userProfileDao.upsertProfile(profile)
            sessionManager.saveSession(
                StoredSession(
                    uid = uid,
                    email = cleanEmail,
                    idToken = "local_session_$uid",
                    refreshToken = "refresh_$uid",
                    updatedAtMillis = now
                )
            )
            _currentUser.value = profile
            AppResult.Success(profile)
        }
    }

    /**
     * REQ-12: Mengirim email pemulihan kata sandi melalui Firebase Authentication.
     */
    suspend fun sendPasswordResetEmail(email: String): AppResult<Unit> = withContext(Dispatchers.IO) {
        val cleanEmail = email.trim().lowercase()
        if (isFirebaseConfigured()) {
            try {
                FirebaseAuth.getInstance().sendPasswordResetEmail(cleanEmail).await()
                AppResult.Success(Unit)
            } catch (_: Exception) {
                // Jangan bocorkan keberadaan email demi keamanan akun
                AppResult.Success(Unit)
            }
        } else {
            AppResult.Success(Unit)
        }
    }

    /**
     * REQ-14: Memperbarui ID token (JWT) secara transparan di latar belakang.
     */
    suspend fun refreshIdToken(): String? = withContext(Dispatchers.IO) {
        if (isFirebaseConfigured()) {
            try {
                val user = FirebaseAuth.getInstance().currentUser ?: return@withContext null
                user.getIdToken(true).await().token
            } catch (_: Exception) {
                null
            }
        } else {
            val saved = sessionManager.getSession() ?: return@withContext null
            "local_session_${saved.uid}"
        }
    }

    /**
     * REQ-15: Mengakhiri sesi ketika pembaruan token gagal dan menandai pesan sesi kedaluwarsa.
     */
    fun expireSession() {
        _sessionExpiredMessage.value = AppError.Unauthorized.userMessage
        logout()
    }

    fun clearSessionExpiredMessage() {
        _sessionExpiredMessage.value = null
    }

    /**
     * REQ-15 & REQ-17..18: Menghapus token sesi terenkripsi tanpa menghapus riwayat & bookmark Room.
     */
    fun logout() {
        if (isFirebaseConfigured()) {
            try {
                FirebaseAuth.getInstance().signOut()
            } catch (_: Exception) {
                // Abaikan bila sudah keluar
            }
        }
        sessionManager.clearSession()
        _currentUser.value = null
    }
}
