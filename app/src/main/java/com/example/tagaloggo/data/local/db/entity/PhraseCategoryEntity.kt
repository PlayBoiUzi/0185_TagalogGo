package com.example.tagaloggo.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabel phrase_category sesuai RAT (Gambar 35) dan SRS REQ-52..54, Bab 6.
 * Menerapkan UNIQUE(name) dan diurutkan berdasarkan sort_order.
 */
@Entity(
    tableName = "phrase_category",
    indices = [
        Index(value = ["name"], unique = true)
    ]
)
data class PhraseCategoryEntity(
    @PrimaryKey
    @ColumnInfo(name = "id")
    val id: Int,

    @ColumnInfo(name = "name")
    val name: String,

    @ColumnInfo(name = "icon_key")
    val iconKey: String,

    @ColumnInfo(name = "sort_order")
    val sortOrder: Int
)
