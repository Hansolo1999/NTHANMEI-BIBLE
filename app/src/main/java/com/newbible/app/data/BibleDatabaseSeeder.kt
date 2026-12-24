package com.newbible.app.data

import androidx.room.withTransaction

object BibleDatabaseSeeder {

    suspend fun initialize(database: BibleDatabase) {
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
        }
    }
}
