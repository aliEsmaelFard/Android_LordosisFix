package app.faracode.lordosisfix

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Movie
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Suppress("DEPRECATION")
private fun shot(movie: Movie, time: Int, size: Int? = null): Bitmap {
    val w = size ?: movie.width()
    val h = size ?: movie.height()
    return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also {
        val canvas = Canvas(it)
        canvas.scale(w.toFloat() / movie.width(), h.toFloat() / movie.height())
        movie.setTime(time)
        movie.draw(canvas, 0f, 0f)
    }
}

const val DEFAULT_HOLD = 1500

// لحظه‌ی حالت کشش (میلی‌ثانیه)؛ اگر برای یک مدل نباشد، عدد مدل دیگر استفاده می‌شود
private val HOLD_MS = mapOf(
    "female_bear-plank" to 1187,
    "female_butterfly-stretch" to 1182,
    "female_og-frog-stretch" to 3001,
    "female_og-kneeling-lat-stretch" to 2004,
    "female_og-pigeon-stretch" to 2686,
    "female_side-plank-hip-dip" to 3580,
    "female_worlds-greatest-stretch" to 1216,
    "male_bear-plank" to 979,
    "male_childs-pose" to 1389,
    "male_hamstring-stretch" to 1313,
    "male_kneeling-hip-flexor-stretch" to 1761,
    "male_og-pigeon-stretch" to 2238,
    "male_plank-hold" to 1064,
    "male_side-plank-hold" to 2168,
    "male_standing-quad-stretch" to 1913
)

fun tuning(context: Context) = context.getSharedPreferences("tuning", Context.MODE_PRIVATE)

private fun holdFor(context: Context, gender: String, id: String): Int {
    val saved = tuning(context).getInt("${gender}_$id", -1)
    return if (saved >= 0) saved
    else HOLD_MS["${gender}_$id"] ?: HOLD_MS["male_$id"] ?: HOLD_MS["female_$id"] ?: DEFAULT_HOLD
}

// animate: یک بار تا حالت کشش پخش شود؛ وگرنه تصویر ثابتِ همان حالت
@Suppress("DEPRECATION")
@Composable
fun HoldGif(
    gender: String, id: String, description: String, mirror: Boolean, modifier: Modifier,
    animate: Boolean = false, adjust: Boolean = false
) {
    val context = LocalContext.current
    val movie by produceState<Movie?>(null, gender, id) {
        value = withContext(Dispatchers.IO) {
            val bytes = context.assets.open("gifs/$gender/$id.gif").use { it.readBytes() }
            Movie.decodeByteArray(bytes, 0, bytes.size)
        }
    }
    var hold by remember(gender, id) { mutableIntStateOf(holdFor(context, gender, id)) }
    var time by remember(gender, id, mirror, animate) { mutableIntStateOf(if (animate) 0 else hold) }

    LaunchedEffect(movie, mirror, animate) {
        while (time < hold) { delay(50); time += 50 }
    }

    Column(modifier) {
        movie?.let { m ->
            val at = minOf(time, hold)
            val bitmap = remember(m, at) { shot(m, at) }
            Image(
                bitmap.asImageBitmap(), description,
                Modifier.weight(1f).fillMaxWidth()
                    .graphicsLayer { scaleX = if (mirror) -1f else 1f }
            )
            if (adjust) {
                Text("$hold میلی‌ثانیه")
                Slider(
                    value = hold.toFloat(),
                    onValueChange = { hold = it.toInt(); time = hold },
                    onValueChangeFinished = { tuning(context).edit().putInt("${gender}_$id", hold).apply() },
                    valueRange = 0f..m.duration().coerceAtLeast(1).toFloat()
                )
            }
        }
    }
}