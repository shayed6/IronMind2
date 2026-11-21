package com.ironmind.shayed.app.di

import android.content.Context
import androidx.room.Room
import com.ironmind.shayed.app.data.local.AppDatabase
import com.ironmind.shayed.app.data.local.dao.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    fun provideContext(@ApplicationContext context: Context): Context = context

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context
    ): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            AppDatabase.DATABASE_NAME
        )
        .addMigrations(
            com.ironmind.shayed.app.data.local.migration.MIGRATION_1_2,
            com.ironmind.shayed.app.data.local.migration.MIGRATION_2_3
        )
        .build()
    }

    @Provides
    @Singleton
    fun provideUserProfileDao(database: AppDatabase): UserProfileDao = database.userProfileDao()

    @Provides
    @Singleton
    fun provideHabitDao(database: AppDatabase): HabitDao = database.habitDao()

    @Provides
    @Singleton
    fun provideSelfControlDao(database: AppDatabase): SelfControlDao = database.selfControlDao()

    @Provides
    @Singleton
    fun provideRoutineDao(database: AppDatabase): RoutineDao = database.routineDao()

    @Provides
    @Singleton
    fun provideTaskDao(database: AppDatabase): TaskDao = database.taskDao()

    @Provides
    @Singleton
    fun provideGoalDao(database: AppDatabase): GoalDao = database.goalDao()

    @Provides
    @Singleton
    fun provideFocusSessionDao(database: AppDatabase): FocusSessionDao = database.focusSessionDao()

    @Provides
    @Singleton
    fun provideJournalDao(database: AppDatabase): JournalDao = database.journalDao()

    @Provides
    @Singleton
    fun provideChallengeBadgeDao(database: AppDatabase): ChallengeBadgeDao = database.challengeBadgeDao()

    @Provides
    @Singleton
    fun provideUserStatsDao(database: AppDatabase): UserStatsDao = database.userStatsDao()

    @Provides
    @Singleton
    fun provideLessonProgressDao(database: AppDatabase): LessonProgressDao = database.lessonProgressDao()

    @Provides
    @Singleton
    fun provideFaithDao(database: AppDatabase): FaithDao = database.faithDao()

    @Provides
    @Singleton
    fun provideDailyAffirmationDao(database: AppDatabase): DailyAffirmationDao =
        database.dailyAffirmationDao()
}

