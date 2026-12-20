package com.example.tagaloggo.data.local.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.tagaloggo.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "tagaloggo_preferences"
)

/**
 * Model nilai preferensi pengguna yang tersimpan di Jetpack DataStore (SRS Bab 6).
 */
data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val ttsSpeed: Float = DEFAULT_TTS_SPEED,
    val onboardingDone: Boolean = false
) {
    companion object {
        const val DEFAULT_TTS_SPEED: Float = 1.0f
        val SUPPORTED_TTS_SPEEDS: List<Float> = listOf(0.75f, 1.0f, 1.25f)
    }
}

/**
 * Pengelola penyimpanan asinkron preferensi tampilan, kecepatan suara, dan status onboarding
 * sesuai SRS REQ-01..03, REQ-59..61, dan Bab 6.
 */
class UserPreferencesDataStore(context: Context) {

    private val dataStore: DataStore<Preferences> = context.applicationContext.userPreferencesDataStore

    val preferencesFlow: Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            val rawSpeed = prefs[KEY_TTS_SPEED] ?: UserPreferences.DEFAULT_TTS_SPEED
            val validSpeed = if (rawSpeed in UserPreferences.SUPPORTED_TTS_SPEEDS) {
                rawSpeed
            } else {
                UserPreferences.DEFAULT_TTS_SPEED
            }
            UserPreferences(
                themeMode = ThemeMode.fromStorage(prefs[KEY_THEME_MODE]),
                ttsSpeed = validSpeed,
                onboardingDone = prefs[KEY_ONBOARDING_DONE] ?: false
            )
        }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME_MODE] = mode.storageValue
        }
    }

    suspend fun setTtsSpeed(speed: Float) {
        val sanitized = if (speed in UserPreferences.SUPPORTED_TTS_SPEEDS) {
            speed
        } else {
            UserPreferences.DEFAULT_TTS_SPEED
        }
        dataStore.edit { prefs ->
            prefs[KEY_TTS_SPEED] = sanitized
        }
    }

    suspend fun setOnboardingDone(done: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_ONBOARDING_DONE] = done
        }
    }

    companion object {
        // Nama kunci preferensi snake_case sesuai konvensi SRS Bab 1.2 & Bab 6
        private val KEY_THEME_MODE = stringPreferencesKey("theme_mode")
        private val KEY_TTS_SPEED = floatPreferencesKey("tts_speed")
        private val KEY_ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    }
}
