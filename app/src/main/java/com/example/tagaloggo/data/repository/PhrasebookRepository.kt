package com.example.tagaloggo.data.repository

import android.content.Context
import com.example.tagaloggo.data.local.db.PhrasebookSeeder
import com.example.tagaloggo.data.local.db.TagalogGoDatabase
import com.example.tagaloggo.data.local.db.dao.CategoryWithCount
import com.example.tagaloggo.data.local.db.entity.PhraseEntity
import kotlinx.coroutines.flow.Flow

/**
 * Repository katalog Phrasebook luring 6 kategori (termasuk akses cepat kategori Darurat)
 * serta pencarian frasa lintas kategori sesuai SRS REQ-52..58 dan BR-12..13.
 */
class PhrasebookRepository(
    private val context: Context,
    private val database: TagalogGoDatabase
) {
    private val dao = database.phrasebookDao()

    suspend fun ensureInitialized() {
        PhrasebookSeeder.ensureSeeded(context, database)
    }

    fun observeCategories(): Flow<List<CategoryWithCount>> {
        return dao.observeCategoriesWithCount()
    }

    fun observePhrasesByCategory(categoryId: Int): Flow<List<PhraseEntity>> {
        return dao.observePhrasesByCategory(categoryId)
    }

    fun searchPhrases(keyword: String): Flow<List<PhraseEntity>> {
        return dao.searchAllPhrases(keyword.trim())
    }
}
