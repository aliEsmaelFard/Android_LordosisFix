package app.faracode.lordosisfix

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.faracode.lordosisfix.ui.theme.*

private const val WEEKS = TOTAL_SESSIONS / 3

// تا وقتی پرداخت مایکت وصل نشده فقط هفته‌ی رایگان باز است (برای تست: 26)
@Suppress("UNUSED_PARAMETER")
fun unlockedWeeks(context: Context): Int = 1

private fun fa(n: Int) = n.toString().map { '۰' + (it - '0') }.joinToString("")

private fun phaseName(week: Int) = when (week) {
    1 -> "شروع رایگان"
    in 2..4 -> "پایه"
    in 5..8 -> "پایداری"
    in 9..12 -> "قدرت"
    in 13..16 -> "تمرکز: مرکز بدن"
    in 17..20 -> "تمرکز: باسن"
    in 21..24 -> "تمرکز: تعادل یک‌طرفه"
    else -> "ترکیبی"
}

// حرکت‌های یک هفته به تفکیک بخش: گرم کردن، تمرین اصلی، سرد کردن
private data class Week(val number: Int, val sections: Map<String, List<String>>, val fresh: Set<String>) {
    val moves = sections.values.flatten()
}

private fun buildWeeks(): List<Week> {
    val seen = mutableSetOf<String>()
    return (1..WEEKS).map { w ->
        val steps = (1..3).flatMap { buildSession((w - 1) * 3 + it) }
        val sections = steps.distinctBy { it.id }
            .groupBy({ it.section.substringBefore(" ·") }, { it.id })
        val ids = sections.values.flatten()
        val fresh = if (w == 1) emptySet() else ids.filterNot { it in seen }.toSet()
        seen += ids
        Week(w, sections, fresh)
    }
}

@Composable
fun PlanScreen(onBuy: () -> Unit) {
    val context = LocalContext.current
    val gender by rememberGender()
    val exercises = remember { loadExercises(context).associateBy { it.id } }
    val weeks = remember { buildWeeks() }
    val done = completedSessions(context)
    val current = (done / 3 + 1).coerceAtMost(WEEKS)
    val unlocked = unlockedWeeks(context)

    var openWeek by rememberSaveable { mutableIntStateOf(current) }
    var openId by remember { mutableStateOf<String?>(null) }
    // صفحه از نزدیکی هفته‌ی خود کاربر باز می‌شود
    val list = rememberLazyListState(if (current > 2) current else 0)

    LazyColumn(
        Modifier.fillMaxSize(),
        state = list,
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenTitle("برنامه") }
        items(weeks, key = { it.number }) { week ->
            val w = week.number
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (w == 1 || phaseName(w) != phaseName(w - 1)) Text(
                    phaseName(w), Modifier.padding(top = 8.dp), color = Mint,
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold
                )
                WeekItem(
                    week = week,
                    doneInWeek = (done - (w - 1) * 3).coerceIn(0, 3),
                    current = w == current && done < TOTAL_SESSIONS,
                    locked = w > unlocked,
                    open = openWeek == w,
                    exercises = exercises,
                    gender = gender,
                    onToggle = { openWeek = if (openWeek == w) 0 else w },
                    onMove = { openId = it },
                    onBuy = onBuy
                )
            }
        }
    }

    openId?.let { ExerciseSheet(exercises.getValue(it), gender) { openId = null } }
}

@Composable
private fun WeekItem(
    week: Week, doneInWeek: Int, current: Boolean, locked: Boolean, open: Boolean,
    exercises: Map<String, Exercise>, gender: String,
    onToggle: () -> Unit, onMove: (String) -> Unit, onBuy: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    val complete = doneInWeek == 3
    Column(
        Modifier.fillMaxWidth().clip(shape).background(CardColor)
            .then(if (current) Modifier.border(1.5.dp, Mint, shape) else Modifier)
            .animateContentSize()
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onToggle).padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier.size(44.dp).clip(CircleShape).then(
                    if (complete) Modifier.background(ButtonGradient)
                    else Modifier.background(Color.White.copy(alpha = 0.08f))
                ),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (complete) "✓" else if (locked) "🔒" else fa(week.number),
                    color = if (complete) OnButton else TextMain, fontWeight = FontWeight.Bold
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                Text("هفته‌ی ${fa(week.number)}", fontWeight = FontWeight.Bold)
                val new = if (week.fresh.isEmpty()) "" else " · ${fa(week.fresh.size)} حرکت تازه"
                Text("${fa(week.moves.size)} حرکت$new", color = TextSub,
                    style = MaterialTheme.typography.bodySmall)
            }
            // سه نقطه = سه جلسه‌ی هفته
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(3) {
                    Box(Modifier.size(8.dp).background(
                        if (it < doneInWeek) Mint else Color.White.copy(alpha = 0.15f), CircleShape))
                }
            }
        }
        if (open) Column(
            Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (locked) {
                Text("حرکت‌های این هفته با خرید دسترسی باز می‌شود.", color = TextSub)
                Button(onClick = onBuy, modifier = Modifier.fillMaxWidth()) { Text("دیدن پلن‌ها") }
            } else week.sections.forEach { (section, ids) ->
                Text(section, color = TextSub, style = MaterialTheme.typography.labelLarge)
                ids.forEach { id ->
                    val name = exercises.getValue(id).name
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .clickable { onMove(id) }.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HoldGif(
                            gender, id, name, mirror = false,
                            modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).background(Color.White)
                        )
                        Text(name, Modifier.weight(1f).padding(horizontal = 12.dp),
                            style = MaterialTheme.typography.bodyMedium)
                        if (id in week.fresh) Text("تازه", color = Mint,
                            style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}