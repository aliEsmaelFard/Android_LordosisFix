package app.faracode.lordosisfix

import android.os.Build
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.faracode.lordosisfix.ui.theme.*
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import kotlinx.coroutines.delay

@Composable
fun WorkoutScreen(light: Boolean = false, onDone: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val gender by rememberGender()
    val exercises = remember { loadExercises(context).associateBy { it.id } }

    val number = rememberSaveable { (completedSessions(context) + 1).coerceAtMost(TOTAL_SESSIONS) }
    val easier = rememberSaveable { needsEasier(context) }
    val session = remember { if (light) buildLightSession() else buildSession(number, easier) }

    var index by rememberSaveable { mutableIntStateOf(0) }
    var resting by rememberSaveable { mutableStateOf(false) }
    var paused by rememberSaveable { mutableStateOf(false) }
    var leftMs by rememberSaveable { mutableIntStateOf(session[0].seconds * 1000) }
    val left by remember { derivedStateOf { (leftMs + 999) / 1000 } }
    var total by rememberSaveable { mutableIntStateOf(session[0].seconds) }
    var sound by rememberSaveable { mutableStateOf(true) }
    var help by remember { mutableStateOf(false) }

    val step = session[index]
    val ex = exercises.getValue(step.id)
    val title = if (step.note.isEmpty()) ex.name else "${ex.name} · ${step.note}"
    var tip by remember(index) { mutableIntStateOf(0) }

    // صدای مربی
    val voice by produceState<String?>(null) { value = savedGender(context) }
    var announced by rememberSaveable { mutableIntStateOf(-1) }
    var finished by remember { mutableStateOf(false) }
    var success by remember { mutableStateOf(false) } // حرکت قبلی کامل انجام شد

    // صفحه در طول تمرین خاموش نشود
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose {
            view.keepScreenOn = false
            if (!finished) Coach.stop() // جمله‌ی پایان تا آخر پخش شود
        }
    }

    fun next(completed: Boolean = false) { // رد کردن، صدای موفقیت ندارد
        if (index == session.lastIndex) {
            if (!light) completeSession(context, number) // تمرین سبک ثبت نمی‌شود
            finished = true
            val g = voice
            if (sound && g != null) {
                if (completed) Coach.say(context, g, Coach.SUCCESS, "done") else Coach.say(context, g, "done")
            }
            onDone(); return
        }
        leftMs = step.rest * 1000
        total = step.rest
        success = completed
        resting = true
        paused = false
        index++
    }

    fun previous() {
        if (index == 0) return
        index--
        success = false
        resting = false
        paused = false
        leftMs = session[index].seconds * 1000
        total = session[index].seconds
    }

    fun endRest() {
        resting = false
        leftMs = session[index].seconds * 1000
        total = session[index].seconds
    }

    // اعلام مرحله: در استراحت، step همان حرکت بعدی است
    LaunchedEffect(index, resting, voice) {
        val g = voice ?: return@LaunchedEffect
        val sameStep = announced == index // استراحت همین حرکت تمام شده
        announced = index
        if (!sound) return@LaunchedEffect
        val name = if (step.note == "سمت چپ") "other_side" else step.id
        // «۸ تکرار» یا «۳۰ ثانیه نگه دارید»
        val amount = if (step.seconds > 0) listOf("num_${step.seconds}", "hold_seconds")
        else listOf("num_${step.reps}", "reps")
        val names = when {
            resting -> buildList {
                if (success) add(Coach.SUCCESS)
                add("rest")
                if (index == session.indexOfFirst { "دور 2" in it.section }) add("round_two")
                if (step.note != "سمت چپ") add("next_exercise")
                add(name)
                addAll(amount)
            }
            sameStep -> listOf("start") + amount
            index == 0 -> listOf("ready", name) + amount + "start"
            else -> listOf(name) + amount + "start" // برگشت به حرکت قبلی
        }
        Coach.say(context, g, *names.toTypedArray())
    }

    LaunchedEffect(paused) { if (paused) Coach.stop() }

    LaunchedEffect(index, resting, paused) {
        if (!paused && (resting || step.seconds > 0)) {
            // زمان با فریم‌های صفحه کم می‌شود تا نرم و دقیق باشد
            var last = withFrameMillis { it }
            var second = (leftMs + 999) / 1000
            while (leftMs > 0) {
                withFrameMillis { now ->
                    leftMs = (leftMs - (now - last).toInt()).coerceAtLeast(0)
                    last = now
                }
                val s = (leftMs + 999) / 1000
                if (s != second) {
                    second = s
                    // شمارش معکوس سه ثانیه‌ی آخر، هم در استراحت و هم در حرکت
                    val g = voice
                    if (sound && g != null) {
                        if (s in 1..3) Coach.say(context, g, "num_$s")
                        else if (!resting && s == 10 && total > 10) Coach.say(context, g, "ten_left")
                    }
                }
            }
            if (resting) endRest() else next(completed = true)
        }
    }

    // توضیح‌ها یکی‌یکی عوض می‌شوند
    LaunchedEffect(index) {
        while (true) { delay(6000); tip = (tip + 1) % ex.steps.size }
    }

    val time = "%02d:%02d".format(java.util.Locale.US, left / 60, left % 60)

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(if (light) "تمرین سبک" else "جلسه $number", style = MaterialTheme.typography.titleMedium)
            Text("  •  گام ${index + 1} از ${session.size}", color = TextSub)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { sound = !sound; if (!sound) Coach.stop() }) { Text(if (sound) "🔊" else "🔇") }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            session.indices.forEach { i ->
                val color = if (i < index) Mint else if (i == index) Warm else CardColor
                Box(Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(color))
            }
        }

        // بیشترین فضا برای تصویر
        val picture = Modifier.weight(1f).fillMaxWidth().padding(vertical = 10.dp)
            .clip(RoundedCornerShape(20.dp))
        if (step.seconds > 0) key(resting) {
            HoldGif(gender, step.id, ex.name, step.note == "سمت چپ", picture, animate = resting)
        }
        else AsyncImage(
            model = ImageRequest.Builder(context)
                .data("file:///android_asset/gifs/$gender/${step.id}.gif")
                .decoderFactory(
                    if (Build.VERSION.SDK_INT >= 28) ImageDecoderDecoder.Factory()
                    else GifDecoder.Factory()
                )
                .build(),
            contentDescription = ex.name,
            contentScale = ContentScale.Fit,
            modifier = picture
        )

        if (resting) {
            // کارت حرکت بعدی؛ کل کارت قابل لمس است
            val card = RoundedCornerShape(24.dp)
            Row(
                Modifier.fillMaxWidth().clip(card).background(CardColor)
                    .border(1.dp, ButtonGradient, card)
                    .clickable { help = true; paused = true }.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    Modifier.size(84.dp).background(BackgroundEnd, RoundedCornerShape(20.dp)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(if (step.seconds > 0) "${step.seconds}" else "${step.reps}×",
                        color = Warm, style = MaterialTheme.typography.headlineMedium)
                    Text(if (step.seconds > 0) "ثانیه" else "تکرار",
                        color = TextSub, style = MaterialTheme.typography.labelLarge)
                }
                Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    Text("بعدی", color = Mint, style = MaterialTheme.typography.labelMedium)
                    Text(title, style = MaterialTheme.typography.titleMedium)
                }
            }
            Spacer(Modifier.height(16.dp))
            TimerBox(time, left, { if (total > 0) leftMs / (total * 1000f) else 0f }, "استراحت")
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = { leftMs += 30_000; total += 30 },
                    modifier = Modifier.weight(1f).height(56.dp)
                ) { Text("+۳۰ ثانیه") }
                Box(Modifier.weight(1f)) { MainButton("رد کردن") { endRest() } }
            }
        } else {
            TextButton(onClick = { help = true; paused = true }) {
                Text("$title  ⓘ", style = MaterialTheme.typography.titleLarge,
                    color = TextMain, textAlign = TextAlign.Center)
            }
            val hint = if (step.id == "dead-bug" && (light || number <= 3)) "فقط کمر را به زمین فشار دهید؛ دست و پا ثابت."
            else ex.steps[tip % ex.steps.size]
            Text(hint, style = MaterialTheme.typography.bodyMedium, color = TextSub,
                textAlign = TextAlign.Center, minLines = 2)
            if (step.seconds > 0) {
                TimerBox(time, left, { if (total > 0) leftMs / (total * 1000f) else 0f }, if (paused) "متوقف" else "نگه دارید")
                Spacer(Modifier.height(12.dp))
            } else Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${step.reps}×", fontSize = 52.sp, style = MaterialTheme.typography.displayMedium)
                Spacer(Modifier.width(10.dp))
                Text("تکرار", color = TextSub, style = MaterialTheme.typography.titleMedium)
            }
            if (step.seconds > 0) MainButton(if (paused) "ادامه" else "توقف") { paused = !paused }
            else MainButton("انجام شد ✓") { next(completed = true) }
            Row(Modifier.fillMaxWidth()) {
                TextButton(onClick = { previous() }, enabled = index > 0, modifier = Modifier.weight(1f)) {
                    Text("قبلی")
                }
                TextButton(onClick = { next() }, modifier = Modifier.weight(1f)) { Text("رد کردن") }
            }
        }
    }

    if (help) ExerciseSheet(ex, gender) { help = false; paused = false }
}

@Composable
private fun MainButton(text: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Button(
        onClick = onClick,
        shape = shape,
        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = OnButton),
        modifier = Modifier.fillMaxWidth().height(56.dp).background(ButtonGradient, shape)
    ) { Text(text, style = MaterialTheme.typography.titleMedium) }
}

// قاب مینیمال: یک خط باریک که آرام کم می‌شود
@Composable
private fun TimerBox(time: String, left: Int, progress: () -> Float, label: String) {
    val color = if (left in 1..3) Warm else Mint.copy(alpha = 0.7f)
    Box(Modifier.size(width = 190.dp, height = 92.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = 3.dp.toPx()
            val path = Path().apply {
                addRoundRect(RoundRect(w, w, size.width - w, size.height - w,
                    CornerRadius(28.dp.toPx())))
            }
            drawPath(path, Overlay.copy(alpha = 0.08f), style = Stroke(w))
            val measure = PathMeasure().apply { setPath(path, false) }
            val part = Path()
            measure.getSegment(0f, measure.length * progress().coerceIn(0f, 1f), part, true)
            drawPath(part, color, style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(time, fontSize = 34.sp, style = MaterialTheme.typography.headlineMedium)
            Text(label, color = TextSub, style = MaterialTheme.typography.labelSmall)
        }
    }
}