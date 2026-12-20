package com.example.tagaloggo.util

import com.example.tagaloggo.BuildConfig

/**
 * Konfigurasi global dan konstanta aturan bisnis aplikasi TagalogGO sesuai SRS v0.4.
 */
object AppConfig {
    // Endpoint Backend Proxy (SRS Bab 4.4)
    val API_BASE_URL: String = BuildConfig.API_BASE_URL
    const val NETWORK_CONNECT_TIMEOUT_SEC: Long = 10L
    const val NETWORK_READ_TIMEOUT_SEC: Long = 20L

    // Kode bahasa pasangan terjemahan (SRS Bab 1.6 & Bab 3.6)
    const val LANG_INDONESIAN: String = "id"
    const val LANG_TAGALOG: String = "tl"
    const val TTS_LOCALE_INDONESIAN: String = "id-ID"
    const val TTS_LOCALE_TAGALOG: String = "fil-PH"

    // Aturan Bisnis Autentikasi (BR-02, BR-03)
    const val MIN_NAME_LENGTH: Int = 2
    const val MIN_PASSWORD_LENGTH: Int = 8
    const val MAX_FAILED_LOGIN_ATTEMPTS: Int = 5
    const val LOGIN_LOCKOUT_SECONDS: Int = 30

    // Aturan Bisnis Translator & Debounce (BR-05, BR-06)
    const val MAX_INPUT_CHARS: Int = 500
    const val TRANSLATE_DEBOUNCE_MS: Long = 500L

    // Aturan Bisnis Riwayat Terjemahan (BR-08, BR-09, BR-10)
    const val HISTORY_STABLE_DELAY_MS: Long = 2_000L
    const val MAX_HISTORY_ENTRIES_PER_USER: Int = 200
    const val HISTORY_UNDO_DURATION_MS: Long = 4_000L

    // Aturan Bisnis Cache Audio MP3 50 MB LRU (BR-14)
    const val MAX_AUDIO_CACHE_BYTES: Long = 50L * 1024L * 1024L
    const val AUDIO_CACHE_DIR_NAME: String = "tts_mp3_cache"

    // Identitas Pengembang untuk Tentang Aplikasi (REQ-66)
    const val DEVELOPER_NAME: String = "M Dzaky Rafi Al Aziz"
    const val DEVELOPER_NIM: String = "20240140185"
}
