package com.example.tagaloggo.ui.bookmark

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.tagaloggo.data.local.db.entity.BookmarkEntity
import com.example.tagaloggo.data.repository.AuthRepository
import com.example.tagaloggo.data.repository.BookmarkRepository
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
 * ViewModel tab Bookmark Frasa Favorit sesuai SRS SF-11 (REQ-46..51, BR-07, BR-11).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class BookmarkViewModel(
    private val authRepository: AuthRepository,
    private val bookmarkRepository: BookmarkRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val bookmarks: StateFlow<List<BookmarkEntity>> = combine(
        authRepository.currentUser,
        _searchQuery
    ) { user, query ->
        user?.uid to query
    }.flatMapLatest { (uid, query) ->
        if (uid.isNullOrBlank()) {
            flowOf(emptyList())
        } else {
            bookmarkRepository.observeBookmarks(uid, query)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun deleteBookmark(item: BookmarkEntity, onDeleted: () -> Unit) {
        val uid = authRepository.currentUser.value?.uid ?: return
        viewModelScope.launch {
            bookmarkRepository.deleteById(item.id, uid)
            onDeleted()
        }
    }

    companion object {
        fun factory(
            authRepository: AuthRepository,
            bookmarkRepository: BookmarkRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return BookmarkViewModel(authRepository, bookmarkRepository) as T
            }
        }
    }
}
