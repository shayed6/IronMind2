package com.ironmind.shayed.app.ui.viewmodel

import java.time.LocalTime

enum class ReligionType {
    NONE,
    MUSLIM,
    HINDU,
    CHRISTIAN,
    BUDDHIST,
    OTHER
}

data class ScheduleItem(
    val id: String,
    val nameRes: Int,
    val nameEnFallback: String,
    val nameBnFallback: String,
    val time: LocalTime,
    val isReminderEnabled: Boolean,
    val isDone: Boolean,
    val isNext: Boolean = false,
    val subtitle: String? = null
)
