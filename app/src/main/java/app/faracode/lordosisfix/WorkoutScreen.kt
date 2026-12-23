package app.faracode.lordosisfix

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.faracode.lordosisfix.ui.theme.*
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.ImageRequest
import kotlinx.coroutines.delay

private const val REST_SECONDS = 30

// مقدارها موقت‌اند و باید به تأیید فیزیوتراپیست برسند
private data class Plan(val id: String, val sets: Int, val reps: Int = 0, val seconds: Int = 0)

private val weekOne = listOf(
    Plan("cat-cow-stretch", sets = 2, reps = 8),
    Plan("dead-bug", sets = 2, reps = 8),
    Plan("glute-bridge", sets = 2, reps = 10),
    Plan("bird-dog", sets = 2, reps = 8),
    Plan("kneeling-hip-flexor-stretch", sets = 2, seconds = 30),
    Plan("childs-pose", sets = 2, seconds = 30)
)

@Composable
fun WorkoutScreen(onDone: () -> Unit) {
    val context = LocalContext.current
    val gender by rememberGender()
    val exercises = remember { loadExercises(context).associateBy { it.id } }

    var index by rememberSaveable { mutableIntStateOf(0) }
    var set by rememberSaveable { mutableIntStateOf(1) }
    var resting by rememberSaveable { mutableStateOf(false) }
    var running by rememberSaveable { mutableStateOf(false) }
    var left by rememberSaveable { mutableIntStateOf(0) }

    val plan = weekOne[index]
    val ex = exercises.getValue(plan.id)

    fun next() {
        running = false
        if (set < plan.sets) set++
        else if (index < weekOne.lastIndex) { index++; set = 1 }
        else { onDone(); return }
        resting = true
        left = REST_SECONDS
    }

    // شمارش معکوس استراحت و حرکت‌های زمان‌دار
    LaunchedEffect(resting, running, index, set) {
        if (resting || running) {
            while (left > 0) { delay(1000); left-- }
            if (resting) resting = false else next()
        }
    }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        LinearProgressIndicator(
            progress = { (index + 1f) / weekOne.size },
            modifier = Modifier.fillMaxWidth()
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(Modifier.height(4.dp))
            Text(ex.name, style = MaterialTheme.typography.headlineSmall)
            Text("حرکت ${index + 1} از ${weekOne.size} · ست $set از ${plan.sets}", color = TextSub)
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data("file:///android_asset/gifs/$gender/${plan.id}.gif")
                    .decoderFactory(
                        if (Build.VERSION.SDK_INT >= 28) ImageDecoderDecoder.Factory()
                        else GifDecoder.Factory()
                    )
                    .build(),
                contentDescription = ex.name,
                modifier = Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(16.dp))
            )
            if (plan.id == "dead-bug")
                Text("هفته‌ی اول: فقط کمر را به زمین فشار دهید و دست و پا را حرکت ندهید.", color = Warm)
            ex.steps.forEach { Text("• $it") }
            Text("اگر درد تیز یا تیرکشنده داشتید، تمرین را قطع کنید.", color = TextSub)
        }

        val label = when {
            resting -> "استراحت $left ثانیه · رد کردن"
            running -> "$left ثانیه"
            plan.seconds > 0 -> "شروع ${plan.seconds} ثانیه"
            else -> "${plan.reps} تکرار انجام شد"
        }
        Button(
            onClick = {
                when {
                    resting -> { resting = false; left = 0 }
                    plan.seconds > 0 -> { left = plan.seconds; running = true }
                    else -> next()
                }
            },
            enabled = !running,
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) { Text(label) }
    }
}