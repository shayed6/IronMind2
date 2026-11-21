package com.ironmind.shayed.app.data.local.migration

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Create faith_logs table
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `faith_logs` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `date` TEXT NOT NULL,
                `itemId` TEXT NOT NULL,
                `completedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_faith_logs_date` ON `faith_logs` (`date`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_faith_logs_itemId` ON `faith_logs` (`itemId`)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_faith_logs_date_itemId` ON `faith_logs` (`date`, `itemId`)")

        // Create custom_faith_items table
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `custom_faith_items` (
                `id` TEXT NOT NULL,
                `nameEn` TEXT NOT NULL,
                `nameBn` TEXT NOT NULL,
                `timeType` TEXT NOT NULL,
                `fixedTime` TEXT,
                `sunEvent` TEXT,
                `offsetMinutes` INTEGER NOT NULL,
                `weekdaysMask` INTEGER NOT NULL,
                `reminderEnabled` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL,
                PRIMARY KEY(`id`)
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_custom_faith_items_createdAt` ON `custom_faith_items` (`createdAt`)")
    }
}

val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `daily_affirmations` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `quote` TEXT NOT NULL,
                `author` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `isFavorite` INTEGER NOT NULL,
                `isUserCreated` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_affirmations_isFavorite` ON `daily_affirmations` (`isFavorite`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_affirmations_category` ON `daily_affirmations` (`category`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_daily_affirmations_createdAt` ON `daily_affirmations` (`createdAt`)")
    }
}
