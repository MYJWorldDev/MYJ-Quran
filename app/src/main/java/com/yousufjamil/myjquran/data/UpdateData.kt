package com.yousufjamil.myjquran.data

import android.content.Context
import android.widget.Toast
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.yousufjamil.myjquran.data.database.BookmarksItemDB
import com.yousufjamil.myjquran.data.database.LanguageItemDB
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

suspend fun updateData(context: Context): Boolean {
    return try {
        val sessionID = context.dataStore.data
            .map { it[stringPreferencesKey("sessionID")] ?: "" }
            .first()
        if (sessionID == "") return true

        val userID = AuthAndSyncAPI.retrieveUserID(sessionID)

        val favFont = context.dataStore.data
            .map { it[stringPreferencesKey("favFont")] ?: "indopak" }
            .first()
        val preferences = QuranPreferences(
            lastReadSurah = context.dataStore.data
                .map { it[stringPreferencesKey("lastReadSurah")] ?: "1" }
                .first(),
            lastReadVerse = context.dataStore.data
                .map { it[stringPreferencesKey("lastReadVerse")] ?: "1" }
                .first(),
            favFont = favFont,
            preferredQari = context.dataStore.data
                .map { it[stringPreferencesKey("preferredQari")] ?: "Saad al-Ghamdi" }
                .first()
        )

        val bookmarksDb = DataSource.database.bookmarksDao.getAllBookmarks()
        val bookmarks = mutableListOf<QuranBookmark>()
        bookmarksDb.forEach { bookmarksItemDB ->
            bookmarks.add(
                QuranBookmark(
                    bookmarkName = bookmarksItemDB.bookmarkName,
                    surahNo = bookmarksItemDB.surahNo,
                    verseNo = bookmarksItemDB.verseNo,
                    bookmarkTime = bookmarksItemDB.bookmarkTime
                )
            )
        }

        val languagesDb = DataSource.database.languagesDao.getAllLanguages()
        val language = QuranLanguage(
            languageName = languagesDb.first().languageName,
            languageCode = languagesDb.first().languageCode
        )

        AuthAndSyncAPI.updateData(
            sessionUUID = sessionID,
            quranSyncData = QuranSyncData(
                userId = userID.getOrDefault(""),
                backupData = QuranBackupData(
                    preferences = preferences,
                    bookmarks = bookmarks,
                    languages = listOf(language)
                )
            )
        ).getOrDefault(false)
    } catch (e: Exception) {
        e.printStackTrace()
        if (e.message?.contains("Session") ?: false)
            Toast.makeText(context, "Session expired. Please log in again.", Toast.LENGTH_SHORT)
                .show()
        Toast.makeText(context, "Error synchronising data", Toast.LENGTH_SHORT).show()
        false
    }
}

suspend fun restoreData(context: Context): Boolean {
    return try {
        val sessionID = context.dataStore.data
            .map { it[stringPreferencesKey("sessionID")] ?: "" }
            .first()
        if (sessionID == "") return true

        val result = AuthAndSyncAPI.retrieveData(sessionID).getOrNull() ?: return false
        val pref = result.backupData.preferences
        val bookmarks = result.backupData.bookmarks
        val language = result.backupData.languages.first()

        context.dataStore.edit { preferences ->
            preferences[stringPreferencesKey("lastReadSurah")] = pref.lastReadSurah
        }
        context.dataStore.edit { preferences ->
            preferences[stringPreferencesKey("lastReadVerse")] = pref.lastReadVerse
        }
        context.dataStore.edit { preferences ->
            preferences[stringPreferencesKey("favFont")] = pref.favFont
        }
        context.dataStore.edit { preferences ->
            preferences[stringPreferencesKey("preferredQari")] = pref.preferredQari
        }

        val bookmarksDb = mutableListOf<BookmarksItemDB>()
        bookmarks.forEach { bookmark ->
            bookmarksDb.add(
                BookmarksItemDB(
                    bookmarkName = bookmark.bookmarkName,
                    surahNo = bookmark.surahNo,
                    verseNo = bookmark.verseNo,
                    bookmarkTime = bookmark.bookmarkTime
                )
            )
        }
        DataSource.database.bookmarksDao.getAllBookmarks().forEach {
            DataSource.database.bookmarksDao.deleteBookmark(it)
        }
        bookmarksDb.forEach {
            DataSource.database.bookmarksDao.insertBookmark(it)
        }

        val languageDb = LanguageItemDB(
                languageName = language.languageName,
                languageCode = language.languageCode
            )
        DataSource.database.languagesDao.getAllLanguages().forEach {
            DataSource.database.languagesDao.deleteLanguage(it)
        }
        DataSource.database.languagesDao.insertLanguage(languageDb)

        true
    } catch (e: Exception) {
        e.printStackTrace()
        if (e.message?.contains("Session") ?: false)
            Toast.makeText(context, "Session expired. Please log in again.", Toast.LENGTH_SHORT)
                .show()
        else if (e.message?.contains("data")?.not() ?: false) Toast.makeText(context, "Error restoring synchronised data", Toast.LENGTH_SHORT).show()
        false
    }
}