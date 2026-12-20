package com.example.tagaloggo.ui.history

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.tagaloggo.data.audio.AudioPlaybackUiState
import com.example.tagaloggo.data.local.db.entity.TranslationHistoryEntity
import com.example.tagaloggo.data.repository.BookmarkRepository
import com.example.tagaloggo.ui.components.ConfirmActionDialog
import com.example.tagaloggo.ui.components.DuoCard
import com.example.tagaloggo.ui.components.DuoSearchField
import com.example.tagaloggo.ui.components.EmptyStateView
import com.example.tagaloggo.ui.components.SpeakIconButton
import com.example.tagaloggo.ui.theme.DuoCardinalRed
import com.example.tagaloggo.ui.theme.DuoGold
import com.example.tagaloggo.ui.theme.DuoSkyBlue
import com.example.tagaloggo.util.AppConfig
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatHistoryTimestamp(epochMillis: Long): String {
    val formatter = SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("id-ID"))
    return formatter.format(Date(epochMillis))
}

/**
 * Halaman Riwayat Terjemahan luring sesuai SRS SF-10 (REQ-41..45).
 */
@Composable
fun HistoryScreen(
    items: List<TranslationHistoryEntity>,
    searchQuery: String,
    bookmarkedKeys: Set<String>,
    playbackState: AudioPlaybackUiState,
    onSearchQueryChange: (String) -> Unit,
    onReopenInTranslator: (TranslationHistoryEntity) -> Unit,
    onDeleteSingle: (TranslationHistoryEntity) -> Unit,
    onClearAll: () -> Unit,
    onToggleBookmark: (TranslationHistoryEntity) -> Unit,
    onSpeakText: (text: String, lang: String) -> Unit
) {
    var showClearAllDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DuoSearchField(
                query = searchQuery,
                onQueryChange = onSearchQueryChange,
                placeholder = "Cari riwayat terjemahan...",
                modifier = Modifier.weight(1f)
            )

            if (items.isNotEmpty() || searchQuery.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = { showClearAllDialog = true },
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteSweep,
                        contentDescription = "Hapus Semua Riwayat",
                        tint = DuoCardinalRed
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Hapus",
                        style = MaterialTheme.typography.labelLarge,
                        color = DuoCardinalRed
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (items.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.History,
                title = if (searchQuery.isNotBlank()) "Riwayat tidak ditemukan" else "Belum Ada Riwayat",
                subtitle = if (searchQuery.isNotBlank()) {
                    "Tidak ada riwayat terjemahan yang cocok dengan kata kunci '$searchQuery'."
                } else {
                    "Hasil terjemahanmu di tab Translator akan otomatis tersimpan di sini hingga 200 entri."
                }
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(items, key = { it.id }) { entry ->
                    val indoText = if (entry.sourceLang == AppConfig.LANG_INDONESIAN) {
                        entry.sourceText
                    } else {
                        entry.translatedText
                    }
                    val tlText = if (entry.sourceLang == AppConfig.LANG_TAGALOG) {
                        entry.sourceText
                    } else {
                        entry.translatedText
                    }
                    val isBookmarked = BookmarkRepository.pairKey(indoText, tlText) in bookmarkedKeys

                    HistoryItemCard(
                        entry = entry,
                        isBookmarked = isBookmarked,
                        playbackState = playbackState,
                        onCardClick = { onReopenInTranslator(entry) },
                        onSpeakTarget = { onSpeakText(entry.translatedText, entry.targetLang) },
                        onToggleBookmark = { onToggleBookmark(entry) },
                        onDeleteClick = { onDeleteSingle(entry) }
                    )
                }
            }
        }
    }

    if (showClearAllDialog) {
        ConfirmActionDialog(
            title = "Hapus Semua Riwayat?",
            message = "Seluruh riwayat terjemahan pada akun ini akan dihapus permanen. Bookmark favoritmu tetap aman.",
            confirmLabel = "Hapus Semua",
            onConfirm = {
                showClearAllDialog = false
                onClearAll()
            },
            onDismiss = { showClearAllDialog = false }
        )
    }
}

@Composable
private fun HistoryItemCard(
    entry: TranslationHistoryEntity,
    isBookmarked: Boolean,
    playbackState: AudioPlaybackUiState,
    onCardClick: () -> Unit,
    onSpeakTarget: () -> Unit,
    onToggleBookmark: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val directionLabel = if (entry.sourceLang == AppConfig.LANG_INDONESIAN) {
        "\uD83C\uDDEE\uD83C\uDDE9 ID \u2192 \uD83C\uDDF5\uD83C\uDDED TL"
    } else {
        "\uD83C\uDDF5\uD83C\uDDED TL \u2192 \uD83C\uDDEE\uD83C\uDDE9 ID"
    }

    DuoCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onCardClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(DuoSkyBlue.copy(alpha = 0.14f))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = directionLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = DuoSkyBlue
                )
            }

            Text(
                text = formatHistoryTimestamp(entry.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = entry.sourceText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = entry.translatedText,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SpeakIconButton(
                text = entry.translatedText,
                langCode = entry.targetLang,
                playbackState = playbackState,
                onToggleSpeak = onSpeakTarget
            )

            IconButton(
                onClick = onToggleBookmark,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = if (isBookmarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                    contentDescription = if (isBookmarked) "Hapus dari Bookmark" else "Tambah ke Bookmark",
                    tint = if (isBookmarked) DuoGold else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(
                onClick = onDeleteClick,
                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Hapus item riwayat",
                    tint = DuoCardinalRed
                )
            }
        }
    }
}
