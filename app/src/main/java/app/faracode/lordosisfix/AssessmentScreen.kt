package app.faracode.lordosisfix

import android.os.Build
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
import app.faracode.lordosisfix.ui.theme.*
import coil.compose.AsyncImage
import coil.decode.BitmapFactoryDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.CachePolicy
import coil.request.ImageRequest

// حالت تنظیم: بعد از پیدا کردن مقدارها false کنید
private const val ADJUST_MODE = false

// جابه‌جایی افقی تصویر: 1 یعنی تا آخر به راست، -1 تا آخر به چپ
private const val FEMALE_X = 0.07f
private const val MALE_X = -0.24f
private const val RATIO = 0.65f // عرض به ارتفاع؛ کمتر یعنی بلندتر
private const val MIRROR_FEMALE = false
private const val MIRROR_MALE = true
@Composable
fun AssessmentScreen(onNext: () -> Unit) {
    var gender by rememberSaveable { mutableStateOf("female") }
    var femaleX by rememberSaveable { mutableFloatStateOf(FEMALE_X) }
    var maleX by rememberSaveable { mutableFloatStateOf(MALE_X) }
    var ratio by rememberSaveable { mutableFloatStateOf(RATIO) }

    Column(
        Modifier
            .fillMaxSize()
            .padding(vertical = 20.dp, horizontal = 8.dp)
    ) {

        // محتوای قابل اسکرول
        Column(
            Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                "مدل تمرین را انتخاب کنید",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(Modifier.height(16.dp))

            CompositionLocalProvider(
                LocalLayoutDirection provides LayoutDirection.Ltr
            ) {
                Column {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.Black)
                    ) {
                        ModelImage(
                            "female",
                            gender == "female",
                            MIRROR_FEMALE,
                            femaleX,
                            ratio,
                            Modifier.weight(1f)
                        ) {
                            gender = "female"
                        }

                        ModelImage(
                            "male",
                            gender == "male",
                            MIRROR_MALE,
                            maleX,
                            ratio,
                            Modifier.weight(1f)
                        ) {
                            gender = "male"
                        }
                    }

                    Row(Modifier.fillMaxWidth()) {
                        Choice(
                            "زن",
                            gender == "female",
                            Modifier.weight(1f)
                        ) {
                            gender = "female"
                        }

                        Choice(
                            "مرد",
                            gender == "male",
                            Modifier.weight(1f)
                        ) {
                            gender = "male"
                        }
                    }

                    if (ADJUST_MODE) {
                        Adjust("FEMALE_X", femaleX, -1f..1f) {
                            femaleX = it
                        }

                        Adjust("MALE_X", maleX, -1f..1f) {
                            maleX = it
                        }

                        Adjust("RATIO", ratio, 0.4f..1f) {
                            ratio = it
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }

        // دکمه ثابت پایین صفحه
        Button(
            onClick = onNext,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .height(56.dp)
        ) {
            Text("ساخت برنامه")
        }
    }
}

@Composable
private fun Adjust(name: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Text("$name = ${"%.2f".format(java.util.Locale.US, value)}")
    Slider(value = value, onValueChange = onChange, valueRange = range)
}
@Composable
private fun ModelImage(
    name: String,
    selected: Boolean,
    mirror: Boolean,
    x: Float,
    ratio: Float,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val context = LocalContext.current

    val request = remember(selected) {
        ImageRequest.Builder(context)
            .data("file:///android_asset/gifs/models/$name.webp")
            .apply {
                if (selected && Build.VERSION.SDK_INT >= 28) {
                    decoderFactory(ImageDecoderDecoder.Factory())
                } else {
                    decoderFactory(BitmapFactoryDecoder.Factory())
                }
            }
            .memoryCachePolicy(CachePolicy.DISABLED)
            .build()
    }

    // تعیین گوشه‌های گرد بر اساس نوع مدل
    val shape = if (name == "female") {
        RoundedCornerShape(
            topStart = 16.dp,
            bottomStart = 16.dp
        )
    } else {
        RoundedCornerShape(
            topEnd = 16.dp,
            bottomEnd = 16.dp
        )
    }

    Box(
        modifier
            .aspectRatio(ratio)
            .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = onClick
            )
            .clip(shape)
    ) {
        key(selected) {
            AsyncImage(
                model = request,
                contentDescription = name,
                contentScale = ContentScale.Crop,
                alignment = BiasAlignment(if (mirror) x else -x, 0f),
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer { scaleX = if (mirror) -1f else 1f }
            )
        }

        // نمایش کادر انتخاب بدون تغییر اندازه تصویر
        if (selected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .border(
                        width = 4.dp,
                        brush = ButtonGradient,
                        shape = shape
                    )
            )
        }
    }
}

@Composable
private fun Choice(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Row(
        modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(12.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = null)
        Spacer(Modifier.width(8.dp))
        Text(label, color = TextMain)
    }
}