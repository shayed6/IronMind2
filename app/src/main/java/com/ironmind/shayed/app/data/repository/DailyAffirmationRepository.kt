package com.ironmind.shayed.app.data.repository

import com.ironmind.shayed.app.data.local.dao.DailyAffirmationDao
import com.ironmind.shayed.app.data.local.entity.DailyAffirmationEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

interface DailyAffirmationRepository {
    fun getAllAffirmations(): Flow<List<DailyAffirmationEntity>>
    fun getFavoriteAffirmations(): Flow<List<DailyAffirmationEntity>>
    fun getAffirmationsByCategory(category: String): Flow<List<DailyAffirmationEntity>>
    fun getAffirmationById(id: Long): Flow<DailyAffirmationEntity?>
    fun getAffirmationCount(): Flow<Int>
    fun getDailyFeaturedAffirmation(date: LocalDate = LocalDate.now()): Flow<DailyAffirmationEntity?>
    suspend fun saveAffirmation(
        quote: String,
        author: String = "",
        category: String = DailyAffirmationEntity.CATEGORY_CUSTOM,
        isFavorite: Boolean = false,
        id: Long = 0L,
        isUserCreated: Boolean = true
    ): Long
    suspend fun upsertAffirmation(affirmation: DailyAffirmationEntity): Long
    suspend fun toggleFavorite(id: Long, isFavorite: Boolean)
    suspend fun deleteAffirmation(id: Long)
    suspend fun clearAllAffirmations()
    suspend fun seedDefaultAffirmationsIfEmpty(defaults: List<DailyAffirmationEntity>)
}

@Singleton
class DailyAffirmationRepositoryImpl @Inject constructor(
    private val dailyAffirmationDao: DailyAffirmationDao
) : DailyAffirmationRepository {

    override fun getAllAffirmations(): Flow<List<DailyAffirmationEntity>> =
        dailyAffirmationDao.getAllAffirmations()

    override fun getFavoriteAffirmations(): Flow<List<DailyAffirmationEntity>> =
        dailyAffirmationDao.getFavoriteAffirmations()

    override fun getAffirmationsByCategory(category: String): Flow<List<DailyAffirmationEntity>> =
        dailyAffirmationDao.getAffirmationsByCategory(category)

    override fun getAffirmationById(id: Long): Flow<DailyAffirmationEntity?> =
        dailyAffirmationDao.getAffirmationById(id)

    override fun getAffirmationCount(): Flow<Int> =
        dailyAffirmationDao.getAffirmationCount()

    override fun getDailyFeaturedAffirmation(date: LocalDate): Flow<DailyAffirmationEntity?> =
        dailyAffirmationDao.getAllAffirmations().map { all ->
            if (all.isEmpty()) {
                null
            } else {
                val favorites = all.filter { it.isFavorite }
                val pool = favorites.ifEmpty { all }
                val index = Math.floorMod(date.toEpochDay(), pool.size)
                pool[index]
            }
        }

    override suspend fun saveAffirmation(
        quote: String,
        author: String,
        category: String,
        isFavorite: Boolean,
        id: Long,
        isUserCreated: Boolean
    ): Long {
        val trimmedQuote = quote.trim()
        require(trimmedQuote.isNotEmpty()) { "Affirmation quote cannot be blank." }
        val normalizedCategory = category.trim().ifEmpty { DailyAffirmationEntity.CATEGORY_CUSTOM }
        val now = System.currentTimeMillis()
        val existing = if (id > 0L) dailyAffirmationDao.getAffirmationByIdOnce(id) else null
        val entity = DailyAffirmationEntity(
            id = id,
            quote = trimmedQuote,
            author = author.trim(),
            category = normalizedCategory,
            isFavorite = isFavorite,
            isUserCreated = existing?.isUserCreated ?: isUserCreated,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now
        )
        return dailyAffirmationDao.upsertAffirmation(entity)
    }

    override suspend fun upsertAffirmation(affirmation: DailyAffirmationEntity): Long {
        val trimmedQuote = affirmation.quote.trim()
        require(trimmedQuote.isNotEmpty()) { "Affirmation quote cannot be blank." }
        return dailyAffirmationDao.upsertAffirmation(
            affirmation.copy(
                quote = trimmedQuote,
                author = affirmation.author.trim(),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    override suspend fun toggleFavorite(id: Long, isFavorite: Boolean) {
        dailyAffirmationDao.setFavorite(id = id, isFavorite = isFavorite)
    }

    override suspend fun deleteAffirmation(id: Long) {
        dailyAffirmationDao.deleteById(id)
    }

    override suspend fun clearAllAffirmations() {
        dailyAffirmationDao.deleteAll()
    }

    override suspend fun seedDefaultAffirmationsIfEmpty(defaults: List<DailyAffirmationEntity>) {
        if (defaults.isEmpty()) return
        if (dailyAffirmationDao.getCountOnce() == 0) {
            dailyAffirmationDao.insertAll(defaults)
        }
    }
}
