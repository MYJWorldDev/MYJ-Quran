package com.yousufjamil.myjquran.featurescreens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import com.yousufjamil.myjquran.accessories.LiquidGlassColumn
import com.yousufjamil.myjquran.accessories.getLangCode
import com.yousufjamil.myjquran.accessories.jsondecode.getJsonDecodedChapters
import com.yousufjamil.myjquran.accessories.jsondecode.getJsonDecodedQuran
import com.yousufjamil.myjquran.data.DataSource
import com.yousufjamil.myjquran.data.dataStore
import com.yousufjamil.myjquran.data.database.LanguageItemDB
import com.yousufjamil.myjquran.data.updateData
import kotlinx.coroutines.launch

@Preview
@Composable
fun SettingsScreen(
    onBack: () -> Unit = {}
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current

    Column (
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        LiquidGlassColumn(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Font",
                color = MaterialTheme.colorScheme.primary,
                fontFamily = DataSource.alKalamiFont,
                fontSize = 60.sp,
                lineHeight = 60.sp,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Uthmani",
                color = MaterialTheme.colorScheme.secondary,
                fontFamily = DataSource.alKalamiFont,
                fontSize = 30.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clickable {
                        coroutineScope.launch {
                            context.dataStore.edit { preferences ->
                                preferences[stringPreferencesKey("favFont")] = "uthmani"
                            }

                            updateData(context)
                        }

                        onBack()
                    }
            )

            Text(
                text = "Indopak",
                color = MaterialTheme.colorScheme.secondary,
                fontFamily = DataSource.alKalamiFont,
                fontSize = 30.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .clickable {
                        coroutineScope.launch {
                            context.dataStore.edit { preferences ->
                                preferences[stringPreferencesKey("favFont")] = "indopak"
                            }

                            updateData(context)
                        }

                        onBack()
                    }
            )

            Spacer(modifier = Modifier.height(40.dp))

            Text(
                text = "Translation Language",
                color = MaterialTheme.colorScheme.primary,
                fontFamily = DataSource.alKalamiFont,
                fontSize = 60.sp,
                lineHeight = 60.sp,
                textAlign = TextAlign.Center
            )

            val supportedLanguages = listOf(
                "english", "urdu", "bengali", "chinese", "french",
                "indonesian", "russian", "spanish", "swedish", "turkish"
            )

            val supportedQaris = listOf(
                "AbdulBaset AbdulSamad",
                "Abdur-Rahman as-Sudais",
                "Ahmed ibn Ali al-Ajmy",
                "Ali Abdur-Rahman al-Huthaify",
                "Maher al-Muaiqly",
                "Mahmoud Khaleel Al-Husary",
                "Mishari Rashid al-`Afasy",
                "Muhammad Siddiq al-Minshawi",
                "Sa`ud ash-Shuraym",
                "Saad al-Ghamdi",
                "Yasser ad-Dussary"
            )

            supportedLanguages.forEach { item ->
                Text(
                    text = item.replaceFirstChar { it.uppercase() },
                    color = MaterialTheme.colorScheme.secondary,
                    fontFamily = DataSource.alKalamiFont,
                    fontSize = 30.sp,
                    lineHeight = 32.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clickable {
                            coroutineScope.launch {
                                DataSource.database.languagesDao.getAllLanguages().forEach {
                                    DataSource.database.languagesDao.deleteLanguage(it)
                                }

                                DataSource.database.languagesDao.insertLanguage(
                                    LanguageItemDB(
                                        languageName = item,
                                        languageCode = getLangCode(item)
                                    )
                                )

                                DataSource.chapters = getJsonDecodedChapters(
                                    context = context,
                                    lang = item
                                )

                                DataSource.quran = getJsonDecodedQuran(
                                    context = context,
                                    lang = item
                                )

                                updateData(context)

                                onBack()
                            }
                        }
                )
            }

            Text(
                text = "Audio Qari",
                color = MaterialTheme.colorScheme.primary,
                fontFamily = DataSource.alKalamiFont,
                fontSize = 60.sp,
                lineHeight = 60.sp,
                textAlign = TextAlign.Center
            )

            supportedQaris.forEach { item ->
                Text(
                    text = item,
                    color = MaterialTheme.colorScheme.secondary,
                    fontFamily = DataSource.alKalamiFont,
                    fontSize = 30.sp,
                    lineHeight = 32.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .clickable {
                            coroutineScope.launch {
                                context.dataStore.edit { preferences ->
                                    preferences[stringPreferencesKey("preferredQari")] = item
                                }

                                updateData(context)
                            }

                            onBack()
                        }
                )
            }
        }
    }
}