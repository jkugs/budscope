/** Scores TapDetector on the counted recordings: java -jar score.jar ../evidence [v]. labels.txt holds file, gesture and time (s). */

import local.budscope.TapDetector
import java.io.File
class Hit(val t: Double, val s: String, val a: String = "")
fun run(f: String): List<Hit> {
    val out = ArrayList<Hit>(); var now = 0.0; lateinit var d: TapDetector
    d = TapDetector { l, n, t -> out.add(Hit(t, (if (l) "L" else "R") + n)) }
    for (l in listOf(true, false)) System.getProperty(if (l) "left" else "right")?.split(",")?.map { it.toInt() }?.let { d.tune(l, local.budscope.Tune(it[0], it[1], it[2])) }
    d.onSkip = { l, n, t -> out.add(Hit(t, "skip " + (if (l) "L" else "R") + n + " %.0f/%.0f ".format(d.before, d.after) + d.reason)) }
    File(f).forEachLine { l -> if ("DATA bb6c" in l) { val p = l.trim().split(Regex(" +")); val (h, m, s) = p[1].split(":").map { it.toDouble() }
        now = h * 3600 + m * 60 + s; d.packet(p.last().chunked(2).map { it.toInt(16).toByte() }.toByteArray(), now) } }
    return out
}
fun main(a: Array<String>) {
    val dir = a[0]; val loud = a.size > 1
    val rows = File("$dir/labels.txt").readLines().map { it.split(" ") }
    val score = LinkedHashMap<String, IntArray>()
    for ((file, r) in rows.groupBy { it[0] }) {
        val hits = run("$dir/$file.txt")
        for (x in r) { val t = x[2].toDouble(); val got = hits.filter { it.t in t - 1.0..t + 2.4 }
            val acts = got.filter { !it.s.startsWith("skip") }.map { it.s }
            val ok = if (x[1].endsWith("1")) acts.isEmpty() else acts == listOf(x[1])
            val sc = score.getOrPut((if (file[0] == 'l') file.takeLast(1) else if (file[0] == 't') "3" else "4") + x[1]) { IntArray(3) }; sc[1]++; if (ok) sc[0]++ else if (acts.isNotEmpty()) sc[2]++
            if (a.size > 2 && ok) got.forEach { println("OK $file ${it.s} ${it.a}") }
            if (loud && !ok) println("$file ${x[1]} %02d:%04.1f got ".format((t / 60).toInt() % 60, t % 60) + got.joinToString { it.s }) }
    }
    val neg = listOf("adjusting-4" to (0.0 to 1e9), "adjusting-2" to (51 * 60 + 5.0 to 51 * 60 + 52.0), "adjusting-1" to (47 * 60 + 35.0 to 1e9), "labelled-2" to (36 * 60 + 48.0 to 1e9), "labelled-1" to (13 * 60 + 13.0 to 1e9))
    val n = neg.map { (f, w) -> val b = run("$dir/$f.txt").filter { !it.s.startsWith("skip") && it.t % 3600 >= w.first && it.t % 3600 <= w.second }; if (loud) b.forEach { println("FALSE $f %02d:%04.1f ${it.s} ${it.a}".format((it.t / 60).toInt() % 60, it.t % 60)) }; b.size }
    val good = score.filterKeys { !it.endsWith("1") }.values.sumOf { it[0] }
    println("%2d/98 good | ".format(good) + score.entries.joinToString(" ") { "${it.key}:${it.value[0]}/${it.value[1]}" } + " | wrong acts ${score.values.sumOf { it[2] }} | false adjusting $n")
}
