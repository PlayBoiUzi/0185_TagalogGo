package com.example.tagaloggo.ui.bookmark

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.tagaloggo.data.audio.AudioPlaybackUiState
import com.example.tagaloggo.data.local.db.entity.BookmarkEntity
import com.example.tagaloggo.ui.components.AnimatedCopyButton
import com.example.tagaloggo.ui.components.ConfirmActionDialog
import com.example.tagaloggo.ui.components.DuoCard
import com.example.tagaloggo.ui.components.DuoSearchField
import com.example.tagaloggo.ui.components.EmptyStateView
import com.example.tagaloggo.ui.components.SpeakIconButton
import com.example.tagaloggo.ui.theme.DuoCardinalRed
import com.example.tagaloggo.ui.theme.DuoGold
import com.example.tagaloggo.ui.theme.DuoGreen
import com.example.tagaloggo.ui.theme.DuoSkyBlue
import com.example.tagaloggo.util.AppConfig

private enum class BookmarkFilter(val label: String) {
    ALL("Semua"),
    TRANSLATOR("Translator"),
    PHRASEBOOK("Phrasebook")
}

/**
 * Halaman Bookmark Frasa Favorit luring dengan filter sumber & buka ulang ke Translator
 * sesuai SRS SF-11 (REQ-49..51).
 */
@Composable
fun BookmarkScreen(
    bookmarks: List<BookmarkEntity>,
    searchQuery: String,
    playbackState: AudioPlaybackUiState,
    onSearchQueryChange: (String) -> Unit,
    onReopenInTranslator: (BookmarkEntity) -> Unit,
    onDeleteConfirm: (BookmarkEntity) -> Unit,
    onSpeakText: (text: String, lang: String) -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<BookmarkEntity?>(null) }
    var selectedFilter by rememberSaveable { mutableStateOf(BookmarkFilter.ALL) }
    val clipboardManager = LocalClipboardManager.current

    val filteredBookmarks = remember(bookmarks, selectedFilter) {
        when (selectedFilter) {
            BookmarkFilter.ALL -> bookmarks
            BookmarkFilter.TRANSLATOR -> bookmarks.filter { it.origin == BookmarkEntity.ORIGIN_TRANSLATOR }
            BookmarkFilter.PHRASEBOOK -> bookmarks.filter { it.origin == BookmarkEntity.ORIGIN_PHRASEBOOK }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        DuoSearchField(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            placeholder = "Cari bookmark Indonesia atau Tagalog..."
        )

        if (bookmarks.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BookmarkFilter.entries.forEach { filter ->
                    val selected = selectedFilter == filter
                    val count = when (filter) {
                        BookmarkFilter.ALL -> bookmarks.size
                        BookmarkFilter.TRANSLATOR -> bookmarks.count { it.origin == BookmarkEntity.ORIGIN_TRANSLATOR }
                        BookmarkFilter.PHRASEBOOK -> bookmarks.count { it.origin == BookmarkEntity.ORIGIN_PHRASEBOOK }
                    }
                    val bg by animateColorAsState(
                        targetValue = if (selected) DuoGold.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surface,
                        animationSpec = tween(200),
                        label = "filterBg"
                    )
                    val border by animateColorAsState(
                        targetValue = if (selected) DuoGold else MaterialTheme.colorScheme.outline,
                        animationSpec = tween(200),
                        label = "filterBorder"
                    )
                    val textColor by animateColorAsState(
                        targetValue = if (selected) DuoGold else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(200),
                        label = "filterText"
                    )

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(bg)
                            .border(1.5.dp, border, RoundedCornerShape(50))
                            .clickable { selectedFilter = filter }
                            .padding(horizontal = 13.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = "${filter.label} ($count)",
                            style = MaterialTheme.typography.labelMedium,
                            color = textColor
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (filteredBookmarks.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Bookmarks,
                title = when {
                    searchQuery.isNotBlank() -> "Bookmark tidak ditemukan"
                    selectedFilter != BookmarkFilter.ALL -> "Belum Ada di ${selectedFilter.label}"
                    else -> "Belum Ada Frasa Favorit"
                },
                subtitle = when {
                    searchQuery.isNotBlank() -> "Tidak ada bookmark yang cocok dengan '$searchQuery'."
                    selectedFilter != BookmarkFilter.ALL -> "Simpan frasa dari ${selectedFilter.label} agar muncul pada filter ini."
                    else -> "Ketuk ikon Bookmark pada Translator, Phrasebook, atau Riwayat untuk menyimpan ungkapan penting secara luring."
                }
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(filteredBookmarks, key = { it.id }) { item ->
                    val isFromPhrasebook = item.origin == BookmarkEntity.ORIGIN_PHRASEBOOK
                    val badgeColor = if (isFromPhrasebook) DuoGreen else DuoSkyBlue
                    val badgeText = if (isFromPhrasebook) "Phrasebook" else "Translator"

                    DuoCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem(),
                        borderColor = DuoGold.copy(alpha = 0.48f),
                        onClick = { onReopenInTranslator(item) }
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(badgeColor.copy(alpha = 0.14f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = badgeColor
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "Buka di Translator",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "\uD83C\uDDF5\uD83C\uDDED  ${item.tagalogText}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "\uD83C\uDDEE\uD83C\uDDE9  ${item.indonesianText}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SpeakIconButton(
                                text = item.indonesianText,
                                langCode = AppConfig.LANG_INDONESIAN,
                                playbackState = playbackState,
                                onToggleSpeak = { onSpeakText(item.indonesianText, AppConfig.LANG_INDONESIAN) },
                                tint = DuoGreen
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            SpeakIconButton(
                                text = item.tagalogText,
                                langCode = AppConfig.LANG_TAGALOG,
                                playbackState = playbackState,
                                onToggleSpeak = { onSpeakText(item.tagalogText, AppConfig.LANG_TAGALOG) }
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            AnimatedCopyButton(
                                contentDescription = "Salin bookmark",
                                onCopy = {
                                    clipboardManager.setText(
                                        AnnotatedString("${item.tagalogText} — ${item.indonesianText}")
                                    )
                                    onShowSnackbar("Frasa favorit disalin ke Clipboard")
                                }
                            )

                            IconButton(
                                onClick = { pendingDelete = item },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Hapus bookmark",
                                    tint = DuoCardinalRed
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // REQ-51 & Safety 5.2: Dialog konfirmasi sebelum menghapus item bookmark dari daftar
    pendingDelete?.let { target ->
        ConfirmActionDialog(
            title = "Hapus Bookmark?",
            message = "Frasa \"${target.tagalogText}\" akan dihapus dari daftar favorit akunmu.",
            confirmLabel = "Hapus",
            onConfirm = {
                pendingDelete = null
                onDeleteConfirm(target)
            },
            onDismiss = { pendingDelete = null }
        )
    }
}
