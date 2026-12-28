package app.faracode.lordosisfix

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.faracode.lordosisfix.R
import app.faracode.lordosisfix.ui.theme.*
import coil.compose.AsyncImage
import org.json.JSONArray
import org.json.JSONObject

// متن‌ها در assets/wiki.json هستند؛ قبل از انتشار باید فیزیوتراپیست تأیید کند
private val Danger = Color(0xFFF08A6E)

private data class Topic(
    val group: String, val icon: String, val question: String, val answer: String,
    val image: String, val caption: String, val text: List<String>, val steps: List<String>,
    val list: List<String>, val urgent: List<String>, val myth: List<String>,
    val tip: String, val moves: List<String>,
    val featured: Boolean, val plan: Boolean, val offer: List<String>
)

private fun JSONArray?.strings() = if (this == null) emptyList() else List(length()) { getString(it) }

private fun loadGuide(context: Context): Pair<List<Topic>, List<String>> {
    val root = JSONObject(context.assets.open("wiki.json").bufferedReader().use { it.readText() })
    val all = root.getJSONArray("pages")
    val topics = List(all.length()) { i ->
        val p = all.getJSONObject(i)
        Topic(
            p.getString("ch"), p.getString("icon"), p.getString("q"), p.getString("a"),
            p.optString("img"), p.optString("cap"), p.optJSONArray("p").strings(),
            p.optJSONArray("steps").strings(), p.optJSONArray("list").strings(),
            p.optJSONArray("urgent").strings(), p.optJSONArray("myth").strings(),
            p.optString("tip"), p.optJSONArray("moves").strings(),
            p.optBoolean("featured"), p.optBoolean("plan"), p.optJSONArray("offer").strings()
        )
    }
    return topics to root.getJSONArray("sources").strings()
}

private fun topicIcon(name: String) = when (name) {
    "bone" -> R.drawable.ic_bone
    "ruler" -> R.drawable.ic_ruler
    "circle_help" -> R.drawable.ic_circle_help
    "activity" -> R.drawable.ic_activity
    "person_standing" -> R.drawable.ic_person_standing
    "dumbbell" -> R.drawable.ic_dumbbell
    "hourglass" -> R.drawable.ic_hourglass
    "puzzle" -> R.drawable.ic_puzzle
    "octagon_alert" -> R.drawable.ic_octagon_alert
    "arrow_down_to_line" -> R.drawable.ic_arrow_down_to_line
    "calendar_check" -> R.drawable.ic_calendar_check
    "monitor" -> R.drawable.ic_monitor
    "bed" -> R.drawable.ic_bed
    "bike" -> R.drawable.ic_bike
    "footprints" -> R.drawable.ic_footprints
    "heart_pulse" -> R.drawable.ic_heart_pulse
    "sparkles" -> R.drawable.ic_sparkles
    else -> R.drawable.ic_stethoscope
}

// جست‌وجو نباید به ی و ک عربی یا نیم‌فاصله حساس باشد
private fun String.plain() = replace('ي', 'ی').replace('ك', 'ک').replace("\u200c", "").replace(" ", "")

@Composable
fun GuideScreen(onPlan: () -> Unit, onBuy: () -> Unit) {
    val context = LocalContext.current
    val guide = remember { loadGuide(context) }
    val topics = guide.first
    var open by rememberSaveable { mutableIntStateOf(-1) }
    var query by rememberSaveable { mutableStateOf("") }
    var group by rememberSaveable { mutableStateOf("") }
    var showSources by remember { mutableStateOf(false) }
    val list = rememberLazyListState()

    if (open >= 0) {
        BackHandler { open = -1 }
        key(open) { Detail(topics, open, onBack = { open = -1 }, onOpen = { open = it }, onPlan, onBuy) }
        return
    }

    val doctor = topics.indexOfFirst { it.urgent.isNotEmpty() }
    val best = topics.indexOfFirst { it.featured }
    val groups = topics.filter { it.urgent.isEmpty() && !it.featured }.map { it.group }.distinct()
    val q = query.plain()
    val shown = topics.indices.filter { i ->
        val t = topics[i]
        if (q.isNotEmpty())
            (listOf(t.question, t.answer, t.tip) + t.text + t.steps + t.list + t.urgent + t.myth + t.offer).any { it.plain().contains(q, true) }
        else i != doctor && i != best && (group.isEmpty() || t.group == group)
    }

    LazyColumn(
        Modifier.fillMaxSize(), state = list,
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { ScreenTitle("دانشنامه") }
        item {
            SearchBar(query) { query = it }
        }
        if (q.isEmpty()) item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("") + groups) { name ->
                    FilterChip(group == name, { group = name }, { Text(name.ifEmpty { "همه" }) })
                }
            }
        }
        if (q.isEmpty() && best >= 0) item {
            TopicCard(topics[best]) { open = best }
        }
        items(shown, key = { it }) { i -> TopicCard(topics[i]) { open = i } }
        if (shown.isEmpty()) item {
            Text("چیزی پیدا نشد. با یک کلمه‌ی ساده‌تر امتحان کن.", color = TextSub)
        }
        if (q.isEmpty() && doctor >= 0) item {
            TopicCard(topics[doctor], Danger) { open = doctor }
        }
        if (q.isEmpty()) item { TextButton({ showSources = true }) { Text("منابع این مطالب", color = TextSub) } }
    }

    if (showSources) AlertDialog(
        onDismissRequest = { showSources = false },
        confirmButton = { TextButton({ showSources = false }) { Text("بستن") } },
        title = { Text("منابع") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), Arrangement.spacedBy(12.dp)) {
                guide.second.forEach { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
    )
}

@Composable
private fun SearchBar(query: String, onChange: (String) -> Unit) {
    BasicTextField(
        value = query,
        onValueChange = onChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextMain),
        cursorBrush = SolidColor(Mint),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { field ->
            Row(
                Modifier.height(48.dp).background(Color.White.copy(alpha = 0.08f), CircleShape)
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(painterResource(R.drawable.ic_search), null, Modifier.size(20.dp), tint = TextSub)
                Box(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                    if (query.isEmpty()) Text("جستجو", color = TextSub)
                    field()
                }
                if (query.isNotEmpty()) Icon(
                    painterResource(R.drawable.ic_x), "پاک کردن",
                    Modifier.size(20.dp).clickable { onChange("") }, tint = TextSub
                )
            }
        }
    )
}

@Composable
private fun TopicCard(topic: Topic, accent: Color? = null, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(CardColor)
            .then(if (accent != null) Modifier.border(1.dp, accent, shape) else Modifier)
            .clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(topicIcon(topic.icon)), null, Modifier.size(24.dp), tint = accent ?: Mint)
        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
            Text(topic.question, color = accent ?: TextMain, fontWeight = FontWeight.Bold)
        }
        Text("‹", color = TextSub, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
private fun Detail(
    topics: List<Topic>, index: Int, onBack: () -> Unit, onOpen: (Int) -> Unit,
    onPlan: () -> Unit, onBuy: () -> Unit
) {
    val context = LocalContext.current
    val t = topics[index]
    val exercises = remember { loadExercises(context).associateBy { it.id } }
    val gender by rememberGender()
    val paid = unlockedWeeks(context) > 1 // کسی که خریده دعوت خرید نمی‌بیند
    var moveId by remember { mutableStateOf<String?>(null) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onBack, contentPadding = PaddingValues(0.dp)) { Text("→ همه‌ی سؤال‌ها", color = Mint) }
        Text(t.question, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(t.answer, style = MaterialTheme.typography.titleMedium, color = Mint)

        if (t.urgent.isNotEmpty()) Panel(Danger.copy(alpha = 0.16f)) {
            Text("فوری برو اورژانس یا با ۱۱۵ تماس بگیر", color = Danger, fontWeight = FontWeight.Bold)
            t.urgent.forEach { Line("•", it, Danger) }
        }
        // تصویر فقط وقتی فایلش در assets/wiki باشد نمایش داده می‌شود
        val hasImage = remember { "${t.image}.png" in context.assets.list("wiki").orEmpty() }
        if (hasImage) Panel {
            AsyncImage("file:///android_asset/wiki/${t.image}.png", t.caption,
                Modifier.fillMaxWidth().aspectRatio(900f / 540f))
            Text(t.caption, Modifier.fillMaxWidth(), color = TextSub, textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium)
        }
        if (t.steps.isNotEmpty()) Panel {
            t.steps.forEachIndexed { i, s -> Line("۱۲۳۴۵"[i].toString(), s, Mint) }
        }
        if (t.list.isNotEmpty()) Panel {
            if (t.urgent.isNotEmpty()) Text("وقت دکتر بگیر اگر این‌ها را داری:", fontWeight = FontWeight.Bold)
            t.list.forEach { Line("•", it, Mint) }
        }
        t.text.forEach { Text(it, style = MaterialTheme.typography.bodyLarge) }
        if (t.myth.size == 2) Panel {
            Text("می‌گویند: «${t.myth[0]}»", color = TextSub)
            Text("ولی ${t.myth[1]}", fontWeight = FontWeight.Bold)
        }
        if (t.tip.isNotEmpty()) Panel(Warm.copy(alpha = 0.14f)) {
            Text("یک پیشنهاد", color = Warm, fontWeight = FontWeight.Bold)
            Text(t.tip)
        }
        t.moves.forEach { id ->
            val name = exercises.getValue(id).name
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(CardColor)
                    .clickable { moveId = id }.padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HoldGif(gender, id, name, mirror = false,
                    modifier = Modifier.size(60.dp).clip(RoundedCornerShape(10.dp)).background(Color.White))
                Text(name, Modifier.weight(1f).padding(horizontal = 12.dp))
            }
        }

        if (t.featured && !paid) {
            Panel { t.offer.forEach { Line("•", it, Mint) } }
            Button(onBuy, Modifier.fillMaxWidth()) { Text("دیدن پلن‌ها") }
        }
        if (t.plan) Panel {
            Text("می‌خواهی بدانی هفته‌های بعد چه تمرین‌هایی داری؟")
            TextButton(onPlan, contentPadding = PaddingValues(0.dp)) {
                Text("برنامه را ببین ←", color = Mint, fontWeight = FontWeight.Bold)
            }
        }

        // دو سؤال بعدی، تا کاربر مجبور نباشد برگردد
        Text("شاید این هم سؤالت باشد", Modifier.padding(top = 10.dp), color = TextSub)
        (1 until topics.size).map { (index + it) % topics.size }
            .filter { !topics[it].featured && topics[it].urgent.isEmpty() }.take(2).forEach { i -> TopicCard(topics[i]) { onOpen(i) } }
    }

    moveId?.let { ExerciseSheet(exercises.getValue(it), gender) { moveId = null } }
}

@Composable
private fun Panel(color: Color = CardColor, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().background(color, RoundedCornerShape(20.dp)).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = content
    )
}

@Composable
private fun Line(mark: String, text: String, color: Color) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(mark, color = color, fontWeight = FontWeight.Bold)
        Text(text, Modifier.weight(1f))
    }
}
