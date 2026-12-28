package com.newbible.app.data

import android.content.Context
import androidx.room.withTransaction
import java.io.File

object BibleAssetUpdater {

    // Bump this every time bible.db asset changes
    const val BIBLE_ASSET_VERSION = 1

    suspend fun performUpdate(database: BibleDatabase, context: Context) {
        val dbFile = context.getDatabasePath("new_bible.db")
        if (!dbFile.exists()) return  // fresh install — Room's createFromAsset will handle

        val tempFile = File(context.cacheDir, "bible_update.db")
        try {
            context.assets.open("bible.db").use { inp ->
                tempFile.outputStream().use { out -> inp.copyTo(out) }
            }

            val sqlDb = database.openHelper.writableDatabase
            sqlDb.execSQL("ATTACH DATABASE ? AS newdb", arrayOf(tempFile.path))
            try {
                database.withTransaction {
                    sqlDb.execSQL("DELETE FROM verses")
                    sqlDb.execSQL(
                        "INSERT INTO verses (translationId, bookId, chapter, verse, text, heading, ref) " +
                        "SELECT translationId, bookId, chapter, verse, text, heading, ref FROM newdb.verses"
                    )
                }
            } finally {
                sqlDb.execSQL("DETACH DATABASE newdb")
            }
        } finally {
            tempFile.delete()
        }
    }
}
