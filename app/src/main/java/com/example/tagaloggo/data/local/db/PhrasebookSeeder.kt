package com.example.tagaloggo.data.local.db

import android.content.Context
import com.example.tagaloggo.data.local.db.entity.PhraseCategoryEntity
import com.example.tagaloggo.data.local.db.entity.PhraseEntity
import com.example.tagaloggo.data.local.db.entity.TranslationCacheEntity
import com.example.tagaloggo.util.AppConfig
import com.example.tagaloggo.util.HashUtils
import com.google.gson.Gson
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets

private data class PhrasebookSeedPayload(
    @SerializedName("categories") val categories: List<SeedCategoryDto> = emptyList(),
    @SerializedName("phrases") val phrases: List<SeedPhraseDto> = emptyList()
)

private data class SeedCategoryDto(
    @SerializedName("id") val id: Int,
    @SerializedName("name") val name: String,
    @SerializedName("icon_key") val iconKey: String,
    @SerializedName("sort_order") val sortOrder: Int
)

private data class SeedPhraseDto(
    @SerializedName("id") val id: Int,
    @SerializedName("category_id") val categoryId: Int,
    @SerializedName("indonesian_text") val indonesianText: String,
    @SerializedName("tagalog_text") val tagalogText: String,
    @SerializedName("note") val note: String? = null
)

/**
 * Memuat data awal 6 kategori dan 72 frasa terverifikasi dari assets/phrasebook_seed.json
 * ke dalam Room Database secara idempoten tanpa menghapus bookmark milik pengguna
 * sesuai SRS REQ-52, REQ-53, BR-12, dan Bab 6.
 */
object PhrasebookSeeder {

    private const val SEED_ASSET_FILE = "phrasebook_seed.json"
    private const val MIN_EXPECTED_CATEGORIES = 6
    private const val MIN_EXPECTED_PHRASES = 72
    private val seedMutex = Mutex()

    suspend fun ensureSeeded(context: Context, database: TagalogGoDatabase) = seedMutex.withLock {
        val phrasebookDao = database.phrasebookDao()
        if (phrasebookDao.getCategoryCount() >= MIN_EXPECTED_CATEGORIES &&
            phrasebookDao.getPhraseCount() >= MIN_EXPECTED_PHRASES
        ) {
            return@withLock
        }

        val payload = context.assets.open(SEED_ASSET_FILE).use { stream ->
            InputStreamReader(stream, StandardCharsets.UTF_8).use { reader ->
                Gson().fromJson(reader, PhrasebookSeedPayload::class.java)
            }
        } ?: return@withLock

        val categoryEntities = payload.categories.map { dto ->
            PhraseCategoryEntity(
                id = dto.id,
                name = dto.name,
                iconKey = dto.iconKey,
                sortOrder = dto.sortOrder
            )
        }

        val phraseEntities = payload.phrases.map { dto ->
            PhraseEntity(
                id = dto.id,
                categoryId = dto.categoryId,
                indonesianText = dto.indonesianText,
                tagalogText = dto.tagalogText,
                note = dto.note
            )
        }

        phrasebookDao.insertCategories(categoryEntities)
        phrasebookDao.insertPhrases(phraseEntities)

        // Pre-warm translation_cache dua arah untuk frasa terverifikasi (REQ-22)
        val cacheDao = database.cacheDao()
        val now = System.currentTimeMillis()
        for (phrase in phraseEntities) {
            val idToTlKey = HashUtils.translationCacheKey(
                AppConfig.LANG_INDONESIAN,
                AppConfig.LANG_TAGALOG,
                phrase.indonesianText
            )
            cacheDao.upsertTranslationCache(
                TranslationCacheEntity(
                    cacheKey = idToTlKey,
                    translatedText = phrase.tagalogText,
                    createdAt = now
                )
            )
            // Simpan juga varian tanpa tanda baca akhir agar ketikan santai langsung kena cache
            val cleanIndo = phrase.indonesianText.trimEnd('.', '!', '?')
            if (cleanIndo != phrase.indonesianText && cleanIndo.isNotBlank()) {
                val cleanKey = HashUtils.translationCacheKey(
                    AppConfig.LANG_INDONESIAN,
                    AppConfig.LANG_TAGALOG,
                    cleanIndo
                )
                cacheDao.upsertTranslationCache(
                    TranslationCacheEntity(
                        cacheKey = cleanKey,
                        translatedText = phrase.tagalogText,
                        createdAt = now
                    )
                )
            }

            val tlToIdKey = HashUtils.translationCacheKey(
                AppConfig.LANG_TAGALOG,
                AppConfig.LANG_INDONESIAN,
                phrase.tagalogText
            )
            cacheDao.upsertTranslationCache(
                TranslationCacheEntity(
                    cacheKey = tlToIdKey,
                    translatedText = phrase.indonesianText,
                    createdAt = now
                )
            )
            val cleanTl = phrase.tagalogText.trimEnd('.', '!', '?')
            if (cleanTl != phrase.tagalogText && cleanTl.isNotBlank()) {
                val cleanTlKey = HashUtils.translationCacheKey(
                    AppConfig.LANG_TAGALOG,
                    AppConfig.LANG_INDONESIAN,
                    cleanTl
                )
                cacheDao.upsertTranslationCache(
                    TranslationCacheEntity(
                        cacheKey = cleanTlKey,
                        translatedText = phrase.indonesianText,
                        createdAt = now
                    )
                )
            }
        }
    }
}
