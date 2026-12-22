package com.example.tagaloggo.ui.history

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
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
import com.example.tagaloggo.ui.components.AnimatedBookmarkButton
import com.example.tagaloggo.ui.components.ConfirmActionDialog
import com.example.tagaloggo.ui.components.DuoCard
import com.example.tagaloggo.ui.components.DuoSearchField
import com.example.tagaloggo.ui.components.EmptyStateView
import com.example.tagaloggo.ui.components.SpeakIconButton
import com.example.tagaloggo.ui.theme.DuoCardinalRed
import com.example.tagaloggo.ui.theme.DuoSkyBlue
import com.example.tagaloggo.util.AppConfig
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val ID_LOCALE: Locale = Locale.forLanguageTag("id-ID")

private fun formatSmartTimestamp(epochMillis: Long, nowMillis: Long = System.currentTimeMillis()): String {
    val diff = nowMillis - epochMillis
    if (diff in 0L until 60_000L) {
        return "Baru saja"
    }
    val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val itemCal = Calendar.getInstance().apply { timeInMillis = epochMillis }
    val isSameDay = todayCal.get(Calendar.YEAR) == itemCal.get(Calendar.YEAR) &&
        todayCal.get(Calendar.DAY_OF_YEAR) == itemCal.get(Calendar.DAY_OF_YEAR)

    return if (isSameDay) {
        val timeFmt = SimpleDateFormat("HH:mm", ID_LOCALE)
        "Hari ini, ${timeFmt.format(Date(epochMillis))}"
    } else {
        val dateFmt = SimpleDateFormat("dd MMM, HH:mm", ID_LOCALE)
        dateFmt.format(Date(epochMillis))
    }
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

            AnimatedVisibility(
                visible = items.isNotEmpty(),
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row {
                    Spacer(modifier = Modifier.width(6.dp))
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
                        onDeleteClick = { onDeleteSingle(entry) },
                        modifier = Modifier.animateItem()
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
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val directionLabel = if (entry.sourceLang == AppConfig.LANG_INDONESIAN) {
        "\uD83C\uDDEE\uD83C\uDDE9 ID \u2192 \uD83C\uDDF5\uD83C\uDDED TL"
    } else {
        "\uD83C\uDDF5\uD83C\uDDED TL \u2192 \uD83C\uDDEE\uD83C\uDDE9 ID"
    }
    val formattedTime = remember(entry.createdAt) {
        formatSmartTimestamp(entry.createdAt)
    }

    DuoCard(
        modifier = modifier.fillMaxWidth(),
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
                text = formattedTime,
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
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Ketuk untuk buka ulang",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                SpeakIconButton(
                    text = entry.translatedText,
                    langCode = entry.targetLang,
                    playbackState = playbackState,
                    onToggleSpeak = onSpeakTarget
                )

                AnimatedBookmarkButton(
                    isBookmarked = isBookmarked,
                    onToggle = onToggleBookmark
                )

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
}
