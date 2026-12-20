package com.example.tagaloggo.util

/**
 * Pembungkus hasil operasi asinkron antara Repository dan ViewModel pada arsitektur MVVM.
 */
sealed interface AppResult<out T> {
    data class Success<T>(val data: T) : AppResult<T>
    data class Error(val error: AppError) : AppResult<Nothing>
}

/**
 * Klasifikasi kesalahan terstruktur dengan pesan Bahasa Indonesia yang jelas bagi pengguna
 * sesuai SRS REQ-26 dan Bab 5.4 (Usability & Reliability).
 */
sealed class AppError(open val userMessage: String) {
    data object NetworkOffline : AppError(
        "Koneksi internet tidak tersedia. Periksa jaringan Anda lalu coba lagi."
    )

    data object Timeout : AppError(
        "Waktu tunggu sambungan ke server habis. Silakan coba lagi."
    )

    data object Unauthorized : AppError(
        "Sesi login Anda telah berakhir. Silakan masuk kembali."
    )

    data object QuotaExceeded : AppError(
        "Batas kuota permintaan harian telah tercapai. Silakan coba lagi nanti."
    )

    data class Validation(
        val field: String? = null,
        override val userMessage: String
    ) : AppError(userMessage)

    data class Server(
        override val userMessage: String = "Layanan sedang mengalami gangguan. Silakan coba beberapa saat lagi."
    ) : AppError(userMessage)

    data class Unknown(
        override val userMessage: String = "Terjadi kesalahan yang tidak terduga."
    ) : AppError(userMessage)
}
