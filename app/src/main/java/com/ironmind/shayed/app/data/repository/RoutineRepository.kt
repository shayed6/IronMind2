package com.ironmind.shayed.app.data.repository

import com.ironmind.shayed.app.data.local.dao.RoutineDao
import com.ironmind.shayed.app.data.local.entity.RoutineItemEntity
import com.ironmind.shayed.app.data.local.entity.RoutinePeriod
import com.ironmind.shayed.app.data.local.entity.RoutinePreset
import com.ironmind.shayed.app.data.local.entity.RoutineTemplateEntity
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
