package com.example.tagaloggo.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.tagaloggo.data.local.db.entity.UserProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("SELECT * FROM user_profile WHERE uid = :uid LIMIT 1")
    suspend fun getProfileByUid(uid: String): UserProfileEntity?

    @Query("SELECT * FROM user_profile WHERE uid = :uid LIMIT 1")
    fun observeProfileByUid(uid: String): Flow<UserProfileEntity?>
}
