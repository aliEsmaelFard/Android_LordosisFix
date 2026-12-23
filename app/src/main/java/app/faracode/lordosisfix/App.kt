package app.faracode.lordosisfix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import app.faracode.lordosisfix.ui.theme.*

private val tabs = listOf(
    Triple("home", "امروز", "🏠"),
    Triple("plan", "برنامه", "📅"),
    Triple("progress", "پیشرفت", "📈"),
    Triple("account", "حساب", "👤")
)

@Composable
fun App() {
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    Box(Modifier.fillMaxSize().background(AppBackground)) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = TextMain,
            bottomBar = { if (tabs.any { it.first == route }) BottomBar(nav, route) }
        ) { padding ->
            NavHost(nav, startDestination = "welcome", modifier = Modifier.padding(padding)) {
                composable("welcome") {
                    Screen("خوش‌آمد", "شروع" to { nav.navigate("screening") })
                }
                composable("screening") {
                    Screen("غربالگری ایمنی", "ادامه" to { nav.navigate("assessment") })
                }
                composable("assessment") {
                    AssessmentScreen(onNext = {
                        nav.navigate("home") { popUpTo("welcome") { inclusive = true } }
                    })
                }
                composable("home") {
                    Screen("امروز", "شروع تمرین" to { nav.navigate("workout") })
                }
                composable("plan") { PlanScreen(onBuy = { nav.navigate("purchase") }) }
                composable("progress") { Screen("پیشرفت") }
                composable("account") { Screen("حساب") }
                composable("workout") {
                    Screen("اجرای تمرین", "پایان" to {
                        nav.navigate("done") { popUpTo("home") }
                    })
                }
                composable("done") {
                    Screen("پایان جلسه", "برگشت به خانه" to { nav.popBackStack("home", false) })
                }
                composable("purchase") {
                    Screen("خرید", "برگشت" to { nav.popBackStack() })
                }
            }
        }
    }
}

@Composable
private fun BottomBar(nav: NavHostController, route: String?) {
    NavigationBar(containerColor = CardColor) {
        tabs.forEach { (target, label, icon) ->
            NavigationBarItem(
                selected = route == target,
                onClick = {
                    nav.navigate(target) {
                        popUpTo("home") { saveState = true }
                        launchSingleTop = true
                        restoreState = true
                    }
                },
                icon = { Text(icon) },
                label = { Text(label) }
            )
        }
    }
}

// صفحه‌ی خالی موقت
@Composable
private fun Screen(title: String, action: Pair<String, () -> Unit>? = null) {
    Column(
        Modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        if (action != null) {
            Button(onClick = { action.second() }, modifier = Modifier.fillMaxWidth().height(56.dp)) {
                Text(action.first)
            }
        }
    }
}
