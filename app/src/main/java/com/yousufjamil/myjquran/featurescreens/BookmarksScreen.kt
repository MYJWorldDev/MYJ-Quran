package com.yousufjamil.myjquran.featurescreens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.yousufjamil.myjquran.accessories.LiquidGlassColumn
import com.yousufjamil.myjquran.accessories.SelectionListItem
import com.yousufjamil.myjquran.data.DataSource
import com.yousufjamil.myjquran.data.dataStore
import com.yousufjamil.myjquran.data.database.BookmarksItemDB
import com.yousufjamil.myjquran.data.updateData
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import androidx.compose.ui.platform.LocalLocale

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun BookmarksScreen(
    onNavigateToQuran: () -> Unit = {}
) {
    val bookmarks = remember { mutableStateOf<List<BookmarksItemDB>>(emptyList()) }

    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        bookmarks.value = DataSource.database.bookmarksDao.getAllBookmarks()
    }

    LiquidGlassColumn(
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LazyColumn(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
        ) {
            item {
                Text(
                    text = "Bookmarks",
                    color = MaterialTheme.colorScheme.primary,
                    fontFamily = DataSource.alKalamiFont,
                    fontSize = 60.sp,
                    textAlign = TextAlign.Center
                )
            }
            items(bookmarks.value.size) { index ->
                val formatter = SimpleDateFormat("yyMMddHHmm", LocalLocale.current.platformLocale)
                val date = try {
                    formatter.parse(bookmarks.value[index].bookmarkTime.toString())
                } catch (_: Exception) {
                    null
                }

                var bookmarkToDelete by remember { mutableStateOf<BookmarksItemDB?>(null) }

                if (bookmarkToDelete != null) {
                    AlertDialog(
                        onDismissRequest = { bookmarkToDelete = null },
                        title = {
                            Text(
                                text = "Delete Bookmark?",
                                style = MaterialTheme.typography.headlineSmall
                            )
                        },
                        text = {
                            Text(
                                text = "Are you sure you want to delete this bookmark?",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        confirmButton = {
                            TextButton(
                                onClick = {
                                    val itemToDismiss = bookmarkToDelete
                                    bookmarkToDelete = null // Dismiss dialog first

                                    itemToDismiss?.let { targetBookmark ->
                                        coroutineScope.launch {
                                            DataSource.database.bookmarksDao.deleteBookmark(targetBookmark)
                                            bookmarks.value = DataSource.database.bookmarksDao.getAllBookmarks()

                                            updateData(context)
                                        }
                                    }
                                }
                            ) {
                                Text(
                                    text = "Delete",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        },
                        dismissButton = {
                            TextButton(
                                onClick = { bookmarkToDelete = null }
                            ) {
                                Text(
                                    text = "Cancel",
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        },
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        textContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SelectionListItem(
                    title = bookmarks.value[index].bookmarkName,
                    multilineTitle = true,
                    description = "Surah ${bookmarks.value[index].surahNo}, Verse ${bookmarks.value[index].verseNo}, Bookmarked at $date",
                    icon = Icons.Default.Delete,
                    onIconClick = {
                        bookmarkToDelete = bookmarks.value[index]
                    },
                    onClick = {
                        coroutineScope.launch {
                            context.dataStore.edit { preferences ->
                                preferences[stringPreferencesKey("lastReadSurah")] =
                                    bookmarks.value[index].surahNo.toString()
                                preferences[stringPreferencesKey("lastReadVerse")] =
                                    bookmarks.value[index].verseNo.toString()
                            }
                            onNavigateToQuran()
                        }
                    }
                )
            }

            if (bookmarks.value.isEmpty()) {
                item {
                    Text(
                        text = "No bookmarks",
                        color = MaterialTheme.colorScheme.secondary,
                        fontFamily = DataSource.alKalamiFont,
                        fontSize = 30.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}