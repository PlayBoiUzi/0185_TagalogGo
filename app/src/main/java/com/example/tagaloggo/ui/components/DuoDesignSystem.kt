package com.example.tagaloggo.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tagaloggo.data.audio.AudioPlaybackUiState
import com.example.tagaloggo.ui.theme.DuoCardinalRed
import com.example.tagaloggo.ui.theme.DuoCardinalRedLip
import com.example.tagaloggo.ui.theme.DuoGold
import com.example.tagaloggo.ui.theme.DuoGreen
import com.example.tagaloggo.ui.theme.DuoGreenLip
import com.example.tagaloggo.ui.theme.DuoSkyBlue
import com.example.tagaloggo.ui.theme.DuoSkyBlueLip
import com.example.tagaloggo.util.AppConfig
import com.example.tagaloggo.util.HashUtils
import kotlinx.coroutines.delay

/**
 * Tombol utama bergaya tactile 3D Duolingo dengan animasi tekan fisik (bottom-lip compression)
 * serta umpan balik getar halus (haptic feedback).
 */
@Composable
fun DuoPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isLoading: Boolean = false,
    containerColor: Color = DuoGreen,
    lipColor: Color = DuoGreenLip,
    contentColor: Color = Color.White,
    leadingIcon: ImageVector? = null
) {
    val shape = RoundedCornerShape(16.dp)
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val interactive = enabled && !isLoading

    val effectiveContainer by animateColorAsState(
        targetValue = if (enabled) containerColor else MaterialTheme.colorScheme.surfaceVariant,
        animationSpec = tween(180),
        label = "primaryBtnBg"
    )
    val effectiveLip by animateColorAsState(
        targetValue = if (enabled) lipColor else MaterialTheme.colorScheme.outline,
        animationSpec = tween(180),
        label = "primaryBtnLip"
    )
    val effectiveContent by animateColorAsState(
        targetValue = if (enabled) contentColor else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(180),
        label = "primaryBtnContent"
    )

    val pressOffsetY by animateDpAsState(
        targetValue = if (isPressed && interactive) 3.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "primaryBtnOffset"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 54.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = interactive,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        // Lapisan bibir bawah 3D (lip)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 50.dp)
                .offset(y = 4.dp)
                .clip(shape)
                .background(effectiveLip)
        )

        // Permukaan tombol yang ikut tertekan ke bawah saat disentuh
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 50.dp)
                .offset(y = pressOffsetY)
                .clip(shape)
                .background(effectiveContainer)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(22.dp),
                    color = effectiveContent,
                    strokeWidth = 2.5.dp
                )
                Spacer(modifier = Modifier.width(10.dp))
            } else if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = effectiveContent,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = effectiveContent
            )
        }
    }
}

/**
 * Tombol sekunder bergaris tepi tebal (outlined tactile button) ala Duolingo dengan efek tekan 3D.
 */
@Composable
fun DuoSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentColor: Color = DuoSkyBlue,
    leadingIcon: ImageVector? = null
) {
    val shape = RoundedCornerShape(16.dp)
    val borderColor = MaterialTheme.colorScheme.outline
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val pressOffsetY by animateDpAsState(
        targetValue = if (isPressed && enabled) 2.5.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "secondaryBtnOffset"
    )

    Box(
        modifier = modifier
            .defaultMinSize(minHeight = 52.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 49.dp)
                .offset(y = 3.dp)
                .clip(shape)
                .background(borderColor)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 49.dp)
                .offset(y = pressOffsetY)
                .clip(shape)
                .background(MaterialTheme.colorScheme.surface)
                .border(2.dp, borderColor, shape)
                .padding(horizontal = 18.dp, vertical = 11.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                color = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Kartu permukaan bergaya Duolingo dengan sudut membulat 20dp, animasi warna garis tepi,
 * serta respons pegas halus saat kartu dapat diketuk.
 */
@Composable
fun DuoCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outline,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val animatedBorder by animateColorAsState(
        targetValue = borderColor,
        animationSpec = tween(220),
        label = "duoCardBorder"
    )
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.985f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "duoCardScale"
    )

    Surface(
        modifier = modifier
            .scale(pressScale)
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(shape)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                            onClick = onClick
                        )
                } else {
                    Modifier
                }
            ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(2.dp, animatedBorder)
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

/**
 * Lencana pil bahasa dengan ikon bendera (Indonesia / Tagalog).
 */
@Composable
fun LanguageBadgePill(
    langCode: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    val isTagalog = langCode == AppConfig.LANG_TAGALOG
    val flag = if (isTagalog) "\uD83C\uDDF5\uD83C\uDDED" else "\uD83C\uDDEE\uD83C\uDDE9"
    val label = if (isTagalog) "Tagalog" else "Indonesia"
    val targetBg = when {
        highlighted && isTagalog -> DuoSkyBlue.copy(alpha = 0.16f)
        highlighted -> DuoGreen.copy(alpha = 0.16f)
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val targetText = when {
        highlighted && isTagalog -> DuoSkyBlueLip
        highlighted -> DuoGreenLip
        else -> MaterialTheme.colorScheme.onSurface
    }
    val bgColor by animateColorAsState(targetValue = targetBg, animationSpec = tween(220), label = "langBg")
    val textColor by animateColorAsState(targetValue = targetText, animationSpec = tween(220), label = "langText")

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bgColor)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Text(text = flag, style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = textColor
        )
    }
}

/**
 * Tombol pelafalan suara 48x48dp dengan animasi gelombang denyut (pulse ring) saat audio aktif,
 * transisi ikon mulus, serta toggle hentikan suara (REQ-30, REQ-35).
 */
@Composable
fun SpeakIconButton(
    text: String,
    langCode: String,
    playbackState: AudioPlaybackUiState,
    onToggleSpeak: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = DuoSkyBlue
) {
    val haptic = LocalHapticFeedback.current
    val key = HashUtils.audioCacheKey(langCode, text.trim())
    val isPlaying = playbackState.activePlaybackKey == key
    val isLoading = playbackState.loadingPlaybackKey == key
    val langLabel = if (langCode == AppConfig.LANG_TAGALOG) "Tagalog" else "Indonesia"
    val description = if (isPlaying) {
        "Hentikan pelafalan suara $langLabel"
    } else {
        "Putar pelafalan suara $langLabel"
    }

    val pulseTransition = rememberInfiniteTransition(label = "speakPulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speakPulseScale"
    )
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.34f,
        targetValue = 0.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "speakPulseAlpha"
    )

    val containerBg by animateColorAsState(
        targetValue = when {
            isPlaying -> DuoCardinalRed.copy(alpha = 0.16f)
            isLoading -> tint.copy(alpha = 0.16f)
            else -> tint.copy(alpha = 0.11f)
        },
        animationSpec = tween(200),
        label = "speakBg"
    )

    Box(
        modifier = modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
        contentAlignment = Alignment.Center
    ) {
        if (isPlaying) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .scale(pulseScale)
                    .clip(CircleShape)
                    .background(DuoCardinalRed.copy(alpha = pulseAlpha))
            )
        }

        IconButton(
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onToggleSpeak()
            },
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clip(CircleShape)
                .background(containerBg)
                .semantics { contentDescription = description }
        ) {
            AnimatedContent(
                targetState = when {
                    isLoading -> "loading"
                    isPlaying -> "playing"
                    else -> "idle"
                },
                transitionSpec = {
                    (fadeIn(tween(150)) + scaleIn(initialScale = 0.8f)) togetherWith
                        (fadeOut(tween(120)) + scaleOut(targetScale = 0.8f))
                },
                label = "speakIconMorph"
            ) { mode ->
                when (mode) {
                    "loading" -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = tint,
                            strokeWidth = 2.4.dp
                        )
                    }
                    "playing" -> {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = description,
                            tint = DuoCardinalRed
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                            contentDescription = description,
                            tint = tint
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tombol Bookmark dengan animasi pantulan pegas (spring pop) dan umpan balik getar saat disimpan.
 */
@Composable
fun AnimatedBookmarkButton(
    isBookmarked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    showCircleContainer: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    var popTrigger by remember { mutableStateOf(false) }

    LaunchedEffect(isBookmarked) {
        if (isBookmarked) {
            popTrigger = true
            delay(180)
            popTrigger = false
        }
    }

    val iconScale by animateFloatAsState(
        targetValue = if (popTrigger) 1.30f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "bookmarkPopScale"
    )
    val iconTint by animateColorAsState(
        targetValue = if (isBookmarked) DuoGold else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(200),
        label = "bookmarkTint"
    )
    val bgTint by animateColorAsState(
        targetValue = when {
            !showCircleContainer -> Color.Transparent
            isBookmarked -> DuoGold.copy(alpha = 0.20f)
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(200),
        label = "bookmarkBg"
    )

    IconButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onToggle()
        },
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .then(
                if (showCircleContainer) {
                    Modifier
                        .clip(CircleShape)
                        .background(bgTint)
                } else {
                    Modifier
                }
            )
    ) {
        Icon(
            imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
            contentDescription = if (isBookmarked) "Hapus dari Bookmark" else "Simpan ke Bookmark",
            tint = iconTint,
            modifier = Modifier.scale(iconScale)
        )
    }
}

/**
 * Tombol Salin ke Clipboard yang otomatis berubah sementara menjadi ikon centang hijau saat disalin.
 */
@Composable
fun AnimatedCopyButton(
    contentDescription: String,
    onCopy: () -> Unit,
    modifier: Modifier = Modifier,
    showCircleContainer: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    var copied by remember { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1_400)
            copied = false
        }
    }

    val bgColor by animateColorAsState(
        targetValue = when {
            !showCircleContainer -> Color.Transparent
            copied -> DuoGreen.copy(alpha = 0.18f)
            else -> MaterialTheme.colorScheme.surfaceVariant
        },
        animationSpec = tween(200),
        label = "copyBg"
    )

    IconButton(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            copied = true
            onCopy()
        },
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .then(
                if (showCircleContainer) {
                    Modifier
                        .clip(CircleShape)
                        .background(bgColor)
                } else {
                    Modifier
                }
            )
    ) {
        AnimatedContent(
            targetState = copied,
            transitionSpec = {
                (fadeIn(tween(150)) + scaleIn(initialScale = 0.75f)) togetherWith
                    (fadeOut(tween(120)) + scaleOut(targetScale = 0.75f))
            },
            label = "copyIconMorph"
        ) { isCopied ->
            if (isCopied) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Tersalin",
                    tint = DuoGreen
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = contentDescription,
                    tint = if (showCircleContainer) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

/**
 * Kolom pencarian membulat yang konsisten untuk Phrasebook, Riwayat, dan Bookmark.
 */
@Composable
fun DuoSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        placeholder = {
            Text(
                text = placeholder,
                style = MaterialTheme.typography.bodyMedium
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Cari",
                tint = DuoSkyBlue
            )
        },
        trailingIcon = {
            AnimatedVisibility(
                visible = query.isNotEmpty(),
                enter = fadeIn() + scaleIn(initialScale = 0.8f),
                exit = fadeOut() + scaleOut(targetScale = 0.8f)
            ) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Bersihkan kata kunci"
                    )
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = DuoSkyBlue,
            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface
        )
    )
}

@Composable
fun DuoDangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null
) {
    DuoPrimaryButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        containerColor = DuoCardinalRed,
        lipColor = DuoCardinalRedLip,
        contentColor = Color.White,
        leadingIcon = leadingIcon
    )
}
