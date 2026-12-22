package com.example.tagaloggo.data.local.db.dao

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.example.tagaloggo.data.local.db.entity.PhraseCategoryEntity
import com.example.tagaloggo.data.local.db.entity.PhraseEntity
import kotlinx.coroutines.flow.Flow

/**
 * Proyeksi kartu kategori Phrasebook beserta jumlah frasa di dalamnya (REQ-54).
 */
data class CategoryWithCount(
    @ColumnInfo(name = "id") val id: Int,
    @ColumnInfo(name = "name") val name: String,
    @ColumnInfo(name = "icon_key") val iconKey: String,
    @ColumnInfo(name = "sort_order") val sortOrder: Int,
    @ColumnInfo(name = "phrase_count") val phraseCount: Int
)

@Dao
interface PhrasebookDao {

    @Query("SELECT COUNT(*) FROM phrase_category")
    suspend fun getCategoryCount(): Int

    @Query("SELECT COUNT(*) FROM phrase")
    suspend fun getPhraseCount(): Int

    /**
     * Menggunakan @Upsert agar proses seeding ulang tidak memicu DELETE CASCADE / SET NULL
     * pada tabel phrase maupun bookmark milik pengguna (SRS REQ-52, BR-12).
     */
    @Upsert
    suspend fun insertCategories(categories: List<PhraseCategoryEntity>)

    @Upsert
    suspend fun insertPhrases(phrases: List<PhraseEntity>)

    @Query(
        """
        SELECT c.id, c.name, c.icon_key, c.sort_order, COUNT(p.id) AS phrase_count
        FROM phrase_category c
        LEFT JOIN phrase p ON p.category_id = c.id
        GROUP BY c.id
        ORDER BY c.sort_order ASC
        """
    )
    fun observeCategoriesWithCount(): Flow<List<CategoryWithCount>>

    @Query("SELECT * FROM phrase WHERE category_id = :categoryId ORDER BY id ASC")
    fun observePhrasesByCategory(categoryId: Int): Flow<List<PhraseEntity>>

    @Query(
        """
        SELECT * FROM phrase
        WHERE indonesian_text LIKE '%' || :keyword || '%' COLLATE NOCASE
           OR tagalog_text LIKE '%' || :keyword || '%' COLLATE NOCASE
        ORDER BY category_id ASC, id ASC
        """
    )
    fun searchAllPhrases(keyword: String): Flow<List<PhraseEntity>>
}
