package app.faracode.lordosisfix

import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.layout.layout
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import app.faracode.lordosisfix.R
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import app.faracode.lordosisfix.ui.theme.*
import coil.compose.AsyncImage

private fun appPrefs(context: Context) = context.getSharedPreferences("app", Context.MODE_PRIVATE)
fun isOnboarded(context: Context) = appPrefs(context).getBoolean("onboarded", false)
fun setOnboarded(context: Context) = appPrefs(context).edit().putBoolean("onboarded", true).apply()

@Composable
fun WelcomeScreen(onNext: () -> Unit) {
    val night = Color(0xFF110F2C)
    // ورود نرم متن‌ها
    val appear = remember { Animatable(0f) }
    LaunchedEffect(Unit) { appear.animateTo(1f, tween(900, delayMillis = 150)) }

    Box(Modifier.fillMaxSize().background(night)) {
        AsyncImage(
            model = "file:///android_asset/welcome.webp",
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.TopCenter,
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.72f)
        )
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0.34f to Color.Transparent, 0.62f to night)
            )
        )
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding()
                .padding(horizontal = 24.dp).padding(bottom = 12.dp)
                .graphicsLayer { alpha = appear.value; translationY = (1 - appear.value) * 60f }
        ) {
            Text("قامتی صاف‌تر،", fontSize = 34.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold)
            Text(
                "کمری آسوده‌تر", fontSize = 34.sp, lineHeight = 46.sp, fontWeight = FontWeight.Bold,
                style = LocalTextStyle.current.copy(brush = ButtonGradient)
            )
            Spacer(Modifier.height(10.dp))
            Text("اگر ساعات زیادی را در حالت نشسته سپری می‌کنید یا گودی کمر برایتان آزاردهنده است، این برنامه می‌تواند همراه خوبی برای شما باشد. با یک برنامه تمرینی هدفمند و منظم، حرکات مخصوص اصلاح گودی کمر را انجام دهید.",
                color = TextSub, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Justify)
            Spacer(Modifier.height(20.dp))
            Row(
                Modifier.height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Feature(R.drawable.exercise, "حرکات تخصصی", Modifier.weight(1f))
                Feature(R.drawable.film, "آموزش تصویری", Modifier.weight(1f))
                Feature(R.drawable.home, "تمارین خانگی", Modifier.weight(1f))
            }
            Spacer(Modifier.height(20.dp))
            val shape = RoundedCornerShape(20.dp)
            Button(
                onClick = onNext,
                shape = shape,
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = OnButton),
                modifier = Modifier.fillMaxWidth().height(60.dp).background(ButtonGradient, shape)
            ) { Text("شروع کنیم", style = MaterialTheme.typography.titleLarge) }
            Spacer(Modifier.height(12.dp))
            Text(
                "اگر کمردرد شدید، سابقه جراحی کمر یا بارداری دارید، قبل از شروع تمرین با پزشک مشورت کنید.",
                color = TextSub.copy(alpha = 0.65f), style = MaterialTheme.typography.labelSmall,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun Feature(icon: Int, label: String, modifier: Modifier) {
    Column(
        modifier.fillMaxHeight()
            .background(CardColor, RoundedCornerShape(18.dp))
            .border(1.dp, Mint.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .padding(horizontal = 8.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Image(painterResource(icon), null, Modifier.size(34.dp), colorFilter = ColorFilter.tint(Mint))
        Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}

// قیمت‌ها به تومان؛ ۰ یعنی هنوز تعیین نشده
private const val PRICE_1 = 99_000
private const val PRICE_3 = 263_000
private const val PRICE_6 = 499_000

private data class Offer(
    val name: String, val months: Int, val price: Int,
    val sessions: Int, val moves: Int, val accent: Color, val perks: List<String>
)

// از ارزان به گران
private val offers = listOf(
    Offer("مقدماتی", 1, PRICE_1, 12, 22, Sky, listOf(
        "آموزش کنترل صحیح لگن", "تقویت هدفمند شکم و باسن", "حرکات کششی عضلات ران")),
    Offer("پیشرفته", 3, PRICE_3, 36, 34, Mint, listOf(
        "برنامه‌ی سه‌مرحله‌ای: کنترل، قدرت، پایداری", "پلانک‌ها و تمرین‌های یک‌طرفه",
        "افزایش تدریجی تکرار و زمان")),
    Offer("حرفه‌ای", 6, PRICE_6, 78, 40, Warm, listOf(
        "کامل‌ترین مجموعه‌ی حرکات", "دوره‌های موضوعی: مرکز بدن، باسن و تعادل",
        "تمرین‌های مقاومتی با کش ورزشی"))
)

private fun toman(value: Int) =
    java.text.NumberFormat.getInstance(java.util.Locale("fa", "IR")).format(value)

// متن عمودی
private fun Modifier.vertical() = layout { measurable, constraints ->
    val p = measurable.measure(constraints)
    layout(p.height, p.width) { p.place(-(p.width - p.height) / 2, (p.width - p.height) / 2) }
}.rotate(-90f)

@Composable
fun PlansScreen(onFree: () -> Unit) {
    var choice by rememberSaveable { mutableIntStateOf(2) }
    var notice by remember { mutableStateOf(false) }
    val shine by rememberInfiniteTransition(label = "shine").animateFloat(
        -400f, 1400f, infiniteRepeatable(tween(2200, delayMillis = 600)), label = "x"
    )

    val scroll = rememberScrollState()

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 12.dp)) {
        Column(
            Modifier.weight(1f).verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("مسیر خود را انتخاب کنید", style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            offers.forEachIndexed { i, offer ->
                PlanCard(offer, choice == i, featured = i == offers.lastIndex) { choice = i }
            }
        }

        val shape = RoundedCornerShape(20.dp)
        Box(
            Modifier.padding(top = 10.dp).fillMaxWidth().height(60.dp).clip(shape)
                .background(ButtonGradient)
                .background(Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                    start = Offset(shine, 0f), end = Offset(shine + 250f, 120f)
                ))
                .clickable { notice = true },
            contentAlignment = Alignment.Center
        ) {
            Text("خرید اشتراک «${offers[choice].name}»", color = OnButton,
                style = MaterialTheme.typography.titleLarge)
        }
        OutlinedButton(
            onClick = onFree,
            shape = shape,
            border = BorderStroke(1.5.dp, Mint),
            modifier = Modifier.padding(top = 10.dp).fillMaxWidth().height(52.dp)
        ) { Text("شروع دوره‌ی رایگان  •  ۳ جلسه  •  ۱۶ حرکت") }
    }
    if (notice) AlertDialog(
        onDismissRequest = { notice = false },
        confirmButton = { TextButton(onClick = { notice = false }) { Text("باشه") } },
        text = { Text("پرداخت هنوز فعال نشده است.") }
    )
}

@Composable
private fun PlanCard(offer: Offer, selected: Boolean, featured: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    Box {
        Column(
            Modifier.fillMaxWidth().clip(shape).background(CardColor)
                .border(if (selected) 1.5.dp else 1.dp,
                    if (selected) offer.accent else Color.White.copy(alpha = 0.10f), shape)
                .selectable(selected = selected, onClick = onClick)
                .animateContentSize()
        ) {
            Column(Modifier.padding(14.dp)) {
                if (featured) Text(
                    "★ پیشنهاد ما", color = Color(0xFF2A1C00), style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.align(Alignment.End).padding(bottom = 6.dp)
                        .background(Warm, RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 2.dp)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // نشان مدت اشتراک
                    Column(
                        Modifier.size(70.dp).background(offer.accent, RoundedCornerShape(20.dp)),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(toman(offer.months), color = OnButton, fontSize = 28.sp, lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold)
                        Text("ماهه", color = OnButton, fontSize = 12.sp, lineHeight = 14.sp)
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(offer.name, style = MaterialTheme.typography.titleLarge)
                        Text("${toman(offer.sessions)} جلسه · ${toman(offer.moves)} حرکت",
                            color = TextSub, style = MaterialTheme.typography.bodySmall)
                    }
                    // قیمت و «تومان» عمودی در سمت چپ آن
                    Text(if (offer.price == 0) "به‌زودی" else toman(offer.price),
                        color = offer.accent, fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.headlineMedium)
                    if (offer.price > 0) Text("تومان", color = TextSub,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(start = 2.dp).vertical())
                }
                if (selected && offer.price > 0 && offer.months > 1) {
                    val saving = if (PRICE_1 > 0) 100 - offer.price * 100 / (PRICE_1 * offer.months) else 0
                    Row(Modifier.padding(top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("ماهی ${toman(offer.price / offer.months)}", color = offer.accent,
                            style = MaterialTheme.typography.titleMedium)
                        Text("تومان", color = TextSub, style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(start = 2.dp).vertical())
                        if (saving > 0) Text("${toman(saving)}٪ صرفه‌جویی", color = OnButton,
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(start = 10.dp)
                                .background(offer.accent, RoundedCornerShape(50))
                                .padding(horizontal = 10.dp, vertical = 2.dp))
                    }
                }
                if (selected) offer.perks.forEach {
                    Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(20.dp).background(offer.accent, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Text("✓", color = OnButton, style = MaterialTheme.typography.labelSmall) }
                        Spacer(Modifier.width(10.dp))
                        Text(it, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}