package com.example.tagaloggo.data.repository

import com.example.tagaloggo.data.local.db.dao.TranslationHistoryDao
import com.example.tagaloggo.data.local.db.entity.TranslationHistoryEntity
import com.example.tagaloggo.util.AppConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

/**
 * Repository pengelolaan riwayat terjemahan per akun dengan batas 200 entri FIFO,
 * pencegahan duplikat berurutan, pencarian kata kunci, dan pemulihan hapus (undo)
 * sesuai SRS REQ-39..45 dan BR-07..10.
 */
class HistoryRepository(
    private val historyDao: TranslationHistoryDao
) {

    fun observeHistory(userId: String, keyword: String): Flow<List<TranslationHistoryEntity>> {
        val trimmed = keyword.trim()
        return if (trimmed.isEmpty()) {
            historyDao.observeHistoryByUser(userId)
        } else {
            historyDao.searchHistoryByUser(userId, trimmed)
        }
    }

    /**
     * REQ-39, REQ-40, BR-08, BR-09:
     * Menyimpan entri riwayat apabila tidak identik dengan entri terakhir milik akun,
     * lalu memangkas otomatis entri terlama bila jumlah melebihi 200 baris.
     */
    suspend fun recordHistoryIfNotDuplicate(
        userId: String,
        sourceText: String,
        translatedText: String,
        sourceLang: String,
        targetLang: String
    ) = withContext(Dispatchers.IO) {
        val cleanSource = sourceText.trim()
        val cleanTranslated = translatedText.trim()
        if (cleanSource.isEmpty() || cleanTranslated.isEmpty()) return@withContext

        val latest = historyDao.getLatestHistoryForUser(userId)
        if (latest != null &&
            latest.sourceText.equals(cleanSource, ignoreCase = false) &&
            latest.translatedText.equals(cleanTranslated, ignoreCase = false) &&
            latest.sourceLang == sourceLang &&
            latest.targetLang == targetLang
        ) {
            return@withContext
        }

        historyDao.insertHistory(
            TranslationHistoryEntity(
                userId = userId,
                sourceText = cleanSource,
                translatedText = cleanTranslated,
                sourceLang = sourceLang,
                targetLang = targetLang,
                createdAt = System.currentTimeMillis()
            )
        )
        historyDao.trimOldestBeyondLimit(userId, AppConfig.MAX_HISTORY_ENTRIES_PER_USER)
    }

    suspend fun deleteSingle(entry: TranslationHistoryEntity) = withContext(Dispatchers.IO) {
        historyDao.deleteById(entry.id, entry.userId)
    }

    suspend fun restoreDeleted(entry: TranslationHistoryEntity) = withContext(Dispatchers.IO) {
        historyDao.insertHistory(entry)
        historyDao.trimOldestBeyondLimit(entry.userId, AppConfig.MAX_HISTORY_ENTRIES_PER_USER)
    }

    suspend fun clearAllForUser(userId: String) = withContext(Dispatchers.IO) {
        historyDao.deleteAllForUser(userId)
    }
}
