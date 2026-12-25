package app.faracode.lordosisfix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.border
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.faracode.lordosisfix.ui.theme.*

private fun fa(n: Int) = n.toString().map { '۰' + (it - '0') }.joinToString("")

@Composable
fun HomeScreen(onStart: () -> Unit) {
    val context = LocalContext.current
    val gender by rememberGender()
    val exercises = remember { loadExercises(context).associateBy { it.id } }
    val done = completedSessions(context)
    val finished = done >= TOTAL_SESSIONS
    val trained = trainedToday(context)
    val number = (done + 1).coerceAtMost(TOTAL_SESSIONS)
    val session = remember(number) { buildSession(number) }
    val moves = remember(number) { session.map { it.id }.distinct() }
    // تخمین: هر تکرار حدود ۴ ثانیه، به‌اضافه‌ی استراحت
    val minutes = remember(number) {
        (session.sumOf { (if (it.seconds > 0) it.seconds else it.reps * 4) + it.rest } + 59) / 60
    }
    var ask by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("امروز", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            WeekCard(done, finished)
            TotalCard(done)

            if (finished) {
                Text("برنامه را کامل کردی. آفرین!", style = MaterialTheme.typography.titleLarge, color = Warm)
            } else {
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "حرکات", Modifier.weight(1f),
                        style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                    )
                    Chip("${fa(minutes)} دقیقه")
                    Spacer(Modifier.width(8.dp))
                    Chip("${fa(moves.size)} حرکت")
                }
                moves.forEach { id ->
                    val name = exercises.getValue(id).name
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CardColor).padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HoldGif(
                            gender, id, name, mirror = false,
                            modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)).background(Color.White)
                        )
                        Text(name, Modifier.weight(1f).padding(horizontal = 14.dp), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
        if (!finished) GradientButton("شروع تمرین", Modifier.padding(bottom = 12.dp)) {
            if (trained) ask = true else onStart()
        }
    }

    if (ask) Dialog(onDismissRequest = { ask = false }) {
        Column(
            Modifier.clip(RoundedCornerShape(28.dp)).background(CardColor)
                .border(1.dp, Warm.copy(alpha = 0.5f), RoundedCornerShape(28.dp)).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                Modifier.size(72.dp).clip(CircleShape).background(Warm.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) { Text("🏅", style = MaterialTheme.typography.headlineLarge) }
            Text("امروز تمرین کرده‌ای", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextMain)
            Text(
                "عضله‌ها برای قوی شدن به استراحت هم نیاز دارند. بهتر است جلسه‌ی بعد را فردا یا پس‌فردا بروی.",
                color = TextSub, textAlign = TextAlign.Center
            )
            GradientButton("باشه، بعداً") { ask = false }
            TextButton(onClick = { ask = false; onStart() }) { Text("همین حالا شروع می‌کنم", color = TextSub) }
        }
    }
}

@Composable
private fun WeekCard(done: Int, finished: Boolean) {
    val week = done.coerceAtMost(TOTAL_SESSIONS - 1) / 3 + 1
    val completed = if (finished) 3 else done % 3 // جلسه‌های تمام‌شده‌ی این هفته
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF2F3466), CardColor)))
            .border(1.dp, Color.White.copy(alpha = 0.08f), shape).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "جلسه‌های این هفته", Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold
            )
            Text("هفته‌ی ${fa(week)} از ${fa(TOTAL_SESSIONS / 3)}", color = TextSub, style = MaterialTheme.typography.labelLarge)
        }
        // سه ایستگاه متصل به هم
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            val doneColor = Color(0xFF3B4274) // آبیِ کم‌رنگ برای جلسه‌ی انجام‌شده
            repeat(3) { i ->
                if (i > 0) Box(
                    Modifier.weight(1f).padding(horizontal = 6.dp).height(4.dp).clip(CircleShape)
                        .background(if (i <= completed) doneColor else Color.White.copy(alpha = 0.10f))
                )
                val isDone = i < completed
                val isNext = i == completed
                // هاله‌ی دور عدد
                val halo = when {
                    isNext -> Mint.copy(alpha = 0.20f)
                    isDone -> doneColor.copy(alpha = 0.35f)
                    else -> Color.Transparent
                }
                Box(Modifier.size(64.dp).clip(CircleShape).background(halo), contentAlignment = Alignment.Center) {
                    val circle = Modifier.size(50.dp).clip(CircleShape)
                    Box(
                        when {
                            isNext -> circle.background(ButtonGradient)
                            isDone -> circle.background(doneColor)
                            else -> circle.background(Color.White.copy(alpha = 0.06f))
                                .border(2.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            fa(i + 1),
                            color = if (isNext) OnButton else TextSub,
                            style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TotalCard(done: Int) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CardColor).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(Modifier.fillMaxWidth()) {
            Text("پیشرفت کل برنامه", Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            Text("${fa(done)} از ${fa(TOTAL_SESSIONS)} جلسه", color = TextSub, style = MaterialTheme.typography.labelLarge)
        }
        Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.10f))) {
            Box(Modifier.fillMaxWidth(done.toFloat() / TOTAL_SESSIONS).fillMaxHeight().clip(CircleShape).background(ButtonGradient))
        }
    }
}

@Composable
private fun Chip(text: String) {
    Text(
        text, Modifier.clip(CircleShape).background(CardColor).padding(horizontal = 12.dp, vertical = 6.dp),
        color = TextSub, style = MaterialTheme.typography.labelLarge
    )
}

@Composable
private fun GradientButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Button(
        onClick = onClick,
        shape = shape,
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = OnButton),
        modifier = modifier.fillMaxWidth().height(58.dp).background(ButtonGradient, shape)
    ) { Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
}