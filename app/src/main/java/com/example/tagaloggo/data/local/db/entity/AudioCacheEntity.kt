package com.example.tagaloggo.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabel teknis mandiri audio_cache sesuai RAT (Gambar 35) dan SRS REQ-31..34, BR-14, Bab 6.
 * Mendukung kebijakan batas penyimpanan MP3 50 MB berbasis LRU (last_used_at).
 */
@Entity(
    tableName = "audio_cache",
    indices = [
        Index(value = ["last_used_at"])
    ]
)
data class AudioCacheEntity(
    @PrimaryKey
    @ColumnInfo(name = "cache_key")
    val cacheKey: String,

    @ColumnInfo(name = "file_path")
    val filePath: String,

    @ColumnInfo(name = "language")
    val language: String,

    @ColumnInfo(name = "size_bytes")
    val sizeBytes: Long,

    @ColumnInfo(name = "created_at")
    val createdAt: Long,

    @ColumnInfo(name = "last_used_at")
    val lastUsedAt: Long
)
