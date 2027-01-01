package app.faracode.lordosisfix

import android.content.Context

// عنوان و متن اعلان یادآور
val reminderMessages = listOf(
    "کمرت منتظرته! 👋" to "وقتشه چند دقیقه بهش رسیدگی کنی. تمرین امروز آماده‌ست.",
    "خب، بریم سراغ تمرین؟ 😄" to "تشک رو پهن کن، شروع کردن از چیزی که فکر می‌کنی آسون‌تره!",
    "قرار امروز یادته؟ 🗓️" to "چند دقیقه تمرین داریم که نباید از دستش بدیم.",
    "بازم زیاد نشستی؟ 🪑" to "وقت یه استراحت حرکتی و چند تا تمرین خوبه.",
    "همه‌چی آماده‌ست! ✨" to "فقط کافیه لباس راحت بپوشی و شروع کنی.",
    "امروز هم یه قدم جلوتر بریم! 🌱" to "حتی یه جلسه کوتاه هم ارزش خودش رو داره.",
    "وقتش رسیده از جات بلند شی! 🚀" to "تمرین امروز منتظرته؛ بیا شروع کنیم.",
    "چند دقیقه تمرین کنیم؟ 🛋️" to "بعدش با خیال راحت به استراحتت برس!",
    "چند دقیقه برای خودت کنار بذار. 💚" to "بدنت به همین توجه‌های کوچیک نیاز داره.",
    "آماده‌ای؟ 💪" to "تمرین امروز از راه رسیده؛ بزن بریم!"
)

// یک پیام تصادفی، متفاوت از دفعه‌ی قبل
fun nextReminderMessage(context: Context): Pair<String, String> {
    val prefs = context.getSharedPreferences("tuning", Context.MODE_PRIVATE)
    val last = prefs.getInt("last_message", -1)
    val index = reminderMessages.indices.filter { it != last }.random()
    prefs.edit().putInt("last_message", index).apply()
    return reminderMessages[index]
}