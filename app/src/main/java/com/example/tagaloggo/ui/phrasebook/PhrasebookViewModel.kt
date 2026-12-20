package com.example.tagaloggo.ui.phrasebook

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.tagaloggo.data.local.db.dao.CategoryWithCount
import com.example.tagaloggo.data.local.db.entity.BookmarkEntity
import com.example.tagaloggo.data.local.db.entity.PhraseEntity
import com.example.tagaloggo.data.repository.AuthRepository
import com.example.tagaloggo.data.repository.BookmarkRepository
import com.example.tagaloggo.data.repository.PhrasebookRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel modul Phrasebook luring 6 kategori beserta akses cepat kategori Darurat
 * dan pencarian lintas kategori sesuai SRS SF-12 & SF-13 (REQ-52..58, BR-12..13).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PhrasebookViewModel(
    private val authRepository: AuthRepository,
    private val phrasebookRepository: PhrasebookRepository,
    private val bookmarkRepository: BookmarkRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategory = MutableStateFlow<CategoryWithCount?>(null)
    val selectedCategory: StateFlow<CategoryWithCount?> = _selectedCategory.asStateFlow()

    init {
        viewModelScope.launch {
            phrasebookRepository.ensureInitialized()
        }
    }

    val categories: StateFlow<List<CategoryWithCount>> =
        phrasebookRepository.observeCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val categoryPhrases: StateFlow<List<PhraseEntity>> =
        _selectedCategory.flatMapLatest { category ->
            if (category == null) {
                flowOf(emptyList())
            } else {
                phrasebookRepository.observePhrasesByCategory(category.id)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val searchResults: StateFlow<List<PhraseEntity>> =
        _searchQuery.flatMapLatest { query ->
            if (query.isBlank()) {
                flowOf(emptyList())
            } else {
                phrasebookRepository.searchPhrases(query)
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

    fun selectCategory(category: CategoryWithCount?) {
        _selectedCategory.value = category
    }

    fun toggleBookmarkPhrase(phrase: PhraseEntity, onFeedback: (Boolean) -> Unit) {
        val uid = authRepository.currentUser.value?.uid ?: return
        viewModelScope.launch {
            val saved = bookmarkRepository.toggleBookmark(
                userId = uid,
                indonesianText = phrase.indonesianText,
                tagalogText = phrase.tagalogText,
                origin = BookmarkEntity.ORIGIN_PHRASEBOOK,
                phraseId = phrase.id
            )
            onFeedback(saved)
        }
    }

    companion object {
        fun factory(
            authRepository: AuthRepository,
            phrasebookRepository: PhrasebookRepository,
            bookmarkRepository: BookmarkRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return PhrasebookViewModel(
                    authRepository,
                    phrasebookRepository,
                    bookmarkRepository
                ) as T
            }
        }
    }
}
