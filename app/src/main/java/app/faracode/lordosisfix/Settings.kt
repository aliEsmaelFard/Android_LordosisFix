package app.faracode.lordosisfix

import android.content.Context
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private val Context.dataStore by preferencesDataStore("settings")
private val GENDER = stringPreferencesKey("gender")

// مقدار ذخیره‌شده، بدون مقدار موقتِ اولیه (برای صدای مربی)
suspend fun savedGender(context: Context): String =
    context.applicationContext.dataStore.data.first()[GENDER] ?: "female"

@Composable
fun rememberGender(): MutableState<String> {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val flow = remember { context.dataStore.data.map { it[GENDER] ?: "female" } }
    val state = flow.collectAsState("female")
    return remember {
        object : MutableState<String> {
            override var value: String
                get() = state.value
                set(v) { scope.launch { context.dataStore.edit { it[GENDER] = v } } }
            override fun component1() = value
            override fun component2(): (String) -> Unit = { value = it }
        }
    }
}