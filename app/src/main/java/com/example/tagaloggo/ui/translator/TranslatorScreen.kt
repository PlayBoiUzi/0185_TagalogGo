package com.example.tagaloggo.ui.translator

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tagaloggo.data.audio.AudioPlaybackUiState
import com.example.tagaloggo.ui.components.DuoCard
import com.example.tagaloggo.ui.components.DuoPrimaryButton
import com.example.tagaloggo.ui.components.LanguageBadgePill
import com.example.tagaloggo.ui.components.SpeakIconButton
import com.example.tagaloggo.ui.theme.DuoCardinalRed
import com.example.tagaloggo.ui.theme.DuoGold
import com.example.tagaloggo.ui.theme.DuoGreen
import com.example.tagaloggo.ui.theme.DuoSkyBlue
import com.example.tagaloggo.ui.theme.DuoSkyBlueLip
import com.example.tagaloggo.util.AppConfig

private val SAMPLE_PROMPTS_ID = listOf(
    "Selamat pagi!",
    "Berapa harganya ini?",
    "Terima kasih banyak.",
    "Di mana rumah sakit terdekat?"
)

private val SAMPLE_PROMPTS_TL = listOf(
    "Magandang umaga po!",
    "Para po!",
    "Maraming salamat po.",
    "Magkano po ito?"
)

/**
 * Halaman Translator dua arah bergaya Duolingo sesuai SRS SF-6 & SF-7 (REQ-19..29).
 */
@Composable
fun TranslatorScreen(
    uiState: TranslatorUiState,
    isBookmarked: Boolean,
    playbackState: AudioPlaybackUiState,
    onInputChange: (String) -> Unit,
    onClearClick: () -> Unit,
    onSwapLanguages: () -> Unit,
    onRetryClick: () -> Unit,
    onToggleBookmark: () -> Unit,
    onSpeakText: (text: String, lang: String) -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var swapCount by remember { mutableIntStateOf(0) }
    val swapRotation by animateFloatAsState(
        targetValue = swapCount * 180f,
        label = "swapRotation"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        // 1. Baris Pemilih Arah Bahasa + Tombol Tukar Arah (REQ-27..29)
        DuoCard(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LanguageBadgePill(
                    langCode = uiState.sourceLang,
                    highlighted = true,
                    modifier = Modifier.weight(1f)
                )

                Spacer(modifier = Modifier.width(10.dp))

                IconButton(
                    onClick = {
                        swapCount += 1
                        onSwapLanguages()
                    },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(CircleShape)
                        .background(DuoSkyBlue)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SwapHoriz,
                        contentDescription = "Tukar Arah Bahasa",
                        tint = Color.White,
                        modifier = Modifier.rotate(swapRotation)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                LanguageBadgePill(
                    langCode = uiState.targetLang,
                    highlighted = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Pintasan contoh frasa cepat ketika kolom input masih kosong
        if (uiState.inputText.isEmpty()) {
            val quickChips = if (uiState.sourceLang == AppConfig.LANG_INDONESIAN) {
                SAMPLE_PROMPTS_ID
            } else {
                SAMPLE_PROMPTS_TL
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                quickChips.forEach { sample ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.surface)
                            .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                            .clickable { onInputChange(sample) }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = sample,
                            style = MaterialTheme.typography.labelMedium,
                            color = DuoSkyBlue
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        // 2. Kartu Input Teks Multibaris (Maks. 500 karakter - REQ-19, BR-05)
        DuoCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = if (uiState.inputText.isNotEmpty()) DuoGreen.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline,
            contentPadding = PaddingValues(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val sourceTitle = if (uiState.sourceLang == AppConfig.LANG_INDONESIAN) {
                    "\uD83C\uDDEE\uD83C\uDDE9 Teks Bahasa Indonesia"
                } else {
                    "\uD83C\uDDF5\uD83C\uDDED Teks Bahasa Tagalog"
                }
                Text(
                    text = sourceTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (uiState.inputText.isNotEmpty()) {
                    IconButton(
                        onClick = onClearClick,
                        modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Hapus teks masukan",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            TextField(
                value = uiState.inputText,
                onValueChange = onInputChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 128.dp),
                placeholder = {
                    val hint = if (uiState.sourceLang == AppConfig.LANG_INDONESIAN) {
                        "Ketik kalimat Bahasa Indonesia di sini..."
                    } else {
                        "Mag-type ng pangungusap sa Tagalog dito..."
                    }
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                    )
                },
                textStyle = MaterialTheme.typography.titleMedium,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                )
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (uiState.inputText.isNotBlank()) {
                    SpeakIconButton(
                        text = uiState.inputText,
                        langCode = uiState.sourceLang,
                        playbackState = playbackState,
                        onToggleSpeak = { onSpeakText(uiState.inputText, uiState.sourceLang) },
                        tint = DuoGreen
                    )
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                // Indikator jumlah karakter (REQ-19)
                val charCount = uiState.inputText.length
                val counterColor = when {
                    charCount >= AppConfig.MAX_INPUT_CHARS -> DuoCardinalRed
                    charCount >= 450 -> DuoGold
                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                }
                Text(
                    text = "$charCount / ${AppConfig.MAX_INPUT_CHARS}",
                    style = MaterialTheme.typography.labelMedium,
                    color = counterColor
                )
            }
        }

        // Indikator loading selama menunggu respons (REQ-24)
        AnimatedVisibility(
            visible = uiState.isTranslating,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(10.dp))
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = DuoSkyBlue,
                    trackColor = DuoSkyBlue.copy(alpha = 0.2f)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 3. Kartu Error dilengkapi Tombol Coba Lagi (REQ-26)
        if (uiState.errorMessage != null) {
            DuoCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                borderColor = DuoCardinalRed.copy(alpha = 0.5f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = uiState.errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                DuoPrimaryButton(
                    text = "Coba Lagi",
                    onClick = onRetryClick,
                    leadingIcon = Icons.Rounded.Refresh,
                    containerColor = DuoSkyBlue,
                    lipColor = DuoSkyBlueLip,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 4. Kartu Output Hasil Terjemahan (REQ-24, REQ-25, REQ-30, REQ-46..48)
        if (uiState.translatedText.isNotBlank()) {
            DuoCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surface,
                borderColor = DuoSkyBlue.copy(alpha = 0.75f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val targetTitle = if (uiState.targetLang == AppConfig.LANG_TAGALOG) {
                        "\uD83C\uDDF5\uD83C\uDDED Hasil Bahasa Tagalog"
                    } else {
                        "\uD83C\uDDEE\uD83C\uDDE9 Hasil Bahasa Indonesia"
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = DuoSkyBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = targetTitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = DuoSkyBlue
                        )
                    }

                    if (uiState.isTranslating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = DuoSkyBlue,
                            strokeWidth = 2.dp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = uiState.translatedText,
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(18.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Tombol Suara Hasil Terjemahan (REQ-30)
                    SpeakIconButton(
                        text = uiState.translatedText,
                        langCode = uiState.targetLang,
                        playbackState = playbackState,
                        onToggleSpeak = {
                            onSpeakText(uiState.translatedText, uiState.targetLang)
                        }
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Tombol Salin ke Clipboard (REQ-25)
                    IconButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(uiState.translatedText))
                            onShowSnackbar("Hasil terjemahan disalin ke Clipboard")
                        },
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Salin teks terjemahan",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    // Tombol Bookmark Favorit (REQ-46..48)
                    IconButton(
                        onClick = onToggleBookmark,
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(CircleShape)
                            .background(
                                if (isBookmarked) DuoGold.copy(alpha = 0.20f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    ) {
                        Icon(
                            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = if (isBookmarked) "Hapus dari Bookmark" else "Simpan ke Bookmark",
                            tint = if (isBookmarked) DuoGold else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        } else if (!uiState.isTranslating && uiState.errorMessage == null) {
            // Kartu tip ramah bergaya maskot Duolingo saat layar siap digunakan
            DuoCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Text(
                    text = "\uD83D\uDCA1 Tips Percakapan Tagalog",
                    style = MaterialTheme.typography.titleSmall,
                    color = DuoGreen
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tambahkan kata 'po' atau 'opo' saat berbicara dengan orang yang lebih tua atau baru dikenal di Filipina sebagai tanda hormat.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}
