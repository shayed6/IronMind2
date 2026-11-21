package com.ironmind.shayed.app.data.local.entity

import androidx.room.*
import java.time.LocalDate

enum class HabitType {
    GOOD,
    AVOID
}

enum class ScheduleType {
    DAILY,
    WEEKDAYS,
    WEEKLY
}

enum class HabitLogStatus {
    DONE,
    MISSED,
    SKIPPED
}

@Entity(
    tableName = "habits",
    indices = [
        Index(value = ["archived"]),
        Index(value = ["createdAt"])
    ]
)
data class HabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val icon: String,
    val type: HabitType = HabitType.GOOD,
    val scheduleType: ScheduleType = ScheduleType.DAILY,
    val weekdaysMask: Int = 127, // Bitmask: Mon(1), Tue(2), Wed(4), Thu(8), Fri(16), Sat(32), Sun(64)
    val reminderTime: String? = null, // e.g. "08:00"
    val graceDaysAllowed: Int = 0,
    val archived: Boolean = false,
    val goalId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["habitId"]),
        Index(value = ["date"]),
        Index(value = ["habitId", "date"], unique = true)
    ]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val habitId: Long,
    val date: LocalDate,
    val status: HabitLogStatus = HabitLogStatus.DONE,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
