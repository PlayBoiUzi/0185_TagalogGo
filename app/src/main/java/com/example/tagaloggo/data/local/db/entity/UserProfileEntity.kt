package com.example.tagaloggo.data.local.db.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Tabel user_profile sesuai RAT (Gambar 35) dan SRS Bab 6.
 * Menyimpan identitas akun tanpa pernah menyimpan kata sandi (SRS Bab 5.3).
 */
@Entity(
    tableName = "user_profile",
    indices = [
        Index(value = ["email"], unique = true)
    ]
)
data class UserProfileEntity(
    @PrimaryKey
    @ColumnInfo(name = "uid")
    val uid: String,

    @ColumnInfo(name = "display_name")
    val displayName: String,

    @ColumnInfo(name = "email")
    val email: String,

    @ColumnInfo(name = "last_login_at")
    val lastLoginAt: Long
)
