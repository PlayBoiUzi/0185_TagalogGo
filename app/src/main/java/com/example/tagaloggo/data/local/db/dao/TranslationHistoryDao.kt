package com.example.tagaloggo.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.tagaloggo.data.local.db.entity.TranslationHistoryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TranslationHistoryDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(entry: TranslationHistoryEntity): Long

    @Query(
        """
        SELECT * FROM translation_history
        WHERE user_id = :userId
        ORDER BY created_at DESC, id DESC
        """
    )
    fun observeHistoryByUser(userId: String): Flow<List<TranslationHistoryEntity>>

    @Query(
        """
        SELECT * FROM translation_history
        WHERE user_id = :userId
          AND (
              source_text LIKE '%' || :keyword || '%' COLLATE NOCASE
              OR translated_text LIKE '%' || :keyword || '%' COLLATE NOCASE
          )
        ORDER BY created_at DESC, id DESC
        """
    )
    fun searchHistoryByUser(userId: String, keyword: String): Flow<List<TranslationHistoryEntity>>

    @Query(
        """
        SELECT * FROM translation_history
        WHERE user_id = :userId
        ORDER BY created_at DESC, id DESC
        LIMIT 1
        """
    )
    suspend fun getLatestHistoryForUser(userId: String): TranslationHistoryEntity?

    /**
     * Menjaga batas maksimal entri riwayat per akun (200 baris FIFO sesuai REQ-40 & BR-09).
     */
    @Query(
        """
        DELETE FROM translation_history
        WHERE user_id = :userId
          AND id NOT IN (
              SELECT id FROM translation_history
              WHERE user_id = :userId
              ORDER BY created_at DESC, id DESC
              LIMIT :maxEntries
          )
        """
    )
    suspend fun trimOldestBeyondLimit(userId: String, maxEntries: Int)

    @Query("DELETE FROM translation_history WHERE id = :id AND user_id = :userId")
    suspend fun deleteById(id: Long, userId: String)

    @Query("DELETE FROM translation_history WHERE user_id = :userId")
    suspend fun deleteAllForUser(userId: String)
}
