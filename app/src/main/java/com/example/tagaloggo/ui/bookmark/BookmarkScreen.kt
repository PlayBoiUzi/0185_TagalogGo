package com.example.tagaloggo.ui.bookmark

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
import androidx.compose.material.icons.rounded.Bookmarks
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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

/**
 * Halaman Bookmark Frasa Favorit luring sesuai SRS SF-11 (REQ-49..51).
 */
@Composable
fun BookmarkScreen(
    bookmarks: List<BookmarkEntity>,
    searchQuery: String,
    playbackState: AudioPlaybackUiState,
    onSearchQueryChange: (String) -> Unit,
    onDeleteConfirm: (BookmarkEntity) -> Unit,
    onSpeakText: (text: String, lang: String) -> Unit,
    onShowSnackbar: (String) -> Unit
) {
    var pendingDelete by remember { mutableStateOf<BookmarkEntity?>(null) }
    val clipboardManager = LocalClipboardManager.current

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

        Spacer(modifier = Modifier.height(14.dp))

        if (bookmarks.isEmpty()) {
            EmptyStateView(
                icon = Icons.Rounded.Bookmarks,
                title = if (searchQuery.isNotBlank()) "Bookmark tidak ditemukan" else "Belum Ada Frasa Favorit",
                subtitle = if (searchQuery.isNotBlank()) {
                    "Tidak ada bookmark yang cocok dengan '$searchQuery'."
                } else {
                    "Ketuk ikon Bookmark pada Translator, Phrasebook, atau Riwayat untuk menyimpan ungkapan penting secara luring."
                }
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(bottom = 24.dp)
            ) {
                items(bookmarks, key = { it.id }) { item ->
                    val isFromPhrasebook = item.origin == BookmarkEntity.ORIGIN_PHRASEBOOK
                    val badgeColor = if (isFromPhrasebook) DuoGreen else DuoSkyBlue
                    val badgeText = if (isFromPhrasebook) "Phrasebook" else "Translator"

                    DuoCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = DuoGold.copy(alpha = 0.45f)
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
                                text = item.tagalogText,
                                langCode = AppConfig.LANG_TAGALOG,
                                playbackState = playbackState,
                                onToggleSpeak = { onSpeakText(item.tagalogText, AppConfig.LANG_TAGALOG) }
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            IconButton(
                                onClick = {
                                    clipboardManager.setText(
                                        AnnotatedString("${item.tagalogText} — ${item.indonesianText}")
                                    )
                                    onShowSnackbar("Frasa favorit disalin ke Clipboard")
                                },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Salin bookmark",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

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
