package com.newbible.app.data

import android.content.Context
import androidx.room.withTransaction

object BibleDatabaseSeeder {

    suspend fun initialize(database: BibleDatabase, context: Context, prefs: AppPreferences) {
        val stored = prefs.getBibleAssetVersion()
        if (stored != BibleAssetUpdater.BIBLE_ASSET_VERSION) {
            BibleAssetUpdater.performUpdate(database, context)
            prefs.setBibleAssetVersion(BibleAssetUpdater.BIBLE_ASSET_VERSION)
        }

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
