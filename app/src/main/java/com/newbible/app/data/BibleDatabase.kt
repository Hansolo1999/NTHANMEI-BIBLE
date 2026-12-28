package com.newbible.app.data

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Entity(tableName = "translations")
data class TranslationEntity(
    @PrimaryKey val id: String,
    val name: String,
    val abbreviation: String,
    val language: String,
    val isCatholicEdition: Boolean,
    val isAvailable: Boolean = false
)

@Entity(tableName = "books")
data class BookEntity(
    @PrimaryKey val id: String,
    val canonicalOrder: Int,
    val testament: String,
    val chapterCount: Int
)

@Entity(
    tableName = "book_names",
    primaryKeys = ["translationId", "bookId"],
    foreignKeys = [
        ForeignKey(entity = TranslationEntity::class, parentColumns = ["id"], childColumns = ["translationId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["bookId"], onDelete = ForeignKey.CASCADE)
    ]
)
data class BookNameEntity(
    val translationId: String,
    val bookId: String,
    val displayName: String
)

@Entity(
    tableName = "verses",
    foreignKeys = [
        ForeignKey(entity = TranslationEntity::class, parentColumns = ["id"], childColumns = ["translationId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = BookEntity::class, parentColumns = ["id"], childColumns = ["bookId"], onDelete = ForeignKey.CASCADE)
    ],
    indices = [Index(value = ["translationId", "bookId", "chapter", "verse"], unique = true)]
)
data class VerseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val translationId: String,
    val bookId: String,
    val chapter: Int,
    val verse: Int,
    val text: String,
    val heading: String? = null,
    val ref: String? = null
)

@Entity(tableName = "bookmarks", indices = [Index(value = ["translationId", "bookId", "chapter"])])
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val translationId: String,
    val bookId: String,
    val chapter: Int,
    val startVerse: Int,
    val endVerse: Int,
    val savedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reading_history", indices = [Index(value = ["openedAt"])])
data class ReadingHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val translationId: String,
    val bookId: String,
    val chapter: Int,
    val openedAt: Long = System.currentTimeMillis()
)

@Dao
interface BibleDao {
    @Query("SELECT * FROM translations")
    suspend fun getTranslations(): List<TranslationEntity>

    @Query("SELECT * FROM books ORDER BY canonicalOrder")
    suspend fun getBooks(): List<BookEntity>

    @Query("SELECT * FROM book_names WHERE translationId = :translationId ORDER BY bookId")
    suspend fun getBookNames(translationId: String): List<BookNameEntity>

    @Query("SELECT * FROM verses WHERE translationId = :translationId AND bookId = :bookId AND chapter = :chapter ORDER BY verse")
    suspend fun getChapter(translationId: String, bookId: String, chapter: Int): List<VerseEntity>

    @Query("SELECT COUNT(*) FROM verses WHERE translationId = :translationId AND bookId = :bookId AND chapter = :chapter")
    suspend fun getVerseCount(translationId: String, bookId: String, chapter: Int): Int

    @Query("SELECT * FROM verses WHERE translationId = :translationId AND text LIKE '%' || :query || '%' LIMIT 100")
    suspend fun searchVerses(translationId: String, query: String): List<VerseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranslation(translation: TranslationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<BookEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookNames(names: List<BookNameEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerses(verses: List<VerseEntity>)

    @Insert
    suspend fun saveBookmark(bookmark: BookmarkEntity): Long

    @Query("SELECT * FROM bookmarks ORDER BY savedAt DESC")
    suspend fun getBookmarks(): List<BookmarkEntity>

    @Query("DELETE FROM bookmarks WHERE id = :id")
    suspend fun deleteBookmark(id: Long)

    @Query("DELETE FROM reading_history WHERE translationId = :translationId AND bookId = :bookId AND chapter = :chapter")
    suspend fun removeChapterHistory(translationId: String, bookId: String, chapter: Int)

    @Insert
    suspend fun addReadingHistory(entry: ReadingHistoryEntity)

    @Query("SELECT * FROM reading_history ORDER BY openedAt DESC LIMIT 50")
    suspend fun getReadingHistory(): List<ReadingHistoryEntity>

    @Query("DELETE FROM reading_history")
    suspend fun clearReadingHistory()
}

@Database(
    entities = [
        TranslationEntity::class,
        BookEntity::class,
        BookNameEntity::class,
        VerseEntity::class,
        BookmarkEntity::class,
        ReadingHistoryEntity::class
    ],
    version = 3,
    exportSchema = true
)
abstract class BibleDatabase : RoomDatabase() {
    abstract fun bibleDao(): BibleDao

    companion object {
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS bookmarks (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        translationId TEXT NOT NULL,
                        bookId TEXT NOT NULL,
                        chapter INTEGER NOT NULL,
                        startVerse INTEGER NOT NULL,
                        endVerse INTEGER NOT NULL,
                        savedAt INTEGER NOT NULL
                    )
                """)
                db.execSQL("""
                    CREATE INDEX IF NOT EXISTS index_bookmarks_translationId_bookId_chapter
                    ON bookmarks (translationId, bookId, chapter)
                """)
                db.execSQL("""
                    CREATE TABLE IF NOT EXISTS reading_history (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        translationId TEXT NOT NULL,
                        bookId TEXT NOT NULL,
                        chapter INTEGER NOT NULL,
                        openedAt INTEGER NOT NULL
                    )
                """)
                db.execSQL("""
                    CREATE INDEX IF NOT EXISTS index_reading_history_openedAt
                    ON reading_history (openedAt)
                """)
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE verses ADD COLUMN heading TEXT")
                db.execSQL("ALTER TABLE verses ADD COLUMN ref TEXT")
            }
        }

        @Volatile
        private var INSTANCE: BibleDatabase? = null

        fun getInstance(context: Context): BibleDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BibleDatabase::class.java,
                    "new_bible.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .createFromAsset("bible.db")
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
