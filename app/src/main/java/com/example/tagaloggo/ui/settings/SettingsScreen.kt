package com.example.tagaloggo.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.tagaloggo.BuildConfig
import com.example.tagaloggo.data.local.db.entity.UserProfileEntity
import com.example.tagaloggo.data.local.preferences.UserPreferences
import com.example.tagaloggo.ui.components.ConfirmActionDialog
import com.example.tagaloggo.ui.components.DuoCard
import com.example.tagaloggo.ui.components.DuoDangerButton
import com.example.tagaloggo.ui.components.DuoSecondaryButton
import com.example.tagaloggo.ui.theme.DuoCardinalRed
import com.example.tagaloggo.ui.theme.DuoGold
import com.example.tagaloggo.ui.theme.DuoGreen
import com.example.tagaloggo.ui.theme.DuoSkyBlue
import com.example.tagaloggo.ui.theme.ThemeMode
import com.example.tagaloggo.util.AppConfig
import java.util.Locale

private fun formatMegabytes(bytes: Long): String {
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(Locale.forLanguageTag("id-ID"), "%.2f MB", mb)
}

private data class ThemeOptionUi(
    val mode: ThemeMode,
    val label: String,
    val icon: ImageVector
)

private val THEME_OPTIONS = listOf(
    ThemeOptionUi(ThemeMode.SYSTEM, "Sistem", Icons.Rounded.BrightnessAuto),
    ThemeOptionUi(ThemeMode.LIGHT, "Terang", Icons.Rounded.LightMode),
    ThemeOptionUi(ThemeMode.DARK, "Gelap", Icons.Rounded.DarkMode)
)

/**
 * Halaman Pengaturan, Profil Akun, Tema Tampilan, Kecepatan Suara, Manajemen Cache 50 MB,
 * dan Tentang Aplikasi sesuai SRS SF-5, SF-14, & SF-15 (REQ-16..18, REQ-59..66).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    user: UserProfileEntity?,
    preferences: UserPreferences,
    audioCacheBytes: Long,
    onBackClick: () -> Unit,
    onThemeModeSelect: (ThemeMode) -> Unit,
    onTtsSpeedSelect: (Float) -> Unit,
    onClearAudioCache: () -> Unit,
    onClearAllHistory: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onConfirmLogout: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showClearCacheDialog by remember { mutableStateOf(false) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }

    val cacheRatio = (audioCacheBytes.toFloat() / AppConfig.MAX_AUDIO_CACHE_BYTES.toFloat())
        .coerceIn(0f, 1f)
    val animatedCacheRatio by animateFloatAsState(
        targetValue = cacheRatio,
        animationSpec = tween(420),
        label = "cacheRatioAnim"
    )
    val cacheColor by animateColorAsState(
        targetValue = when {
            cacheRatio >= 0.85f -> DuoCardinalRed
            cacheRatio >= 0.60f -> DuoGold
            else -> DuoGreen
        },
        animationSpec = tween(250),
        label = "cacheColorAnim"
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Pengaturan",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Kartu Identitas Profil Pengguna Aktif (REQ-62)
            DuoCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = DuoGreen.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val initials = (user?.displayName?.trim()?.takeIf { it.isNotEmpty() } ?: "TG")
                        .split(" ")
                        .take(2)
                        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
                        .joinToString("")
                        .ifEmpty { "U" }

                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(DuoGreen),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = initials,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user?.displayName ?: "Pengguna TagalogGO",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = user?.email ?: "-",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                DuoDangerButton(
                    text = "Keluar dari Akun",
                    onClick = { showLogoutDialog = true },
                    leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // 2. Pemilih Mode Tema Tampilan Visual 3 Kartu (REQ-59 & REQ-60)
            DuoCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = DuoSkyBlue
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Tema Tampilan",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    THEME_OPTIONS.forEach { option ->
                        val selected = preferences.themeMode == option.mode
                        val bgColor by animateColorAsState(
                            targetValue = if (selected) DuoGreen.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                            animationSpec = tween(220),
                            label = "themeBg_${option.label}"
                        )
                        val borderColor by animateColorAsState(
                            targetValue = if (selected) DuoGreen else MaterialTheme.colorScheme.outline,
                            animationSpec = tween(220),
                            label = "themeBorder_${option.label}"
                        )
                        val contentTint by animateColorAsState(
                            targetValue = if (selected) DuoGreen else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(220),
                            label = "themeTint_${option.label}"
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 76.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(bgColor)
                                .border(2.dp, borderColor, RoundedCornerShape(16.dp))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onThemeModeSelect(option.mode)
                                }
                                .padding(vertical = 12.dp, horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = option.icon,
                                contentDescription = option.label,
                                tint = contentTint,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                                ),
                                color = if (selected) DuoGreen else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // 3. Pemilih Kecepatan Pemutaran Suara 0,75x / 1,0x / 1,25x (REQ-61)
            DuoCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = DuoGold
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Kecepatan Pelafalan Suara",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Berlaku untuk ElevenLabs MP3 maupun Android TTS luring",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                val speedItems = listOf(
                    0.75f to "0,75x\nLambat",
                    1.0f to "1,0x\nNormal",
                    1.25f to "1,25x\nCepat"
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    speedItems.forEach { (speedValue, label) ->
                        val isSelected = preferences.ttsSpeed == speedValue
                        val bgColor by animateColorAsState(
                            targetValue = if (isSelected) DuoSkyBlue.copy(alpha = 0.16f)
                            else MaterialTheme.colorScheme.surfaceVariant,
                            animationSpec = tween(220),
                            label = "speedBg_$speedValue"
                        )
                        val borderColor by animateColorAsState(
                            targetValue = if (isSelected) DuoSkyBlue else MaterialTheme.colorScheme.outline,
                            animationSpec = tween(220),
                            label = "speedBorder_$speedValue"
                        )

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 58.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(bgColor)
                                .border(
                                    width = 2.dp,
                                    color = borderColor,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onTtsSpeedSelect(speedValue)
                                }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold
                                ),
                                color = if (isSelected) DuoSkyBlue else MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // 4. Manajemen Cache Audio MP3 50 MB & Hapus Semua Riwayat (REQ-63..65)
            DuoCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Storage,
                        contentDescription = null,
                        tint = cacheColor
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Penyimpanan & Data Lokal",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Cache Audio Pelafalan (MP3)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${formatMegabytes(audioCacheBytes)} / 50,00 MB",
                        style = MaterialTheme.typography.labelMedium,
                        color = cacheColor
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { animatedCacheRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = cacheColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                Spacer(modifier = Modifier.height(14.dp))

                DuoSecondaryButton(
                    text = "Hapus Cache Audio",
                    onClick = { showClearCacheDialog = true },
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(10.dp))

                TextButton(
                    onClick = { showClearHistoryDialog = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Hapus Semua Riwayat Terjemahan",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }

            // 5. Panduan Singkat & Tentang Aplikasi (REQ-66)
            DuoCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = onReplayOnboarding
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = DuoGold
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Lihat Ulang Panduan Awal",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Tampilkan kembali 3 slide pengenalan fitur TagalogGO",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            DuoCard(
                modifier = Modifier.fillMaxWidth(),
                onClick = { showAboutDialog = true }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = DuoSkyBlue
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Tentang Aplikasi TagalogGO",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Versi ${BuildConfig.VERSION_NAME} • Pengembang, Lisensi & Informasi AI",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }

    // Dialog Konfirmasi Keluar Akun (REQ-16..18)
    if (showLogoutDialog) {
        ConfirmActionDialog(
            title = "Keluar dari Akun?",
            message = "Sesi aktif pada perangkat ini akan diakhiri. Data riwayat terjemahan dan bookmark milik akunmu tetap tersimpan aman.",
            confirmLabel = "Keluar",
            onConfirm = {
                showLogoutDialog = false
                onConfirmLogout()
            },
            onDismiss = { showLogoutDialog = false }
        )
    }

    // Dialog Konfirmasi Hapus Cache Audio (REQ-63..64)
    if (showClearCacheDialog) {
        ConfirmActionDialog(
            title = "Hapus Cache Audio MP3?",
            message = "Seluruh berkas suara pelafalan yang tersimpan lokal (${formatMegabytes(audioCacheBytes)}) akan dihapus untuk melegakan ruang penyimpanan.",
            confirmLabel = "Hapus Cache",
            onConfirm = {
                showClearCacheDialog = false
                onClearAudioCache()
            },
            onDismiss = { showClearCacheDialog = false }
        )
    }

    // Dialog Konfirmasi Hapus Semua Riwayat (REQ-65)
    if (showClearHistoryDialog) {
        ConfirmActionDialog(
            title = "Hapus Semua Riwayat?",
            message = "Seluruh catatan riwayat terjemahan milik akun ini akan dihapus permanen.",
            confirmLabel = "Hapus Semua",
            onConfirm = {
                showClearHistoryDialog = false
                onClearAllHistory()
            },
            onDismiss = { showClearHistoryDialog = false }
        )
    }

    // Dialog Tentang Aplikasi, Identitas Pengembang, Lisensi & Pemberitahuan AI (REQ-66 & Safety 5.2)
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = {
                Text(
                    text = "TagalogGO v${BuildConfig.VERSION_NAME}",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Aplikasi penerjemahan kontekstual, Phrasebook luring, dan pelatihan pelafalan suara dua arah Bahasa Indonesia \u2194 Bahasa Tagalog.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    HorizontalDivider()
                    Text(
                        text = "Pengembang:\n${AppConfig.DEVELOPER_NAME} (${AppConfig.DEVELOPER_NIM})\nProgram Studi Teknologi Informasi",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                    )
                    HorizontalDivider()
                    Text(
                        text = "Pemberitahuan Teknologi AI:\nHasil terjemahan dihasilkan menggunakan Large Language Model (Google Gemini API) dan pelafalan suara daring disintesis menggunakan ElevenLabs Multilingual v2. Hasil AI dapat memiliki ketidakakuratan konteks dan tidak menggantikan penerjemah tersumpah maupun layanan darurat resmi.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider()
                    Text(
                        text = "Lisensi Pustaka Sumber Terbuka:\n• Android Jetpack Compose, Room, DataStore, Navigation & Media3 ExoPlayer (Apache License 2.0)\n• Square Retrofit 2 & OkHttp 4 (Apache License 2.0)\n• Kotlin Coroutines (Apache License 2.0)\n• Firebase Android SDK (Apache License 2.0)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { showAboutDialog = false },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Text("Tutup")
                }
            }
        )
    }
}
