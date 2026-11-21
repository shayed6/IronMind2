package com.ironmind.shayed.app.data.repository

import com.ironmind.shayed.app.data.local.dao.TaskDao
import com.ironmind.shayed.app.data.local.entity.TaskEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface TaskRepository {
    fun getAllTasks(): Flow<List<TaskEntity>>
    fun getPendingTasks(): Flow<List<TaskEntity>>
    fun getTasksForGoal(goalId: Long): Flow<List<TaskEntity>>
    suspend fun upsertTask(task: TaskEntity): Long
    suspend fun setTaskDone(id: Long, done: Boolean)
    suspend fun deleteTask(task: TaskEntity)
}

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val taskDao: TaskDao
) : TaskRepository {

    override fun getAllTasks(): Flow<List<TaskEntity>> {
        return taskDao.getAllTasks()
    }

    override fun getPendingTasks(): Flow<List<TaskEntity>> {
        return taskDao.getPendingTasks()
    }

    override fun getTasksForGoal(goalId: Long): Flow<List<TaskEntity>> {
        return taskDao.getTasksForGoal(goalId)
    }

    override suspend fun upsertTask(task: TaskEntity): Long {
        return taskDao.upsertTask(task)
    }

    override suspend fun setTaskDone(id: Long, done: Boolean) {
        taskDao.setTaskDone(id, done)
    }

    override suspend fun deleteTask(task: TaskEntity) {
        taskDao.deleteTask(task)
    }
}
