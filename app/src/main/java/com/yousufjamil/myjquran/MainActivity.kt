package com.yousufjamil.myjquran

import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBackIosNew
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.yousufjamil.myjquran.accessories.getDefaultLang
import com.yousufjamil.myjquran.accessories.jsondecode.getJsonDecodedChapters
import com.yousufjamil.myjquran.accessories.jsondecode.getJsonDecodedQuran
import com.yousufjamil.myjquran.data.DataSource
import com.yousufjamil.myjquran.data.database.DatabaseProvider
import com.yousufjamil.myjquran.data.database.MYJQuranDB
import com.yousufjamil.myjquran.data.restoreData
import com.yousufjamil.myjquran.data.updateData
import com.yousufjamil.myjquran.featurescreens.AboutScreen
import com.yousufjamil.myjquran.featurescreens.AccountsScreen
import com.yousufjamil.myjquran.featurescreens.BookmarksScreen
import com.yousufjamil.myjquran.featurescreens.MushafScreen
import com.yousufjamil.myjquran.featurescreens.QuranScreen
import com.yousufjamil.myjquran.featurescreens.SettingsScreen
import com.yousufjamil.myjquran.featurescreens.SurahSelectScreen
import com.yousufjamil.myjquran.ui.theme.MYJQuranTheme
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes

class MainActivity : ComponentActivity() {
    lateinit var database: MYJQuranDB
    var langName: String = "english"
    var langCode: String = "english"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER)
        window.setBackgroundDrawableResource(android.R.color.transparent)

        setContent {
            val navController = rememberNavController()
            database = DatabaseProvider.getDatabase(this)
            val context = this

            val navBackStackEntry by navController.currentBackStackEntryAsState()
            val currentRoute = navBackStackEntry?.destination?.route

            LaunchedEffect (Unit) {
                if (database.languagesDao.getAllLanguages().size != 1) {
                    for (language in database.languagesDao.getAllLanguages()) {
                        database.languagesDao.deleteLanguage(language)
                    }
                }
                if (database.languagesDao.getAllLanguages().isEmpty()) {
                    database.languagesDao.insertLanguage(
                        getDefaultLang(this@MainActivity)
                    )
                }

                langName = database.languagesDao.getAllLanguages()[0].languageName
                langCode = database.languagesDao.getAllLanguages()[0].languageCode

                DataSource.chapters = getJsonDecodedChapters(context = context, lang = langName)
                DataSource.quran = getJsonDecodedQuran(context = context, lang = langName)

                restoreData(this@MainActivity)

                while (true) {
                    updateData(this@MainActivity)
                    delay(5.minutes)
                }
            }

            MYJQuranTheme {
                Column (
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Transparent)
                ) {
                    Spacer(modifier = Modifier.padding(top = 40.dp))
                    if (currentRoute !in listOf("home", "mushaf", null)) {
                        IconButton(
                            onClick = { navController.popBackStack() },
                            colors = IconButtonDefaults.iconButtonColors(
                                containerColor = MaterialTheme.colorScheme.background,
                                contentColor = MaterialTheme.colorScheme.onBackground
                            ),
                            modifier = Modifier
                                .padding(horizontal = 20.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ArrowBackIosNew,
                                contentDescription = "Close"
                            )
                        }

                        Spacer(modifier = Modifier.padding(top = 20.dp))
                    }
                    Navigation(navController = navController)
                }
            }
        }
    }

    @Composable
    fun Navigation(navController: NavHostController) {
        DataSource.database = database

        val context = this

        DataSource.chapters = getJsonDecodedChapters(context = context, lang = langName)
        DataSource.quran = getJsonDecodedQuran(context = context, lang = langName)

        NavHost(navController = navController, startDestination = "home") {
            composable("home") {
                HomeScreen(
                    onNavigateToRoute = { route ->
                        navController.navigate(route)
                    }
                )
            }

            composable("quran") {
                QuranScreen()
            }

            composable("surahSelect") {
                SurahSelectScreen(
                    onNavigateToQuran = {
                        navController.navigate("quran")
                    }
                )
            }

            composable ("bookmarks") {
                BookmarksScreen(
                    onNavigateToQuran = {
                        navController.navigate("quran")
                    }
                )
            }

            composable("mushaf") {
                MushafScreen()
            }

            composable("settings") {
                SettingsScreen(
                    onBack = {
                        navController.popBackStack()
                    }
                )
            }

            composable("about") {
                AboutScreen()
            }

            composable("account") {
                AccountsScreen()
            }
        }
    }
}