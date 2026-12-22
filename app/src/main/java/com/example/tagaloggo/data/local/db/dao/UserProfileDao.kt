package com.example.tagaloggo.data.local.db.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.tagaloggo.data.local.db.entity.UserProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {

    /**
     * Menggunakan @Upsert (INSERT lalu UPDATE saat konflik) alih-alih REPLACE
     * agar ForeignKey ON DELETE CASCADE pada translation_history dan bookmark
     * tidak ikut terhapus ketika pengguna login ulang (SRS REQ-18).
     */
    @Upsert
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM user_profile WHERE uid = :uid LIMIT 1")
    suspend fun getProfileByUid(uid: String): UserProfileEntity?

    @Query("SELECT * FROM user_profile WHERE uid = :uid LIMIT 1")
    fun observeProfileByUid(uid: String): Flow<UserProfileEntity?>
}
