package com.example.tagaloggo.data.repository

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.example.tagaloggo.data.local.db.dao.CacheDao
import com.example.tagaloggo.data.local.db.entity.TranslationCacheEntity
import com.example.tagaloggo.data.remote.TagalogGoApiService
import com.example.tagaloggo.data.remote.TranslateRequest
import com.example.tagaloggo.util.AppError
import com.example.tagaloggo.util.AppResult
import com.example.tagaloggo.util.HashUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Repository penerjemahan teks dua arah dengan pemeriksaan tabel translation_cache (SHA-256)
 * terlebih dahulu sebelum memanggil endpoint POST /translate sesuai SRS REQ-22..26.
 */
class TranslationRepository(
    private val context: Context,
    private val cacheDao: CacheDao,
    private val apiService: TagalogGoApiService
) {

    suspend fun translate(
        text: String,
        sourceLang: String,
        targetLang: String
    ): AppResult<String> = withContext(Dispatchers.IO) {
        val cleanText = text.trim()
        val cacheKey = HashUtils.translationCacheKey(sourceLang, targetLang, cleanText)

        // REQ-22: Ambil langsung dari translation_cache bila sudah pernah diterjemahkan
        val cached = cacheDao.getTranslationCache(cacheKey)
        if (cached != null) {
            return@withContext AppResult.Success(cached.translatedText)
        }

        // Cek juga varian tanpa tanda baca akhir agar pencocokan cache lebih responsif
        val stripped = cleanText.trimEnd('.', '!', '?')
        if (stripped != cleanText && stripped.isNotBlank()) {
            val strippedKey = HashUtils.translationCacheKey(sourceLang, targetLang, stripped)
            val strippedCached = cacheDao.getTranslationCache(strippedKey)
            if (strippedCached != null) {
                return@withContext AppResult.Success(strippedCached.translatedText)
            }
        }

        if (!isNetworkConnected()) {
            return@withContext AppResult.Error(AppError.NetworkOffline)
        }

        try {
            // REQ-23: Panggil POST /translate melalui Backend Proxy
            val response = apiService.translate(
                TranslateRequest(
                    text = cleanText,
                    sourceLang = sourceLang,
                    targetLang = targetLang
                )
            )

            if (response.isSuccessful) {
                val translated = response.body()?.translatedText?.trim().orEmpty()
                if (translated.isNotEmpty()) {
                    cacheDao.upsertTranslationCache(
                        TranslationCacheEntity(
                            cacheKey = cacheKey,
                            translatedText = translated,
                            createdAt = System.currentTimeMillis()
                        )
                    )
                    return@withContext AppResult.Success(translated)
                }
                return@withContext AppResult.Error(AppError.Server())
            }

            when (response.code()) {
                400 -> AppResult.Error(
                    AppError.Validation(userMessage = "Teks masukan tidak valid atau melebihi 500 karakter.")
                )
                401 -> AppResult.Error(AppError.Unauthorized)
                429 -> AppResult.Error(AppError.QuotaExceeded)
                else -> AppResult.Error(
                    AppError.Server("Layanan penerjemahan AI belum dapat dihubungi (HTTP ${response.code()}).")
                )
            }
        } catch (_: SocketTimeoutException) {
            AppResult.Error(AppError.Timeout)
        } catch (_: IOException) {
            AppResult.Error(AppError.NetworkOffline)
        } catch (_: Exception) {
            AppResult.Error(AppError.Server())
        }
    }

    private fun isNetworkConnected(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
