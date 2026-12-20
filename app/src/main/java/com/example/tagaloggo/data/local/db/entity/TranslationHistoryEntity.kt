package com.example.tagaloggo.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabel translation_history sesuai RAT (Gambar 35) dan SRS REQ-39..40, BR-07..09, Bab 6.
 * Terikat ke user_profile(uid) dengan ON DELETE CASCADE dan diindeks pada (user_id, created_at).
 */
@Entity(
    tableName = "translation_history",
    foreignKeys = [
        ForeignKey(
            entity = UserProfileEntity::class,
            parentColumns = ["uid"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["user_id", "created_at"])
    ]
)
data class TranslationHistoryEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "user_id")
    val userId: String,

    @ColumnInfo(name = "source_text")
    val sourceText: String,

    @ColumnInfo(name = "translated_text")
    val translatedText: String,

    @ColumnInfo(name = "source_lang")
    val sourceLang: String,

    @ColumnInfo(name = "target_lang")
    val targetLang: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long
)
