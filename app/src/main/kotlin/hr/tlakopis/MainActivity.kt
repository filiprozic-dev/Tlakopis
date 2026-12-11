package hr.tlakopis

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import hr.tlakopis.ui.entry.EntryScreen
import hr.tlakopis.ui.home.HomeScreen
import hr.tlakopis.ui.month.MonthScreen
import hr.tlakopis.ui.settings.SettingsScreen
import hr.tlakopis.ui.theme.TlakopisTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TlakopisTheme {
                val nav = rememberNavController()
                NavHost(navController = nav, startDestination = "home") {
                    composable("home") {
                        HomeScreen(
                            onAdd = { nav.navigate("entry?id=0") },
                            onEdit = { id -> nav.navigate("entry?id=$id") },
                            onMonth = { nav.navigate("month") },
                            onSettings = { nav.navigate("settings") },
                        )
                    }
                    composable(
                        "entry?id={id}",
                        arguments = listOf(navArgument("id") { type = NavType.LongType; defaultValue = 0L }),
                    ) { entry ->
                        EntryScreen(
                            readingId = entry.arguments?.getLong("id") ?: 0L,
                            onDone = { nav.popBackStack() },
                        )
                    }
                    composable("month") {
                        MonthScreen(onBack = { nav.popBackStack() }, onEdit = { id -> nav.navigate("entry?id=$id") })
                    }
                    composable("settings") {
                        SettingsScreen(onBack = { nav.popBackStack() })
                    }
                }
            }
        }
    }
}
