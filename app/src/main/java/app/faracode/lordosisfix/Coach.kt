package app.faracode.lordosisfix

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper

// صدای مربی: فایل‌ها پشت سر هم پخش می‌شوند و هیچ‌وقت روی هم نمی‌افتند
@Suppress("DEPRECATION")
object Coach {
    const val SUCCESS = "sfx/success" // صدای موفقیت، مشترک بین زن و مرد
    private val queue = ArrayDeque<String>()
    private var player: MediaPlayer? = null
    private val handler = Handler(Looper.getMainLooper())
    private var audio: AudioManager? = null
    private val focus = AudioManager.OnAudioFocusChangeListener { }
    // با کمی تأخیر، تا صدای موسیقی بین دو شماره بالا و پایین نشود
    private val release = Runnable { audio?.abandonAudioFocus(focus) }

    val busy get() = player != null

    // صدای قبلی قطع و این‌ها جایگزین می‌شوند
    fun say(context: Context, gender: String, vararg names: String) {
        silence()
        handler.removeCallbacks(release)
        val app = context.applicationContext
        audio = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        // موسیقی کاربر هنگام حرف زدن مربی کم می‌شود
        audio?.requestAudioFocus(focus, AudioManager.STREAM_MUSIC,
            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
        queue.addAll(names)
        playNext(app, gender)
    }

    fun stop() {
        silence()
        handler.removeCallbacks(release)
        release.run()
    }

    private fun silence() {
        queue.clear()
        player?.release()
        player = null
    }

    private fun playNext(context: Context, gender: String) {
        player?.release()
        player = null
        val name = queue.removeFirstOrNull()
        if (name == null) {
            handler.postDelayed(release, 3500)
            return
        }
        val next = MediaPlayer()
        try {
            next.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            val path = if (name == SUCCESS) name else "voice/$gender/$name"
            context.assets.openFd("$path.ogg").use {
                next.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            next.setOnCompletionListener { playNext(context, gender) }
            next.prepare()
            next.start()
            player = next
        } catch (e: Exception) { // فایل خراب یا گم‌شده تمرین را متوقف نکند
            next.release()
            playNext(context, gender)
        }
    }
}