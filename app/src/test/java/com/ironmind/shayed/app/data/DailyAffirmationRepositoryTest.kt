package com.ironmind.shayed.app.data

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.test.core.app.ApplicationProvider
import com.ironmind.shayed.app.data.local.AppDatabase
import com.ironmind.shayed.app.data.local.entity.DailyAffirmationEntity
import com.ironmind.shayed.app.data.local.migration.MIGRATION_2_3
import com.ironmind.shayed.app.data.repository.DailyAffirmationRepositoryImpl
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DailyAffirmationRepositoryTest {

    private lateinit var context: Context
    private lateinit var database: AppDatabase
    private lateinit var repository: DailyAffirmationRepositoryImpl

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = DailyAffirmationRepositoryImpl(database.dailyAffirmationDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun `save retrieve update favorite and delete affirmation via repository`() = runBlocking {
        assertTrue(repository.getAllAffirmations().first().isEmpty())

        val id1 = repository.saveAffirmation(
            quote = "  Discipline equals freedom.  ",
            author = " Jocko Willink ",
            category = DailyAffirmationEntity.CATEGORY_DISCIPLINE,
            isFavorite = false
        )
        val id2 = repository.saveAffirmation(
            quote = "Focus on what matters today.",
            author = "",
            category = DailyAffirmationEntity.CATEGORY_FOCUS,
            isFavorite = true
        )

        val all = repository.getAllAffirmations().first()
        assertEquals(2, all.size)
        // Favorites come first
        assertEquals(id2, all.first().id)
        assertEquals("Discipline equals freedom.", all.first { it.id == id1 }.quote)
        assertEquals("Jocko Willink", all.first { it.id == id1 }.author)

        // Toggle favorite
        repository.toggleFavorite(id1, true)
        val favorites = repository.getFavoriteAffirmations().first()
        assertEquals(2, favorites.size)

        // Update existing quote
        repository.saveAffirmation(
            quote = "Consistency beats intensity.",
            author = "IRON MIND",
            category = DailyAffirmationEntity.CATEGORY_MINDSET,
            isFavorite = true,
            id = id1
        )
        val updated = repository.getAffirmationById(id1).first()
        assertNotNull(updated)
        assertEquals("Consistency beats intensity.", updated?.quote)

        // Filter by category
        val mindsetOnly = repository.getAffirmationsByCategory(DailyAffirmationEntity.CATEGORY_MINDSET).first()
        assertEquals(1, mindsetOnly.size)
        assertEquals(id1, mindsetOnly.first().id)

        // Delete one
        repository.deleteAffirmation(id2)
        assertEquals(1, repository.getAllAffirmations().first().size)
    }

    @Test
    fun `daily featured affirmation prefers favorites and stays deterministic per day`() = runBlocking {
        repository.saveAffirmation(
            quote = "Regular quote",
            category = DailyAffirmationEntity.CATEGORY_CUSTOM,
            isFavorite = false
        )
        repository.saveAffirmation(
            quote = "Favorite morning anchor",
            category = DailyAffirmationEntity.CATEGORY_MINDSET,
            isFavorite = true
        )

        val day1 = LocalDate.of(2026, 11, 18)
        val featuredA = repository.getDailyFeaturedAffirmation(day1).first()
        val featuredB = repository.getDailyFeaturedAffirmation(day1).first()
        assertEquals("Favorite morning anchor", featuredA?.quote)
        assertEquals(featuredA?.id, featuredB?.id)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `saving blank quote throws IllegalArgumentException`() {
        runBlocking {
            repository.saveAffirmation(quote = "   ")
        }
    }

    @Test
    fun `seedDefaultAffirmationsIfEmpty only seeds when table is empty`() = runBlocking {
        val starter = listOf(
            DailyAffirmationEntity(quote = "Starter 1", author = "Author 1"),
            DailyAffirmationEntity(quote = "Starter 2", author = "Author 2")
        )
        repository.seedDefaultAffirmationsIfEmpty(starter)
        assertEquals(2, repository.getAffirmationCount().first())

        // Calling again should not duplicate
        repository.seedDefaultAffirmationsIfEmpty(
            listOf(DailyAffirmationEntity(quote = "Extra", author = "Extra"))
        )
        assertEquals(2, repository.getAffirmationCount().first())
    }

    @Test
    fun `migration 2 to 3 creates daily_affirmations table cleanly`() = runBlocking {
        val dbName = "migration_test_v2_v3.db"
        context.deleteDatabase(dbName)

        // Build a v2 database manually with one sample table and migrate to v3
        val config = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL("CREATE TABLE IF NOT EXISTS `user_stats` (`id` TEXT NOT NULL, `xp` INTEGER NOT NULL, `level` INTEGER NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()

        val helper = FrameworkSQLiteOpenHelperFactory().create(config)
        val sqliteDb = helper.writableDatabase
        MIGRATION_2_3.migrate(sqliteDb)

        // Verify table accepts inserts matching DailyAffirmationEntity schema
        sqliteDb.execSQL(
            "INSERT INTO `daily_affirmations` (`quote`, `author`, `category`, `isFavorite`, `isUserCreated`, `createdAt`, `updatedAt`) VALUES ('Stand firm', 'Coach', 'DISCIPLINE', 1, 1, 1000, 1000)"
        )
        val cursor = sqliteDb.query("SELECT quote, isFavorite FROM daily_affirmations")
        assertTrue(cursor.moveToFirst())
        assertEquals("Stand firm", cursor.getString(0))
        assertEquals(1, cursor.getInt(1))
        cursor.close()
        sqliteDb.close()
        helper.close()
        context.deleteDatabase(dbName)
        Unit
    }
}
