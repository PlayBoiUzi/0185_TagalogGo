package com.example.tagaloggo.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Tabel teknis mandiri translation_cache sesuai RAT (Gambar 35) dan SRS REQ-22, Bab 6.
 * Menyimpan hasil terjemahan berbasis hash SHA-256 pasangan bahasa dan teks sumber.
 */
@Entity(tableName = "translation_cache")
data class TranslationCacheEntity(
    @PrimaryKey
    @ColumnInfo(name = "cache_key")
    val cacheKey: String,

    @ColumnInfo(name = "translated_text")
    val translatedText: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long
)
