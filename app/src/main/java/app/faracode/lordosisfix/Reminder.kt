package app.faracode.lordosisfix

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.util.Calendar

// سه برنامه‌ی هفتگی؛ ۰ = شنبه ... ۶ = جمعه
val DAY_PLANS = listOf(setOf(0, 2, 4), setOf(1, 3, 5), setOf(2, 4, 6))
fun dayPlanName(plan: Int) = DAY_PLANS[plan].sorted().joinToString(" · ") { DAY_NAMES[it] }

private const val ACTION_REMIND = "app.faracode.lordosisfix.REMIND"
private const val CHANNEL_ID = "workout"
private var version by mutableIntStateOf(0) // با هر تغییر، صفحه‌ها تازه می‌شوند

private fun prefs(context: Context): android.content.SharedPreferences {
    version
    return context.getSharedPreferences("schedule", Context.MODE_PRIVATE)
}

fun dayPlan(context: Context) = prefs(context).getInt("plan", 0)
fun reminderOn(context: Context) = prefs(context).getBoolean("on", true)
fun reminderHour(context: Context) = prefs(context).getInt("hour", 18)
fun reminderMinute(context: Context) = prefs(context).getInt("minute", 0)

fun setDayPlan(context: Context, plan: Int) = change(context) { putInt("plan", plan) }
fun setReminderOn(context: Context, on: Boolean) = change(context) { putBoolean("on", on) }
fun setReminderTime(context: Context, hour: Int, minute: Int) =
    change(context) { putInt("hour", hour).putInt("minute", minute).putBoolean("on", true) }

private fun change(context: Context, edit: android.content.SharedPreferences.Editor.() -> Unit) {
    prefs(context).edit().apply(edit).apply()
    version++
    scheduleReminder(context)
}

// فقط نزدیک‌ترین یادآور تنظیم می‌شود؛ گیرنده بعد از هر بار، بعدی را می‌گذارد
fun scheduleReminder(context: Context) {
    val alarms = context.getSystemService(AlarmManager::class.java)
    val intent = PendingIntent.getBroadcast(
        context, 0,
        Intent(context, ReminderReceiver::class.java).setAction(ACTION_REMIND),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    alarms.cancel(intent)
    if (!reminderOn(context)) return

    val days = DAY_PLANS[dayPlan(context)]
    val now = System.currentTimeMillis()
    val next = (0..7).map { offset ->
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, offset)
            set(Calendar.HOUR_OF_DAY, reminderHour(context))
            set(Calendar.MINUTE, reminderMinute(context))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }.first { it.timeInMillis > now && it.get(Calendar.DAY_OF_WEEK) % 7 in days }
    // زمان تقریبی است تا به مجوز «آلارم دقیق» نیاز نباشد
    alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, intent)
}

fun needsNotificationPermission(context: Context) = Build.VERSION.SDK_INT >= 33 &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED

private fun showReminder(context: Context) {
    val manager = NotificationManagerCompat.from(context)
    if (needsNotificationPermission(context) || !manager.areNotificationsEnabled()) return
    if (Build.VERSION.SDK_INT >= 26) {
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "یادآور تمرین", NotificationManager.IMPORTANCE_DEFAULT)
        )
    }
    val open = PendingIntent.getActivity(
        context, 0, Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val (title, text) = nextReminderMessage(context)
    val notification = NotificationCompat.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_bell)
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setContentIntent(open)
        .setAutoCancel(true)
        .build()
    try {
        manager.notify(1, notification)
    } catch (_: SecurityException) {
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_REMIND && reminderOn(context) && !trainedToday(context)) {
            showReminder(context)
        }
        // بعد از روشن شدن گوشی، آپدیت برنامه یا تغییر ساعت هم دوباره تنظیم می‌شود
        scheduleReminder(context)
    }
}