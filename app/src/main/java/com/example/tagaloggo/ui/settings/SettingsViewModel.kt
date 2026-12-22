package com.example.tagaloggo.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.tagaloggo.data.audio.PronunciationPlayerManager
import com.example.tagaloggo.data.local.db.entity.UserProfileEntity
import com.example.tagaloggo.data.local.preferences.UserPreferences
import com.example.tagaloggo.data.local.preferences.UserPreferencesDataStore
import com.example.tagaloggo.data.repository.AuthRepository
import com.example.tagaloggo.data.repository.HistoryRepository
import com.example.tagaloggo.ui.theme.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel halaman Pengaturan sesuai SRS SF-5, SF-14, & SF-15 (REQ-16..18, REQ-59..66).
 */
class SettingsViewModel(
    private val authRepository: AuthRepository,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val pronunciationPlayer: PronunciationPlayerManager,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    val currentUser: StateFlow<UserProfileEntity?> = authRepository.currentUser

    val preferences: StateFlow<UserPreferences> = preferencesDataStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val audioCacheBytes: StateFlow<Long> = pronunciationPlayer.observeTotalCacheBytes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            preferencesDataStore.setThemeMode(mode)
        }
    }

    fun setTtsSpeed(speed: Float) {
        viewModelScope.launch {
            preferencesDataStore.setTtsSpeed(speed)
        }
    }

    fun clearAudioCache(onCleared: () -> Unit) {
        viewModelScope.launch {
            pronunciationPlayer.clearAllAudioCache()
            onCleared()
        }
    }

    fun clearAllHistory(onCleared: () -> Unit) {
        val uid = authRepository.currentUser.value?.uid ?: return
        viewModelScope.launch {
            historyRepository.clearAllForUser(uid)
            onCleared()
        }
    }

    fun replayOnboarding() {
        viewModelScope.launch {
            preferencesDataStore.setOnboardingDone(false)
        }
    }

    /**
     * REQ-17 & REQ-18: Menghentikan audio aktif, menghapus sesi terenkripsi,
     * dan mempertahankan riwayat serta bookmark akun di Room Database.
     */
    fun confirmLogout(onLoggedOut: () -> Unit) {
        pronunciationPlayer.stopPlayback()
        authRepository.logout()
        onLoggedOut()
    }

    companion object {
        fun factory(
            authRepository: AuthRepository,
            preferencesDataStore: UserPreferencesDataStore,
            pronunciationPlayer: PronunciationPlayerManager,
            historyRepository: HistoryRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SettingsViewModel(
                    authRepository,
                    preferencesDataStore,
                    pronunciationPlayer,
                    historyRepository
                ) as T
            }
        }
    }
}
