package app.faracode.lordosisfix

import android.content.pm.ApplicationInfo
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.faracode.lordosisfix.ui.theme.*
import coil.compose.AsyncImage

// برای دیدن ظاهر صفحه با داده‌ی ساختگی true کن (چیزی ذخیره نمی‌شود)
private const val SHOW_SAMPLE_DATA = true // بعد از دیدن، false کن

private val SomePain = Color(0xFFF59E6B)
private val BadPain = Color(0xFFE57373)
private val Faint = Color.White.copy(alpha = 0.08f)

private fun fa(n: Int) = n.toString().map { '۰' + (it - '0') }.joinToString("")
private fun weekStart(day: Long) = day - (day + 5) % 7 // شنبه
private fun painColor(level: Int) = when (level) { FEEL_GOOD -> Mint; FEEL_SOME_PAIN -> SomePain; else -> BadPain }

private data class Stats(val done: Int, val days: Set<Long>, val feelings: List<Int>)

private fun sample(): Stats {
    val start = weekStart(today()) - 7 * 7
    val days = (0..7).flatMap { w -> listOf(0, 2, 4).map { start + w * 7 + it } }
        .filter { it <= today() && it % 11 != 0L }.toSet()
    return Stats(days.size, days, listOf(2, 2, 2, 1, 2, 2, 1, 1, 0, 2, 1, 0, 0, 1, 0, 0))
}

@Composable
fun ProgressScreen() {
    val context = LocalContext.current
    val debug = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    val stats = if (SHOW_SAMPLE_DATA && debug) sample()
    else Stats(completedSessions(context), trainedDays(context), feelings(context).map { it.second })

    // هر تکرار حدود ۴ ثانیه حساب شده
    val minutes = remember(stats.done) {
        (1..stats.done).sumOf { n ->
            buildSession(n).sumOf { (if (it.seconds > 0) it.seconds else it.reps * 4) + it.rest }
        } / 60
    }
    val perWeek = stats.days.groupingBy { weekStart(it) }.eachCount()
    val thisWeek = weekStart(today())

    // هفته‌های کامل پشت سر هم؛ هفته‌ی جاری تا تمام نشده زنجیره را قطع نمی‌کند
    var streak = if ((perWeek[thisWeek] ?: 0) >= 3) 1 else 0
    var week = thisWeek - 7
    while ((perWeek[week] ?: 0) >= 3) { streak++; week -= 7 }

    val grow = remember { Animatable(0f) }
    LaunchedEffect(Unit) { grow.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenTitle("پیشرفت")
        Hero(stats, perWeek[thisWeek] ?: 0, grow.value)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(fa(streak), "هفته‌ی کامل پیاپی", Warm, Modifier.weight(1f))
            Tile(fa(minutes), "دقیقه تمرین", Sky, Modifier.weight(1f))
        }
        PainCard(stats.feelings)
        MonthCalendar(stats.days)
        Goals(stats.done, grow.value)
    }
}

@Composable
private fun Section(title: String, subtitle: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (subtitle != null) Text(subtitle, color = TextSub, style = MaterialTheme.typography.bodySmall)
        }
        content()
    }
}

@Composable
private fun Tile(value: String, label: String, color: Color, modifier: Modifier) {
    Column(modifier.background(CardColor, RoundedCornerShape(20.dp)).padding(vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        Text(label, color = TextSub, style = MaterialTheme.typography.labelSmall)
    }
}

// پیام متناسب با حال‌وروز خود کاربر
private fun message(stats: Stats, weekCount: Int): Pair<String, String> {
    val last = stats.days.maxOrNull()
    val f = stats.feelings
    return when {
        stats.done == 0 -> "مسیرت از اینجا شروع می‌شود" to "اولین جلسه را انجام بده تا این صفحه جان بگیرد."
        stats.done >= TOTAL_SESSIONS -> "تا آخر مسیر رفتی!" to "کل برنامه را تمام کردی."
        weekCount >= 3 -> "این هفته کامل شد" to "عالی بود. حالا وقت استراحت است."
        last != null && today() - last >= 14 -> "خوش برگشتی" to "از همان جایی که بودی ادامه بده."
        f.size >= 6 && f.takeLast(3).sum() < f.takeLast(6).take(3).sum() ->
            "داری راحت‌تر تمرین می‌کنی" to "در سه جلسه‌ی اخیر کمتر درد ثبت کرده‌ای."
        weekCount > 0 -> "خوب پیش می‌روی" to "${fa(3 - weekCount)} تمرین تا کامل شدن این هفته."
        else -> "این هفته منتظر توست" to "یک جلسه کافی است تا دوباره راه بیفتی."
    }
}

// کارت اصلی: پیام، تمرین‌های این هفته و کل مسیر
@Composable
private fun Hero(stats: Stats, weekCount: Int, grow: Float) {
    val (title, text) = message(stats, weekCount)
    val week = stats.done.coerceAtMost(TOTAL_SESSIONS - 1) / 3 + 1
    val shape = RoundedCornerShape(24.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape)
            .background(Brush.linearGradient(listOf(Color(0xFF2C2866), Color(0xFF123F55))))
            .border(1.dp, Mint.copy(alpha = 0.3f), shape).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(text, color = TextSub, style = MaterialTheme.typography.bodyMedium)
        }
        Box(Modifier.fillMaxWidth().height(10.dp).clip(CircleShape).background(Faint)) {
            Box(Modifier.fillMaxWidth(grow * stats.done / TOTAL_SESSIONS).fillMaxHeight()
                .clip(CircleShape).background(ButtonGradient))
        }
        Row(Modifier.fillMaxWidth()) {
            Text("هفته‌ی ${fa(week)} از ۲۶", Modifier.weight(1f), style = MaterialTheme.typography.labelLarge)
            Text("${fa(stats.done)} از ${fa(TOTAL_SESSIONS)} جلسه", color = TextSub,
                style = MaterialTheme.typography.labelLarge)
        }
    }
}

// هر نقطه یک جلسه است؛ بالاتر یعنی حال بهتر
@Composable
private fun PainCard(all: List<Int>) = Section(
    "حال کمرت بعد از تمرین",
    if (all.isEmpty()) null else "${fa(all.takeLast(12).size)} جلسه‌ی اخیر"
) {
    val last = all.takeLast(12)
    if (last.isEmpty()) {
        Text("بعد از اولین جلسه، اینجا روند را می‌بینی.", color = TextSub)
        return@Section
    }
    if (last.size >= 8) {
        // عدد کمتر یعنی درد کمتر
        val change = last.takeLast(4).sum() - last.takeLast(8).take(4).sum()
        Text(
            if (change < 0) "این چند جلسه حالت بهتر بوده 👏"
            else if (change > 0) "این چند جلسه درد بیشتری داشتی"
            else "حالت تقریباً ثابت بوده",
            color = if (change < 0) Mint else if (change > 0) SomePain else TextSub,
            style = MaterialTheme.typography.titleSmall
        )
    }

    var mode by rememberSaveable { mutableIntStateOf(0) }
    Row(Modifier.align(Alignment.Start).clip(CircleShape).background(Faint).padding(2.dp)) {
        listOf("خطی", "ستونی", "دایره‌ای").forEachIndexed { i, name ->
            Text(
                name,
                Modifier.clip(CircleShape)
                    .background(if (mode == i) Faint else Color.Transparent)
                    .clickable { mode = i }.padding(horizontal = 13.dp, vertical = 5.dp),
                color = if (mode == i) TextMain else TextSub,
                style = MaterialTheme.typography.labelMedium
            )
        }
    }

    // نمودارها چپ‌به‌راست‌اند تا جدیدترین جلسه سمت راست باشد
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Column {
            when (mode) {
                0 -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Canvas(Modifier.weight(1f).height(96.dp)) {
                        val pad = 12.dp.toPx()
                        val step = (size.width - 2 * pad) / 11
                        val gap = (size.height - 2 * pad) / 2
                        // اگر کمتر از ۱۲ جلسه باشد، نقطه‌ها به سمت راست می‌چسبند
                        fun point(i: Int) =
                            Offset(size.width - pad - (last.lastIndex - i) * step, pad + last[i] * gap)
                        for (line in 0..2) {
                            val y = pad + line * gap
                            drawLine(Faint, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                        }
                        for (i in 1 until last.size)
                            drawLine(TextSub.copy(alpha = 0.5f), point(i - 1), point(i), 2.dp.toPx())
                        last.indices.forEach { drawCircle(painColor(last[it]), 5.dp.toPx(), point(it)) }
                        drawCircle(Warm, 9.dp.toPx(), point(last.lastIndex), style = Stroke(2.dp.toPx()))
                    }
                    Column(Modifier.height(96.dp), verticalArrangement = Arrangement.SpaceBetween) {
                        listOf("🙂", "😐", "😣").forEach { Text(it) }
                    }
                }
                // ستون بلندتر یعنی درد بیشتر
                1 -> Row(Modifier.fillMaxWidth().height(96.dp), verticalAlignment = Alignment.Bottom) {
                    for (slot in 0 until 12) Box(Modifier.weight(1f).fillMaxHeight(),
                        contentAlignment = Alignment.BottomCenter) {
                        last.getOrNull(slot - (12 - last.size))?.let { level ->
                            Box(Modifier.width(14.dp).fillMaxHeight((level + 1) / 3f)
                                .clip(CircleShape).background(painColor(level)))
                        }
                    }
                }
                else -> Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(130.dp)) {
                        var start = -90f
                        listOf(FEEL_GOOD, FEEL_SOME_PAIN, FEEL_BAD_PAIN).forEach { level ->
                            val sweep = 360f * last.count { it == level } / last.size
                            drawArc(painColor(level), start, sweep, false, style = Stroke(16.dp.toPx()))
                            start += sweep
                        }
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("${fa(last.count { it == FEEL_GOOD } * 100 / last.size)}٪", color = Mint,
                            style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                        Text("بدون درد", color = TextSub, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (mode != 2) Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                Text("قدیمی‌تر", Modifier.weight(1f), color = TextSub, style = MaterialTheme.typography.labelSmall)
                Text("جدیدترین", color = Warm, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf("راحت", "کمی درد", "خیلی درد").forEachIndexed { level, name ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(Modifier.size(10.dp).background(painColor(level), CircleShape))
                Text("$name · ${fa(last.count { it == level })} بار", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

// تقویم شمسی؛ مبنا: ۱ فروردین ۱۳۹۹ = ۲۰ مارس ۲۰۲۰
private data class JalaliMonth(val year: Int, val month: Int, val firstDay: Long, val length: Int)

private fun leap(year: Int) = year % 33 in listOf(1, 5, 9, 13, 17, 22, 26, 30)
private fun monthLength(year: Int, month: Int) =
    if (month <= 6) 31 else if (month <= 11 || leap(year)) 30 else 29

private fun monthOf(day: Long, offset: Int): JalaliMonth {
    var year = 1399
    var month = 1
    var first = 18341L
    while (day >= first + monthLength(year, month)) {
        first += monthLength(year, month)
        if (month == 12) { month = 1; year++ } else month++
    }
    repeat(-offset) {
        if (month == 1) { month = 12; year-- } else month--
        first -= monthLength(year, month)
    }
    return JalaliMonth(year, month, first, monthLength(year, month))
}

@Composable
private fun MonthCalendar(days: Set<Long>) = Section("تقویم تمرین") {
    var offset by rememberSaveable { mutableIntStateOf(0) } // ۰ = همین ماه
    val m = monthOf(today(), offset)
    val names = listOf("فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند")

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(onClick = { offset-- }, enabled = offset > -6 && m.firstDay > (days.minOrNull() ?: today())) { Text("قبلی") }
        Text("${names[m.month - 1]} ${fa(m.year)}", Modifier.weight(1f),
            textAlign = TextAlign.Center)
        TextButton(onClick = { offset++ }, enabled = offset < 0) { Text("بعدی") }
    }
    val lead = ((m.firstDay + 5) % 7).toInt() // خانه‌های خالی قبل از روز اول
    (List(lead) { 0 } + (1..m.length).toList()).chunked(7).forEach { row ->
        Row {
            row.forEach { n ->
                val day = m.firstDay + n - 1
                val trained = n > 0 && day in days
                Box(Modifier.weight(1f).aspectRatio(1f).padding(3.dp), contentAlignment = Alignment.Center) {
                    if (n > 0) Box(
                        Modifier.fillMaxSize().clip(CircleShape)
                            .then(if (trained) Modifier.background(ButtonGradient) else Modifier)
                            .then(if (day == today()) Modifier.border(2.dp, Warm, CircleShape) else Modifier),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(fa(n), style = MaterialTheme.typography.labelMedium,
                            color = if (trained) OnButton else if (day > today()) TextSub.copy(alpha = 0.4f) else TextMain)
                    }
                }
            }
            repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

// هدف‌ها: هر ردیف می‌گوید چه کاری کن و چقدر مانده
@Composable
private fun Goals(done: Int, grow: Float) = Section("هدف‌ها") {
    val goals = listOf(1 to "اولین قدم", 3 to "هفته‌ی اول", 12 to "۱ ماهه", 36 to "۳ ماهه", 78 to "۶ ماهه")
    val next = goals.firstOrNull { done < it.first }?.first
    goals.forEach { (need, name) ->
        val got = done >= need
        val current = need == next
        Row(
            Modifier.fillMaxWidth().alpha(if (got || current) 1f else 0.45f),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(44.dp).background(if (got) Warm.copy(alpha = 0.2f) else Faint, CircleShape),
                contentAlignment = Alignment.Center) {
                if (got) AsyncImage("file:///android_asset/win.png", null, Modifier.size(36.dp))
                else Text("🔒")
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(name, fontWeight = FontWeight.Bold)
                Text(
                    if (got) "به دست آوردی" else if (need == 1) "اولین تمرین را انجام بده"
                    else "${fa(need)} تمرین انجام بده · ${fa(need - done)} تا مانده",
                    color = if (got) Warm else TextSub, style = MaterialTheme.typography.bodySmall
                )
                if (current) Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(Faint)) {
                    Box(Modifier.fillMaxWidth(grow * done / need).fillMaxHeight().clip(CircleShape).background(ButtonGradient))
                }
            }
        }
    }
}