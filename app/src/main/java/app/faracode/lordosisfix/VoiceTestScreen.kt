package app.faracode.lordosisfix

// صفحه‌ی موقت تست صدا؛ بعد از تست حذف شود.

import android.media.MediaPlayer
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val voices = listOf(
    "num_1" to "یک",
    "num_2" to "دو",
    "num_3" to "سه",
    "num_4" to "چهار",
    "num_5" to "پنج",
    "num_6" to "شش",
    "num_7" to "هفت",
    "num_8" to "هشت",
    "num_9" to "نه",
    "num_10" to "ده",
    "num_11" to "یازده",
    "num_12" to "دوازده",
    "num_13" to "سیزده",
    "num_14" to "چهارده",
    "num_15" to "پانزده",
    "num_16" to "شانزده",
    "num_17" to "هفده",
    "num_18" to "هجده",
    "num_19" to "نوزده",
    "num_20" to "بیست",
    "num_21" to "بیست و یک",
    "num_22" to "بیست و دو",
    "num_23" to "بیست و سه",
    "num_24" to "بیست و چهار",
    "num_25" to "بیست و پنج",
    "num_26" to "بیست و شش",
    "num_27" to "بیست و هفت",
    "num_28" to "بیست و هشت",
    "num_29" to "بیست و نه",
    "num_30" to "سی",
    "num_31" to "سی و یک",
    "num_32" to "سی و دو",
    "num_33" to "سی و سه",
    "num_34" to "سی و چهار",
    "num_35" to "سی و پنج",
    "cat-cow-stretch" to "کشش گربه و گاو",
    "childs-pose" to "حالت کودک",
    "dead-bug" to "حرکت سوسک مرده",
    "bird-dog" to "حرکت پرنده و سگ",
    "glute-bridge" to "پل باسن",
    "clamshell" to "حرکت صدف",
    "kneeling-hip-flexor-stretch" to "کشش خم‌کننده‌ی ران",
    "hamstring-stretch" to "کشش پشت ران",
    "standing-quad-stretch" to "کشش جلوی ران ایستاده",
    "side-lying-leg-raise" to "نشر پا از پهلو",
    "plank-hold" to "پلانک",
    "side-plank-hold" to "پلانک پهلو",
    "bear-plank" to "پلانک خرسی",
    "banded-dead-bug" to "سوسک مرده با کش",
    "banded-glute-bridge" to "پل باسن با کش",
    "banded-clamshell" to "حرکت صدف با کش",
    "fire-hydrant" to "چرخش ران به بیرون",
    "donkey-kick" to "لگد به عقب",
    "frog-pump" to "پل قورباغه‌ای",
    "og-pigeon-stretch" to "کشش کبوتر",
    "glute-bridge-march" to "پل باسن با قدم زدن",
    "single-leg-glute-bridge" to "پل باسن تک‌پا",
    "RqOtqD7" to "کرانچ معکوس",
    "plank-shoulder-tap" to "پلانک با لمس شانه",
    "banded-pallof-press" to "پرس پالف با کش",
    "banded-lateral-walk" to "راه رفتن به پهلو با کش",
    "bodyweight-romanian-deadlift" to "ددلیفت رومانیایی",
    "banded-hip-thrust" to "هیپ تراست با کش",
    "og-kneeling-lat-stretch" to "کشش پشتی روی زانو",
    "butterfly-stretch" to "کشش پروانه",
    "og-90-90-hip-switch" to "تعویض لگن نود نود",
    "og-frog-stretch" to "کشش قورباغه",
    "og-seated-spinal-twist" to "چرخش ستون فقرات",
    "c8f5cSY" to "دور کردن ران به پهلو",
    "og-side-lying-hip-adduction" to "نزدیک کردن ران به پهلو",
    "wall-sit" to "نشستن کنار دیوار",
    "assisted-squat" to "اسکوات با کمک",
    "worlds-greatest-stretch" to "کشش لانج با چرخش",
    "side-plank-hip-dip" to "حرکت جانبی لگن",
    "og-reverse-lunge" to "لانج رو به عقب",
    "ready" to "آماده شو",
    "start" to "شروع",
    "rest" to "استراحت",
    "next_exercise" to "حرکت بعدی",
    "other_side" to "سمت دیگر",
    "round_two" to "دور دوم",
    "ten_left" to "ده ثانیه مانده",
    "done" to "آفرین تمام شد",
)

@Composable
fun VoiceTestScreen() {
    val context = LocalContext.current
    var gender by remember { mutableStateOf("female") }
    var current by remember { mutableStateOf("") }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }

    fun play(id: String) {
        player?.release()
        player = null
        current = id
        try {
            context.assets.openFd("voice/$gender/$id.ogg").use { fd ->
                player = MediaPlayer().apply {
                    setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                    prepare()
                    start()
                }
            }
        } catch (e: Exception) {
            current = "خطا: $id پیدا نشد"
        }
    }

    DisposableEffect(Unit) { onDispose { player?.release() } }

    Surface(Modifier.fillMaxSize()) {
        Column(Modifier.systemBarsPadding().padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(gender == "female", { gender = "female" }, { Text("زن") })
                FilterChip(gender == "male", { gender = "male" }, { Text("مرد") })
            }
            Text(current)
            LazyColumn {
                items(voices) { (id, label) ->
                    ListItem(
                        headlineContent = { Text(label) },
                        supportingContent = { Text(id) },
                        trailingContent = { if (current == id) Text("🔊") },
                        modifier = Modifier.clickable { play(id) }
                    )
                }
            }
        }
    }
}
