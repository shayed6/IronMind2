package com.ironmind.shayed.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Initial foundation entity for Room database (100% offline local storage).
 * Represents the guest profile and initial onboarding configuration.
 */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey
    val id: String = "guest_warrior",
    val isOnboardingCompleted: Boolean = false,
    val selectedFocusAreas: String = "", // Comma-separated (e.g., Discipline, Habits)
    val customTrackerName: String = "NoFap Tracker",
    val createdAt: Long = System.currentTimeMillis()
)
