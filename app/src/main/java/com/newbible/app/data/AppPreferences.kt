package com.newbible.app.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "app_preferences")

class AppPreferences(private val context: Context) {
    private val appLanguageKey = stringPreferencesKey("app_language")
    private val bibleTranslationKey = stringPreferencesKey("bible_translation")
    private val darkModeKey = booleanPreferencesKey("dark_mode")
    private val bibleAssetVersionKey = intPreferencesKey("bible_asset_version")

    val appLanguage: Flow<String> = context.dataStore.data.map {
        it[appLanguageKey] ?: "en"
    }

    val bibleTranslation: Flow<String> = context.dataStore.data.map {
        it[bibleTranslationKey] ?: "NRSV-CE"
    }

    val darkMode: Flow<Boolean> = context.dataStore.data.map {
        it[darkModeKey] ?: false
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.dataStore.edit {
            it[darkModeKey] = enabled
        }
    }

    suspend fun setAppLanguage(language: String) {
        require(language in listOf("en", "rong"))
        context.dataStore.edit {
            it[appLanguageKey] = language
        }
    }

    suspend fun setBibleTranslation(translation: String) {
        context.dataStore.edit {
            it[bibleTranslationKey] = translation
        }
    }

    suspend fun getBibleAssetVersion(): Int =
        context.dataStore.data.map { it[bibleAssetVersionKey] ?: 0 }.first()

    suspend fun setBibleAssetVersion(version: Int) {
        context.dataStore.edit {
            it[bibleAssetVersionKey] = version
        }
    }
}
