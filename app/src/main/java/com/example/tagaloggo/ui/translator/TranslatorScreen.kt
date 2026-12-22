package com.example.tagaloggo.ui.translator

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lightbulb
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tagaloggo.data.audio.AudioPlaybackUiState
import com.example.tagaloggo.ui.components.AnimatedBookmarkButton
import com.example.tagaloggo.ui.components.AnimatedCopyButton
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

private data class CulturalTip(
    val title: String,
    val body: String,
    val tryIndo: String,
    val tryTagalog: String
)

private val CULTURAL_TIPS = listOf(
    CulturalTip(
        title = "Kesopanan 'po' dan 'opo'",
        body = "Tambahkan kata 'po' saat berbicara dengan orang yang lebih tua atau baru dikenal di Filipina sebagai bentuk penghormatan.",
        tryIndo = "Selamat pagi, apa kabar?",
        tryTagalog = "Magandang umaga po, kumusta po kayo?"
    ),
    CulturalTip(
        title = "Naik Jeepney? Ucapkan 'Para po!'",
        body = "Saat ingin turun dari jeepney atau transportasi umum di Filipina, katakan 'Para po!' dengan suara jelas kepada pengemudi.",
        tryIndo = "Berhenti di sini, Pak!",
        tryTagalog = "Para po!"
    ),
    CulturalTip(
        title = "Sapaan Ramah 'Kumusta'",
        body = "Kata 'Kumusta' berasal dari bahasa Spanyol '¿Cómo está?' dan sangat akrab dipakai untuk menyapa teman maupun rekan baru.",
        tryIndo = "Halo, apa kabar hari ini?",
        tryTagalog = "Kumusta po kayo ngayon?"
    ),
    CulturalTip(
        title = "Membalas Terima Kasih",
        body = "Jika seseorang berkata 'Salamat po', balaslah dengan hangat menggunakan 'Walang anuman po' (Sama-sama).",
        tryIndo = "Sama-sama, senang bisa membantu.",
        tryTagalog = "Walang anuman po."
    )
)

/**
 * Halaman Translator dua arah bergaya Duolingo dengan animasi interaktif
 * sesuai SRS SF-6 & SF-7 (REQ-19..29).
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
    val haptic = LocalHapticFeedback.current
    var swapCount by remember { mutableIntStateOf(0) }
    var tipIndex by rememberSaveable { mutableIntStateOf(0) }

    val swapRotation by animateFloatAsState(
        targetValue = swapCount * 180f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "swapRotation"
    )

    val charCount = uiState.inputText.length
    val charRatio = (charCount.toFloat() / AppConfig.MAX_INPUT_CHARS.toFloat()).coerceIn(0f, 1f)
    val animatedCharRatio by animateFloatAsState(
        targetValue = charRatio,
        animationSpec = tween(220),
        label = "charRatio"
    )
    val counterColor by animateColorAsState(
        targetValue = when {
            charCount >= AppConfig.MAX_INPUT_CHARS -> DuoCardinalRed
            charCount >= 450 -> DuoGold
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = tween(200),
        label = "counterColor"
    )
    val inputBorderColor = when {
        charCount >= AppConfig.MAX_INPUT_CHARS -> DuoCardinalRed.copy(alpha = 0.8f)
        uiState.inputText.isNotEmpty() -> DuoGreen.copy(alpha = 0.72f)
        else -> MaterialTheme.colorScheme.outline
    }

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
                AnimatedContent(
                    targetState = uiState.sourceLang,
                    transitionSpec = {
                        (fadeIn(tween(200)) + slideInHorizontally { -it / 4 }) togetherWith
                            (fadeOut(tween(150)) + slideOutHorizontally { it / 4 })
                    },
                    modifier = Modifier.weight(1f),
                    label = "sourceLangBadge"
                ) { lang ->
                    LanguageBadgePill(
                        langCode = lang,
                        highlighted = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                IconButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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

                AnimatedContent(
                    targetState = uiState.targetLang,
                    transitionSpec = {
                        (fadeIn(tween(200)) + slideInHorizontally { it / 4 }) togetherWith
                            (fadeOut(tween(150)) + slideOutHorizontally { -it / 4 })
                    },
                    modifier = Modifier.weight(1f),
                    label = "targetLangBadge"
                ) { lang ->
                    LanguageBadgePill(
                        langCode = lang,
                        highlighted = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Pintasan contoh frasa cepat ketika kolom input masih kosong
        AnimatedVisibility(
            visible = uiState.inputText.isEmpty(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            val quickChips = if (uiState.sourceLang == AppConfig.LANG_INDONESIAN) {
                SAMPLE_PROMPTS_ID
            } else {
                SAMPLE_PROMPTS_TL
            }
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickChips.forEach { sample ->
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surface)
                                .border(1.5.dp, DuoSkyBlue.copy(alpha = 0.45f), RoundedCornerShape(50))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onInputChange(sample)
                                }
                                .padding(horizontal = 13.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = DuoSkyBlue,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = sample,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // 2. Kartu Input Teks Multibaris (Maks. 500 karakter - REQ-19, BR-05)
        DuoCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = inputBorderColor,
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

                AnimatedVisibility(
                    visible = uiState.inputText.isNotEmpty(),
                    enter = fadeIn() + scaleIn(initialScale = 0.8f),
                    exit = fadeOut() + scaleOut(targetScale = 0.8f)
                ) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onClearClick()
                        },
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
                    .defaultMinSize(minHeight = 124.dp),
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

            // Progress bar karakter tipis saat mengetik
            AnimatedVisibility(visible = charCount > 0) {
                LinearProgressIndicator(
                    progress = { animatedCharRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(50)),
                    color = if (charCount >= AppConfig.MAX_INPUT_CHARS) DuoCardinalRed
                    else if (charCount >= 450) DuoGold
                    else DuoGreen,
                    trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                )
            }
            if (charCount == 0) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            }
            Spacer(modifier = Modifier.height(6.dp))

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
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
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

        // Skeleton Shimmer ketika hasil pertama sedang dimuat
        AnimatedVisibility(
            visible = uiState.isTranslating && uiState.translatedText.isBlank(),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            TranslatingSkeletonCard(targetLang = uiState.targetLang)
        }

        // 3. Kartu Error dilengkapi Tombol Coba Lagi (REQ-26)
        AnimatedVisibility(
            visible = uiState.errorMessage != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            DuoCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                borderColor = DuoCardinalRed.copy(alpha = 0.55f)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = uiState.errorMessage.orEmpty(),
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
        AnimatedVisibility(
            visible = uiState.translatedText.isNotBlank(),
            enter = fadeIn(tween(240)) + expandVertically() + scaleIn(initialScale = 0.97f),
            exit = fadeOut(tween(180)) + shrinkVertically()
        ) {
            DuoCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surface,
                borderColor = DuoSkyBlue.copy(alpha = 0.78f)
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

                AnimatedContent(
                    targetState = uiState.translatedText,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
                    label = "translatedTextMorph"
                ) { resultText ->
                    Text(
                        text = resultText,
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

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

                    // Tombol Salin ke Clipboard beranimasi centang (REQ-25)
                    AnimatedCopyButton(
                        contentDescription = "Salin teks terjemahan",
                        showCircleContainer = true,
                        onCopy = {
                            clipboardManager.setText(AnnotatedString(uiState.translatedText))
                            onShowSnackbar("Hasil terjemahan disalin ke Clipboard")
                        }
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Tombol Bookmark Favorit beranimasi pantul (REQ-46..48)
                    AnimatedBookmarkButton(
                        isBookmarked = isBookmarked,
                        showCircleContainer = true,
                        onToggle = {
                            if (uiState.hasFreshTranslation) {
                                onToggleBookmark()
                            }
                        }
                    )
                }
            }
        }

        // 5. Kartu Tips Budaya Tagalog Interaktif saat layar siap digunakan
        AnimatedVisibility(
            visible = uiState.translatedText.isBlank() && !uiState.isTranslating && uiState.errorMessage == null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            val tip = CULTURAL_TIPS[tipIndex % CULTURAL_TIPS.size]
            DuoCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Lightbulb,
                            contentDescription = null,
                            tint = DuoGold,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Tips Budaya Tagalog",
                            style = MaterialTheme.typography.titleSmall,
                            color = DuoGreen
                        )
                    }
                    TextButton(
                        onClick = { tipIndex = (tipIndex + 1) % CULTURAL_TIPS.size },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = "Tips Lain",
                            style = MaterialTheme.typography.labelMedium,
                            color = DuoSkyBlue
                        )
                    }
                }

                AnimatedContent(
                    targetState = tip,
                    transitionSpec = {
                        (fadeIn(tween(220)) + slideInHorizontally { it / 6 }) togetherWith
                            (fadeOut(tween(150)) + slideOutHorizontally { -it / 6 })
                    },
                    label = "culturalTipSwitch"
                ) { currentTip ->
                    Column {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentTip.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = currentTip.body,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        val sampleToTry = if (uiState.sourceLang == AppConfig.LANG_INDONESIAN) {
                            currentTip.tryIndo
                        } else {
                            currentTip.tryTagalog
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(DuoGreen.copy(alpha = 0.14f))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onInputChange(sampleToTry)
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "Coba: \"$sampleToTry\"",
                                style = MaterialTheme.typography.labelMedium,
                                color = DuoGreen
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun TranslatingSkeletonCard(targetLang: String) {
    val shimmerTransition = rememberInfiniteTransition(label = "translatorShimmer")
    val shimmerAlpha by shimmerTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "shimmerAlpha"
    )
    val label = if (targetLang == AppConfig.LANG_TAGALOG) {
        "Menerjemahkan ke Bahasa Tagalog..."
    } else {
        "Menerjemahkan ke Bahasa Indonesia..."
    }

    DuoCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp),
        borderColor = DuoSkyBlue.copy(alpha = 0.4f)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = DuoSkyBlue,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = DuoSkyBlue
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .height(22.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = shimmerAlpha))
        )
        Spacer(modifier = Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth(0.56f)
                .height(18.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = shimmerAlpha))
        )
    }
}
