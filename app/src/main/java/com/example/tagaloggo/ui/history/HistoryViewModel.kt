package com.example.tagaloggo.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.tagaloggo.data.local.db.entity.BookmarkEntity
import com.example.tagaloggo.data.local.db.entity.TranslationHistoryEntity
import com.example.tagaloggo.data.repository.AuthRepository
import com.example.tagaloggo.data.repository.BookmarkRepository
import com.example.tagaloggo.data.repository.HistoryRepository
import com.example.tagaloggo.util.AppConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel tab Riwayat Terjemahan sesuai SRS SF-10 (REQ-39..45, BR-07..10):
 * - Daftar terurut terbaru ke terlama milik akun aktif (REQ-41)
 * - Pencarian kata kunci pada source_text dan translated_text (REQ-42)
 * - Hapus 1 item disertai pemulihan Batalkan (undo) 4 detik (REQ-44, BR-10)
 * - Hapus semua riwayat milik akun aktif dengan konfirmasi (REQ-45)
 */
@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModel(
    private val authRepository: AuthRepository,
    private val historyRepository: HistoryRepository,
    private val bookmarkRepository: BookmarkRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private var lastDeletedEntry: TranslationHistoryEntity? = null

    val historyItems: StateFlow<List<TranslationHistoryEntity>> = combine(
        authRepository.currentUser,
        _searchQuery
    ) { user, query ->
        user?.uid to query
    }.flatMapLatest { (uid, query) ->
        if (uid.isNullOrBlank()) {
            flowOf(emptyList())
        } else {
            historyRepository.observeHistory(uid, query)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val bookmarkedKeys: StateFlow<Set<String>> =
        authRepository.currentUser.flatMapLatest { user ->
            if (user == null) flowOf(emptySet())
            else bookmarkRepository.observeBookmarkedPairKeys(user.uid)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun deleteItem(entry: TranslationHistoryEntity, onDeleted: () -> Unit) {
        lastDeletedEntry = entry
        viewModelScope.launch {
            historyRepository.deleteSingle(entry)
            onDeleted()
        }
    }

    fun undoLastDelete() {
        val toRestore = lastDeletedEntry ?: return
        lastDeletedEntry = null
        viewModelScope.launch {
            historyRepository.restoreDeleted(toRestore)
        }
    }

    fun clearAllHistory(onCleared: () -> Unit) {
        val uid = authRepository.currentUser.value?.uid ?: return
        viewModelScope.launch {
            historyRepository.clearAllForUser(uid)
            onCleared()
        }
    }

    fun toggleBookmarkFromHistory(entry: TranslationHistoryEntity, onFeedback: (Boolean) -> Unit) {
        val uid = authRepository.currentUser.value?.uid ?: return
        val indoText = if (entry.sourceLang == AppConfig.LANG_INDONESIAN) entry.sourceText else entry.translatedText
        val tlText = if (entry.sourceLang == AppConfig.LANG_TAGALOG) entry.sourceText else entry.translatedText
        viewModelScope.launch {
            val saved = bookmarkRepository.toggleBookmark(
                userId = uid,
                indonesianText = indoText,
                tagalogText = tlText,
                origin = BookmarkEntity.ORIGIN_TRANSLATOR
            )
            onFeedback(saved)
        }
    }

    companion object {
        fun factory(
            authRepository: AuthRepository,
            historyRepository: HistoryRepository,
            bookmarkRepository: BookmarkRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HistoryViewModel(
                    authRepository,
                    historyRepository,
                    bookmarkRepository
                ) as T
            }
        }
    }
}
