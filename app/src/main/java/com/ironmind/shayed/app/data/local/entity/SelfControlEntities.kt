package com.ironmind.shayed.app.data.local.entity

import androidx.room.*
import java.time.LocalDateTime

enum class SelfControlEventType {
    URGE,
    SLIP,
    CHECKIN,
    EMERGENCY_SURF
}

@Entity(
    tableName = "self_control_commitments",
    indices = [
        Index(value = ["active"]),
        Index(value = ["startDate"])
    ]
)
data class SelfControlCommitmentEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String = "NoFap Tracker",
    val startDate: LocalDateTime = LocalDateTime.now(),
    val targetDays: Int = 30,
    val active: Boolean = true,
    val userBenefits: String = "Clearer focus,More daily energy,Emotional stability,Deeper self-respect", // comma-separated
    val trustedContactName: String = "",
    val trustedContactPhone: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "self_control_events",
    foreignKeys = [
        ForeignKey(
            entity = SelfControlCommitmentEntity::class,
            parentColumns = ["id"],
            childColumns = ["commitmentId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["commitmentId"]),
        Index(value = ["dateTime"]),
        Index(value = ["type"])
    ]
)
data class SelfControlEventEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val commitmentId: Long,
    val dateTime: LocalDateTime = LocalDateTime.now(),
    val type: SelfControlEventType,
    val intensity: Int = 5, // 1 to 10
    val trigger: String? = null,
    val mood: String? = null,
    val note: String? = null,
    val whatHelpsNextTime: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
