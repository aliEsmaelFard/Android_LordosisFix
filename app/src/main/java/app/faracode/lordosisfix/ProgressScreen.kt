package app.faracode.lordosisfix

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.faracode.lordosisfix.ui.theme.*

// برای دیدن ظاهر صفحه با داده‌ی ساختگی true کن (چیزی ذخیره نمی‌شود)
private const val SHOW_SAMPLE_DATA = false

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
    return Stats(days.size, days, listOf(2, 2, 1, 2, 1, 1, 0, 1, 1, 0, 0, 1, 0, 0, 0, 0))
}

@Composable
fun ProgressScreen() {
    val context = LocalContext.current
    val stats = if (SHOW_SAMPLE_DATA) sample()
    else Stats(completedSessions(context), trainedDays(context), feelings(context).map { it.second })

    // زمان تمرین تخمینی است (هر تکرار حدود ۴ ثانیه)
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

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ScreenTitle("پیشرفت")
        Overview(stats.done)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Tile(fa(streak), "هفته‌ی کامل پیاپی", Warm, Modifier.weight(1f))
            Tile(fa(stats.days.size), "روز تمرین", Mint, Modifier.weight(1f))
            Tile(fa(minutes), "دقیقه (حدودی)", Sky, Modifier.weight(1f))
        }
        WeeklyBars(perWeek, thisWeek)
        PainCard(stats.feelings)
        MonthCalendar(stats.days)
        Badges(stats.done)
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(24.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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

// حلقه‌ی کل مسیر: کاربر کجاست
@Composable
private fun Overview(done: Int) {
    val week = (done.coerceAtMost(TOTAL_SESSIONS - 1)) / 3 + 1
    val stage = when {
        week == 1 -> "هفته‌ی آشنایی"
        week <= 4 -> "دوره‌ی اول"
        week <= 8 -> "دوره‌ی دوم"
        week <= 12 -> "دوره‌ی سوم"
        else -> "دوره‌های موضوعی"
    }
    Row(
        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(24.dp)).padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(112.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                val stroke = Stroke(10.dp.toPx(), cap = StrokeCap.Round)
                drawArc(Faint, 0f, 360f, false, style = stroke)
                if (done > 0) drawArc(ButtonGradient, -90f, 360f * done / TOTAL_SESSIONS, false, style = stroke)
            }
            Text("${fa(done * 100 / TOTAL_SESSIONS)}٪", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("هفته‌ی ${fa(week)} از ۲۶", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(stage, color = Mint)
            Text("${fa(done)} از ${fa(TOTAL_SESSIONS)} جلسه", color = TextSub)
        }
    }
}

// ۸ هفته‌ی اخیر؛ جدیدترین سمت چپ
@Composable
private fun WeeklyBars(perWeek: Map<Long, Int>, thisWeek: Long) = Section("۸ هفته‌ی اخیر") {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (i in 7 downTo 0) {
            val count = perWeek[thisWeek - i * 7] ?: 0
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.width(14.dp).height(84.dp).clip(CircleShape).background(Faint),
                    contentAlignment = Alignment.BottomCenter) {
                    if (count > 0) Box(
                        Modifier.fillMaxWidth().fillMaxHeight(count.coerceAtMost(3) / 3f)
                            .clip(CircleShape).background(ButtonGradient)
                    )
                }
                Text(fa(count), style = MaterialTheme.typography.labelSmall,
                    color = if (i == 0) TextMain else TextSub)
            }
        }
    }
    Text("هدف هر هفته ۳ روز تمرین است. ستون سمت چپ همین هفته است.",
        color = TextSub, style = MaterialTheme.typography.bodySmall)
}

@Composable
private fun PainCard(all: List<Int>) = Section("حال کمرت بعد از تمرین") {
    val last = all.takeLast(12)
    if (last.isEmpty()) {
        Text("بعد از اولین جلسه، اینجا روند را می‌بینی.", color = TextSub)
        return@Section
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.height(96.dp), verticalArrangement = Arrangement.SpaceBetween) {
            listOf("😣", "😐", "🙂").forEach { Text(it) }
        }
        // راست به چپ: قدیمی‌ترین سمت راست
        Canvas(Modifier.weight(1f).height(96.dp)) {
            val pad = 12.dp.toPx()
            val step = (size.width - 2 * pad) / 11
            fun point(i: Int) = Offset(size.width - pad - i * step,
                pad + (FEEL_BAD_PAIN - last[i]) * (size.height - 2 * pad) / 2)
            for (row in 0..2) {
                val y = pad + row * (size.height - 2 * pad) / 2
                drawLine(Faint, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            for (i in 1 until last.size) drawLine(TextSub.copy(alpha = 0.5f), point(i - 1), point(i), 2.dp.toPx())
            last.indices.forEach { drawCircle(painColor(last[it]), 5.dp.toPx(), point(it)) }
        }
    }
    // سهم هر حالت از همه‌ی جواب‌ها
    Row(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)) {
        listOf(FEEL_GOOD, FEEL_SOME_PAIN, FEEL_BAD_PAIN).forEach { level ->
            val n = all.count { it == level }
            if (n > 0) Box(Modifier.weight(n.toFloat()).fillMaxHeight().background(painColor(level)))
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf("راحت" to FEEL_GOOD, "کمی درد" to FEEL_SOME_PAIN, "خیلی درد" to FEEL_BAD_PAIN).forEach { (name, level) ->
            Text("$name ${fa(all.count { it == level } * 100 / all.size)}٪",
                color = painColor(level), style = MaterialTheme.typography.labelMedium)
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
        TextButton(onClick = { offset-- }, enabled = offset > -11) { Text("قبلی") }
        Text("${names[m.month - 1]} ${fa(m.year)}", Modifier.weight(1f),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        TextButton(onClick = { offset++ }, enabled = offset < 0) { Text("بعدی") }
    }
    Row { listOf("ش", "ی", "د", "س", "چ", "پ", "ج").forEach {
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            Text(it, color = TextSub, style = MaterialTheme.typography.labelSmall)
        }
    } }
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

@Composable
private fun Badges(done: Int) = Section("نشان‌ها") {
    val goals = listOf(1 to "شروع", 3 to "هفته‌ی اول", 12 to "یک ماه", 36 to "سه ماه", 78 to "پایان مسیر")
    Row(Modifier.fillMaxWidth()) {
        goals.forEach { (need, name) ->
            val got = done >= need
            Column(Modifier.weight(1f).alpha(if (got) 1f else 0.4f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier.size(48.dp).background(if (got) Warm.copy(alpha = 0.2f) else Faint, CircleShape)
                        .then(if (got) Modifier.border(1.dp, Warm, CircleShape) else Modifier),
                    contentAlignment = Alignment.Center
                ) { Text(fa(need), color = if (got) Warm else TextSub, fontWeight = FontWeight.Bold) }
                Text(name, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
    goals.firstOrNull { it.first > done }?.let { (need, name) ->
        Text("${fa(need - done)} جلسه تا نشان «$name»", color = TextSub, style = MaterialTheme.typography.bodySmall)
    }
}
