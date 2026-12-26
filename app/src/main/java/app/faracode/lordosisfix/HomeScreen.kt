package app.faracode.lordosisfix

import android.content.pm.ApplicationInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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

// شبیه‌ساز روزها: برای تست true کن (فقط در نسخه‌ی debug کار می‌کند)
private const val SHOW_TEST_PANEL = true

// عنوان مشترک صفحه‌های اصلی
@Composable
fun ScreenTitle(text: String) =
    Text(text, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

@Composable
fun HomeScreen(onStart: () -> Unit, onLight: () -> Unit) {
    val context = LocalContext.current
    val gender by rememberGender()
    val exercises = remember { loadExercises(context).associateBy { it.id } }
    val done = completedSessions(context)
    val finished = done >= TOTAL_SESSIONS
    val trained = trainedToday(context)
    val number = (done + 1).coerceAtMost(TOTAL_SESSIONS)
    val easier = needsEasier(context)
    val session = remember(number, easier) { buildSession(number, easier) }
    val moves = remember(session) { session.map { it.id }.distinct() }
    // تخمین: هر تکرار حدود ۴ ثانیه، به‌اضافه‌ی استراحت
    val minutes = remember(session) {
        (session.sumOf { (if (it.seconds > 0) it.seconds else it.reps * 4) + it.rest } + 59) / 60
    }
    var openId by remember { mutableStateOf<String?>(null) }
    var ask by remember { mutableStateOf(false) }
    val debug = SHOW_TEST_PANEL && context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0

    val today = todayIndex()
    val training = trainingDays(context)
    val trainNow = today in training && !trained
    // روز تمرینی از همین هفته که گذشته و انجام نشده
    val doneDaysNow = doneThisWeek(context)
    val missed = today !in training && !trained &&
            training.count { it < today } > doneDaysNow.count { it < today }
    // در این حالت‌ها دکمه مستقیم جلسه را شروع می‌کند؛ وگرنه دیالوگ باز می‌شود
    val canStart = !finished && !trained && (done == 0 || trainNow || missed)
    val nextDay = (1..7).map { (today + it) % 7 }.first { it in training }
    val heading = if (trainNow) "تمرین امروز" else "جلسه‌ی بعد · ${DAY_NAMES[nextDay]}"

    Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ScreenTitle("امروز")
            WeekCard(onDayClick = if (debug) { i -> dayOffset += i - todayIndex() } else null)
            if (debug) TestPanel(number)
            if (easier && !finished) Text("این جلسه سبک‌تر است (یک دور).", color = TextSub)

            if (finished) {
                Text("برنامه را کامل کردی. آفرین!", style = MaterialTheme.typography.titleLarge, color = Warm)
            } else {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(heading, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("${fa(moves.size)} حرکت · ${fa(minutes)} دقیقه", color = TextSub, style = MaterialTheme.typography.labelLarge)
                }
                moves.forEach { id ->
                    val name = exercises.getValue(id).name
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(CardColor)
                            .clickable { openId = id }.padding(8.dp),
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
        GradientButton("شروع تمرین", Modifier.padding(bottom = 12.dp)) {
            if (canStart) onStart() else ask = true
        }
    }

    openId?.let { ExerciseSheet(exercises.getValue(it), gender) { openId = null } }

    if (ask) Dialog(onDismissRequest = { ask = false }) {
        Column(
            Modifier.clip(RoundedCornerShape(28.dp)).background(CardColor)
                .border(1.dp, Warm.copy(alpha = 0.5f), RoundedCornerShape(28.dp)).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (trained) AsyncImage("file:///android_asset/win.png", null, Modifier.size(96.dp))
            else AsyncImage(weekIcon(true), null, Modifier.size(72.dp), colorFilter = ColorFilter.tint(Warm))
            Text(if (trained) "امروز تمرین کرده‌ای" else if (finished) "برنامه را کامل کرده‌ای" else "امروز روز استراحت است",
                style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = TextMain)
            Text("عضله‌ها برای قوی شدن به استراحت هم نیاز دارند. اگر دوست داری حرکت کنی، تمرین سبک را انجام بده.",
                color = TextSub, textAlign = TextAlign.Center)
            GradientButton("شروع تمرین سبک") { ask = false; onLight() }
            TextButton(onClick = { ask = false }) { Text("باشه، بعداً", color = TextSub) }
        }
    }
}

@Composable
private fun WeekCard(onDayClick: ((Int) -> Unit)?) {
    val context = LocalContext.current
    val training = trainingDays(context)
    val done = doneThisWeek(context)
    val today = todayIndex()
    val names = DAY_NAMES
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
                        .then(if (onDayClick != null) Modifier.clip(RoundedCornerShape(18.dp)).clickable { onDayClick(i) } else Modifier)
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

// ابزار تست؛ فقط در نسخه‌ی debug دیده می‌شود
@Composable
private fun TestPanel(number: Int) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("تست · جلسه‌ی ${fa(number)} · جابه‌جایی: ${dayOffset} روز", color = Warm, style = MaterialTheme.typography.labelMedium)
        Row(Modifier.fillMaxWidth()) {
            TextButton({ dayOffset-- }, Modifier.weight(1f)) { Text("روز قبل") }
            TextButton({ dayOffset++ }, Modifier.weight(1f)) { Text("روز بعد") }
            TextButton({ completeSession(context, number) }, Modifier.weight(1f)) { Text("ثبت تمرین") }
            TextButton({ resetProgress(context) }, Modifier.weight(1f)) { Text("از اول") }
        }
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