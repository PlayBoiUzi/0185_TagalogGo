package com.example.tagaloggo.ui.phrasebook

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DirectionsBus
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.WavingHand
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tagaloggo.data.audio.AudioPlaybackUiState
import com.example.tagaloggo.data.local.db.dao.CategoryWithCount
import com.example.tagaloggo.data.local.db.entity.PhraseEntity
import com.example.tagaloggo.data.repository.BookmarkRepository
import com.example.tagaloggo.ui.components.AnimatedBookmarkButton
import com.example.tagaloggo.ui.components.AnimatedCopyButton
import com.example.tagaloggo.ui.components.DuoCard
import com.example.tagaloggo.ui.components.DuoSearchField
import com.example.tagaloggo.ui.components.EmptyStateView
import com.example.tagaloggo.ui.components.SpeakIconButton
import com.example.tagaloggo.ui.theme.DuoCardinalRed
import com.example.tagaloggo.ui.theme.DuoCardinalRedLip
import com.example.tagaloggo.ui.theme.DuoGold
import com.example.tagaloggo.ui.theme.DuoGreen
import com.example.tagaloggo.ui.theme.DuoPurple
import com.example.tagaloggo.ui.theme.DuoSkyBlue
import com.example.tagaloggo.ui.theme.DuoTeal
import com.example.tagaloggo.util.AppConfig

private fun categoryVisual(iconKey: String): Pair<ImageVector, Color> {
    return when (iconKey) {
        "emergency" -> Icons.Rounded.Emergency to DuoCardinalRed
        "greetings" -> Icons.Rounded.WavingHand to DuoGreen
        "intro" -> Icons.Rounded.Badge to DuoSkyBlue
        "transport" -> Icons.Rounded.DirectionsBus to DuoGold
        "shopping" -> Icons.Rounded.ShoppingBag to DuoPurple
        "food" -> Icons.Rounded.Restaurant to DuoTeal
        else -> Icons.Rounded.WavingHand to DuoGreen
    }
}

private enum class PhrasebookViewMode {
    CATEGORIES,
    CATEGORY_DETAIL,
    SEARCH_RESULTS
}

/**
 * Halaman Phrasebook luring 6 kategori dengan kartu akses cepat Darurat berwarna merah kontras
 * di urutan teratas (REQ-58, BR-13) serta pencarian lintas kategori (REQ-56, REQ-57).
 */
@Composable
fun PhrasebookScreen(
    categories: List<CategoryWithCount>,
    selectedCategory: CategoryWithCount?,
    categoryPhrases: List<PhraseEntity>,
    searchQuery: String,
    searchResults: List<PhraseEntity>,
    bookmarkedKeys: Set<String>,
    playbackState: AudioPlaybackUiState,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (CategoryWithCount?) -> Unit,
    onToggleBookmark: (PhraseEntity) -> Unit,
    onSpeakPhrase: (text: String, lang: String) -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    BackHandler(enabled = selectedCategory != null) {
        onSelectCategory(null)
    }

    val viewMode = when {
        selectedCategory != null -> PhrasebookViewMode.CATEGORY_DETAIL
        searchQuery.isNotBlank() -> PhrasebookViewMode.SEARCH_RESULTS
        else -> PhrasebookViewMode.CATEGORIES
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        if (selectedCategory == null) {
            // Kolom pencarian lintas kategori (REQ-56)
            DuoSearchField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "Cari frasa Indonesia atau Tagalog..."
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        AnimatedContent(
            targetState = viewMode,
            transitionSpec = {
                if (targetState == PhrasebookViewMode.CATEGORY_DETAIL) {
                    (fadeIn(tween(220)) + slideInHorizontally { it / 5 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally { -it / 6 })
                } else if (initialState == PhrasebookViewMode.CATEGORY_DETAIL) {
                    (fadeIn(tween(220)) + slideInHorizontally { -it / 5 }) togetherWith
                        (fadeOut(tween(150)) + slideOutHorizontally { it / 6 })
                } else {
                    fadeIn(tween(180)) togetherWith fadeOut(tween(140))
                }
            },
            label = "phrasebookModeTransition"
        ) { mode ->
            when (mode) {
                // 1. Mode Pencarian Lintas Kategori (REQ-56 & REQ-57)
                PhrasebookViewMode.SEARCH_RESULTS -> {
                    if (searchResults.isEmpty()) {
                        // REQ-57: Pesan wajib "Frasa tidak ditemukan"
                        EmptyStateView(
                            icon = Icons.Rounded.SearchOff,
                            title = "Frasa tidak ditemukan",
                            subtitle = "Coba kata kunci lain dalam Bahasa Indonesia atau Tagalog."
                        )
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = "Ditemukan ${searchResults.size} frasa cocok",
                                style = MaterialTheme.typography.labelMedium,
                                color = DuoSkyBlue,
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                items(searchResults, key = { it.id }) { phrase ->
                                    PhraseItemCard(
                                        phrase = phrase,
                                        isBookmarked = BookmarkRepository.pairKey(
                                            phrase.indonesianText,
                                            phrase.tagalogText
                                        ) in bookmarkedKeys,
                                        playbackState = playbackState,
                                        onToggleBookmark = { onToggleBookmark(phrase) },
                                        onSpeakPhrase = onSpeakPhrase,
                                        onShowSnackbar = onShowSnackbar,
                                        modifier = Modifier.animateItem()
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Mode Daftar Frasa di dalam Kategori Terpilih (REQ-55)
                PhrasebookViewMode.CATEGORY_DETAIL -> {
                    val activeCat = selectedCategory ?: return@AnimatedContent
                    val (catIcon, catColor) = categoryVisual(activeCat.iconKey)
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = { onSelectCategory(null) },
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = "Kembali ke daftar kategori"
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(catColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = catIcon,
                                    contentDescription = null,
                                    tint = catColor
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = activeCat.name,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${activeCat.phraseCount} frasa siap pakai luring",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 24.dp)
                        ) {
                            items(categoryPhrases, key = { it.id }) { phrase ->
                                PhraseItemCard(
                                    phrase = phrase,
                                    isBookmarked = BookmarkRepository.pairKey(
                                        phrase.indonesianText,
                                        phrase.tagalogText
                                    ) in bookmarkedKeys,
                                    playbackState = playbackState,
                                    accentColor = catColor,
                                    onToggleBookmark = { onToggleBookmark(phrase) },
                                    onSpeakPhrase = onSpeakPhrase,
                                    onShowSnackbar = onShowSnackbar,
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }

                // 3. Mode Daftar Kartu Kategori (Darurat paling atas beraksen merah - REQ-54 & REQ-58)
                PhrasebookViewMode.CATEGORIES -> {
                    val emergencyCategory = categories.firstOrNull { it.iconKey == "emergency" }
                    val regularCategories = categories.filterNot { it.iconKey == "emergency" }

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 24.dp)
                    ) {
                        if (emergencyCategory != null) {
                            item(key = "emergency_banner") {
                                EmergencyQuickCard(
                                    category = emergencyCategory,
                                    onClick = { onSelectCategory(emergencyCategory) }
                                )
                            }
                        }

                        item(key = "section_header") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Topik Percakapan Harian",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "100% Luring",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = DuoGreen
                                )
                            }
                        }

                        items(regularCategories, key = { it.id }) { category ->
                            CategoryRowCard(
                                category = category,
                                onClick = { onSelectCategory(category) },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Kartu akses cepat Kategori Darurat berwarna aksen merah kontras di posisi teratas (REQ-58, BR-13)
 * dilengkapi efek tekan taktil 3D dan ikon darurat berdenyut halus.
 */
@Composable
private fun EmergencyQuickCard(
    category: CategoryWithCount,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressOffsetY by animateDpAsState(
        targetValue = if (isPressed) 3.dp else 0.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "emergencyPressOffset"
    )

    val pulseTransition = rememberInfiniteTransition(label = "emergencyPulse")
    val iconScale by pulseTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "emergencyIconScale"
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                }
            )
    ) {
        // Bibir bawah 3D
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .matchParentSize()
                .offset(y = 4.dp)
                .clip(shape)
                .background(DuoCardinalRedLip)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = pressOffsetY)
                .clip(shape)
                .background(DuoCardinalRed)
                .padding(18.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .scale(iconScale)
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Emergency,
                    contentDescription = "Kategori Darurat",
                    tint = Color.White,
                    modifier = Modifier.size(30.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "DARURAT",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.22f))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "${category.phraseCount} Frasa",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Akses cepat bantuan medis, polisi, kehilangan paspor & KBRI",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.92f)
                )
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = Color.White
            )
        }
    }
}

@Composable
private fun CategoryRowCard(
    category: CategoryWithCount,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (icon, accentColor) = categoryVisual(category.iconKey)
    DuoCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = accentColor.copy(alpha = 0.45f),
        onClick = onClick,
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = category.name,
                    tint = accentColor,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${category.phraseCount} frasa percakapan",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accentColor.copy(alpha = 0.14f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${category.phraseCount}",
                    style = MaterialTheme.typography.labelLarge,
                    color = accentColor
                )
            }
        }
    }
}

@Composable
private fun PhraseItemCard(
    phrase: PhraseEntity,
    isBookmarked: Boolean,
    playbackState: AudioPlaybackUiState,
    accentColor: Color = DuoSkyBlue,
    onToggleBookmark: () -> Unit,
    onSpeakPhrase: (text: String, lang: String) -> Unit,
    onShowSnackbar: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val clipboardManager = LocalClipboardManager.current

    DuoCard(
        modifier = modifier.fillMaxWidth(),
        borderColor = MaterialTheme.colorScheme.outline
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "\uD83C\uDDF5\uD83C\uDDED  ${phrase.tagalogText}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = accentColor
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "\uD83C\uDDEE\uD83C\uDDE9  ${phrase.indonesianText}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            SpeakIconButton(
                text = phrase.tagalogText,
                langCode = AppConfig.LANG_TAGALOG,
                playbackState = playbackState,
                onToggleSpeak = { onSpeakPhrase(phrase.tagalogText, AppConfig.LANG_TAGALOG) },
                tint = accentColor
            )
        }

        if (!phrase.note.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(DuoGold.copy(alpha = 0.12f))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = DuoGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = phrase.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            AnimatedCopyButton(
                contentDescription = "Salin frasa",
                onCopy = {
                    clipboardManager.setText(
                        AnnotatedString("${phrase.tagalogText} — ${phrase.indonesianText}")
                    )
                    onShowSnackbar("Frasa disalin ke Clipboard")
                }
            )

            AnimatedBookmarkButton(
                isBookmarked = isBookmarked,
                onToggle = onToggleBookmark
            )
        }
    }
}
