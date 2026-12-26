package local.budscope

import android.app.Application
import android.util.Log
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.*

/** Runs before anything else in the app, however it was started. */
class App : Application() {
    override fun onCreate() { super.onCreate(); Saved.open(File(filesDir, "log.txt")) }
}

/** Keeps the log in a file, so it survives the app being closed, updated or the phone restarting. It stays in the app's private storage. */
object Saved {
    private const val DAYS = 7
    private val clock = SimpleDateFormat("yyyy-MM-dd HH:mm:ss.SSS", Locale.US)
    private const val STAMP = 23        // characters
    private var file: File? = null

    fun open(f: File) {
        file = f
        val rows = tidy()
        TapService.events.clear()
        TapService.events.addAll(rows.takeLast(TapService.SHOWN))
    }
    /** Drops lines older than DAYS and returns the rest. */
    fun tidy(now: Long = System.currentTimeMillis()): List<Pair<Long, String>> {
        val f = file ?: return emptyList()
        try {
            if (!f.exists()) return emptyList()
            val all = f.readLines()
            val rows = all.mapNotNull { l ->
                val t = if (l.length > STAMP) clock.parse(l, java.text.ParsePosition(0))?.time else null
                t?.let { it to l.drop(STAMP + 1) }
            }
            val keep = rows.filter { now - it.first < DAYS * 86_400_000L }
            if (keep.size < all.size) {
                val part = File(f.path + ".new")
                part.writeText(keep.joinToString("") { line(it.first, it.second) })
                if (!part.renameTo(f)) part.delete()
            }
            return keep
        } catch (e: IOException) { Log.w("BudTaps", "Couldn't read the saved log", e); return emptyList() }
    }
    fun add(t: Long, s: String) {
        try { file?.appendText(line(t, s)) } catch (e: IOException) { Log.w("BudTaps", "Couldn't save to the log", e) }
    }
    private fun line(t: Long, s: String) = clock.format(Date(t)) + " " + s.replace('\n', ' ') + "\n"
}
