package app.faracode.lordosisfix

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Movie
import androidx.compose.animation.core.*
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import app.faracode.lordosisfix.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val MAX_SHOTS = 8

// فقط حالت‌های متفاوت حرکت را از GIF برمی‌دارد
@Suppress("DEPRECATION")
internal fun gifFrames(bytes: ByteArray): List<Bitmap> {
    val movie = Movie.decodeByteArray(bytes, 0, bytes.size) ?: return emptyList()
    val duration = movie.duration().coerceAtLeast(1)
    val step = maxOf(80, duration / 60)
    val times = (0 until duration step step).toList()

    // نسخه‌ی کوچک هر لحظه برای مقایسه
    val size = 64
    val small = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(small)
    canvas.scale(size.toFloat() / movie.width(), size.toFloat() / movie.height())
    val prints = times.map { t ->
        small.eraseColor(android.graphics.Color.WHITE)
        movie.setTime(t)
        movie.draw(canvas, 0f, 0f)
        IntArray(size * size).also { px ->
            small.getPixels(px, 0, size, 0, 0, size, size)
            for (i in px.indices) px[i] = android.graphics.Color.green(px[i])
        }
    }

    // تعداد نقطه‌هایی که بین دو تصویر فرق محسوس دارند
    fun diff(a: IntArray, b: IntArray) = a.indices.count { kotlin.math.abs(a[it] - b[it]) > 30 }

    // آستانه‌ی «حالت متفاوت»
    val biggest = prints.maxOf { diff(it, prints[0]) }
    val limit = maxOf(size * size / 150, biggest * 35 / 100)

    // هر حالت فقط با عکس قبلی مقایسه می‌شود، پس برگشت به حالت اول هم حفظ می‌شود
    val chosen = mutableListOf(0)
    var peak = 0
    var peakDiff = 0
    for (i in 1 until prints.size) {
        val d = diff(prints[i], prints[chosen.last()])
        if (d > peakDiff) {
            peak = i
            peakDiff = d
        } else if (peakDiff >= limit && diff(prints[i], prints[peak]) >= limit / 2) {
            // حرکت از نقطه‌ی اوج برگشت؛ اوج را نگه دار
            chosen += peak
            peak = i
            peakDiff = diff(prints[i], prints[chosen.last()])
        }
    }
    if (peakDiff >= limit) chosen += peak

    return chosen.take(MAX_SHOTS).map { index ->
        Bitmap.createBitmap(movie.width(), movie.height(), Bitmap.Config.ARGB_8888).also {
            movie.setTime(times[index])
            movie.draw(Canvas(it), 0f, 0f)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseSheet(exercise: Exercise, gender: String, onClose: () -> Unit) {
    val context = LocalContext.current
    val frames by produceState(emptyList<Bitmap>(), exercise.id, gender) {
        value = withContext(Dispatchers.IO) {
            gifFrames(context.assets.open("gifs/$gender/${exercise.id}.gif").use { it.readBytes() })
        }
    }

    var zoom by remember { mutableStateOf<Int?>(null) }
    zoom?.let { index -> ZoomDialog(frames, index, { zoom = it }) }

    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color(0xFF1D1A45),
        contentColor = TextMain
    ) {
        val list = rememberLazyListState()
        Box(Modifier.fillMaxWidth().fillMaxHeight(0.7f)) {
            LazyColumn(
                Modifier.fillMaxSize(),
                state = list,
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { Text(exercise.name, style = MaterialTheme.typography.headlineSmall) }
                item {
                    val photos = rememberLazyListState()
                    val scope = rememberCoroutineScope()
                    Box {
                        LazyRow(state = photos, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            itemsIndexed(frames) { i, frame ->
                                Image(
                                    frame.asImageBitmap(), null,
                                    Modifier.size(120.dp).clip(RoundedCornerShape(16.dp))
                                        .background(Color.White).clickable { zoom = i }
                                )
                            }
                        }
                        // فلش در سمت انتهای ردیف؛ در آخر ردیف به ابتدا برمی‌گردد
                        if (photos.canScrollForward || photos.canScrollBackward) {
                            val forward = photos.canScrollForward
                            Box(
                                Modifier.align(Alignment.CenterEnd).padding(4.dp).size(40.dp)
                                    .clip(CircleShape).background(ButtonGradient)
                                    .clickable {
                                        scope.launch {
                                            photos.animateScrollToItem(
                                                if (forward) photos.firstVisibleItemIndex + 2 else 0
                                            )
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                // فلش بدون دم
                                androidx.compose.foundation.Canvas(Modifier.size(16.dp)) {
                                    val tip = if (forward) size.width * 0.28f else size.width * 0.72f
                                    val back = size.width - tip
                                    val w = 2.5.dp.toPx()
                                    val middle = Offset(tip, size.height / 2)
                                    drawLine(OnButton, Offset(back, size.height * 0.1f), middle, w, StrokeCap.Round)
                                    drawLine(OnButton, middle, Offset(back, size.height * 0.9f), w, StrokeCap.Round)
                                }
                            }
                        }
                    }
                }
                itemsIndexed(exercise.steps) { i, text ->
                    Row(
                        Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(16.dp)).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(32.dp).background(ButtonGradient, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Text("${i + 1}", color = OnButton) }
                        Spacer(Modifier.width(12.dp))
                        Text(text, Modifier.weight(1f))
                    }
                }
                item { Text("اگر درد تیز یا تیرکشنده داشتید، تمرین را قطع کنید.", color = Warm) }
            }
            // تا وقتی محتوای بیشتری پایین است دیده می‌شود
            if (list.canScrollForward) Box(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(72.dp)
                    .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFF1D1A45)))),
                contentAlignment = Alignment.BottomCenter
            ) {
                val bounce by rememberInfiniteTransition(label = "hint").animateFloat(
                    0f, -10f, infiniteRepeatable(tween(600), RepeatMode.Reverse), label = "y"
                )
                Text(
                    "مراحل بیشتر ⌄", color = OnButton,
                    modifier = Modifier.padding(bottom = 6.dp).graphicsLayer { translationY = bounce }
                        .background(ButtonGradient, CircleShape).padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
internal fun ZoomDialog(frames: List<Bitmap>, index: Int, onChange: (Int?) -> Unit) {
    Dialog(onDismissRequest = { onChange(null) }) {
        val scale = remember { Animatable(0.6f) }
        LaunchedEffect(Unit) { scale.animateTo(1f, spring(dampingRatio = 0.7f)) }
        Column(
            Modifier.graphicsLayer { scaleX = scale.value; scaleY = scale.value }
                .background(CardColor, RoundedCornerShape(24.dp)).padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                frames[index].asImageBitmap(), null,
                Modifier.fillMaxWidth().aspectRatio(1f)
                    .clip(RoundedCornerShape(16.dp)).background(Color.White)
                    .clickable { onChange(null) }
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { onChange(index - 1) }, enabled = index > 0) { Text("قبلی") }
                Text("${index + 1} از ${frames.size}", color = TextMain)
                TextButton(onClick = { onChange(index + 1) }, enabled = index < frames.lastIndex) { Text("بعدی") }
            }
        }
    }
}