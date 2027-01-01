package app.faracode.lordosisfix

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.style.TextAlign
import app.faracode.lordosisfix.ui.theme.*
import coil.compose.AsyncImage
import coil.decode.BitmapFactoryDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.CachePolicy
import coil.request.ImageRequest

// جابه‌جایی افقی تصویر: 1 یعنی تا آخر به راست، -1 تا آخر به چپ
private const val FEMALE_X = -.4f
private const val MALE_X = .2f
// اندازه‌ی GIF: عرض تقسیم بر ارتفاع. کمتر = بلندتر (و کناره‌ها بیشتر بریده می‌شود)
private const val RATIO = 0.65f
private const val MIRROR_FEMALE = false
private const val MIRROR_MALE = true

@Composable
fun AssessmentScreen(onNext: () -> Unit) {
    var gender by rememberGender()
    val context = LocalContext.current
    var askBattery by remember { mutableStateOf(false) }
    fun go() {
        scheduleReminder(context)
        onNext()
    }
    fun next() {
        if (reminderOn(context) && needsBatteryPermission(context)) askBattery = true else go()
    }
    if (askBattery) BatteryDialog { askBattery = false; go() }
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { next() }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {


        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(8.dp))
            Text("مربی خود را انتخاب کنید", style = MaterialTheme.typography.headlineMedium)


            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    Modifier.fillMaxWidth().height(IntrinsicSize.Min)
                        .clip(RoundedCornerShape(20.dp)).background(Color.Black)
                ) {
                    ModelImage("female", gender == "female", MIRROR_FEMALE, FEMALE_X, RATIO,
                        Modifier.weight(1f)) { gender = "female" }
                    ModelImage("male", gender == "male", MIRROR_MALE, MALE_X, RATIO,
                        Modifier.weight(1f)) { gender = "male" }
                }
            }

            // دکمه‌های انتخاب؛ در راست‌به‌چپ اولی سمت راست است
            Row(
                Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(50)).padding(4.dp)
            ) {
                Choice("مرد", gender == "male", Modifier.weight(1f)) { gender = "male" }
                Choice("زن", gender == "female", Modifier.weight(1f)) { gender = "female" }
            }

            Text("هر وقت خواستید می‌توانید مدل را عوض کنید.",
                color = TextSub, style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())

            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CardColor)
            ) { ScheduleRows() }
        }

        val shape = RoundedCornerShape(20.dp)
        Button(
            onClick = {
                if (reminderOn(context) && needsNotificationPermission(context)) {
                    permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                } else next()
            },
            shape = shape,
            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = OnButton),
            modifier = Modifier.fillMaxWidth().height(60.dp).background(ButtonGradient, shape)
        ) { Text("ادامه", style = MaterialTheme.typography.titleLarge) }
    }
}

@Composable
private fun ModelImage(
    name: String, selected: Boolean, mirror: Boolean, x: Float, ratio: Float,
    modifier: Modifier, onClick: () -> Unit
) {
    val context = LocalContext.current
    val request = remember(selected) {
        ImageRequest.Builder(context)
            .data("file:///android_asset/gifs/models/$name.webp")
            .apply {
                if (selected && Build.VERSION.SDK_INT >= 28) decoderFactory(ImageDecoderDecoder.Factory())
                else decoderFactory(BitmapFactoryDecoder.Factory())
            }
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
    }
    Box(
        modifier
            .aspectRatio(ratio)
            .then(
                if (selected) Modifier.border(5.dp, ButtonGradient, RoundedCornerShape(14.dp))
                else Modifier
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
    ) {
        AsyncImage(
            model = request,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            // در تصویر آینه‌شده جهت برعکس می‌شود
            alignment = BiasAlignment(if (mirror) x else -x, 0f),
            modifier = Modifier.matchParentSize().padding(if (selected) 5.dp else 0.dp)
                .clip(RoundedCornerShape(9.dp))
                .graphicsLayer { scaleX = if (mirror) -1f else 1f }
        )
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier.clip(shape)
            .then(if (selected) Modifier.background(ButtonGradient) else Modifier)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = if (selected) OnButton else TextSub,
            style = MaterialTheme.typography.titleMedium)
    }
}