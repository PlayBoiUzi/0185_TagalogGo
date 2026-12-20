package com.example.tagaloggo

import android.app.Application
import com.example.tagaloggo.di.AppContainer
import com.example.tagaloggo.di.DefaultAppContainer

class TagalogGoApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)
    }
}
