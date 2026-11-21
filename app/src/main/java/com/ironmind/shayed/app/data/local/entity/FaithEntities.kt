package com.ironmind.shayed.app.data.local.entity

import androidx.room.*
import java.time.LocalDate

@Entity(
    tableName = "faith_logs",
    indices = [
        Index(value = ["date"]),
        Index(value = ["itemId"]),
        Index(value = ["date", "itemId"], unique = true)
    ]
)
data class FaithLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: LocalDate,
    val itemId: String,
    val completedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "custom_faith_items",
    indices = [
        Index(value = ["createdAt"])
    ]
)
data class CustomFaithItemEntity(
    @PrimaryKey
    val id: String,
    val nameEn: String,
    val nameBn: String,
    val timeType: String, // "FIXED" or "SUN_RELATIVE"
    val fixedTime: String? = null, // "HH:mm" e.g. "06:30"
    val sunEvent: String? = null, // "SUNRISE", "SUNSET", "SOLAR_NOON"
    val offsetMinutes: Int = 0, // e.g. -30 for 30m before sunrise
    val weekdaysMask: Int = 127, // Bitmask: Mon(1), Tue(2), Wed(4), Thu(8), Fri(16), Sat(32), Sun(64)
    val reminderEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
