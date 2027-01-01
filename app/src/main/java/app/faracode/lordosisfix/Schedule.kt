package app.faracode.lordosisfix

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.core.app.NotificationManagerCompat
import app.faracode.lordosisfix.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.math.abs

private val ITEM = 44.dp
private fun digits(text: String) =
    text.map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")
private fun two(n: Int) = digits(n.toString().padStart(2, '0'))

// دو ردیف «روزهای تمرین» و «ساعت تمرین»؛ در صفحه‌ی شروع و «حساب» استفاده می‌شود
@Composable
fun ScheduleRows() {
    val context = LocalContext.current
    var pickDays by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var asked by remember { mutableIntStateOf(0) }
    var askBattery by remember { mutableStateOf(false) }
    val focused = LocalWindowInfo.current.isWindowFocused
    val on = reminderOn(context)
    val hour = reminderHour(context)
    val minute = reminderMinute(context)
    // بعد از برگشتن از تنظیمات گوشی دوباره بررسی می‌شود
    val blocked = remember(focused, asked, on) {
        on && !NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { asked++; scheduleReminder(context) }
    fun ask() {
        if (needsNotificationPermission(context)) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    Item(R.drawable.ic_calendar_check, "روزهای تمرین", dayPlanName(dayPlan(context)),
        onClick = { pickDays = true })
    Item(
        R.drawable.ic_bell, "ساعت تمرین",
        if (on) "یادآور ساعت ${two(hour)}:${two(minute)}" else "یادآور خاموش است",
        onClick = { pickTime = true }
    ) {
        Switch(
            checked = on,
            onCheckedChange = {
                setReminderOn(context, it)
                if (it) { ask(); askBattery = needsBatteryPermission(context) }
            },
            colors = SwitchDefaults.colors(checkedTrackColor = Mint, checkedThumbColor = CardColor)
        )
    }
    if (blocked) {
        Text(
            "اعلان‌های برنامه بسته است. برای باز کردن، اینجا را لمس کنید.",
            color = TextMain, style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.fillMaxWidth().clickable {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }
            }.padding(horizontal = 16.dp, vertical = 10.dp)
        )
    }

    if (askBattery) BatteryDialog { askBattery = false }

    if (pickDays) {
        var plan by remember { mutableIntStateOf(dayPlan(context)) }
        WheelDialog("روزهای تمرین", { pickDays = false }, {
            setDayPlan(context, plan); pickDays = false
        }) {
            Wheel(DAY_PLANS.indices.map { dayPlanName(it) }, plan, false, Modifier.fillMaxWidth(), MaterialTheme.typography.bodyLarge, 0f) {
                plan = it
            }
        }
    }
    if (pickTime) {
        var h by remember { mutableIntStateOf(hour) }
        var m by remember { mutableIntStateOf(minute) }
        WheelDialog("ساعت تمرین", { pickTime = false }, {
            setReminderTime(context, h, m); pickTime = false; ask()
            askBattery = needsBatteryPermission(context)
        }) {
            // ساعت همیشه چپ و دقیقه راست باشد
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Wheel(List(24) { two(it) }, h, true, Modifier.width(80.dp)) { h = it }
                    Text(":", style = MaterialTheme.typography.titleLarge)
                    Wheel(List(60) { two(it) }, m, true, Modifier.width(80.dp)) { m = it }
                }
            }
        }
    }
}

fun needsBatteryPermission(context: Context) = !context.getSystemService(PowerManager::class.java)
    .isIgnoringBatteryOptimizations(context.packageName)

// توضیح کوتاه و بعد پنجره‌ی خود اندروید برای برداشتن محدودیت باتری
@SuppressLint("BatteryLife")
@Composable
fun BatteryDialog(onDone: () -> Unit) {
    val context = LocalContext.current
    // بعد از بسته شدن پنجره‌ی اندروید، چه قبول کند چه نه، ادامه می‌دهیم
    val request = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { onDone() }

    AlertDialog(
        onDismissRequest = onDone,
        containerColor = CardColor,
        title = { Text("یادآور سر وقت برسد") },
        text = { Text("بعضی گوشی‌ها برای صرفه‌جویی باتری جلوی یادآور را می‌گیرند. در پنجره‌ی بعد اجازه بدهید برنامه محدود نشود.") },
        confirmButton = {
            TextButton(onClick = {
                runCatching {
                    request.launch(
                        Intent(
                            Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                            Uri.parse("package:${context.packageName}")
                        )
                    )
                }.onFailure { onDone() }
            }) { Text("باشه", color = Mint) }
        },
        dismissButton = { TextButton(onClick = onDone) { Text("بعداً", color = TextSub) } }
    )
}

@Composable
private fun Item(
    icon: Int, title: String, sub: String, onClick: () -> Unit,
    control: @Composable () -> Unit = {
        Icon(painterResource(R.drawable.ic_chevron_left), null, Modifier.size(20.dp), tint = TextSub)
    }
) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(painterResource(icon), null, Modifier.size(22.dp), tint = Mint)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title)
            Text(sub, color = TextSub, style = MaterialTheme.typography.bodySmall)
        }
        control()
    }
}

@Composable
private fun WheelDialog(
    title: String, onCancel: () -> Unit, onOk: () -> Unit, content: @Composable () -> Unit
) {
    Dialog(onDismissRequest = onCancel) {
        Column(
            Modifier.fillMaxWidth().background(CardColor, RoundedCornerShape(24.dp)).padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                Box(
                    Modifier.fillMaxWidth().height(ITEM)
                        .background(Overlay.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                )
                content()
            }
            Row(Modifier.fillMaxWidth(), Arrangement.End) {
                TextButton(onClick = onCancel) { Text("انصراف", color = TextSub) }
                TextButton(onClick = onOk) { Text("تأیید", color = Mint) }
            }
        }
    }
}

// چرخ انتخاب: پنج ردیف دیده می‌شود و ردیف وسط انتخاب است
@Composable
private fun Wheel(
    items: List<String>, selected: Int, loop: Boolean, modifier: Modifier,
    textStyle: TextStyle = MaterialTheme.typography.titleLarge, tilt: Float = 25f,
    onSelect: (Int) -> Unit
) {
    val size = items.size
    val count = if (loop) size * 1000 else size + 4 // دو ردیف خالی در هر سر
    val state = rememberLazyListState(if (loop) size * 500 + selected - 2 else selected)
    val itemPx = with(LocalDensity.current) { ITEM.toPx() }
    val scope = rememberCoroutineScope()
    val select by rememberUpdatedState(onSelect)
    fun valueAt(index: Int) = if (loop) index % size else index - 2

    LaunchedEffect(state) {
        snapshotFlow {
            state.firstVisibleItemIndex + if (state.firstVisibleItemScrollOffset > itemPx / 2) 1 else 0
        }.collect { select(valueAt(it + 2).coerceIn(0, size - 1)) }
    }

    LazyColumn(
        modifier.height(ITEM * 5), state = state,
        flingBehavior = rememberSnapFlingBehavior(state)
    ) {
        items(count) { index ->
            val value = valueAt(index)
            Box(
                Modifier.fillMaxWidth().height(ITEM)
                    .clickable(enabled = value in items.indices) {
                        scope.launch { state.animateScrollToItem(index - 2) }
                    }
                    .graphicsLayer {
                        // فاصله از وسط؛ هرچه دورتر، خمیده‌تر و کم‌رنگ‌تر
                        val d = index - 2 - state.firstVisibleItemIndex -
                                state.firstVisibleItemScrollOffset / itemPx
                        rotationX = (-d * tilt).coerceIn(-75f, 75f)
                        alpha = (1f - abs(d) * 0.35f).coerceIn(0.15f, 1f)
                    },
                contentAlignment = Alignment.Center
            ) {
                if (value in items.indices) {
                    Text(items[value], style = textStyle,
                        textAlign = TextAlign.Center, maxLines = 1)
                }
            }
        }
    }
}