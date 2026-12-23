import local.budscope.TapDetector
import java.io.File

/** Replays a saved Budscope log through the app's detector. */
fun main(args: Array<String>) {
    var first = -1.0
    var now = 0.0
    var still = 0.0
    lateinit var d: TapDetector
    fun clock(t: Double) = "%02d:%04.1f".format((t / 60).toInt() % 60, t % 60)
    fun around() = " still=%.0f/%.0f %s".format(d.before, d.after, clock(now))
    d = TapDetector { left, n, t -> println("${if (left) "LEFT " else "RIGHT"} x$n at %.1fs, known at %.1fs (delay %.1fs)".format(t - first, now - first, now - t) + around()) }.also { d -> for (l in listOf(true, false)) System.getProperty(if (l) "left" else "right")?.split(",")?.map { it.toInt() }?.let { d.tune(l, local.budscope.Tune(it[0], it[1], it[2])) } }
    if (args.size > 1) d.onPress = { left, p -> println("press ${if (left) "LEFT" else "RIGHT"} match ${p.match} strength ${p.strength} needs ${p.needs} counts ${p.counts} " + clock(p.t)) }
    d.onSkip = { left, n, t -> println("skip (${d.reason}) ${if (left) "LEFT" else "RIGHT"} x$n at %.1fs".format(t - first) + around()) }
    File(args[0]).forEachLine { l ->
        if ("DATA bb6c" !in l) return@forEachLine
        val f = l.trim().split(Regex(" +"))
        val (h, m, s) = f[1].split(":").map { it.toDouble() }
        now = h * 3600 + m * 60 + s
        if (first < 0) first = now
        if (d.lastMotion > 0) still = maxOf(still, now - d.lastMotion)
        d.packet(f.last().chunked(2).map { it.toInt(16).toByte() }.toByteArray(), now)
    }
    println("longest time with neither bud moving: %.0fs".format(still))
}
