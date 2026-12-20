package com.example.tagaloggo.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.tagaloggo.data.local.db.entity.BookmarkEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertBookmark(bookmark: BookmarkEntity): Long

    @Query(
        """
        SELECT * FROM bookmark
        WHERE user_id = :userId
        ORDER BY created_at DESC, id DESC
        """
    )
    fun observeBookmarksByUser(userId: String): Flow<List<BookmarkEntity>>

    @Query(
        """
        SELECT * FROM bookmark
        WHERE user_id = :userId
          AND (
              indonesian_text LIKE '%' || :keyword || '%' COLLATE NOCASE
              OR tagalog_text LIKE '%' || :keyword || '%' COLLATE NOCASE
          )
        ORDER BY created_at DESC, id DESC
        """
    )
    fun searchBookmarksByUser(userId: String, keyword: String): Flow<List<BookmarkEntity>>

    @Query(
        """
        SELECT EXISTS(
            SELECT 1 FROM bookmark
            WHERE user_id = :userId
              AND indonesian_text = :indonesianText
              AND tagalog_text = :tagalogText
        )
        """
    )
    fun observeIsBookmarked(
        userId: String,
        indonesianText: String,
        tagalogText: String
    ): Flow<Boolean>

    @Query(
        """
        SELECT * FROM bookmark
        WHERE user_id = :userId
          AND indonesian_text = :indonesianText
          AND tagalog_text = :tagalogText
        LIMIT 1
        """
    )
    suspend fun findByTextPair(
        userId: String,
        indonesianText: String,
        tagalogText: String
    ): BookmarkEntity?

    @Query("DELETE FROM bookmark WHERE id = :id AND user_id = :userId")
    suspend fun deleteById(id: Long, userId: String)

    @Query(
        """
        DELETE FROM bookmark
        WHERE user_id = :userId
          AND indonesian_text = :indonesianText
          AND tagalog_text = :tagalogText
        """
    )
    suspend fun deleteByTextPair(
        userId: String,
        indonesianText: String,
        tagalogText: String
    )
}
