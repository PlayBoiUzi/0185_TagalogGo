package com.example.tagaloggo.data.repository

import com.example.tagaloggo.data.local.db.dao.BookmarkDao
import com.example.tagaloggo.data.local.db.entity.BookmarkEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

/**
 * Repository pengelolaan Bookmark frasa favorit yang terisolasi per user_id
 * dengan sinkronisasi ikon lintas layar sesuai SRS REQ-46..51, BR-07, dan BR-11.
 */
class BookmarkRepository(
    private val bookmarkDao: BookmarkDao
) {

    fun observeBookmarks(userId: String, keyword: String): Flow<List<BookmarkEntity>> {
        val trimmed = keyword.trim()
        return if (trimmed.isEmpty()) {
            bookmarkDao.observeBookmarksByUser(userId)
        } else {
            bookmarkDao.searchBookmarksByUser(userId, trimmed)
        }
    }

    /**
     * Mengamati himpunan kunci pasangan "indonesian|tagalog" milik akun aktif
     * agar status ikon Bookmark tersinkron reaktif di Translator, Riwayat, dan Phrasebook (REQ-48).
     */
    fun observeBookmarkedPairKeys(userId: String): Flow<Set<String>> {
        return bookmarkDao.observeBookmarksByUser(userId).map { list ->
            list.map { pairKey(it.indonesianText, it.tagalogText) }.toSet()
        }
    }

    fun observeIsBookmarked(
        userId: String,
        indonesianText: String,
        tagalogText: String
    ): Flow<Boolean> {
        return bookmarkDao.observeIsBookmarked(
            userId = userId,
            indonesianText = indonesianText.trim(),
            tagalogText = tagalogText.trim()
        )
    }

    /**
     * REQ-46 & REQ-47: Menambah bookmark bila belum ada, atau menghapus bila sudah ada.
     * Mengembalikan true jika item kini berstatus tersimpan (bookmarked), false jika dilepas.
     */
    suspend fun toggleBookmark(
        userId: String,
        indonesianText: String,
        tagalogText: String,
        origin: String,
        phraseId: Int? = null
    ): Boolean = withContext(Dispatchers.IO) {
        val cleanIndo = indonesianText.trim()
        val cleanTl = tagalogText.trim()
        if (cleanIndo.isEmpty() || cleanTl.isEmpty()) return@withContext false

        val existing = bookmarkDao.findByTextPair(userId, cleanIndo, cleanTl)
        if (existing != null) {
            bookmarkDao.deleteById(existing.id, userId)
            false
        } else {
            bookmarkDao.insertBookmark(
                BookmarkEntity(
                    userId = userId,
                    phraseId = phraseId,
                    indonesianText = cleanIndo,
                    tagalogText = cleanTl,
                    origin = origin,
                    createdAt = System.currentTimeMillis()
                )
            )
            true
        }
    }

    suspend fun deleteById(id: Long, userId: String) = withContext(Dispatchers.IO) {
        bookmarkDao.deleteById(id, userId)
    }

    companion object {
        fun pairKey(indonesianText: String, tagalogText: String): String {
            return "${indonesianText.trim()}||${tagalogText.trim()}"
        }
    }
}
