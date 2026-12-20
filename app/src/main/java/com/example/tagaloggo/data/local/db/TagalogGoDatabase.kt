package com.example.tagaloggo.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Basis data lokal Room TagalogGO yang mencakup 7 tabel sesuai ERD & RAT (SRS Bab 6).
 * Mengisi katalog awal Phrasebook otomatis melalui RoomDatabase.Callback (REQ-52, Bab 6).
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
        private val dbScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

        @Volatile
        private var INSTANCE: TagalogGoDatabase? = null

        fun getInstance(context: Context): TagalogGoDatabase {
            val appCtx = context.applicationContext
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    appCtx,
                    TagalogGoDatabase::class.java,
                    DATABASE_NAME
                )
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            dbScope.launch {
                                INSTANCE?.let { PhrasebookSeeder.ensureSeeded(appCtx, it) }
                            }
                        }

                        override fun onOpen(db: SupportSQLiteDatabase) {
                            super.onOpen(db)
                            dbScope.launch {
                                INSTANCE?.let { PhrasebookSeeder.ensureSeeded(appCtx, it) }
                            }
                        }
                    })
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
