package app.faracode.lordosisfix

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import app.faracode.lordosisfix.ui.theme.*
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// صفحه‌ی موقت بازبینی: GIF، عکس‌ها، اسم و توضیح همه‌ی حرکات
@Composable
fun ReviewScreen() {
    var tuningMode by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        TextButton(onClick = { tuningMode = !tuningMode }) {
            Text(if (tuningMode) "رفتن به بازبینی" else "رفتن به تنظیم توقف‌ها")
        }
        if (tuningMode) TuningScreen() else ReviewPage()
    }
}

@Composable
private fun ReviewPage() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val prefs = remember { context.getSharedPreferences("review", Context.MODE_PRIVATE) }
    val exercises = remember { loadExercises(context) }
    var gender by rememberGender()
    var index by rememberSaveable { mutableIntStateOf(0) }
    val ex = exercises[index]
    var mark by remember(ex.id, gender) { mutableStateOf(prefs.getString("${gender}_${ex.id}", "") ?: "") }
    var zoom by remember(ex.id, gender) { mutableStateOf<Int?>(null) }
    val frames by produceState(emptyList<Bitmap>(), ex.id, gender) {
        value = emptyList()
        value = withContext(Dispatchers.IO) {
            gifFrames(context.assets.open("gifs/$gender/${ex.id}.gif").use { it.readBytes() })
        }
    }
    fun setMark(value: String) {
        mark = value
        prefs.edit().putString("${gender}_${ex.id}", value).apply()
    }
    zoom?.let { i -> if (i in frames.indices) ZoomDialog(frames, i) { zoom = it } }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        key(ex.id) {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${index + 1} از ${exercises.size} • مرحله‌ی ${ex.phase}", color = TextSub)
                Text(ex.name, style = MaterialTheme.typography.headlineSmall)
                Text(ex.id, color = TextSub, style = MaterialTheme.typography.labelSmall)
                Row {
                    FilterChip(gender == "female", { gender = "female" }, { Text("زن") })
                    Spacer(Modifier.width(8.dp))
                    FilterChip(gender == "male", { gender = "male" }, { Text("مرد") })
                }
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data("file:///android_asset/gifs/$gender/${ex.id}.gif")
                        .decoderFactory(
                            if (Build.VERSION.SDK_INT >= 28) ImageDecoderDecoder.Factory()
                            else GifDecoder.Factory()
                        )
                        .build(),
                    contentDescription = ex.name,
                    modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))
                )
                // همه‌ی عکس‌ها، چهارتایی
                frames.indices.chunked(4).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        row.forEach { i ->
                            Image(
                                frames[i].asImageBitmap(), null,
                                Modifier.weight(1f).aspectRatio(1f).clip(RoundedCornerShape(10.dp))
                                    .background(Color.White).clickable { zoom = i }
                            )
                        }
                        repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                ex.steps.forEachIndexed { i, text -> Text("${i + 1}. $text") }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(mark == "ok", { setMark("ok") }, { Text("✅ درست است") })
            FilterChip(mark == "bad", { setMark("bad") }, { Text("❌ مشکل دارد") })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { index-- }, enabled = index > 0, modifier = Modifier.weight(1f)) { Text("قبلی") }
            Button(onClick = { index++ }, enabled = index < exercises.lastIndex, modifier = Modifier.weight(1f)) {
                Text("بعدی")
            }
        }
        TextButton(onClick = {
            val bad = prefs.all.filterValues { it == "bad" }.keys.sorted()
            clipboard.setText(AnnotatedString("مشکل‌دار:\n" + bad.joinToString("\n")))
        }) { Text("کپی فهرست مشکل‌دارها") }
    }
}