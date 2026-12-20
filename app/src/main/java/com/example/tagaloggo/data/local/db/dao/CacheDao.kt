package com.example.tagaloggo.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.tagaloggo.data.local.db.entity.AudioCacheEntity
import com.example.tagaloggo.data.local.db.entity.TranslationCacheEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CacheDao {

    // --- Translation Cache (REQ-22) ---
    @Query("SELECT * FROM translation_cache WHERE cache_key = :cacheKey LIMIT 1")
    suspend fun getTranslationCache(cacheKey: String): TranslationCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTranslationCache(entry: TranslationCacheEntity)

    // --- Audio MP3 Cache 50 MB LRU (REQ-31..34, REQ-63..64, BR-14) ---
    @Query("SELECT * FROM audio_cache WHERE cache_key = :cacheKey LIMIT 1")
    suspend fun getAudioCache(cacheKey: String): AudioCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAudioCache(entry: AudioCacheEntity)

    @Query("UPDATE audio_cache SET last_used_at = :timestamp WHERE cache_key = :cacheKey")
    suspend fun touchAudioCache(cacheKey: String, timestamp: Long)

    @Query("SELECT COALESCE(SUM(size_bytes), 0) FROM audio_cache")
    suspend fun getTotalAudioCacheBytes(): Long

    @Query("SELECT COALESCE(SUM(size_bytes), 0) FROM audio_cache")
    fun observeTotalAudioCacheBytes(): Flow<Long>

    @Query("SELECT * FROM audio_cache ORDER BY last_used_at ASC")
    suspend fun getAudioEntriesOldestFirst(): List<AudioCacheEntity>

    @Query("DELETE FROM audio_cache WHERE cache_key = :cacheKey")
    suspend fun deleteAudioCacheByKey(cacheKey: String)

    @Query("DELETE FROM audio_cache")
    suspend fun clearAllAudioCache()
}
