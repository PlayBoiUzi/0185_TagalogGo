package com.example.tagaloggo.ui.navigation

import android.content.Intent
import android.provider.Settings
import android.speech.tts.TextToSpeech
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.tagaloggo.data.local.preferences.UserPreferences
import com.example.tagaloggo.di.AppContainer
import com.example.tagaloggo.ui.auth.AuthViewModel
import com.example.tagaloggo.ui.auth.LoginScreen
import com.example.tagaloggo.ui.auth.RegisterScreen
import com.example.tagaloggo.ui.bookmark.BookmarkScreen
import com.example.tagaloggo.ui.bookmark.BookmarkViewModel
import com.example.tagaloggo.ui.components.LoadingIndicatorView
import com.example.tagaloggo.ui.history.HistoryScreen
import com.example.tagaloggo.ui.history.HistoryViewModel
import com.example.tagaloggo.ui.onboarding.OnboardingScreen
import com.example.tagaloggo.ui.phrasebook.PhrasebookScreen
import com.example.tagaloggo.ui.phrasebook.PhrasebookViewModel
import com.example.tagaloggo.ui.settings.SettingsScreen
import com.example.tagaloggo.ui.settings.SettingsViewModel
import com.example.tagaloggo.ui.theme.DuoGold
import com.example.tagaloggo.ui.theme.DuoGreen
import com.example.tagaloggo.ui.translator.TranslatorScreen
import com.example.tagaloggo.ui.translator.TranslatorViewModel
import com.example.tagaloggo.util.AppConfig
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

object AppRoutes {
    const val TRANSLATOR = "translator"
    const val PHRASEBOOK = "phrasebook"
    const val HISTORY = "history"
    const val BOOKMARK = "bookmark"
    const val SETTINGS = "settings"
}

private data class MainTabItem(
    val route: String,
    val label: String,
    val topBarTitle: String,
    val icon: ImageVector
)

private val MAIN_TABS = listOf(
    MainTabItem(
        route = AppRoutes.TRANSLATOR,
        label = "Translator",
        topBarTitle = "TagalogGO",
        icon = Icons.Rounded.Translate
    ),
    MainTabItem(
        route = AppRoutes.PHRASEBOOK,
        label = "Phrasebook",
        topBarTitle = "Phrasebook",
        icon = Icons.AutoMirrored.Rounded.MenuBook
    ),
    MainTabItem(
        route = AppRoutes.HISTORY,
        label = "Riwayat",
        topBarTitle = "Riwayat Terjemahan",
        icon = Icons.Rounded.History
    ),
    MainTabItem(
        route = AppRoutes.BOOKMARK,
        label = "Bookmark",
        topBarTitle = "Bookmark Favorit",
        icon = Icons.Rounded.Bookmark
    )
)

private enum class RootDestination {
    SPLASH,
    AUTH_LOGIN,
    AUTH_REGISTER,
    ONBOARDING,
    MAIN
}

/**
 * Pengelola navigasi utama TagalogGO (Auth Guard, Onboarding, 4 Tab Utama, dan Pengaturan)
 * dengan transisi layar mulus sesuai SRS Bab 2.5, Bab 3, dan Bab 4.1.
 */
@Composable
fun TagalogGoAppShell(
    container: AppContainer,
    preferences: UserPreferences
) {
    val isInitializing by container.authRepository.isInitializing.collectAsStateWithLifecycle()
    val currentUser by container.authRepository.currentUser.collectAsStateWithLifecycle()

    val authViewModel: AuthViewModel = viewModel(
        factory = AuthViewModel.factory(
            authRepository = container.authRepository,
            preferencesDataStore = container.preferencesDataStore
        )
    )
    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
    var showRegisterScreen by rememberSaveable { mutableStateOf(false) }

    // Pastikan kembali ke halaman Login (bukan Register) setelah pengguna logout
    LaunchedEffect(currentUser?.uid) {
        if (currentUser != null) {
            showRegisterScreen = false
        }
    }

    val destination = when {
        isInitializing -> RootDestination.SPLASH
        currentUser == null && showRegisterScreen -> RootDestination.AUTH_REGISTER
        currentUser == null -> RootDestination.AUTH_LOGIN
        !preferences.onboardingDone -> RootDestination.ONBOARDING
        else -> RootDestination.MAIN
    }

    AnimatedContent(
        targetState = destination,
        transitionSpec = {
            when {
                initialState == RootDestination.AUTH_LOGIN && targetState == RootDestination.AUTH_REGISTER -> {
                    (fadeIn(tween(240)) + slideInHorizontally { it / 4 }) togetherWith
                        (fadeOut(tween(180)) + slideOutHorizontally { -it / 4 })
                }
                initialState == RootDestination.AUTH_REGISTER && targetState == RootDestination.AUTH_LOGIN -> {
                    (fadeIn(tween(240)) + slideInHorizontally { -it / 4 }) togetherWith
                        (fadeOut(tween(180)) + slideOutHorizontally { it / 4 })
                }
                else -> {
                    fadeIn(tween(260)) togetherWith fadeOut(tween(200))
                }
            }
        },
        label = "rootDestinationTransition"
    ) { target ->
        when (target) {
            RootDestination.SPLASH -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingIndicatorView(message = "Menyiapkan TagalogGO...")
                }
            }

            // BR-01 & REQ-08..09: Pengguna wajib login sebelum mengakses fitur utama
            RootDestination.AUTH_REGISTER -> {
                RegisterScreen(
                    uiState = authUiState,
                    onNameChange = authViewModel::onRegisterNameChange,
                    onEmailChange = authViewModel::onRegisterEmailChange,
                    onPasswordChange = authViewModel::onRegisterPasswordChange,
                    onConfirmPasswordChange = authViewModel::onRegisterConfirmPasswordChange,
                    onRegisterClick = authViewModel::submitRegister,
                    onBackToLogin = { showRegisterScreen = false }
                )
            }

            RootDestination.AUTH_LOGIN -> {
                LoginScreen(
                    uiState = authUiState,
                    onEmailChange = authViewModel::onLoginEmailChange,
                    onPasswordChange = authViewModel::onLoginPasswordChange,
                    onLoginClick = authViewModel::submitLogin,
                    onNavigateToRegister = { showRegisterScreen = true },
                    onOpenResetPassword = authViewModel::openResetPasswordSheet,
                    onDismissResetPassword = authViewModel::dismissResetPasswordSheet,
                    onResetEmailChange = authViewModel::onResetEmailChange,
                    onSubmitResetPassword = authViewModel::submitPasswordReset
                )
            }

            // REQ-01..03 & BR-04: Tampilkan 3 layar Onboarding saat pertama kali masuk di perangkat
            RootDestination.ONBOARDING -> {
                OnboardingScreen(
                    onFinishOnboarding = {
                        authViewModel.completeOnboarding {}
                    }
                )
            }

            RootDestination.MAIN -> {
                AuthenticatedMainScaffold(
                    userUid = currentUser?.uid.orEmpty(),
                    container = container,
                    preferences = preferences
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedMainScaffold(
    userUid: String,
    container: AppContainer,
    preferences: UserPreferences
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.TRANSLATOR

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var snackbarJob by remember { mutableStateOf<Job?>(null) }

    val playbackState by container.pronunciationPlayer.uiState.collectAsStateWithLifecycle()

    // REQ-35: Hentikan audio otomatis ketika pengguna berpindah keluar dari halaman aktif
    LaunchedEffect(currentRoute) {
        container.pronunciationPlayer.stopPlayback()
    }

    // REQ-38: Tampilkan pesan + tombol pintasan ke pengaturan TTS perangkat jika paket suara belum terpasang
    LaunchedEffect(playbackState.missingVoicePackLanguage) {
        val missingLang = playbackState.missingVoicePackLanguage ?: return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "Paket suara luring $missingLang belum terpasang.",
            actionLabel = "Pengaturan",
            duration = SnackbarDuration.Long
        )
        container.pronunciationPlayer.dismissMissingVoiceAlert()
        if (result == SnackbarResult.ActionPerformed) {
            val installIntent = Intent(TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA)
            val ttsSettingsIntent = Intent("com.android.settings.TTS_SETTINGS")
            try {
                context.startActivity(installIntent)
            } catch (_: Exception) {
                try {
                    context.startActivity(ttsSettingsIntent)
                } catch (_: Exception) {
                    context.startActivity(Intent(Settings.ACTION_SETTINGS))
                }
            }
        }
    }

    fun showQuickSnackbar(message: String) {
        snackbarJob?.cancel()
        snackbarJob = scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = message,
                duration = SnackbarDuration.Short
            )
        }
    }

    // BR-07: Isolasi state ViewModel per akun (userUid) agar data tidak bocor saat berganti akun
    val translatorViewModel: TranslatorViewModel = viewModel(
        key = "translator_$userUid",
        factory = TranslatorViewModel.factory(
            authRepository = container.authRepository,
            translationRepository = container.translationRepository,
            historyRepository = container.historyRepository,
            bookmarkRepository = container.bookmarkRepository
        )
    )
    val phrasebookViewModel: PhrasebookViewModel = viewModel(
        key = "phrasebook_$userUid",
        factory = PhrasebookViewModel.factory(
            authRepository = container.authRepository,
            phrasebookRepository = container.phrasebookRepository,
            bookmarkRepository = container.bookmarkRepository
        )
    )
    val historyViewModel: HistoryViewModel = viewModel(
        key = "history_$userUid",
        factory = HistoryViewModel.factory(
            authRepository = container.authRepository,
            historyRepository = container.historyRepository,
            bookmarkRepository = container.bookmarkRepository
        )
    )
    val bookmarkViewModel: BookmarkViewModel = viewModel(
        key = "bookmark_$userUid",
        factory = BookmarkViewModel.factory(
            authRepository = container.authRepository,
            bookmarkRepository = container.bookmarkRepository
        )
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        key = "settings_$userUid",
        factory = SettingsViewModel.factory(
            authRepository = container.authRepository,
            preferencesDataStore = container.preferencesDataStore,
            pronunciationPlayer = container.pronunciationPlayer,
            historyRepository = container.historyRepository
        )
    )

    val isSettingsRoute = currentRoute == AppRoutes.SETTINGS
    val activeTab = MAIN_TABS.firstOrNull { it.route == currentRoute } ?: MAIN_TABS.first()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            if (!isSettingsRoute) {
                Column {
                    TopAppBar(
                        title = {
                            AnimatedContent(
                                targetState = activeTab,
                                transitionSpec = {
                                    fadeIn(tween(200)) togetherWith fadeOut(tween(140))
                                },
                                label = "topBarTitleAnim"
                            ) { tab ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(DuoGreen.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = null,
                                            tint = DuoGreen,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = tab.topBarTitle,
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = if (tab.route == AppRoutes.TRANSLATOR) {
                                            DuoGreen
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                            }
                        },
                        actions = {
                            // REQ-36..37: Indikator visual saat audio beralih otomatis ke Android TTS luring
                            AnimatedVisibility(
                                visible = playbackState.usingOfflineFallback && playbackState.activePlaybackKey != null,
                                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                                exit = fadeOut() + scaleOut(targetScale = 0.85f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .padding(end = 4.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(DuoGold.copy(alpha = 0.18f))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.RecordVoiceOver,
                                        contentDescription = "Mode suara luring aktif",
                                        tint = DuoGold,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Suara Luring",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = DuoGold
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    navController.navigate(AppRoutes.SETTINGS) {
                                        launchSingleTop = true
                                    }
                                },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Buka Pengaturan",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                }
            }
        },
        bottomBar = {
            if (!isSettingsRoute) {
                Column {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 0.dp
                    ) {
                        MAIN_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(tab.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = DuoGreen,
                                    selectedTextColor = DuoGreen,
                                    indicatorColor = DuoGreen.copy(alpha = 0.16f),
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = AppRoutes.TRANSLATOR,
            enterTransition = { fadeIn(animationSpec = tween(200)) },
            exitTransition = { fadeOut(animationSpec = tween(160)) },
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(AppRoutes.TRANSLATOR) {
                val translatorState by translatorViewModel.uiState.collectAsStateWithLifecycle()
                val isBookmarked by translatorViewModel.isCurrentResultBookmarked.collectAsStateWithLifecycle()

                TranslatorScreen(
                    uiState = translatorState,
                    isBookmarked = isBookmarked,
                    playbackState = playbackState,
                    onInputChange = translatorViewModel::onInputTextChange,
                    onClearClick = {
                        container.pronunciationPlayer.stopPlayback()
                        translatorViewModel.clearInputAndOutput()
                    },
                    onSwapLanguages = {
                        container.pronunciationPlayer.stopPlayback()
                        translatorViewModel.swapLanguageDirection()
                    },
                    onRetryClick = translatorViewModel::retryTranslation,
                    onToggleBookmark = {
                        translatorViewModel.toggleBookmarkCurrentResult { saved ->
                            showQuickSnackbar(
                                if (saved) "Disimpan ke Bookmark Favorit"
                                else "Dihapus dari Bookmark Favorit"
                            )
                        }
                    },
                    onSpeakText = { text, lang ->
                        translatorViewModel.notifyUserActionOnResult()
                        container.pronunciationPlayer.toggleSpeak(text, lang)
                    },
                    onShowSnackbar = { msg ->
                        translatorViewModel.notifyUserActionOnResult()
                        showQuickSnackbar(msg)
                    }
                )
            }

            composable(AppRoutes.PHRASEBOOK) {
                val categories by phrasebookViewModel.categories.collectAsStateWithLifecycle()
                val selectedCategory by phrasebookViewModel.selectedCategory.collectAsStateWithLifecycle()
                val categoryPhrases by phrasebookViewModel.categoryPhrases.collectAsStateWithLifecycle()
                val searchQuery by phrasebookViewModel.searchQuery.collectAsStateWithLifecycle()
                val searchResults by phrasebookViewModel.searchResults.collectAsStateWithLifecycle()
                val bookmarkedKeys by phrasebookViewModel.bookmarkedKeys.collectAsStateWithLifecycle()

                PhrasebookScreen(
                    categories = categories,
                    selectedCategory = selectedCategory,
                    categoryPhrases = categoryPhrases,
                    searchQuery = searchQuery,
                    searchResults = searchResults,
                    bookmarkedKeys = bookmarkedKeys,
                    playbackState = playbackState,
                    onSearchQueryChange = phrasebookViewModel::onSearchQueryChange,
                    onSelectCategory = { cat ->
                        container.pronunciationPlayer.stopPlayback()
                        phrasebookViewModel.selectCategory(cat)
                    },
                    onToggleBookmark = { phrase ->
                        phrasebookViewModel.toggleBookmarkPhrase(phrase) { saved ->
                            showQuickSnackbar(
                                if (saved) "Frasa disimpan ke Bookmark"
                                else "Frasa dihapus dari Bookmark"
                            )
                        }
                    },
                    onSpeakPhrase = { text, lang ->
                        container.pronunciationPlayer.toggleSpeak(text, lang)
                    },
                    onShowSnackbar = ::showQuickSnackbar
                )
            }

            composable(AppRoutes.HISTORY) {
                val historyItems by historyViewModel.historyItems.collectAsStateWithLifecycle()
                val searchQuery by historyViewModel.searchQuery.collectAsStateWithLifecycle()
                val bookmarkedKeys by historyViewModel.bookmarkedKeys.collectAsStateWithLifecycle()

                HistoryScreen(
                    items = historyItems,
                    searchQuery = searchQuery,
                    bookmarkedKeys = bookmarkedKeys,
                    playbackState = playbackState,
                    onSearchQueryChange = historyViewModel::onSearchQueryChange,
                    onReopenInTranslator = { entry ->
                        container.pronunciationPlayer.stopPlayback()
                        translatorViewModel.loadFromHistory(
                            sourceText = entry.sourceText,
                            sourceLang = entry.sourceLang,
                            targetLang = entry.targetLang
                        )
                        navController.navigate(AppRoutes.TRANSLATOR) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onDeleteSingle = { entry ->
                        historyViewModel.deleteItem(entry) {
                            // REQ-44 & BR-10: Masa tenggang tombol Batalkan (undo) selama 4 detik
                            snackbarJob?.cancel()
                            snackbarJob = scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                val actionResult = withTimeoutOrNull(AppConfig.HISTORY_UNDO_DURATION_MS) {
                                    snackbarHostState.showSnackbar(
                                        message = "Item riwayat dihapus",
                                        actionLabel = "Batalkan",
                                        duration = SnackbarDuration.Indefinite
                                    )
                                }
                                if (actionResult == null) {
                                    snackbarHostState.currentSnackbarData?.dismiss()
                                } else if (actionResult == SnackbarResult.ActionPerformed) {
                                    historyViewModel.undoLastDelete()
                                }
                            }
                        }
                    },
                    onClearAll = {
                        historyViewModel.clearAllHistory {
                            showQuickSnackbar("Seluruh riwayat akun berhasil dihapus")
                        }
                    },
                    onToggleBookmark = { entry ->
                        historyViewModel.toggleBookmarkFromHistory(entry) { saved ->
                            showQuickSnackbar(
                                if (saved) "Disimpan ke Bookmark"
                                else "Dihapus dari Bookmark"
                            )
                        }
                    },
                    onSpeakText = { text, lang ->
                        container.pronunciationPlayer.toggleSpeak(text, lang)
                    }
                )
            }

            composable(AppRoutes.BOOKMARK) {
                val bookmarks by bookmarkViewModel.bookmarks.collectAsStateWithLifecycle()
                val searchQuery by bookmarkViewModel.searchQuery.collectAsStateWithLifecycle()

                BookmarkScreen(
                    bookmarks = bookmarks,
                    searchQuery = searchQuery,
                    playbackState = playbackState,
                    onSearchQueryChange = bookmarkViewModel::onSearchQueryChange,
                    onReopenInTranslator = { item ->
                        container.pronunciationPlayer.stopPlayback()
                        translatorViewModel.loadFromHistory(
                            sourceText = item.indonesianText,
                            sourceLang = AppConfig.LANG_INDONESIAN,
                            targetLang = AppConfig.LANG_TAGALOG
                        )
                        navController.navigate(AppRoutes.TRANSLATOR) {
                            popUpTo(navController.graph.findStartDestination().id) {
                                saveState = true
                            }
                            launchSingleTop = true
                            restoreState = true
                        }
                    },
                    onDeleteConfirm = { item ->
                        bookmarkViewModel.deleteBookmark(item) {
                            showQuickSnackbar("Bookmark dihapus")
                        }
                    },
                    onSpeakText = { text, lang ->
                        container.pronunciationPlayer.toggleSpeak(text, lang)
                    },
                    onShowSnackbar = ::showQuickSnackbar
                )
            }

            composable(
                route = AppRoutes.SETTINGS,
                enterTransition = { fadeIn(tween(220)) + slideInHorizontally { it / 4 } },
                exitTransition = { fadeOut(tween(180)) + slideOutHorizontally { it / 4 } }
            ) {
                val user by settingsViewModel.currentUser.collectAsStateWithLifecycle()
                val cacheBytes by settingsViewModel.audioCacheBytes.collectAsStateWithLifecycle()

                SettingsScreen(
                    user = user,
                    preferences = preferences,
                    audioCacheBytes = cacheBytes,
                    onBackClick = { navController.popBackStack() },
                    onThemeModeSelect = settingsViewModel::setThemeMode,
                    onTtsSpeedSelect = settingsViewModel::setTtsSpeed,
                    onClearAudioCache = {
                        settingsViewModel.clearAudioCache {
                            showQuickSnackbar("Cache audio MP3 berhasil dibersihkan")
                        }
                    },
                    onClearAllHistory = {
                        settingsViewModel.clearAllHistory {
                            showQuickSnackbar("Seluruh riwayat akun berhasil dihapus")
                        }
                    },
                    onReplayOnboarding = {
                        container.pronunciationPlayer.stopPlayback()
                        settingsViewModel.replayOnboarding()
                    },
                    onConfirmLogout = {
                        settingsViewModel.confirmLogout {}
                    }
                )
            }
        }
    }
}
