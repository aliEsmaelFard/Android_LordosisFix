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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Canvas
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.StrokeCap
import coil.compose.AsyncImage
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
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.width(4.dp).height(30.dp).clip(CircleShape).background(Mint))
                Text("امروز", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
            }
            WeekCard()

            if (finished) {
                Text("برنامه را کامل کردی. آفرین!", style = MaterialTheme.typography.titleLarge, color = Warm)
            } else {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Stat(fa(minutes), "دقیقه", Modifier.weight(1f))
                    Box(Modifier.width(1.dp).height(36.dp).background(Color.White.copy(alpha = 0.12f)))
                    Stat(fa(moves.size), "حرکت", Modifier.weight(1f))
                }
                Text("حرکات", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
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
private fun WeekCard() {
    val context = LocalContext.current
    val training = trainingDays(context)
    val done = doneThisWeek(context)
    val today = todayIndex()
    val names = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")
    val doneToday = today in done
    val rest = today !in training && !doneToday

    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // باکس امروز
        val box = RoundedCornerShape(28.dp)
        Row(
            Modifier.fillMaxWidth().clip(box)
                .background(Brush.horizontalGradient(listOf(CardColor, Color(0xFF123F55))))
                .border(1.dp, Mint.copy(alpha = 0.3f), box).padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                Box(
                    Modifier.size(64.dp).clip(CircleShape)
                        .background(if (rest) Color.White.copy(alpha = 0.10f) else Mint),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        weekIcon(rest), null, Modifier.size(38.dp),
                        colorFilter = ColorFilter.tint(if (rest) TextMain else OnButton)
                    )
                }
            }
            Column(Modifier.weight(1f)) {
                Text(names[today], style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextMain)
                Text(if (doneToday) "تمرین انجام شد" else if (rest) "روز استراحت" else "روز تمرین", color = TextSub)
            }
            if (doneToday) {
                Box(Modifier.width(1.dp).height(48.dp).background(Color.White.copy(alpha = 0.15f)))
                Canvas(Modifier.size(44.dp)) {
                    fun line(x1: Float, y1: Float, x2: Float, y2: Float, w: Float) = drawLine(
                        Mint, Offset(size.width * x1, size.height * y1), Offset(size.width * x2, size.height * y2),
                        strokeWidth = w.dp.toPx(), cap = StrokeCap.Round
                    )
                    // تیک و سه خط درخشش
                    line(0.30f, 0.62f, 0.50f, 0.82f, 5f)
                    line(0.50f, 0.82f, 0.92f, 0.38f, 5f)
                    line(0.12f, 0.58f, 0.02f, 0.58f, 3f)
                    line(0.22f, 0.36f, 0.12f, 0.26f, 3f)
                    line(0.44f, 0.24f, 0.42f, 0.08f, 3f)
                }
            }
        }

        // هفته: همه‌ی روزها روی یک کارت، فقط امروز رنگی است
        val strip = RoundedCornerShape(24.dp)
        Row(
            Modifier.fillMaxWidth().clip(strip).background(CardColor.copy(alpha = 0.7f))
                .border(1.dp, Color.White.copy(alpha = 0.07f), strip).padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            names.indices.forEach { i ->
                DayCapsule(
                    fa(i + 1), isToday = i == today, isDone = i in done,
                    isTraining = i in training || i in done, past = i < today,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DayCapsule(
    number: String, isToday: Boolean, isDone: Boolean, isTraining: Boolean, past: Boolean, modifier: Modifier
) {
    val shape = RoundedCornerShape(18.dp)
    val content = if (isToday) OnButton else TextMain
    Column(
        modifier.clip(shape)
            .then(if (isToday) Modifier.background(ButtonGradient) else Modifier)
            .alpha(if (past && !isDone) 0.4f else 1f)
            .height(82.dp), // حدود ۱۵٪ کوتاه‌تر
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
    ) {
        // عدد کم‌رنگ است تا آیکن بیشتر دیده شود
        Text(number, color = if (isToday) OnButton.copy(alpha = 0.6f) else TextSub.copy(alpha = 0.55f), fontWeight = FontWeight.Bold, fontSize = 17.sp)
        AsyncImage(
            weekIcon(!isTraining), if (isTraining) "تمرین" else "استراحت", Modifier.size(24.dp),
            colorFilter = ColorFilter.tint(if (isDone && !isToday) Mint else content),
            alpha = if (isTraining) 1f else 0.55f // استراحت آرام‌تر دیده می‌شود
        )
    }
}

// آیکن‌ها از پوشه‌ی assets
private fun weekIcon(rest: Boolean) = "file:///android_asset/" + if (rest) "reset.png" else "sport.png"

@Composable
private fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(label, color = TextSub, style = MaterialTheme.typography.labelMedium)
    }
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