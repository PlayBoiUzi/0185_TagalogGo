package com.example.tagaloggo.util

/**
 * Validator masukan formulir autentikasi dan teks terjemahan sesuai SRS REQ-05, BR-02, dan BR-05.
 */
object InputValidators {

    private val EMAIL_REGEX = Regex(
        "^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$"
    )

    /**
     * Nama lengkap minimal 2 karakter (REQ-05). Mengembalikan pesan error atau null bila valid.
     */
    fun validateFullName(name: String): String? {
        val trimmed = name.trim()
        return when {
            trimmed.isEmpty() -> "Nama lengkap wajib diisi."
            trimmed.length < AppConfig.MIN_NAME_LENGTH ->
                "Nama lengkap minimal ${AppConfig.MIN_NAME_LENGTH} karakter."
            else -> null
        }
    }

    /**
     * Memeriksa format email standar (REQ-05, REQ-12).
     */
    fun validateEmail(email: String): String? {
        val trimmed = email.trim()
        return when {
            trimmed.isEmpty() -> "Alamat email wajib diisi."
            !EMAIL_REGEX.matches(trimmed) -> "Format alamat email tidak valid."
            else -> null
        }
    }

    /**
     * Password registrasi minimal 8 karakter dan memuat kombinasi huruf serta angka (REQ-05, BR-02).
     */
    fun validateRegistrationPassword(password: String): String? {
        if (password.length < AppConfig.MIN_PASSWORD_LENGTH) {
            return "Kata sandi minimal ${AppConfig.MIN_PASSWORD_LENGTH} karakter."
        }
        val hasLetter = password.any { it.isLetter() }
        val hasDigit = password.any { it.isDigit() }
        if (!hasLetter || !hasDigit) {
            return "Kata sandi harus mengandung kombinasi huruf dan angka."
        }
        return null
    }

    /**
     * Konfirmasi password wajib cocok dengan password utama (REQ-05).
     */
    fun validateConfirmPassword(password: String, confirmPassword: String): String? {
        return when {
            confirmPassword.isEmpty() -> "Konfirmasi kata sandi wajib diisi."
            password != confirmPassword -> "Konfirmasi kata sandi tidak cocok."
            else -> null
        }
    }

    /**
     * Memeriksa apakah teks terjemahan/TTS layak dikirim ke server (tidak kosong & <= 500 karakter, BR-05).
     */
    fun isValidTranslationText(text: String): Boolean {
        return text.isNotBlank() && text.length <= AppConfig.MAX_INPUT_CHARS
    }
}
