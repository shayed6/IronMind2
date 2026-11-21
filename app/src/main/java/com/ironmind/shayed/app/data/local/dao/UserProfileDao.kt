package com.ironmind.shayed.app.data.local.dao

import androidx.room.*
import com.ironmind.shayed.app.data.local.entity.UserProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface UserProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = :id LIMIT 1")
    fun getUserProfile(id: String = "guest_warrior"): Flow<UserProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(profile: UserProfileEntity)

    @Query("UPDATE user_profile SET isOnboardingCompleted = :completed WHERE id = :id")
    suspend fun setOnboardingCompleted(completed: Boolean, id: String = "guest_warrior")

    @Query("DELETE FROM user_profile")
    suspend fun clearProfile()
}
