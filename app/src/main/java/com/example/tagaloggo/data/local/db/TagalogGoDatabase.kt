package com.example.tagaloggo.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.tagaloggo.data.local.db.dao.BookmarkDao
import com.example.tagaloggo.data.local.db.dao.CacheDao
import com.example.tagaloggo.data.local.db.dao.PhrasebookDao
import com.example.tagaloggo.data.local.db.dao.TranslationHistoryDao
import com.example.tagaloggo.data.local.db.dao.UserProfileDao
import com.example.tagaloggo.data.local.db.entity.AudioCacheEntity
import com.example.tagaloggo.data.local.db.entity.BookmarkEntity
import com.example.tagaloggo.data.local.db.entity.PhraseCategoryEntity
import com.example.tagaloggo.data.local.db.entity.PhraseEntity
import com.example.tagaloggo.data.local.db.entity.TranslationCacheEntity
import com.example.tagaloggo.data.local.db.entity.TranslationHistoryEntity
import com.example.tagaloggo.data.local.db.entity.UserProfileEntity

/**
 * Basis data lokal Room TagalogGO yang mencakup 7 tabel sesuai ERD & RAT (SRS Bab 6).
 * exportSchema = true untuk menghasilkan berkas skema JSON per versi.
 */
@Database(
    entities = [
        UserProfileEntity::class,
        TranslationHistoryEntity::class,
        PhraseCategoryEntity::class,
        PhraseEntity::class,
        BookmarkEntity::class,
        AudioCacheEntity::class,
        TranslationCacheEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class TagalogGoDatabase : RoomDatabase() {

    abstract fun userProfileDao(): UserProfileDao
    abstract fun translationHistoryDao(): TranslationHistoryDao
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun phrasebookDao(): PhrasebookDao
    abstract fun cacheDao(): CacheDao

    companion object {
        private const val DATABASE_NAME = "tagaloggo_local.db"

        @Volatile
        private var INSTANCE: TagalogGoDatabase? = null

        fun getInstance(context: Context): TagalogGoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    TagalogGoDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
