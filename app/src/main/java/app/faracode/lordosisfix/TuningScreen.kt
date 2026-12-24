package app.faracode.lordosisfix

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest

// صفحه‌ی موقت برای تنظیم تک‌تک حرکات
@Composable
fun TuningScreen() {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val exercises = remember { loadExercises(context) }
    var gender by rememberGender()
    var index by rememberSaveable { mutableIntStateOf(0) }
    val ex = exercises[index]
    val k = "${gender}_${ex.id}"

    // مقدار ذخیره‌شده: ۱- یعنی تکراری، در غیر این صورت نگه‌داشتنی
    var holding by remember(k) {
        val guess = if (listOf("stretch", "pose", "plank").any { it in ex.id } && ex.id != "cat-cow-stretch" &&
            ex.id != "plank-shoulder-tap") DEFAULT_HOLD else -1
        mutableStateOf(tuning(context).getInt(k, guess) >= 0)
    }

    Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${index + 1} از ${exercises.size} • ${ex.name}", style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            FilterChip(gender == "female", { gender = "female" }, { Text("زن") })
            Spacer(Modifier.width(8.dp))
            FilterChip(gender == "male", { gender = "male" }, { Text("مرد") })
            Spacer(Modifier.width(24.dp))
            Text("نگه‌داشتنی")
            Spacer(Modifier.width(8.dp))
            Switch(holding, {
                holding = it
                tuning(context).edit().putInt(k, if (it) DEFAULT_HOLD else -1).apply()
            })
        }

        val picture = Modifier.weight(1f).fillMaxWidth()
        if (holding) key(k) { HoldGif(gender, ex.id, ex.name, false, picture, adjust = true) }
        else AsyncImage(
            model = ImageRequest.Builder(context)
                .data("file:///android_asset/gifs/$gender/${ex.id}.gif")
                .decoderFactory(
                    if (Build.VERSION.SDK_INT >= 28) ImageDecoderDecoder.Factory()
                    else GifDecoder.Factory()
                )
                .build(),
            contentDescription = ex.name,
            modifier = picture
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = { index-- }, enabled = index > 0, modifier = Modifier.weight(1f)) { Text("قبلی") }
            Button(onClick = { index++ }, enabled = index < exercises.lastIndex, modifier = Modifier.weight(1f)) {
                Text("بعدی")
            }
        }
        TextButton(onClick = {
            val all = tuning(context).all.entries.sortedBy { it.key }
                .joinToString("\n") { "${it.key}=${it.value}" }
            clipboard.setText(AnnotatedString(all))
        }) { Text("کپی همه‌ی تنظیمات") }
    }
}