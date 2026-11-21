package com.ironmind.shayed.app.data.local.entity

import androidx.room.*
import java.time.LocalDate

enum class TaskPriority {
    LOW,
    MEDIUM,
    HIGH
}

enum class GoalTimeframe {
    SHORT_TERM,
    MONTHLY,
    LONG_TERM
}

@Entity(
    tableName = "tasks",
    indices = [
        Index(value = ["done"]),
        Index(value = ["dueDate"]),
        Index(value = ["priority"]),
        Index(value = ["goalId"])
    ]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val dueDate: LocalDate? = null,
    val recurring: Boolean = false,
    val done: Boolean = false,
    val goalId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "goals",
    indices = [
        Index(value = ["category"]),
        Index(value = ["completed"]),
        Index(value = ["timeframe"])
    ]
)
data class GoalEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val category: String, // e.g. "Discipline", "Fitness", "Career", "Mindset"
    val timeframe: GoalTimeframe = GoalTimeframe.MONTHLY,
    val targetDate: LocalDate? = null,
    val progress: Float = 0f, // 0 to 100
    val completed: Boolean = false,
    val lessonLearned: String? = null,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "milestones",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["goalId"])
    ]
)
data class MilestoneEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val goalId: Long,
    val title: String,
    val done: Boolean = false,
    val orderIndex: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
