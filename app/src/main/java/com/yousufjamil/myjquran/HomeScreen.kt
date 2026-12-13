package com.yousufjamil.myjquran

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person2
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yousufjamil.myjquran.accessories.LiquidGlassColumn
import com.yousufjamil.myjquran.accessories.SelectionListItem
import com.yousufjamil.myjquran.accessories.SelectionListItemData
import com.yousufjamil.myjquran.data.DataSource

@Preview(showBackground = true, showSystemUi = true)
@Composable
fun HomeScreen(
    onNavigateToRoute: (String) -> Unit = {}
) {
    val homeScreenItemList = listOf(
        SelectionListItemData(
            title = "Resume",
            description = "Resume where you left off.",
            icon = Icons.Default.Bookmark,
            onClick = {
                onNavigateToRoute("quran")
            }
        ),
        SelectionListItemData(
            title = "Bookmarks",
            description = "View your bookmarks.",
            icon = Icons.Default.Star,
            onClick = {
                onNavigateToRoute("bookmarks")
            }
        ),
        SelectionListItemData(
            title = "Surah List",
            description = "Choose surah to read.",
            icon = Icons.AutoMirrored.Default.List,
            onClick = {
                onNavigateToRoute("surahSelect")
            }
        ),
        SelectionListItemData(
            title = "Open Mushaf",
            description = "Read Qur'an from Mushaf.",
            icon = Icons.Default.Book,
            onClick = {
                onNavigateToRoute("mushaf")
            }
        ),
        SelectionListItemData(
            title = "Settings",
            description = "Change your settings.",
            icon = Icons.Default.Settings,
            onClick = {
                onNavigateToRoute("settings")
            }
        ),
        SelectionListItemData(
            title = "Info",
            description = "Info about sources.",
            icon = Icons.Default.Info,
            onClick = {
                onNavigateToRoute("about")
            }
        )
    )

    Box (
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
    ) {
        LiquidGlassColumn(
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                text = "القرآن الكريم",
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(bottom = 30.dp),
                fontFamily = DataSource.alKalamiFont,
                fontSize = 50.sp
            )

            homeScreenItemList.forEach {
                SelectionListItem(
                    title = it.title,
                    description = it.description,
                    icon = it.icon,
                    isBold = it.title == "Resume",
                    onClick = it.onClick
                )
            }
        }

        FloatingActionButton(
            onClick = {
                onNavigateToRoute("account")
            },
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 30.dp, bottom = 30.dp)
        ) {
            Icon(
                imageVector = Icons.Default.AccountCircle,
                contentDescription = "Account",
                modifier = Modifier
                    .padding(10.dp)
                    .size(40.dp),
                tint = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }
    }
}