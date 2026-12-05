package com.yousufjamil.myjquran.featurescreens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import com.yousufjamil.myjquran.accessories.LiquidGlassColumn
import com.yousufjamil.myjquran.accessories.SelectionListItem
import com.yousufjamil.myjquran.data.DataSource

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun AboutScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LiquidGlassColumn(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val context = LocalContext.current

            Text(
                text = "Sources",
                color = MaterialTheme.colorScheme.primary,
                fontFamily = DataSource.alKalamiFont,
                fontSize = 60.sp,
                textAlign = TextAlign.Center
            )

            SelectionListItem(
                title = "Quran Text License",
                description = "Quran data © risan/quran-json, licensed under the Creative Commons Attribution-ShareAlike 4.0 International License (CC BY-SA 4.0) License.",
                multilineTitle = true,
                multilineDesc = true,
                onClick = {
                    val intent =
                        Intent(Intent.ACTION_VIEW, "https://github.com/risan/quran-json".toUri())
                    context.startActivity(intent)
                }
            )

            SelectionListItem(
                title = "Quran Text Info",
                description = "The Uthmani Quran text is from The Noble Qur'an Encyclopedia.",
                multilineTitle = true,
                multilineDesc = true,
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, "https://quranenc.com/en/home".toUri())
                    context.startActivity(intent)
                }
            )

            SelectionListItem(
                title = "English Transliteration",
                description = "The English transliteration is from tanzil.net.",
                multilineTitle = true,
                multilineDesc = true,
                onClick = {
                    val intent = Intent(
                        Intent.ACTION_VIEW,
                        "https://tanzil.net/trans/en.transliteration".toUri()
                    )
                    context.startActivity(intent)
                }
            )

            SelectionListItem(
                title = "Bengali Translation",
                description = "The Bengali translation is authored by Muhiuddin Khan, and it's sourced from tanzil.net.",
                multilineTitle = true,
                multilineDesc = true,
                onClick = {
                    val intent =
                        Intent(Intent.ACTION_VIEW, "https://tanzil.net/trans/bn.bengali".toUri())
                    context.startActivity(intent)
                }
            )

            SelectionListItem(
                title = "English Translation",
                description = "The English translation is authored by Umm Muhammad (Saheeh International), and it's sourced from tanzil.net.",
                multilineTitle = true,
                multilineDesc = true,
                onClick = {
                    val intent =
                        Intent(Intent.ACTION_VIEW, "https://tanzil.net/trans/en.sahih".toUri())
                    context.startActivity(intent)
                }
            )

            SelectionListItem(
                title = "Spanish Translation",
                description = "The Spanish translation is authored by Muhammad Isa García, and it's sourced from tanzil.net.",
                multilineTitle = true,
                multilineDesc = true,
                onClick = {
                    val intent =
                        Intent(Intent.ACTION_VIEW, "https://tanzil.net/trans/es.garcia".toUri())
                    context.startActivity(intent)
                }
            )

            SelectionListItem(
                title = "French Translation",
                description = "The French translation is authored by Muhammad Hamidullah, and it's sourced from tanzil.net.",
                multilineTitle = true,
                multilineDesc = true,
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, "https://tanzil.net/trans/fr.hamidullah".toUri())
                    context.startActivity(intent)
                }
            )

            SelectionListItem(
                title = "Indonesian Translation",
                description = "The Indonesian translation is authored by Indonesian Islamic Affairs Ministry, and it's sourced from The Noble Qur'an Encyclopedia.",
                multilineTitle = true,
                multilineDesc = true,
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, "https://quranenc.com/en/browse/indonesian_affairs".toUri())
                    context.startActivity(intent)
                }
            )

            SelectionListItem(
                title = "Russian Translation",
                description = "The Russian translation is authored by Elmir Kuliev, and it's sourced from tanzil.net.",
                multilineTitle = true,
                multilineDesc = true,
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, "https://tanzil.net/trans/ru.kuliev".toUri())
                    context.startActivity(intent)
                }
            )

            SelectionListItem(
                title = "Swedish Translation",
                description = "The Swedish translation is authored by Knut Bernström, and it's sourced from tanzil.net.",
                multilineTitle = true,
                multilineDesc = true,
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, "https://tanzil.net/trans/sv.bernstrom".toUri())
                    context.startActivity(intent)
                }
            )

            SelectionListItem(
                title = "Turkish Translation",
                description = "The Turkish translation is authored by Turkish Directorate of Religious Affairs, and it's sourced from tanzil.net.",
                multilineTitle = true,
                multilineDesc = true,
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, "https://tanzil.net/trans/tr.diyanet".toUri())
                    context.startActivity(intent)
                }
            )

            SelectionListItem(
                title = "Urdu Translation",
                description = "The Urdu translation is authored by Abul A'la Maududi, and it's sourced from tanzil.net.",
                multilineTitle = true,
                multilineDesc = true,
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, "https://tanzil.net/trans/ur.maududi".toUri())
                    context.startActivity(intent)
                }
            )

            SelectionListItem(
                title = "Chinese Translation",
                description = "The Chinese translation is authored by Muhammad Makin, and it's sourced from The Noble Qur'an Encyclopedia.",
                multilineTitle = true,
                multilineDesc = true,
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, "https://quranenc.com/en/browse/chinese_makin".toUri())
                    context.startActivity(intent)
                }
            )

            SelectionListItem(
                title = "Quran Mushaf",
                description = "Quran Mushaf by King Fahad Complex for Printing the Holy Quran, distributed for free.",
                multilineTitle = true,
                onClick = {
                    val intent = Intent(Intent.ACTION_VIEW, "https://qurancomplex.gov.sa".toUri())
                    context.startActivity(intent)
                }
            )
        }
    }
}