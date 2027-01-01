package app.faracode.lordosisfix

import android.content.Intent
import java.util.Date
import androidx.compose.ui.unit.sp
import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import android.content.Context
import android.content.pm.ApplicationInfo
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import app.faracode.lordosisfix.ui.theme.*

// لینک‌ها را اینجا بگذارید؛ لینک خالی «به‌زودی» نمایش داده می‌شود
private const val COMMUNITY_TELEGRAM = "https://t.me/FaraCodes"
private const val COMMUNITY_INSTAGRAM = ""
private const val DEVELOPER_TELEGRAM = ""
private const val DEVELOPER_INSTAGRAM = ""
private const val DAY_MS = 86_400_000L
private val MODES = listOf("خودکار", "روشن", "تیره")

private val PRIVACY = listOf(
    "این برنامه بدون اینترنت کار می‌کند. حساب کاربری ندارد و هیچ اطلاعاتی برای ما فرستاده نمی‌شود.",
    "پیشرفت تمرین، حال کمر بعد از جلسه و انتخاب‌های شما فقط روی گوشی خودتان نگه داشته می‌شود.",
    "اگر پشتیبان‌گیری گوشی روشن باشد، ممکن است اندروید نسخه‌ای از این اطلاعات را در حساب پشتیبان شما نگه دارد.",
    "خرید اشتراک از طریق مایکت انجام می‌شود و اطلاعات بانکی شما به ما نمی‌رسد.",
    "با پاک کردن داده‌های برنامه یا حذف آن، اطلاعات روی گوشی پاک می‌شود."
)

private fun faDigits(text: String) =
    text.map { if (it in '0'..'9') '۰' + (it - '0') else it }.joinToString("")

private fun persianDate(ms: Long): String =
    SimpleDateFormat("d MMMM y", ULocale("fa_IR@calendar=persian")).format(Date(ms))

// اشتراک خریداری‌شده؛ با وصل شدن پرداخت مایکت در همین‌جا ذخیره می‌شود
private class Subscription(val plan: String, val start: Long, val end: Long)

private fun subscription(context: Context): Subscription? {
    val p = context.getSharedPreferences("subscription", Context.MODE_PRIVATE)
    val plan = p.getString("plan", null) ?: return null
    val end = p.getLong("end", 0)
    if (end <= System.currentTimeMillis()) return null
    return Subscription(plan, p.getLong("start", 0), end)
}

private enum class Pick { Mode, Color }

// آیکون‌ها: فایل‌های هم‌نام در res/drawable را با آیکون خودتان جایگزین کنید
private class Contact(val title: String, val icon: Int, val telegram: String, val instagram: String)

private val COMMUNITY = Contact("کامیونیتی برنامه", R.drawable.ic_link_community,
    COMMUNITY_TELEGRAM, COMMUNITY_INSTAGRAM)
private val DEVELOPER = Contact("سازنده: فرا کدرز", R.drawable.ic_link_developer,
    DEVELOPER_TELEGRAM, DEVELOPER_INSTAGRAM)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountScreen(onBuy: () -> Unit, onReview: () -> Unit) {
    val context = LocalContext.current
    var gender by rememberGender()
    var pick by remember { mutableStateOf<Pick?>(null) }
    var privacy by remember { mutableStateOf(false) }
    var contact by remember { mutableStateOf<Contact?>(null) }
    var notice by remember { mutableStateOf(false) }
    val debug = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
    val info = remember { context.packageManager.getPackageInfo(context.packageName, 0) }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ScreenTitle("حساب")

        SubscriptionCard(subscription(context), onBuy) { notice = true }

        SectionTitle("تمرین")
        Group {
            Setting(R.drawable.ic_person_standing, "مربی") {
                Segments("زن", "مرد", first = gender == "female") {
                    gender = if (it) "female" else "male"
                }
            }
            Line()
            ScheduleRows()
        }

        SectionTitle("ظاهر")
        Group {
            LinkRow(R.drawable.ic_monitor, "حالت نمایش", MODES[themeMode(context)]) { pick = Pick.Mode }
            Line()
            LinkRow(R.drawable.ic_sparkles, "رنگ برنامه", themeNames[themeStyle(context)]) {
                pick = Pick.Color
            }
        }

        SectionTitle("درباره")
        Group {
            ContactRow(COMMUNITY, "خبرها و به‌روزرسانی‌ها") { contact = COMMUNITY }
            Line()
            ContactRow(DEVELOPER, "ارتباط با سازنده") { contact = DEVELOPER }
            Line()
            LinkRow(R.drawable.ic_shield, "حریم خصوصی", "اطلاعات شما کجا نگه داشته می‌شود") {
                privacy = true
            }
        }

        // در نسخه‌ی debug، لمس شماره‌ی نسخه صفحه‌ی بازبینی را باز می‌کند
        Text(
            "نسخه‌ی " + faDigits(info.versionName.orEmpty()),
            color = TextSub.copy(alpha = 0.6f),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.align(Alignment.CenterHorizontally)
                .clickable(enabled = debug, onClick = onReview).padding(12.dp)
        )
    }

    when (pick) {
        Pick.Mode -> ChoiceDialog("حالت نمایش", MODES, themeMode(context),
            onClose = { pick = null }) { setThemeMode(context, it) }
        Pick.Color -> ColorDialog { pick = null }
        null -> Unit
    }

    contact?.let { ContactDialog(it) { contact = null } }

    if (privacy) ModalBottomSheet(onDismissRequest = { privacy = false }, containerColor = CardColor) {
        Column(
            Modifier.verticalScroll(rememberScrollState())
                .padding(start = 24.dp, end = 24.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("حریم خصوصی", style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold)
            PRIVACY.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
        }
    }

    if (notice) AlertDialog(
        onDismissRequest = { notice = false },
        confirmButton = { TextButton(onClick = { notice = false }) { Text("باشه") } },
        text = { Text("پرداخت هنوز فعال نشده است.") }
    )
}

@Composable
private fun SubscriptionCard(sub: Subscription?, onBuy: () -> Unit, onRestore: () -> Unit) {
    Group {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("دوره‌ی شما", color = TextSub, style = MaterialTheme.typography.labelLarge)
            Text(sub?.plan ?: "رایگان", style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold)
            if (sub == null) {
                Text("برای حرکات بیشتر و تجربه‌ی بهتر، حساب خود را ارتقا دهید.", color = TextSub)
            } else {
                val days = (sub.end - System.currentTimeMillis() + DAY_MS - 1) / DAY_MS
                InfoRow("باقی‌مانده", faDigits(days.toString()) + " روز")
                InfoRow("تاریخ شروع", persianDate(sub.start))
                InfoRow("تاریخ پایان", persianDate(sub.end))
            }
            BuyButton(if (sub == null) "ارتقای حساب" else "تمدید اشتراک", onClick = onBuy)
            TextButton(onClick = onRestore, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text("بازیابی خرید", color = TextSub)
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) = Row(Modifier.fillMaxWidth()) {
    Text(label, Modifier.weight(1f), color = TextSub)
    Text(value, fontWeight = FontWeight.Medium)
}

@Composable
private fun ChoiceDialog(
    title: String, options: List<String>, selected: Int, onClose: () -> Unit, onSelect: (Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(title) },
        text = {
            Column {
                options.forEachIndexed { i, label ->
                    Row(
                        Modifier.fillMaxWidth()
                            .selectable(i == selected, role = Role.RadioButton) { onSelect(i); onClose() }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = i == selected, onClick = null)
                        Text(label, Modifier.padding(horizontal = 12.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("انصراف") } }
    )
}

@Composable
private fun ColorDialog(onClose: () -> Unit) {
    val context = LocalContext.current
    val chosen = themeStyle(context)
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text("رنگ برنامه") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                themeNames.indices.chunked(3).forEach { row ->
                    Row(Modifier.fillMaxWidth()) {
                        row.forEach { i ->
                            Column(
                                Modifier.weight(1f).selectable(chosen == i, role = Role.RadioButton) {
                                    setThemeStyle(context, i)
                                },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    Modifier.size(48.dp)
                                        .border(2.dp, if (chosen == i) TextMain else Color.Transparent, CircleShape)
                                        .padding(5.dp)
                                        .background(themeSwatch(i), CircleShape)
                                )
                                Text(themeNames[i], style = MaterialTheme.typography.labelMedium,
                                    color = if (chosen == i) TextMain else TextSub, maxLines = 1)
                            }
                        }
                        repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("تأیید") } }
    )
}

@Composable
private fun SectionTitle(text: String) = Text(
    text, Modifier.padding(top = 10.dp), color = Mint,
    fontSize = 18.sp, fontWeight = FontWeight.Bold
)

@Composable
private fun Group(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CardColor),
    content = content
)

@Composable
private fun Line() = HorizontalDivider(
    Modifier.padding(horizontal = 16.dp), color = Overlay.copy(alpha = 0.08f)
)

@Composable
private fun RowIcon(icon: Int) =
    Icon(painterResource(icon), null, Modifier.size(22.dp), tint = Mint)

@Composable
private fun Setting(icon: Int, title: String, sub: String? = null, control: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        RowIcon(icon)
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(title)
            if (sub != null) Text(sub, color = TextSub, style = MaterialTheme.typography.bodySmall)
        }
        control()
    }
}

@Composable
private fun LinkRow(icon: Int, title: String, sub: String? = null, onClick: () -> Unit) {
    Box(Modifier.clickable(onClick = onClick)) {
        Setting(icon, title, sub) {
            Icon(painterResource(R.drawable.ic_chevron_left), null, Modifier.size(20.dp), tint = TextSub)
        }
    }
}


@Composable
private fun ContactRow(contact: Contact, sub: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // بدون رنگ‌آمیزی تا آیکون رنگی شما همان‌طور دیده شود
        Icon(
            painterResource(contact.icon), null,
            Modifier
                .absoluteOffset(x = if (contact === DEVELOPER) 10.dp else 0.dp, y = 0.dp)
                .size(if (contact === DEVELOPER) 44.dp else 22.dp),
            tint = if (contact === DEVELOPER) Color.Unspecified else Mint
        )
        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(contact.title)
            Text(sub, color = TextSub, style = MaterialTheme.typography.bodySmall)
        }
        Icon(painterResource(R.drawable.ic_chevron_left), null, Modifier.size(20.dp), tint = TextSub)
    }
}

@Composable
private fun ContactDialog(contact: Contact, onClose: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(contact.title) },
        text = {
            Column {
                listOf(
                    Triple("تلگرام", R.drawable.ic_link_telegram, contact.telegram),
                    Triple("اینستاگرام", R.drawable.ic_link_instagram, contact.instagram)
                ).forEach { (name, icon, url) ->
                    Row(
                        Modifier.fillMaxWidth().clickable(enabled = url.isNotEmpty()) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                            onClose()
                        }.padding(vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(painterResource(icon), null, Modifier.size(26.dp), tint = Color.Unspecified)
                        Text(name, Modifier.weight(1f).padding(horizontal = 12.dp),
                            color = if (url.isEmpty()) TextSub else TextMain)
                        if (url.isEmpty()) Text("به‌زودی", color = TextSub,
                            style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("بستن") } }
    )
}

@Composable
private fun Segments(a: String, b: String, first: Boolean, onSelect: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(50)
    Row(Modifier.background(Overlay.copy(alpha = 0.08f), shape).padding(3.dp)) {
        listOf(a to true, b to false).forEach { (label, value) ->
            val selected = first == value
            Box(
                Modifier.clip(shape)
                    .then(if (selected) Modifier.background(ButtonGradient) else Modifier)
                    .selectable(selected = selected, role = Role.RadioButton) { onSelect(value) }
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            ) {
                Text(label, color = if (selected) OnButton else TextSub,
                    style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
