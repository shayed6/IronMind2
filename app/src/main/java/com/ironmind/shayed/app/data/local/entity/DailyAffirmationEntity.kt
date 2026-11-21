package com.ironmind.shayed.app.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "daily_affirmations",
    indices = [
        Index(value = ["isFavorite"]),
        Index(value = ["category"]),
        Index(value = ["createdAt"])
    ]
)
data class DailyAffirmationEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val quote: String,
    val author: String = "",
    val category: String = CATEGORY_DISCIPLINE,
    val isFavorite: Boolean = false,
    val isUserCreated: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    companion object {
        const val CATEGORY_DISCIPLINE = "DISCIPLINE"
        const val CATEGORY_MINDSET = "MINDSET"
        const val CATEGORY_RESILIENCE = "RESILIENCE"
        const val CATEGORY_FOCUS = "FOCUS"
        const val CATEGORY_CUSTOM = "CUSTOM"

        val ALL_CATEGORIES = listOf(
            CATEGORY_DISCIPLINE,
            CATEGORY_MINDSET,
            CATEGORY_RESILIENCE,
            CATEGORY_FOCUS,
            CATEGORY_CUSTOM
        )
    }
}
