package com.example.tagaloggo.di

import android.content.Context

/**
 * Kontainer Dependency Injection manual untuk menyediakan instance tunggal (singleton)
 * lapisan data lokal, jaringan, dan repository sesuai arsitektur MVVM.
 */
interface AppContainer {
    val appContext: Context
}

class DefaultAppContainer(context: Context) : AppContainer {
    override val appContext: Context = context.applicationContext
}
