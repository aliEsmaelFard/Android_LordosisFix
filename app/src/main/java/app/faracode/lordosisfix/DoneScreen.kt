package app.faracode.lordosisfix

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.faracode.lordosisfix.ui.theme.*
import coil.compose.AsyncImage

private fun fa(n: Int) = n.toString().map { '۰' + (it - '0') }.joinToString("")

@Composable
fun DoneScreen(onHome: () -> Unit) {
    val context = LocalContext.current
    val session = rememberSaveable { completedSessions(context) }
    val week = rememberSaveable { doneThisWeek(context).size }
    var answer by rememberSaveable { mutableStateOf<Int?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        AsyncImage("file:///android_asset/win.png", null, Modifier.size(120.dp))
        Text("آفرین!", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = Warm)
        Text("جلسه‌ی ${fa(session)} تمام شد · ${fa(week)} تمرین در این هفته", color = TextSub)
        Spacer(Modifier.height(12.dp))

        val chosen = answer
        if (chosen == null) {
            Text("کمرت چطور بود؟", style = MaterialTheme.typography.titleLarge)
            Text("خستگی عضله درد حساب نمی‌شود.", color = TextSub, style = MaterialTheme.typography.bodySmall)
            // یک لمس کافی است
            fun pick(value: Int) {
                saveFeeling(context, value)
                if (value == FEEL_GOOD) onHome() else answer = value
            }
            Feeling("🙂", "راحت بودم") { pick(FEEL_GOOD) }
            Feeling("😐", "کمی درد داشتم") { pick(FEEL_SOME_PAIN) }
            Feeling("😣", "خیلی درد داشتم") { pick(FEEL_BAD_PAIN) }
            TextButton(onClick = onHome) { Text("رد کردن", color = TextSub) }
        } else {
            Text("جلسه‌ی بعد را سبک‌تر می‌کنیم.", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            if (chosen == FEEL_BAD_PAIN) {
                // توصیه‌ی پزشک فقط بعد از دو جلسه‌ی پشت سر هم با درد زیاد
                val twice = feelings(context).takeLast(2).count { it.second == FEEL_BAD_PAIN } == 2
                Text(
                    if (twice) "دو جلسه پشت سر هم درد زیاد داشتی. پیشنهاد می‌کنیم با پزشک یا فیزیوتراپیست مشورت کنی."
                    else "اگر درد به پا می‌کشد یا بی‌حسی و ضعف داری، تمرین را متوقف کن و به پزشک مراجعه کن.",
                    color = TextSub, textAlign = TextAlign.Center
                )
            }
            Button(onClick = onHome, modifier = Modifier.fillMaxWidth().height(56.dp)) { Text("باشه") }
        }
    }
}

@Composable
private fun Feeling(face: String, label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CardColor)
            .clickable(onClick = onClick).padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(face, style = MaterialTheme.typography.headlineMedium)
        Text(label, style = MaterialTheme.typography.titleMedium)
    }
}
