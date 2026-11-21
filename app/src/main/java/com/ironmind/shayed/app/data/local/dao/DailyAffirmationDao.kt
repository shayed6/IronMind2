package com.ironmind.shayed.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ironmind.shayed.app.data.local.entity.DailyAffirmationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyAffirmationDao {

    @Query("SELECT * FROM daily_affirmations ORDER BY isFavorite DESC, createdAt DESC")
    fun getAllAffirmations(): Flow<List<DailyAffirmationEntity>>

    @Query("SELECT * FROM daily_affirmations WHERE isFavorite = 1 ORDER BY updatedAt DESC, createdAt DESC")
    fun getFavoriteAffirmations(): Flow<List<DailyAffirmationEntity>>

    @Query("SELECT * FROM daily_affirmations WHERE category = :category ORDER BY isFavorite DESC, createdAt DESC")
    fun getAffirmationsByCategory(category: String): Flow<List<DailyAffirmationEntity>>

    @Query("SELECT * FROM daily_affirmations WHERE id = :id LIMIT 1")
    fun getAffirmationById(id: Long): Flow<DailyAffirmationEntity?>

    @Query("SELECT * FROM daily_affirmations WHERE id = :id LIMIT 1")
    suspend fun getAffirmationByIdOnce(id: Long): DailyAffirmationEntity?

    @Query("SELECT COUNT(*) FROM daily_affirmations")
    fun getAffirmationCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM daily_affirmations")
    suspend fun getCountOnce(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAffirmation(affirmation: DailyAffirmationEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(affirmations: List<DailyAffirmationEntity>)

    @Query("UPDATE daily_affirmations SET isFavorite = :isFavorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, isFavorite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM daily_affirmations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM daily_affirmations")
    suspend fun deleteAll()
}
