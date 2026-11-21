package com.ironmind.shayed.app.data.repository

import android.content.Context
import com.ironmind.shayed.app.data.local.dao.LessonProgressDao
import com.ironmind.shayed.app.data.local.dao.UserStatsDao
import com.ironmind.shayed.app.data.local.entity.LessonProgressEntity
import com.ironmind.shayed.app.util.XpRules
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import javax.inject.Inject
import javax.inject.Singleton

data class Lesson(
    val id: String,
    val category: String,
    val estimatedMinutes: Int,
    val titleEn: String,
    val titleBn: String,
    val bodyEn: String,
    val bodyBn: String,
    val exerciseEn: String,
    val exerciseBn: String
)

data class LessonWithProgress(
    val lesson: Lesson,
    val completed: Boolean = false,
    val bookmarked: Boolean = false,
    val lastReadAt: Long = 0L
)

interface LearningRepository {
    fun getLessonsWithProgress(): Flow<List<LessonWithProgress>>
    fun getBookmarkedLessons(): Flow<List<LessonWithProgress>>
    fun getLessonById(id: String): Flow<LessonWithProgress?>
    suspend fun toggleBookmark(lessonId: String)
    suspend fun toggleCompleted(lessonId: String): Boolean
}

@Singleton
class LearningRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val lessonProgressDao: LessonProgressDao,
    private val userStatsDao: UserStatsDao
) : LearningRepository {

    // Cache the static 20 lessons loaded from assets
    private val cachedLessons: List<Lesson> by lazy {
        loadLessonsFromAssets()
    }

    private fun loadLessonsFromAssets(): List<Lesson> {
        val list = mutableListOf<Lesson>()
        try {
            val jsonString = context.assets.open("lessons.json").bufferedReader().use { it.readText() }
            val jsonArray = JSONArray(jsonString)
            for (i in 0 until jsonArray.length()) {
                val obj = jsonArray.getJSONObject(i)
                list.add(
                    Lesson(
                        id = obj.getString("id"),
                        category = obj.getString("category"),
                        estimatedMinutes = obj.getInt("estimatedMinutes"),
                        titleEn = obj.getString("titleEn"),
                        titleBn = obj.getString("titleBn"),
                        bodyEn = obj.getString("bodyEn"),
                        bodyBn = obj.getString("bodyBn"),
                        exerciseEn = obj.getString("exerciseEn"),
                        exerciseBn = obj.getString("exerciseBn")
                    )
                )
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return list
    }

    override fun getLessonsWithProgress(): Flow<List<LessonWithProgress>> {
        return lessonProgressDao.getAllProgress().map { progressList ->
            val progressMap = progressList.associateBy { it.lessonId }
            cachedLessons.map { lesson ->
                val progress = progressMap[lesson.id]
                LessonWithProgress(
                    lesson = lesson,
                    completed = progress?.completed ?: false,
                    bookmarked = progress?.bookmarked ?: false,
                    lastReadAt = progress?.lastReadAt ?: 0L
                )
            }
        }.flowOn(Dispatchers.IO)
    }

    override fun getBookmarkedLessons(): Flow<List<LessonWithProgress>> {
        return lessonProgressDao.getBookmarkedLessons().map { bookmarkedList ->
            val bookmarkSet = bookmarkedList.map { it.lessonId }.toSet()
            val progressMap = bookmarkedList.associateBy { it.lessonId }
            cachedLessons
                .filter { bookmarkSet.contains(it.id) }
                .map { lesson ->
                    val p = progressMap[lesson.id]
                    LessonWithProgress(
                        lesson = lesson,
                        completed = p?.completed ?: false,
                        bookmarked = true,
                        lastReadAt = p?.lastReadAt ?: 0L
                    )
                }
        }.flowOn(Dispatchers.IO)
    }

    override fun getLessonById(id: String): Flow<LessonWithProgress?> {
        return lessonProgressDao.getLessonProgress(id).map { progress ->
            val lesson = cachedLessons.find { it.id == id } ?: return@map null
            LessonWithProgress(
                lesson = lesson,
                completed = progress?.completed ?: false,
                bookmarked = progress?.bookmarked ?: false,
                lastReadAt = progress?.lastReadAt ?: 0L
            )
        }.flowOn(Dispatchers.IO)
    }

    override suspend fun toggleBookmark(lessonId: String) {
        withContext(Dispatchers.IO) {
            val existing = lessonProgressDao.getLessonProgress(lessonId).first()
            if (existing == null) {
                lessonProgressDao.upsertLessonProgress(
                    LessonProgressEntity(
                        lessonId = lessonId,
                        completed = false,
                        bookmarked = true,
                        lastReadAt = System.currentTimeMillis()
                    )
                )
            } else {
                lessonProgressDao.updateBookmark(
                    lessonId = lessonId,
                    bookmarked = !existing.bookmarked,
                    timestamp = System.currentTimeMillis()
                )
            }
        }
    }

    override suspend fun toggleCompleted(lessonId: String): Boolean = withContext(Dispatchers.IO) {
        val existing = lessonProgressDao.getLessonProgress(lessonId).first()
        val willBeCompleted = if (existing == null) true else !existing.completed

        if (existing == null) {
            lessonProgressDao.upsertLessonProgress(
                LessonProgressEntity(
                    lessonId = lessonId,
                    completed = true,
                    bookmarked = false,
                    lastReadAt = System.currentTimeMillis()
                )
            )
        } else {
            lessonProgressDao.updateCompletion(
                lessonId = lessonId,
                completed = willBeCompleted,
                timestamp = System.currentTimeMillis()
            )
        }

        // If newly marked as completed, award XP
        if (willBeCompleted) {
            userStatsDao.incrementXp(XpRules.XP_LESSON_COMPLETION)
        }
        willBeCompleted
    }
}
