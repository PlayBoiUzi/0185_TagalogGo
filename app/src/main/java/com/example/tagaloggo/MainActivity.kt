package com.example.tagaloggo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.tagaloggo.data.local.preferences.UserPreferences
import com.example.tagaloggo.ui.navigation.TagalogGoAppShell
import com.example.tagaloggo.ui.theme.TagalogGoTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val appContainer = (application as TagalogGoApp).container

        setContent {
            val prefs by appContainer.preferencesDataStore.preferencesFlow
                .collectAsStateWithLifecycle(initialValue = UserPreferences())

            TagalogGoTheme(themeMode = prefs.themeMode) {
                TagalogGoAppShell(
                    container = appContainer,
                    preferences = prefs
                )
            }
        }
    }

    override fun onStop() {
        super.onStop()
        (application as TagalogGoApp).container.pronunciationPlayer.stopPlayback()
    }
}
