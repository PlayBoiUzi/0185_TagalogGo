package com.example.tagaloggo.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabel bookmark sesuai RAT (Gambar 35) dan SRS REQ-46..51, BR-07, BR-11, Bab 6.
 * Menerapkan UNIQUE(user_id, indonesian_text, tagalog_text), CASCADE pada user_profile,
 * dan SET NULL pada phrase_id opsional.
 */
@Entity(
    tableName = "bookmark",
    foreignKeys = [
        ForeignKey(
            entity = UserProfileEntity::class,
            parentColumns = ["uid"],
            childColumns = ["user_id"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PhraseEntity::class,
            parentColumns = ["id"],
            childColumns = ["phrase_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(
            value = ["user_id", "indonesian_text", "tagalog_text"],
            unique = true
        ),
        Index(value = ["phrase_id"])
    ]
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true)
    @ColumnInfo(name = "id")
    val id: Long = 0L,

    @ColumnInfo(name = "user_id")
    val userId: String,

    @ColumnInfo(name = "phrase_id")
    val phraseId: Int? = null,

    @ColumnInfo(name = "indonesian_text")
    val indonesianText: String,

    @ColumnInfo(name = "tagalog_text")
    val tagalogText: String,

    @ColumnInfo(name = "origin")
    val origin: String,

    @ColumnInfo(name = "created_at")
    val createdAt: Long
) {
    companion object {
        const val ORIGIN_TRANSLATOR = "translator"
        const val ORIGIN_PHRASEBOOK = "phrasebook"
    }
}
