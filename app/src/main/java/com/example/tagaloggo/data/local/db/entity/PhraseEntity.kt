package com.example.tagaloggo.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabel phrase sesuai RAT (Gambar 35) dan SRS REQ-52, REQ-55, Bab 6.
 * Berelasi many-to-one terhadap phrase_category(id).
 */
@Entity(
    tableName = "phrase",
    foreignKeys = [
        ForeignKey(
            entity = PhraseCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["category_id"])
    ]
)
data class PhraseEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Int,

    @ColumnInfo(name = "category_id")
    val categoryId: Int,

    @ColumnInfo(name = "indonesian_text")
    val indonesianText: String,

    @ColumnInfo(name = "tagalog_text")
    val tagalogText: String,

    @ColumnInfo(name = "note")
    val note: String? = null
)
