package com.ironmind.shayed.app.data.repository

import com.ironmind.shayed.app.data.local.dao.GoalDao
import com.ironmind.shayed.app.data.local.dao.HabitDao
import com.ironmind.shayed.app.data.local.dao.TaskDao
import com.ironmind.shayed.app.data.local.entity.GoalEntity
import com.ironmind.shayed.app.data.local.entity.MilestoneEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

interface GoalRepository {
    fun getAllGoals(): Flow<List<GoalEntity>>
    fun getActiveGoals(): Flow<List<GoalEntity>>
    fun getArchivedGoals(): Flow<List<GoalEntity>>
    fun getMilestonesForGoal(goalId: Long): Flow<List<MilestoneEntity>>
    fun getAllMilestones(): Flow<List<MilestoneEntity>>
    suspend fun upsertGoal(goal: GoalEntity): Long
    suspend fun upsertMilestone(milestone: MilestoneEntity): Long
    suspend fun setMilestoneDone(goalId: Long, milestoneId: Long, done: Boolean)
    suspend fun deleteMilestone(milestone: MilestoneEntity)
    suspend fun completeGoalWithLesson(id: Long, lesson: String)
    suspend fun deleteGoal(goal: GoalEntity)
    suspend fun recalculateGoalProgress(goalId: Long)
}

@Singleton
class GoalRepositoryImpl @Inject constructor(
    private val goalDao: GoalDao,
    private val taskDao: TaskDao,
    private val habitDao: HabitDao
) : GoalRepository {

    override fun getAllGoals(): Flow<List<GoalEntity>> = goalDao.getAllGoals()
    override fun getActiveGoals(): Flow<List<GoalEntity>> = goalDao.getActiveGoals()
    override fun getArchivedGoals(): Flow<List<GoalEntity>> = goalDao.getArchivedGoals()
    override fun getMilestonesForGoal(goalId: Long): Flow<List<MilestoneEntity>> = goalDao.getMilestonesForGoal(goalId)
    override fun getAllMilestones(): Flow<List<MilestoneEntity>> = goalDao.getAllMilestones()

    override suspend fun upsertGoal(goal: GoalEntity): Long {
        val id = goalDao.upsertGoal(goal)
        recalculateGoalProgress(if (goal.id != 0L) goal.id else id)
        return id
    }

    override suspend fun upsertMilestone(milestone: MilestoneEntity): Long {
        val id = goalDao.upsertMilestone(milestone)
        recalculateGoalProgress(milestone.goalId)
        return id
    }

    override suspend fun setMilestoneDone(goalId: Long, milestoneId: Long, done: Boolean) {
        goalDao.setMilestoneDone(milestoneId, done)
        recalculateGoalProgress(goalId)
    }

    override suspend fun deleteMilestone(milestone: MilestoneEntity) {
        goalDao.deleteMilestone(milestone)
        recalculateGoalProgress(milestone.goalId)
    }

    override suspend fun completeGoalWithLesson(id: Long, lesson: String) {
        goalDao.completeGoalWithLesson(id, lesson)
    }

    override suspend fun deleteGoal(goal: GoalEntity) {
        goalDao.deleteGoal(goal)
    }

    /**
     * Dynamically calculates progress from:
     * 1. Milestone completion ratio
     * 2. Linked tasks completion ratio
     */
    override suspend fun recalculateGoalProgress(goalId: Long) {
        val milestones = goalDao.getMilestonesForGoal(goalId).first()
        val linkedTasks = taskDao.getTasksForGoal(goalId).first()

        val totalUnits = milestones.size + linkedTasks.size
        if (totalUnits == 0) return

        val completedUnits = milestones.count { it.done } + linkedTasks.count { it.done }
        val calculatedProgress = (completedUnits.toFloat() / totalUnits.toFloat()) * 100f
        goalDao.updateGoalProgress(goalId, calculatedProgress)
    }
}
