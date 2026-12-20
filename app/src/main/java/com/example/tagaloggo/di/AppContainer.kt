package com.example.tagaloggo.di

import android.content.Context
import com.example.tagaloggo.data.local.db.TagalogGoDatabase
import com.example.tagaloggo.data.local.preferences.UserPreferencesDataStore
import com.example.tagaloggo.data.local.session.EncryptedSessionManager

/**
 * Kontainer Dependency Injection manual untuk menyediakan instance tunggal (singleton)
 * lapisan data lokal, preferensi, dan sesi sesuai arsitektur MVVM.
 */
interface AppContainer {
    val appContext: Context
    val database: TagalogGoDatabase
    val preferencesDataStore: UserPreferencesDataStore
    val sessionManager: EncryptedSessionManager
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
}
