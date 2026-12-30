package app.faracode.lordosisfix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.*
import app.faracode.lordosisfix.ui.theme.*

private val tabs = listOf(
    Triple("home", "امروز", R.drawable.ic_nav_home),
    Triple("plan", "برنامه", R.drawable.ic_nav_plan),
    Triple("guide", "دانشنامه", R.drawable.ic_nav_guide),
    Triple("progress", "پیشرفت", R.drawable.ic_nav_progress),
    Triple("account", "حساب", R.drawable.ic_nav_account)
)

@Composable
fun App() {
    val nav = rememberNavController()
    val context = LocalContext.current
    val start = remember { if (isOnboarded(context)) "home" else "welcome" }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route

    fun finishOnboarding() {
        setOnboarded(context)
        nav.navigate("home") { popUpTo(nav.graph.id) { inclusive = true } }
    }

    Box(Modifier.fillMaxSize().background(AppBackground)) {
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = TextMain,
            bottomBar = { if (tabs.any { it.first == route }) BottomBar(nav, route) }
        ) { padding ->
            val insets by rememberUpdatedState(padding) // همیشه مقدار تازه
            NavHost(nav, startDestination = start) {
                // هر صفحه حاشیه‌ی خودش را دارد تا هنگام جابه‌جایی اندازه‌اش نپرد
                fun page(route: String, content: @Composable () -> Unit) = composable(route) {
                    Box(Modifier.fillMaxSize().padding(insets)) { content() }
                }
                composable("welcome") { WelcomeScreen { nav.navigate("assessment") } }
                page("assessment") { AssessmentScreen(onNext = { nav.navigate("plans") }) }
                page("plans") { PlansScreen { finishOnboarding() } }
                page("home") {
                    HomeScreen(onStart = { nav.navigate("workout") }, onLight = { nav.navigate("light") })
                }
                page("plan") { PlanScreen(onBuy = { nav.navigate("purchase") }) }
                page("guide") {
                    GuideScreen(
                        onPlan = {
                            nav.navigate("plan") {
                                popUpTo("home") { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        onBuy = { nav.navigate("purchase") }
                    )
                }
                page("purchase") { PlansScreen { nav.popBackStack() } }
                page("progress") { ProgressScreen() }
                page("account") {
                    AccountScreen(onBuy = { nav.navigate("purchase") }, onReview = { nav.navigate("review") })
                }
                page("review") { ReviewScreen() }
                page("workout") { WorkoutScreen(onDone = { nav.navigate("done") { popUpTo("home") } }) }
                page("light") { WorkoutScreen(light = true, onDone = { nav.popBackStack() }) }
                page("done") { DoneScreen(onHome = { nav.popBackStack("home", false) }) }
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
                icon = { Icon(painterResource(icon), contentDescription = null) },
                label = { Text(label) }
            )
        }
    }
}