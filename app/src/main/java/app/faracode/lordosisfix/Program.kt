package app.faracode.lordosisfix

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.setValue

// برنامه‌ی ۲۶ هفته‌ای، هفته‌ای ۳ جلسه. عددها باید به تأیید فیزیوتراپیست برسند.
const val TOTAL_SESSIONS = 78

data class Step(
    val id: String, val section: String,
    val reps: Int = 0, val seconds: Int = 0, val note: String = "", val rest: Int = 20
)

// فقط برای تست (در نسخه‌ی debug): چند روز از امروزِ واقعی جلو یا عقب هستیم
var dayOffset by mutableLongStateOf(0L)
private var progressVersion by mutableIntStateOf(0) // بعد از پاک کردن، صفحه تازه شود

val DAY_NAMES = listOf("شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه")

private fun progress(context: Context): android.content.SharedPreferences {
    progressVersion // خواندن این مقدار، صفحه را به تغییرات حساس می‌کند
    return context.getSharedPreferences("progress", Context.MODE_PRIVATE)
}
fun resetProgress(context: Context) {
    progress(context).edit().clear().apply()
    dayOffset = 0
    progressVersion++
}
fun completedSessions(context: Context) = progress(context).getInt("done", 0)
fun completeSession(context: Context, number: Int) {
    val edit = progress(context).edit().putLong("lastDay", today())
    edit.putStringSet("days", doneDays(context) + today().toString())
    if (number > completedSessions(context)) edit.putInt("done", number)
    edit.putInt("lastFeeling", FEEL_GOOD) // اگر جواب ندهد، جلسه‌ی بعد عادی است
    edit.apply()
    progressVersion++
}
fun today(): Long {
    val now = System.currentTimeMillis()
    return (now + java.util.TimeZone.getDefault().getOffset(now)) / 86_400_000L + dayOffset
}
fun trainedToday(context: Context) = todayIndex() in doneThisWeek(context)

// حس کاربر بعد از جلسه
const val FEEL_GOOD = 0
const val FEEL_SOME_PAIN = 1
const val FEEL_BAD_PAIN = 2

// سابقه به شکل «شماره‌ی جلسه:حس»؛ برای نمودار صفحه‌ی پیشرفت
fun feelings(context: Context): List<Pair<Int, Int>> =
    progress(context).getString("feelings", "").orEmpty().split(",").filter { it.isNotEmpty() }
        .map { it.substringBefore(":").toInt() to it.substringAfter(":").toInt() }

fun saveFeeling(context: Context, feeling: Int) {
    val all = feelings(context) + (completedSessions(context) to feeling)
    progress(context).edit()
        .putString("feelings", all.joinToString(",") { "${it.first}:${it.second}" })
        .putInt("lastFeeling", feeling).apply()
    progressVersion++
}

// بعد از جلسه‌ی دردناک، جلسه‌ی بعد سبک‌تر است
fun needsEasier(context: Context) = progress(context).getInt("lastFeeling", FEEL_GOOD) != FEEL_GOOD

// روزهایی که تمرین شده (شماره‌ی روز از ۱ ژانویه‌ی ۱۹۷۰)
fun trainedDays(context: Context): Set<Long> = doneDays(context).map { it.toLong() }.toSet()

// روزهای هفته: ۰ = شنبه ... ۶ = جمعه
fun todayIndex() = ((today() + 5) % 7).toInt() // روز صفرِ تقویم یونیکس پنجشنبه بود
// فعلاً شنبه، دوشنبه، چهارشنبه؛ بعداً کاربر در صفحه‌ی شروع انتخاب می‌کند
fun trainingDays(context: Context): Set<Int> =
    if (progress(context).getBoolean("oddDays", false)) setOf(1, 3, 5) else setOf(0, 2, 4)
private fun doneDays(context: Context): Set<String> =
    progress(context).getStringSet("days", emptySet()).orEmpty()
fun doneThisWeek(context: Context): Set<Int> {
    val start = today() - todayIndex()
    val days = doneDays(context) + progress(context).getLong("lastDay", -1L).toString()
    return (0..6).filter { (start + it).toString() in days }.toSet()
}

private const val BRIDGE = "glute-bridge"
private val timed = setOf("plank-hold", "side-plank-hold", "bear-plank", "wall-sit")
private val bothSides = setOf(
    "side-plank-hold", "kneeling-hip-flexor-stretch", "hamstring-stretch",
    "standing-quad-stretch", "og-pigeon-stretch", "og-seated-spinal-twist", "banded-pallof-press"
)

// حرکت‌های اصلی هر دوره: الف، ب، ج
private fun mainMoves(week: Int): List<List<String>> = when {
    week <= 4 -> listOf(
        listOf("dead-bug", BRIDGE, "clamshell", "donkey-kick"),
        listOf("bird-dog", "side-lying-leg-raise", BRIDGE, "fire-hydrant"),
        listOf("dead-bug", "frog-pump", "og-side-lying-hip-adduction", "assisted-squat"))
    week <= 8 -> listOf(
        listOf("plank-hold", "donkey-kick", "frog-pump", "dead-bug"),
        listOf("side-plank-hold", "fire-hydrant", "bird-dog", BRIDGE),
        listOf("bear-plank", "c8f5cSY", "wall-sit", "og-side-lying-hip-adduction"))
    week <= 12 -> listOf(
        listOf("RqOtqD7", "single-leg-glute-bridge", "plank-shoulder-tap", "bodyweight-romanian-deadlift"),
        listOf("glute-bridge-march", "side-plank-hip-dip", "bird-dog", "og-reverse-lunge"),
        listOf("bear-plank", "assisted-squat", "donkey-kick", "dead-bug"))
    // هفته‌ی ۱۳ به بعد: هر ۴ هفته یک موضوع
    else -> when (((week - 13) / 4) % 4) {
        0 -> listOf( // مرکز بدن
            listOf("plank-shoulder-tap", "banded-dead-bug", "RqOtqD7", "side-plank-hold"),
            listOf("bear-plank", "banded-pallof-press", "side-plank-hip-dip", "glute-bridge-march"),
            listOf("plank-hold", "dead-bug", "single-leg-glute-bridge"))
        1 -> listOf( // باسن
            listOf("single-leg-glute-bridge", "fire-hydrant", "og-reverse-lunge", "banded-hip-thrust"),
            listOf("glute-bridge-march", "banded-lateral-walk", "assisted-squat", "donkey-kick"),
            listOf("bodyweight-romanian-deadlift", "banded-clamshell", "wall-sit", "banded-glute-bridge"))
        2 -> listOf( // تعادل یک‌طرفه
            listOf("bird-dog", "single-leg-glute-bridge", "side-plank-hold", "og-reverse-lunge"),
            listOf("plank-shoulder-tap", "og-side-lying-hip-adduction", "donkey-kick", "dead-bug"),
            listOf("side-plank-hip-dip", "fire-hydrant", "glute-bridge-march", "bear-plank"))
        else -> listOf( // ترکیبی
            listOf("plank-hold", "bodyweight-romanian-deadlift", "bird-dog", "c8f5cSY"),
            listOf("assisted-squat", "RqOtqD7", "frog-pump", "side-plank-hold"),
            listOf("wall-sit", "dead-bug", "og-reverse-lunge", "glute-bridge-march"))
    }
}

private fun coolDown(week: Int, n: Int): List<String> {
    val sided = mutableListOf("kneeling-hip-flexor-stretch", "hamstring-stretch", "standing-quad-stretch")
    val calm = mutableListOf("childs-pose", "butterfly-stretch", "og-kneeling-lat-stretch")
    if (week >= 3) {
        sided += listOf("og-pigeon-stretch", "og-seated-spinal-twist")
        calm += "og-frog-stretch"
    }
    // کشش خم‌کننده‌ی ران همیشه هست؛ بقیه می‌چرخند
    val second = sided.drop(1)[n % (sided.size - 1)]
    return listOf(sided[0], second, calm[n % calm.size])
}

private fun steps(id: String, section: String, week: Int, rest: Int): List<Step> {
    val level = (week - 1) % 4
    val stretch = section == "سرد کردن"
    val seconds = when {
        stretch -> 30
        id in timed -> 20 + level * 5
        else -> 0
    }
    val step = Step(id, section, reps = if (seconds == 0) 8 + level else 0, seconds = seconds, rest = rest)
    return if (id in bothSides) listOf(step.copy(note = "سمت راست", rest = 10), step.copy(note = "سمت چپ"))
    else listOf(step)
}

fun buildSession(number: Int, easier: Boolean = false): List<Step> {
    val n = (number - 1).coerceIn(0, TOTAL_SESSIONS - 1)
    val week = n / 3 + 1
    // هفته‌ی رایگان: پربار و متنوع، ولی همچنان مبتدی
    val main = if (week == 1) listOf(
        listOf("dead-bug", BRIDGE, "clamshell", "side-lying-leg-raise"),
        listOf("bird-dog", BRIDGE, "dead-bug", "fire-hydrant"),
        listOf("dead-bug", "bird-dog", BRIDGE, "donkey-kick", "wall-sit"))[n % 3]
    else mainMoves(week)[n % 3]

    val warmUp = buildList {
        add("cat-cow-stretch")
        if (number == 3) add("og-90-90-hip-switch")
        if (week >= 9) add(if (n % 2 == 0) "og-90-90-hip-switch" else "worlds-greatest-stretch")
    }.flatMap { steps(it, "گرم کردن", week, 20) }

    val count = if (easier) 1 else 2 // سبک‌تر: یک دور
    val rounds = (1..count).flatMap { r ->
        main.flatMapIndexed { i, id ->
            steps(id, "تمرین اصلی · دور $r از $count", week, if (i == main.lastIndex) 45 else 20)
        }
    }
    return warmUp + rounds + coolDown(week, n).flatMap { steps(it, "سرد کردن", week, 15) }
}

// تمرین سبک (حدود ۵ دقیقه): جزو برنامه نیست و شمارنده را جلو نمی‌برد
fun buildLightSession(): List<Step> {
    val catCow = Step("cat-cow-stretch", "تمرین سبک", reps = 8)
    val childPose = Step("childs-pose", "تمرین سبک", seconds = 30, rest = 15)
    return listOf(
        catCow,
        childPose,
        Step("kneeling-hip-flexor-stretch", "تمرین سبک", seconds = 30, note = "سمت راست", rest = 10),
        Step("kneeling-hip-flexor-stretch", "تمرین سبک", seconds = 30, note = "سمت چپ"),
        Step("dead-bug", "تمرین سبک", reps = 8, rest = 30),
        catCow,
        childPose
    )
}