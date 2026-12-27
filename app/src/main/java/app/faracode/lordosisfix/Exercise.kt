package app.faracode.lordosisfix

import android.content.Context
import org.json.JSONObject

data class Exercise(val id: String, val name: String, val phase: Int, val steps: List<String>)
fun loadExercises(context: Context): List<Exercise> {
    val text = context.assets.open("exercises.json").bufferedReader().use { it.readText() }
    val list = JSONObject(text).getJSONArray("exercises")
    return List(list.length()) { i ->
        val e = list.getJSONObject(i)
        val steps = e.getJSONArray("steps_fa")
        Exercise(
            id = e.getString("id"),
            name = e.getString("name_fa"),
            phase = e.getInt("phase"),
            steps = List(steps.length()) { steps.getString(it) }
        )
    }
}