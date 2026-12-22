package com.example.tagaloggo.di

import android.content.Context
import com.example.tagaloggo.data.audio.PronunciationPlayerManager
import com.example.tagaloggo.data.local.db.TagalogGoDatabase
import com.example.tagaloggo.data.local.preferences.UserPreferencesDataStore
import com.example.tagaloggo.data.local.session.EncryptedSessionManager
import com.example.tagaloggo.data.remote.NetworkClient
import com.example.tagaloggo.data.remote.TagalogGoApiService
import com.example.tagaloggo.data.repository.AuthRepository
import com.example.tagaloggo.data.repository.BookmarkRepository
import com.example.tagaloggo.data.repository.HistoryRepository
import com.example.tagaloggo.data.repository.PhrasebookRepository
import com.example.tagaloggo.data.repository.TranslationRepository

/**
 * Kontainer Dependency Injection manual untuk menyediakan instance tunggal (singleton)
 * lapisan data lokal, jaringan, pemutar audio TTS, dan repository sesuai arsitektur MVVM.
 */
interface AppContainer {
    val appContext: Context
    val database: TagalogGoDatabase
    val preferencesDataStore: UserPreferencesDataStore
    val sessionManager: EncryptedSessionManager
    val authRepository: AuthRepository
    val apiService: TagalogGoApiService
    val translationRepository: TranslationRepository
    val historyRepository: HistoryRepository
    val bookmarkRepository: BookmarkRepository
    val phrasebookRepository: PhrasebookRepository
    val pronunciationPlayer: PronunciationPlayerManager
}

class DefaultAppContainer(context: Context) : AppContainer {
    override val appContext: Context = context.applicationContext

    override val database: TagalogGoDatabase by lazy {
        TagalogGoDatabase.getInstance(appContext)
    }

    override val preferencesDataStore: UserPreferencesDataStore by lazy {
        UserPreferencesDataStore(appContext)
    }

    override val sessionManager: EncryptedSessionManager by lazy {
        EncryptedSessionManager(appContext)
    }

    override val authRepository: AuthRepository by lazy {
        AuthRepository(
            context = appContext,
            userProfileDao = database.userProfileDao(),
            sessionManager = sessionManager
        )
    }

    override val apiService: TagalogGoApiService by lazy {
        NetworkClient.createApiService(
            sessionManager = sessionManager,
            tokenRefreshHandler = { authRepository.refreshIdToken() },
            onSessionExpired = { authRepository.expireSession() }
        )
    }

    override val translationRepository: TranslationRepository by lazy {
        TranslationRepository(
            context = appContext,
            cacheDao = database.cacheDao(),
            apiService = apiService
        )
    }

    override val historyRepository: HistoryRepository by lazy {
        HistoryRepository(database.translationHistoryDao())
    }

    override val bookmarkRepository: BookmarkRepository by lazy {
        BookmarkRepository(database.bookmarkDao())
    }

    override val phrasebookRepository: PhrasebookRepository by lazy {
        PhrasebookRepository(appContext, database)
    }

    override val pronunciationPlayer: PronunciationPlayerManager by lazy {
        PronunciationPlayerManager(
            context = appContext,
            cacheDao = database.cacheDao(),
            apiService = apiService,
            preferencesDataStore = preferencesDataStore
        )
    }
}
