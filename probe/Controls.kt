package local.budscope

import android.content.Context
import android.media.AudioManager
import android.view.KeyEvent

/** What each gesture does. The user picks these in the app and they are kept on the phone. */
enum class Action(val label: String, val key: Int = 0, val volume: Int = 0) {
    NOTHING("Off"),
    VOLUME_DOWN("Volume down", volume = AudioManager.ADJUST_LOWER),
    VOLUME_UP("Volume up", volume = AudioManager.ADJUST_RAISE),
    PREVIOUS("Previous", key = KeyEvent.KEYCODE_MEDIA_PREVIOUS),
    NEXT("Next", key = KeyEvent.KEYCODE_MEDIA_NEXT),
    PLAY_PAUSE("Play/pause", key = KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE);

    /** Does it, and says what happened. */
    fun run(audio: AudioManager, step: Int): String {
        if (volume != 0) {
            repeat(step) { audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, volume, AudioManager.FLAG_SHOW_UI) }
            return "${label.lowercase()} to ${audio.getStreamVolume(AudioManager.STREAM_MUSIC)}"
        }
        if (key != 0) for (a in listOf(KeyEvent.ACTION_DOWN, KeyEvent.ACTION_UP)) audio.dispatchMediaKeyEvent(KeyEvent(a, key))
        return label.lowercase()
    }
}

object Controls {
    private fun store(c: Context) = c.getSharedPreferences("controls", Context.MODE_PRIVATE)
    private fun name(left: Boolean, triple: Boolean) = (if (left) "left" else "right") + if (triple) "3" else "2"
    private fun usual(left: Boolean, triple: Boolean) = when {
        triple -> if (left) Action.PREVIOUS else Action.NEXT
        else -> if (left) Action.VOLUME_DOWN else Action.VOLUME_UP
    }
    fun get(c: Context, left: Boolean, triple: Boolean): Action {
        val saved = store(c).getString(name(left, triple), null)
        return Action.entries.firstOrNull { it.name == saved } ?: usual(left, triple)
    }
    /** How far one volume gesture moves the volume: 1 or 2. */
    fun step(c: Context) = store(c).getInt("step", 1).coerceIn(1, 2)
    fun setStep(c: Context, n: Int) = store(c).edit().putInt("step", n).apply()
    /** Whether tap controls start when the buds come out of the case. */
    fun auto(c: Context) = store(c).getBoolean("auto", false)
    fun setAuto(c: Context, on: Boolean) = store(c).edit().putBoolean("auto", on).apply()
    /** Whether a gesture that counts makes a click in the buds. */
    fun sound(c: Context) = store(c).getBoolean("sound", false)
    fun setSound(c: Context, on: Boolean) = store(c).edit().putBoolean("sound", on).apply()
    /** Which saved tuning is in use, 1 to SLOTS. Each starts with everything in the middle. */
    const val SLOTS = 3
    fun slot(c: Context) = store(c).getInt("slot", 1).coerceIn(1, SLOTS)
    fun setSlot(c: Context, n: Int) = store(c).edit().putInt("slot", n).apply()
    private fun tuneName(slot: Int, left: Boolean) = "slot$slot" + if (left) "Left" else "Right"
    /** The tuning in use for one bud. */
    fun tune(c: Context, left: Boolean): Tune {
        val n = store(c).getString(tuneName(slot(c), left), null)?.split(",")?.mapNotNull { it.toIntOrNull() } ?: return Tune()
        if (n.size != 4) return Tune()
        return Tune(n[0].coerceIn(-Tune.SENSE, Tune.SENSE), n[1].coerceIn(-Tune.TURN, Tune.TURN), n[2].coerceIn(-Tune.TURN, Tune.TURN), n[3].coerceIn(-Tune.SENSE, Tune.SENSE))
    }
    /** Saves to the slot in use. */
    fun setTune(c: Context, left: Boolean, t: Tune) = store(c).edit().putString(tuneName(slot(c), left), "${t.sense},${t.side},${t.up},${t.later}").apply()
    fun set(c: Context, left: Boolean, triple: Boolean, a: Action) = store(c).edit().putString(name(left, triple), a.name).apply()
}
