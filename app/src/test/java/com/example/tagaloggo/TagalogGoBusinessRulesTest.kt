package com.example.tagaloggo

import com.example.tagaloggo.data.local.preferences.UserPreferences
import com.example.tagaloggo.data.repository.BookmarkRepository
import com.example.tagaloggo.ui.theme.ThemeMode
import com.example.tagaloggo.ui.translator.TranslatorUiState
import com.example.tagaloggo.util.AppConfig
import com.example.tagaloggo.util.HashUtils
import com.example.tagaloggo.util.InputValidators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pengujian unit aturan bisnis SRS TagalogGO (REQ-05, REQ-21..22, REQ-31, REQ-59, BR-02, BR-05).
 */
class TagalogGoBusinessRulesTest {

    @Test
    fun validateFullName_enforcesMinimumTwoCharacters() {
        assertNotNull(InputValidators.validateFullName(""))
        assertNotNull(InputValidators.validateFullName(" "))
        assertNotNull(InputValidators.validateFullName("A"))
        assertNull(InputValidators.validateFullName("Dzaky Rafi"))
    }

    @Test
    fun validateEmail_checksStandardEmailFormat() {
        assertNotNull(InputValidators.validateEmail(""))
        assertNotNull(InputValidators.validateEmail("bukan-email"))
        assertNotNull(InputValidators.validateEmail("nama@domain"))
        assertNull(InputValidators.validateEmail("dzaky.0185@umy.ac.id"))
    }

    @Test
    fun validateRegistrationPassword_requiresMin8CharsAndAlphanumeric() {
        // BR-02: minimal 8 karakter, sekurangnya 1 huruf dan 1 angka
        assertNotNull(InputValidators.validateRegistrationPassword("abc123"))
        assertNotNull(InputValidators.validateRegistrationPassword("hanyaHurufSaja"))
        assertNotNull(InputValidators.validateRegistrationPassword("1234567890"))
        assertNull(InputValidators.validateRegistrationPassword("Tagalog2026"))
    }

    @Test
    fun validateConfirmPassword_mustMatchExactPassword() {
        assertNotNull(InputValidators.validateConfirmPassword("Tagalog2026", ""))
        assertNotNull(InputValidators.validateConfirmPassword("Tagalog2026", "tagalog2026"))
        assertNull(InputValidators.validateConfirmPassword("Tagalog2026", "Tagalog2026"))
    }

    @Test
    fun isValidTranslationText_enforcesNonBlankAndMax500Characters() {
        // BR-05: batas maksimal 500 karakter, kosong/spasi ditolak
        assertFalse(InputValidators.isValidTranslationText(""))
        assertFalse(InputValidators.isValidTranslationText("    "))
        assertTrue(InputValidators.isValidTranslationText("Selamat pagi!"))
        assertTrue(InputValidators.isValidTranslationText("a".repeat(AppConfig.MAX_INPUT_CHARS)))
        assertFalse(InputValidators.isValidTranslationText("a".repeat(AppConfig.MAX_INPUT_CHARS + 1)))
    }

    @Test
    fun sha256CacheKeys_distinguishLanguageDirectionAndTrimWhitespace() {
        val idToTl = HashUtils.translationCacheKey("id", "tl", "  Selamat pagi  ")
        val idToTlSame = HashUtils.translationCacheKey("ID", "TL", "Selamat pagi")
        val tlToId = HashUtils.translationCacheKey("tl", "id", "Selamat pagi")

        assertEquals(64, idToTl.length)
        assertEquals(idToTl, idToTlSame)
        assertNotEquals(idToTl, tlToId)

        val audioId = HashUtils.audioCacheKey("id", "Terima kasih")
        val audioTl = HashUtils.audioCacheKey("tl", "Terima kasih")
        assertNotEquals(audioId, audioTl)
    }

    @Test
    fun themeMode_mapsStorageValuesWithSystemDefault() {
        assertEquals(ThemeMode.LIGHT, ThemeMode.fromStorage("light"))
        assertEquals(ThemeMode.DARK, ThemeMode.fromStorage("dark"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("system"))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage(null))
        assertEquals(ThemeMode.SYSTEM, ThemeMode.fromStorage("unknown"))
    }

    @Test
    fun bookmarkPairKey_normalizesTrimmedTextPair() {
        val keyA = BookmarkRepository.pairKey(" Terima kasih ", " Maraming salamat po ")
        val keyB = BookmarkRepository.pairKey("Terima kasih", "Maraming salamat po")
        assertEquals(keyA, keyB)
    }

    @Test
    fun translatorUiState_detectsStaleOrInProgressTranslation() {
        val fresh = TranslatorUiState(
            sourceLang = AppConfig.LANG_INDONESIAN,
            targetLang = AppConfig.LANG_TAGALOG,
            inputText = "  Selamat pagi!  ",
            translatedText = "Magandang umaga po!",
            translatedSourceText = "Selamat pagi!",
            isTranslating = false
        )
        assertTrue(fresh.hasFreshTranslation)
        assertEquals("Selamat pagi!", fresh.indonesianPairText)
        assertEquals("Magandang umaga po!", fresh.tagalogPairText)

        // Saat pengguna mulai mengetik teks baru sebelum hasil terbaru tiba, output lama dianggap usang
        val stale = fresh.copy(inputText = "Selamat malam!")
        assertFalse(stale.hasFreshTranslation)

        val translating = fresh.copy(isTranslating = true)
        assertFalse(translating.hasFreshTranslation)

        val reverse = TranslatorUiState(
            sourceLang = AppConfig.LANG_TAGALOG,
            targetLang = AppConfig.LANG_INDONESIAN,
            inputText = "Para po!",
            translatedText = "Berhenti di sini, Pak!",
            translatedSourceText = "Para po!",
            isTranslating = false
        )
        assertTrue(reverse.hasFreshTranslation)
        assertEquals("Berhenti di sini, Pak!", reverse.indonesianPairText)
        assertEquals("Para po!", reverse.tagalogPairText)
    }

    @Test
    fun businessRuleConstants_matchSrsV04Specifications() {
        assertEquals(500, AppConfig.MAX_INPUT_CHARS)
        assertEquals(500L, AppConfig.TRANSLATE_DEBOUNCE_MS)
        assertEquals(2_000L, AppConfig.HISTORY_STABLE_DELAY_MS)
        assertEquals(200, AppConfig.MAX_HISTORY_ENTRIES_PER_USER)
        assertEquals(4_000L, AppConfig.HISTORY_UNDO_DURATION_MS)
        assertEquals(50L * 1024L * 1024L, AppConfig.MAX_AUDIO_CACHE_BYTES)
        assertEquals(5, AppConfig.MAX_FAILED_LOGIN_ATTEMPTS)
        assertEquals(30, AppConfig.LOGIN_LOCKOUT_SECONDS)
        assertEquals(listOf(0.75f, 1.0f, 1.25f), UserPreferences.SUPPORTED_TTS_SPEEDS)
    }
}
