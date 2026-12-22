package com.example.tagaloggo.ui.translator

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.tagaloggo.data.local.db.entity.BookmarkEntity
import com.example.tagaloggo.data.repository.AuthRepository
import com.example.tagaloggo.data.repository.BookmarkRepository
import com.example.tagaloggo.data.repository.HistoryRepository
import com.example.tagaloggo.data.repository.TranslationRepository
import com.example.tagaloggo.util.AppConfig
import com.example.tagaloggo.util.AppResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TranslatorUiState(
    val sourceLang: String = AppConfig.LANG_INDONESIAN,
    val targetLang: String = AppConfig.LANG_TAGALOG,
    val inputText: String = "",
    val translatedText: String = "",
    val translatedSourceText: String = "",
    val isTranslating: Boolean = false,
    val errorMessage: String? = null
) {
    val hasFreshTranslation: Boolean
        get() = translatedText.isNotBlank() &&
            !isTranslating &&
            translatedSourceText == inputText.trim()

    val indonesianPairText: String
        get() = if (sourceLang == AppConfig.LANG_INDONESIAN) translatedSourceText else translatedText.trim()

    val tagalogPairText: String
        get() = if (sourceLang == AppConfig.LANG_TAGALOG) translatedSourceText else translatedText.trim()
}

/**
 * ViewModel halaman Translator dua arah sesuai SRS SF-6 & SF-7 (REQ-19..29, REQ-39, BR-05..08):
 * - Arah awal Indonesia -> Tagalog (REQ-27)
 * - Batas maksimal 500 karakter (REQ-19, BR-05)
 * - Debounce 500 ms & pembatalan request lama saat ketikan berubah (REQ-20, BR-06)
 * - Tukar Arah bahasa yang memindahkan output ke input & langsung menerjemahkan ulang (REQ-28, REQ-29)
 * - Pencatatan otomatis ke Riwayat setelah hasil stabil 2 detik atau dikenai aksi pengguna (REQ-39, BR-08)
 */
@OptIn(ExperimentalCoroutinesApi::class)
class TranslatorViewModel(
    private val authRepository: AuthRepository,
    private val translationRepository: TranslationRepository,
    private val historyRepository: HistoryRepository,
    private val bookmarkRepository: BookmarkRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TranslatorUiState())
    val uiState: StateFlow<TranslatorUiState> = _uiState.asStateFlow()

    private var debounceTranslationJob: Job? = null
    private var historyStabilityJob: Job? = null

    val isCurrentResultBookmarked: StateFlow<Boolean> = combine(
        authRepository.currentUser,
        _uiState
    ) { user, state ->
        if (!state.hasFreshTranslation) {
            Triple(null, "", "")
        } else {
            Triple(user?.uid, state.indonesianPairText, state.tagalogPairText)
        }
    }.flatMapLatest { (uid, indo, tl) ->
        if (uid.isNullOrBlank() || indo.isBlank() || tl.isBlank()) {
            flowOf(false)
        } else {
            bookmarkRepository.observeIsBookmarked(uid, indo, tl)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun onInputTextChange(rawInput: String) {
        // REQ-19 & BR-05: Batasi maksimal 500 karakter
        val capped = if (rawInput.length > AppConfig.MAX_INPUT_CHARS) {
            rawInput.take(AppConfig.MAX_INPUT_CHARS)
        } else {
            rawInput
        }

        debounceTranslationJob?.cancel()
        historyStabilityJob?.cancel()

        // REQ-21: Kosongkan output tanpa memanggil jaringan bila input kosong atau hanya spasi
        if (capped.isBlank()) {
            _uiState.update {
                it.copy(
                    inputText = capped,
                    translatedText = "",
                    translatedSourceText = "",
                    isTranslating = false,
                    errorMessage = null
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                inputText = capped,
                errorMessage = null
            )
        }

        // REQ-20 & BR-06: Tahan 500 ms sejak ketukan terakhir sebelum memanggil penerjemah
        debounceTranslationJob = viewModelScope.launch {
            delay(AppConfig.TRANSLATE_DEBOUNCE_MS)
            performTranslation(
                textToTranslate = capped,
                sourceLang = _uiState.value.sourceLang,
                targetLang = _uiState.value.targetLang
            )
        }
    }

    /**
     * REQ-25: Tombol Hapus mengosongkan kolom input sekaligus kolom output.
     */
    fun clearInputAndOutput() {
        debounceTranslationJob?.cancel()
        historyStabilityJob?.cancel()
        _uiState.update {
            it.copy(
                inputText = "",
                translatedText = "",
                translatedSourceText = "",
                isTranslating = false,
                errorMessage = null
            )
        }
    }

    /**
     * REQ-26: Tombol Coba Lagi saat permintaan gagal.
     */
    fun retryTranslation() {
        val current = _uiState.value
        if (current.inputText.isBlank()) return
        debounceTranslationJob?.cancel()
        historyStabilityJob?.cancel()
        debounceTranslationJob = viewModelScope.launch {
            performTranslation(
                textToTranslate = current.inputText,
                sourceLang = current.sourceLang,
                targetLang = current.targetLang
            )
        }
    }

    /**
     * REQ-28 & REQ-29: Menukar bahasa sumber & target; bila output tidak kosong,
     * memindahkannya menjadi teks input baru dan langsung memicu penerjemahan ulang.
     */
    fun swapLanguageDirection() {
        debounceTranslationJob?.cancel()
        historyStabilityJob?.cancel()

        val current = _uiState.value
        val newSource = current.targetLang
        val newTarget = current.sourceLang
        val newInput = if (current.translatedText.isNotBlank()) {
            current.translatedText.take(AppConfig.MAX_INPUT_CHARS)
        } else {
            current.inputText
        }

        _uiState.update {
            it.copy(
                sourceLang = newSource,
                targetLang = newTarget,
                inputText = newInput,
                translatedText = "",
                translatedSourceText = "",
                errorMessage = null
            )
        }

        if (newInput.isNotBlank()) {
            debounceTranslationJob = viewModelScope.launch {
                performTranslation(newInput, newSource, newTarget)
            }
        }
    }

    /**
     * REQ-43: Mengisi ulang halaman Translator ketika pengguna mengetuk item pada tab Riwayat.
     */
    fun loadFromHistory(sourceText: String, sourceLang: String, targetLang: String) {
        debounceTranslationJob?.cancel()
        historyStabilityJob?.cancel()

        val validSource = if (sourceLang == AppConfig.LANG_TAGALOG) AppConfig.LANG_TAGALOG else AppConfig.LANG_INDONESIAN
        val validTarget = if (targetLang == AppConfig.LANG_INDONESIAN) AppConfig.LANG_INDONESIAN else AppConfig.LANG_TAGALOG
        val finalTarget = if (validSource == validTarget) {
            if (validSource == AppConfig.LANG_INDONESIAN) AppConfig.LANG_TAGALOG else AppConfig.LANG_INDONESIAN
        } else {
            validTarget
        }
        val cappedText = sourceText.take(AppConfig.MAX_INPUT_CHARS)

        _uiState.update {
            it.copy(
                sourceLang = validSource,
                targetLang = finalTarget,
                inputText = cappedText,
                translatedText = "",
                translatedSourceText = "",
                errorMessage = null
            )
        }

        if (cappedText.isNotBlank()) {
            debounceTranslationJob = viewModelScope.launch {
                performTranslation(cappedText, validSource, finalTarget)
            }
        }
    }

    private suspend fun performTranslation(
        textToTranslate: String,
        sourceLang: String,
        targetLang: String
    ) {
        _uiState.update { it.copy(isTranslating = true, errorMessage = null) }
        val cleanSource = textToTranslate.trim()
        when (val result = translationRepository.translate(cleanSource, sourceLang, targetLang)) {
            is AppResult.Success -> {
                _uiState.update {
                    it.copy(
                        translatedText = result.data,
                        translatedSourceText = cleanSource,
                        isTranslating = false,
                        errorMessage = null
                    )
                }
                scheduleAutoHistorySave(cleanSource, result.data, sourceLang, targetLang)
            }
            is AppResult.Error -> {
                _uiState.update {
                    it.copy(
                        translatedText = "",
                        translatedSourceText = "",
                        isTranslating = false,
                        errorMessage = result.error.userMessage
                    )
                }
            }
        }
    }

    /**
     * REQ-39 & BR-08: Catat ke riwayat saat hasil terjemahan stabil selama 2 detik.
     */
    private fun scheduleAutoHistorySave(
        sourceText: String,
        translatedText: String,
        sourceLang: String,
        targetLang: String
    ) {
        historyStabilityJob?.cancel()
        historyStabilityJob = viewModelScope.launch {
            delay(AppConfig.HISTORY_STABLE_DELAY_MS)
            val uid = authRepository.currentUser.value?.uid ?: return@launch
            historyRepository.recordHistoryIfNotDuplicate(
                userId = uid,
                sourceText = sourceText,
                translatedText = translatedText,
                sourceLang = sourceLang,
                targetLang = targetLang
            )
        }
    }

    /**
     * REQ-39 & BR-08: Langsung catat ke riwayat saat pengguna menekan Salin, Suara, atau Bookmark.
     */
    fun notifyUserActionOnResult() {
        val state = _uiState.value
        val uid = authRepository.currentUser.value?.uid ?: return
        if (!state.hasFreshTranslation) return
        historyStabilityJob?.cancel()
        viewModelScope.launch {
            historyRepository.recordHistoryIfNotDuplicate(
                userId = uid,
                sourceText = state.translatedSourceText,
                translatedText = state.translatedText,
                sourceLang = state.sourceLang,
                targetLang = state.targetLang
            )
        }
    }

    fun toggleBookmarkCurrentResult(onFeedback: (Boolean) -> Unit) {
        val state = _uiState.value
        val uid = authRepository.currentUser.value?.uid ?: return
        if (!state.hasFreshTranslation) return
        val indo = state.indonesianPairText
        val tl = state.tagalogPairText
        if (indo.isBlank() || tl.isBlank()) return

        notifyUserActionOnResult()
        viewModelScope.launch {
            val saved = bookmarkRepository.toggleBookmark(
                userId = uid,
                indonesianText = indo,
                tagalogText = tl,
                origin = BookmarkEntity.ORIGIN_TRANSLATOR
            )
            onFeedback(saved)
        }
    }

    companion object {
        fun factory(
            authRepository: AuthRepository,
            translationRepository: TranslationRepository,
            historyRepository: HistoryRepository,
            bookmarkRepository: BookmarkRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return TranslatorViewModel(
                    authRepository,
                    translationRepository,
                    historyRepository,
                    bookmarkRepository
                ) as T
            }
        }
    }
}
