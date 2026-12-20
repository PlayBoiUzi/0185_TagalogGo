package com.example.tagaloggo.util

import java.nio.charset.StandardCharsets
import java.security.MessageDigest

/**
 * Utilitas pembuatan kunci hash SHA-256 untuk tabel translation_cache dan audio_cache
 * sesuai SRS REQ-22, REQ-31, dan Bab 6.
 */
object HashUtils {

    fun sha256Hex(raw: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(raw.toByteArray(StandardCharsets.UTF_8))
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) {
            sb.append(String.format("%02x", b))
        }
        return sb.toString()
    }

    /**
     * Menghasilkan cache_key unik berdasarkan arah bahasa dan teks sumber yang telah dinormalisasi.
     */
    fun translationCacheKey(
        sourceLang: String,
        targetLang: String,
        sourceText: String
    ): String {
        val normalized = "${sourceLang.lowercase()}|${targetLang.lowercase()}|${sourceText.trim()}"
        return sha256Hex(normalized)
    }

    /**
     * Menghasilkan cache_key unik untuk berkas audio MP3 berdasarkan kode bahasa dan teks.
     */
    fun audioCacheKey(language: String, text: String): String {
        val normalized = "${language.lowercase()}|${text.trim()}"
        return sha256Hex(normalized)
    }
}
