package com.newbible.app.data

import android.content.Context
import androidx.room.*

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
        ForeignKey(
            entity = TranslationEntity::class,
            parentColumns = ["id"],
            childColumns = ["translationId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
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
        ForeignKey(
            entity = TranslationEntity::class,
            parentColumns = ["id"],
            childColumns = ["translationId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = BookEntity::class,
            parentColumns = ["id"],
            childColumns = ["bookId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(
            value = ["translationId", "bookId", "chapter", "verse"],
            unique = true
        )
    ]
)
data class VerseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val translationId: String,
    val bookId: String,
    val chapter: Int,
    val verse: Int,
    val text: String
)

@Dao
interface BibleDao {

    @Query("SELECT * FROM translations")
    suspend fun getTranslations(): List<TranslationEntity>

    @Query("SELECT * FROM books ORDER BY canonicalOrder")
    suspend fun getBooks(): List<BookEntity>

    @Query("""
        SELECT * FROM book_names
        WHERE translationId = :translationId
        ORDER BY bookId
    """)
    suspend fun getBookNames(
        translationId: String
    ): List<BookNameEntity>

    @Query("""
        SELECT * FROM verses
        WHERE translationId = :translationId
        AND bookId = :bookId
        AND chapter = :chapter
        ORDER BY verse
    """)
    suspend fun getChapter(
        translationId: String,
        bookId: String,
        chapter: Int
    ): List<VerseEntity>

    @Query("""
        SELECT * FROM verses
        WHERE translationId = :translationId
        AND text LIKE '%' || :query || '%'
        LIMIT 100
    """)
    suspend fun searchVerses(
        translationId: String,
        query: String
    ): List<VerseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTranslation(translation: TranslationEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBooks(books: List<BookEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBookNames(names: List<BookNameEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertVerses(verses: List<VerseEntity>)
}

@Database(
    entities = [
        TranslationEntity::class,
        BookEntity::class,
        BookNameEntity::class,
        VerseEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class BibleDatabase : RoomDatabase() {

    abstract fun bibleDao(): BibleDao

    companion object {
        @Volatile
        private var INSTANCE: BibleDatabase? = null

        fun getInstance(context: Context): BibleDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BibleDatabase::class.java,
                    "new_bible.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
