package com.newbible.app.data

import android.content.Context
import androidx.room.withTransaction
import org.json.JSONObject

object BibleDatabaseSeeder {

    suspend fun initialize(database: BibleDatabase, context: Context) {
        database.withTransaction {
            val dao = database.bibleDao()

            dao.insertBooks(CatholicBookCatalog.books)

            dao.insertTranslation(
                TranslationEntity(
                    id = "NRSV-CE",
                    name = "New Revised Standard Version Catholic Edition",
                    abbreviation = "NRSV-CE",
                    language = "en",
                    isCatholicEdition = true,
                    isAvailable = false
                )
            )

            dao.insertTranslation(
                TranslationEntity(
                    id = "RONGMEI-CATHOLIC",
                    name = "Rongmei Catholic Bible",
                    abbreviation = "Rongmei",
                    language = "rong",
                    isCatholicEdition = true,
                    isAvailable = false
                )
            )

            for (chapter in 1..28) {
                val existing = dao.getChapter("RONGMEI-CATHOLIC", "matthew", chapter)

                if (existing.isEmpty()) {
                    val assetName = "matthew_%02d.json".format(chapter)
                    val json = context.assets.open(assetName)
                        .bufferedReader()
                        .use { it.readText() }

                    val verses = JSONObject(json).getJSONArray("verses")
                    val entities = (0 until verses.length()).map { index ->
                        val verse = verses.getJSONObject(index)
                        VerseEntity(
                            translationId = "RONGMEI-CATHOLIC",
                            bookId = "matthew",
                            chapter = chapter,
                            verse = verse.getInt("verse"),
                            text = verse.getString("text"),
                            heading = if (verse.has("heading")) verse.getString("heading") else null,
                            ref = if (verse.has("ref")) verse.getString("ref") else null
                        )
                    }

                    dao.insertVerses(entities)
                }
            }
        }
    }
}
