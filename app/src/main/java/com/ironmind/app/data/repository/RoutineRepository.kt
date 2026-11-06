package com.ironmind.app.data.repository

import com.ironmind.app.data.local.dao.RoutineDao
import com.ironmind.app.data.local.entity.RoutineItemEntity
import com.ironmind.app.data.local.entity.RoutinePeriod
import com.ironmind.app.data.local.entity.RoutinePreset
import com.ironmind.app.data.local.entity.RoutineTemplateEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

interface RoutineRepository {
    fun getTemplatesForPreset(preset: RoutinePreset): Flow<List<RoutineTemplateEntity>>
    fun getItemsForTemplate(templateId: Long): Flow<List<RoutineItemEntity>>
    fun getAllRoutineItems(): Flow<List<RoutineItemEntity>>
    suspend fun ensureDefaultTemplates()
    suspend fun upsertRoutineItem(item: RoutineItemEntity): Long
    suspend fun deleteRoutineItem(item: RoutineItemEntity)
    suspend fun setItemDoneToday(id: Long, done: Boolean)
    suspend fun resetDoneToday()
}

@Singleton
class RoutineRepositoryImpl @Inject constructor(
    private val routineDao: RoutineDao
) : RoutineRepository {

    override fun getTemplatesForPreset(preset: RoutinePreset): Flow<List<RoutineTemplateEntity>> {
        return routineDao.getTemplatesForPreset(preset)
    }

    override fun getItemsForTemplate(templateId: Long): Flow<List<RoutineItemEntity>> {
        return routineDao.getItemsForTemplate(templateId)
    }

    override fun getAllRoutineItems(): Flow<List<RoutineItemEntity>> {
        return routineDao.getAllRoutineItems()
    }

    override suspend fun ensureDefaultTemplates() {
        val existing = routineDao.getAllTemplates().first()
        if (existing.isEmpty()) {
            val presets = listOf(RoutinePreset.WORKDAY, RoutinePreset.STUDY_DAY, RoutinePreset.WEEKEND)
            val periods = listOf(RoutinePeriod.MORNING, RoutinePeriod.AFTERNOON, RoutinePeriod.NIGHT)

            presets.forEach { preset ->
                periods.forEach { period ->
                    val name = when (preset) {
                        RoutinePreset.WORKDAY -> when (period) {
                            RoutinePeriod.MORNING -> "Workday Morning"
                            RoutinePeriod.AFTERNOON -> "Workday Focus"
                            RoutinePeriod.NIGHT -> "Workday Wind-down"
                        }
                        RoutinePreset.STUDY_DAY -> when (period) {
                            RoutinePeriod.MORNING -> "Deep Study Morning"
                            RoutinePeriod.AFTERNOON -> "Study Sprint & Review"
                            RoutinePeriod.NIGHT -> "Retention Wind-down"
                        }
                        RoutinePreset.WEEKEND -> when (period) {
                            RoutinePeriod.MORNING -> "Weekend Awakening"
                            RoutinePeriod.AFTERNOON -> "Active Recreation"
                            RoutinePeriod.NIGHT -> "Sunday Weekly Prep"
                        }
                    }

                    val templateId = routineDao.insertTemplate(
                        RoutineTemplateEntity(
                            period = period,
                            preset = preset,
                            name = name
                        )
                    )

                    // Seed default items for Workday Morning, Afternoon, Night
                    if (preset == RoutinePreset.WORKDAY) {
                        when (period) {
                            RoutinePeriod.MORNING -> {
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "Drink 500ml cold water", orderIndex = 0, durationMinutes = 2))
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "5-min box breathing & sunlight", orderIndex = 1, durationMinutes = 5))
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "Identify #1 most important task", orderIndex = 2, durationMinutes = 5))
                            }
                            RoutinePeriod.AFTERNOON -> {
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "10-minute posture & screen break", orderIndex = 0, durationMinutes = 10))
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "Hydration & protein fuel check", orderIndex = 1, durationMinutes = 5))
                            }
                            RoutinePeriod.NIGHT -> {
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "Screen curfew 45m before sleep", orderIndex = 0, durationMinutes = 45))
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "Review wins & plan tomorrow", orderIndex = 1, durationMinutes = 10))
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "Cool room & dark sanctuary prep", orderIndex = 2, durationMinutes = 5))
                            }
                        }
                    } else if (preset == RoutinePreset.STUDY_DAY) {
                        when (period) {
                            RoutinePeriod.MORNING -> {
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "Review flashcards / spaced repetition", orderIndex = 0, durationMinutes = 15))
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "Set study goals & eliminate distractions", orderIndex = 1, durationMinutes = 5))
                            }
                            RoutinePeriod.AFTERNOON -> {
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "Feynman technique concept recap", orderIndex = 0, durationMinutes = 20))
                            }
                            RoutinePeriod.NIGHT -> {
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "Organize notes & clear study desk", orderIndex = 0, durationMinutes = 10))
                            }
                        }
                    } else if (preset == RoutinePreset.WEEKEND) {
                        when (period) {
                            RoutinePeriod.MORNING -> {
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "Outdoor walk or vigorous workout", orderIndex = 0, durationMinutes = 45))
                            }
                            RoutinePeriod.AFTERNOON -> {
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "Pursue creative project / hobby", orderIndex = 0, durationMinutes = 60))
                            }
                            RoutinePeriod.NIGHT -> {
                                routineDao.upsertRoutineItem(RoutineItemEntity(templateId = templateId, title = "Weekly review & calendar prep", orderIndex = 0, durationMinutes = 20))
                            }
                        }
                    }
                }
            }
        }
    }

    override suspend fun upsertRoutineItem(item: RoutineItemEntity): Long {
        return routineDao.upsertRoutineItem(item)
    }

    override suspend fun deleteRoutineItem(item: RoutineItemEntity) {
        routineDao.deleteRoutineItem(item)
    }

    override suspend fun setItemDoneToday(id: Long, done: Boolean) {
        routineDao.setItemDoneToday(id, done)
    }

    override suspend fun resetDoneToday() {
        routineDao.resetDoneToday()
    }
}
