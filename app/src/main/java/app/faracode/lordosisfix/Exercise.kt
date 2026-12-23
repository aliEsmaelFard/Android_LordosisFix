package app.faracode.lordosisfix

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.faracode.lordosisfix.ui.theme.*
import org.json.JSONObject

data class Exercise(val id: String, val name: String, val phase: Int, val steps: List<String>)

fun loadExercises(context: Context): List<Exercise> {
    fun read(file: String) = JSONObject(context.assets.open(file).bufferedReader().use { it.readText() })
    val fa = read("exercises_fa.json")
    val list = read("lordosis_exercises_v2.json").getJSONArray("exercises")
    return List(list.length()) { i ->
        val e = list.getJSONObject(i)
        val id = e.getString("id")
        val t = fa.optJSONObject(id) // اگر ترجمه نبود، متن انگلیسی
        val steps = (t ?: e).getJSONArray("steps")
        Exercise(
            id = id,
            name = (t ?: e).getString("name"),
            phase = e.getInt("phase"),
            steps = List(steps.length()) { steps.getString(it) }
        )
    }
}

@Composable
fun PlanScreen(onBuy: () -> Unit) {
    val context = LocalContext.current
    val exercises = remember { loadExercises(context) }
    var openId by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { Text("برنامه‌ی ۱۲ هفته‌ای", style = MaterialTheme.typography.headlineSmall) }
        items(exercises, key = { it.id }) { ex ->
            Card(Modifier.fillMaxWidth().clickable { openId = if (openId == ex.id) null else ex.id }) {
                Column(Modifier.padding(16.dp)) {
                    Text(ex.name, style = MaterialTheme.typography.titleMedium)
                    Text("مرحله‌ی ${ex.phase}", color = TextSub)
                    if (openId == ex.id) ex.steps.forEach {
                        Text("• $it", Modifier.padding(top = 6.dp))
                    }
                }
            }
        }
        item {
            Button(onClick = onBuy, modifier = Modifier.fillMaxWidth()) { Text("خرید دسترسی") }
        }
        item { Text("OwnGym exercise library (CC BY 4.0) · assets.owngym.app", color = TextSub) }
    }
}