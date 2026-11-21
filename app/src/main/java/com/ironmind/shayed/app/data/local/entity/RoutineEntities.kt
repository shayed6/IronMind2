package com.ironmind.shayed.app.data.local.entity

import androidx.room.*

enum class RoutinePeriod {
    MORNING,
    AFTERNOON,
    NIGHT
}

enum class RoutinePreset {
    WORKDAY,
    STUDY_DAY,
    WEEKEND
}

@Entity(
    tableName = "routine_templates",
    indices = [
        Index(value = ["preset", "period"], unique = true)
    ]
)
data class RoutineTemplateEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val period: RoutinePeriod,
    val preset: RoutinePreset = RoutinePreset.WORKDAY,
    val name: String,
    val active: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "routine_items",
    foreignKeys = [
        ForeignKey(
            entity = RoutineTemplateEntity::class,
            parentColumns = ["id"],
            childColumns = ["templateId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["templateId"]),
        Index(value = ["templateId", "orderIndex"])
    ]
)
data class RoutineItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val templateId: Long,
    val title: String,
    val orderIndex: Int = 0,
    val doneToday: Boolean = false,
    val durationMinutes: Int? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
