package local.budscope

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlin.math.tan

/** The user's changes to one bud. All zero is the usual setting. */
data class Tune(val sense: Int = 0, val side: Int = 0, val up: Int = 0, val later: Int = 0) {
    companion object {
        const val SENSE = 10      // slider steps each way for the first tap and later ones. The furthest halves or doubles the push needed
        const val TURN = 8
        const val DEGREES = 5     // per step of direction
    }
}
/** The first push of a tap. match: how closely it followed the direction looked for, in percent. */
class Press(val t: Double, val match: Int, val strength: Int, val needs: Int, val counts: Boolean) { var read = "" }

/** How one bud judges taps before the sliders move anything. The default is the same for both buds and has no extra rules. */
data class Feel(
    val least: Double = 24.0,       // smallest first push (mg)
    val share: Double = 0.25,       // smallest later push, as a share of the group's strongest
    val usual: Int = 11,            // readings that make up the resting level
    val spring: Boolean = false,    // a weaker, sooner third push is the bud springing back
    val wobble: Boolean = false,    // an extra bump or two is fine if the bud was still before and after
    val long: Boolean = false,      // two pushes with long movement were three
    val slow: Boolean = false,      // long pushes are fingers settling
) {
    /** What the sliders make of these. */
    fun least(t: Tune) = least * 2.0.pow(-t.sense.toDouble() / Tune.SENSE)
    fun share(t: Tune) = share * 2.0.pow(-t.later.toDouble() / Tune.SENSE)
    companion object {
        // Fitted to one person's older recordings, and used until Dec 25, 2026.
        val OLD_LEFT = Feel(24.0, 0.25, 11, spring = true, wobble = true, long = true)
        val OLD_RIGHT = Feel(36.0, 0.45, 9, slow = true)
    }
}
/**
 * Counts taps in the 1732bb6c accelerometer stream. Tuned on counted recordings, see FINDINGS.md.
 * A tap pushes the bud sharply in one direction, then it springs back. Only the push counts, and the
 * BLIND samples after it are ignored. Taps up to GAP seconds apart form a group, and the group must be
 * at least GROUP_RATIO times stronger than the other bud's movement.
 * Both buds must be streaming. A silent bud blocks detection instead of guessing.
 */
class TapDetector(private val onTaps: (left: Boolean, count: Int, tapTime: Double) -> Unit) {
    /** push is negative unless the bud jumped there. away is the same without that rule. */
    private class Jolt(val index: Long, val size: Double, val push: Double, val away: Double)
    /** held: readings the push stayed above half its strength. */
    private class Bump(val index: Long, val t: Double, val size: Double, val other: Double, val held: Int, val push: Double)
    /** into: which way a tap pushes this bud. It differs because the sensors sit differently in each bud. */
    private class Bud(val usualInto: DoubleArray, across: DoubleArray) {
        var feel = Feel()
        var share = feel.share
        val usual get() = feel.usual
        var into = usualInto
        var least = feel.least
        private val length = sqrt(usualInto.sumOf { it * it })
        // Two directions at right angles to the usual one, to turn it towards.
        private val side = (0..2).sumOf { across[it] * usualInto[it] / length / length }.let { d -> DoubleArray(3) { across[it] - d * usualInto[it] } }
            .let { v -> val n = sqrt(v.sumOf { it * it }); DoubleArray(3) { v[it] / n } }
        private val up = DoubleArray(3) { (usualInto[(it + 1) % 3] * side[(it + 2) % 3] - usualInto[(it + 2) % 3] * side[(it + 1) % 3]) / length }
        fun tune(t: Tune, f: Feel) {
            feel = f
            least = f.least(t)
            share = f.share(t)
            into = if (t.side == 0 && t.up == 0) usualInto else {
                val a = tan(t.side * Tune.DEGREES * PI / 180); val b = tan(t.up * Tune.DEGREES * PI / 180)
                val v = DoubleArray(3) { usualInto[it] / length + a * side[it] + b * up[it] }
                val n = sqrt(v.sumOf { it * it }) / length
                DoubleArray(3) { v[it] / n }
            }
            along.clear()           // these were measured in the old direction
            fired = max(fired, count) // don't act on earlier taps because the rules changed
        }
        val recent = ArrayDeque<DoubleArray>()  // like along, but whole readings
        var onset = -1L                         // a burst of movement began here, waiting for its next reading
        var calm = 0                            // readings since the last strong movement
        var first: Press? = null
        val along = ArrayDeque<Double>()        // recent readings in the direction a tap pushes
        var last: DoubleArray? = null
        var count = 0L                          // samples since the last restart
        var arrived = -1e9
        val offsets = ArrayDeque<Double>()      // arrival minus sample clock. The smallest is the steadiest
        val jolts = ArrayList<Jolt>()
        var fired = -1L
        var fussed = -1e9                       // when it was last being moved about
        var base = 0.0                          // smallest offset, kept because time() is called a lot
        fun time(i: Long) = base + i * PERIOD
        fun restart() { along.clear(); recent.clear(); onset = -1; calm = 0; first = null; last = null; count = 0; offsets.clear(); jolts.clear(); fired = -1 }
    }
    private val left = Bud(doubleArrayOf(0.16, -0.97, -0.17), doubleArrayOf(1.0, 0.0, 0.0))
    private val right = Bud(doubleArrayOf(1.0, 0.0, 0.05), doubleArrayOf(0.0, 1.0, 0.0))

    fun tune(isLeft: Boolean, t: Tune, f: Feel = Feel()) = (if (isLeft) left else right).tune(t, f)
    /** Called with the first push of every burst, counted or not. Only used to show it. */
    var onPress: ((left: Boolean, press: Press) -> Unit)? = null

    /** arrival is in seconds on any steady clock. */
    fun packet(data: ByteArray, arrival: Double) {
        if (data.isEmpty() || data.size % RECORD != 0) return
        for ((id, bud) in listOf(1 to left, 9 to right)) {
            val rows = (data.indices step RECORD).filter { data[it].toInt() == id }
            if (rows.isEmpty()) continue
            if (arrival - bud.arrived > RESTART) bud.restart()
            bud.arrived = arrival
            val start = bud.count
            val had = bud.jolts.size
            bud.count += rows.size
            bud.offsets.addLast(arrival - bud.count * PERIOD)
            if (bud.offsets.size > CLOCK) bud.offsets.removeFirst()
            bud.base = bud.offsets.min()
            rows.forEachIndexed { i, p ->
                fun axis(o: Int) = ((data[p + o].toInt() shl 8) or (data[p + o + 1].toInt() and 255)).toDouble()
                val v = doubleArrayOf(axis(3), axis(5), axis(7))
                val now = (0..2).sumOf { v[it] * bud.into[it] }
                val middle = if (bud.along.size < bud.usual) now else bud.along.sorted()[bud.usual / 2]
                val away = now - middle
                var push = away
                // A tap jumps there within two readings. Anything slower is the head or a hand moving.
                if (bud.along.size < 2 || !(now - bud.along.last() > 0.5 * push || now - bud.along[bud.along.size - 2] > 0.6 * push)) push = -abs(push)
                bud.along.addLast(now); if (bud.along.size > bud.usual) bud.along.removeFirst()
                bud.last?.let { b -> bud.jolts.add(Jolt(start + i + 1, sqrt((0..2).sumOf { (v[it] - b[it]) * (v[it] - b[it]) }), push, away)) }
                watch(bud, v, push)
                bud.last = v
            }
            val fresh = bud.jolts.drop(had)
            if (fresh.isNotEmpty() && sqrt(fresh.sumOf { it.size * it.size } / fresh.size) >= WORN) lastMotion = arrival
            if (bud.jolts.size > KEEP) bud.jolts.subList(0, bud.jolts.size - KEEP).clear()
        }
        if (left.jolts.isEmpty() || right.jolts.isEmpty()) return
        val ready = minOf(left.time(left.count), right.time(right.count)) - NEAR
        judge(left, right, ready)
        judge(right, left, ready)
    }

    /** Finds the first push of a burst whichever way it went, so a missed one can be shown too. */
    private fun watch(bud: Bud, v: DoubleArray, push: Double) {
        val jolt = bud.jolts.lastOrNull() ?: return
        val rest = bud.recent
        if (rest.size >= bud.usual) {
            val away = DoubleArray(3) { a -> v[a] - rest.map { it[a] }.sorted()[bud.usual / 2] }
            val far = sqrt(away.sumOf { it * it })
            fun seen() = Press(bud.time(jolt.index), (100 * away.indices.sumOf { away[it] * bud.into[it] } / max(far, 1.0)).roundToInt().coerceIn(0, 100),
                away.indices.sumOf { away[it] * bud.into[it] }.roundToInt().coerceAtLeast(0), bud.least.roundToInt(), push >= bud.least)
            if (bud.onset >= 0) {
                // A soft press builds up over two readings. Show the stronger one.
                val a = bud.first!!; val b = seen()
                bud.onset = -1
                val best = if (b.counts && !a.counts || b.counts == a.counts && b.strength > a.strength) b else a
                // Weaker movement is mostly a hand arriving or the head turning.
                if (max(jolt.size, bud.jolts[bud.jolts.size - 2].size) >= SHOWN) onPress?.invoke(bud === left, best)
            } else if (jolt.size >= PRESS && bud.calm >= QUIET) { bud.onset = jolt.index; bud.first = seen() }
        }
        bud.calm = if (jolt.size >= PRESS) 0 else bud.calm + 1
        rest.addLast(v); if (rest.size > bud.usual) rest.removeFirst()
    }

    /** When either bud last moved at all. Only for replay: a resting wearer can be still for over 5 minutes, so this can't tell whether a bud is worn. */
    var lastMotion = -1e9
        private set

    /** Called when movement looked like taps but the bud wasn't still around them. */
    var onSkip: ((left: Boolean, count: Int, tapTime: Double) -> Unit)? = null
    var reason = ""
        private set
    var before = 0.0
        private set
    var after = 0.0
        private set

    /** How much a bud moved between two times (root mean square of its jolts, in mg). */
    private fun unrest(bud: Bud, from: Double, to: Double): Double {
        val x = bud.jolts.filter { bud.time(it.index) in from..to }
        return if (x.isEmpty()) 0.0 else sqrt(x.sumOf { it.size * it.size } / x.size)
    }

    /** Readings from the first strong movement to the last, whichever way it went, around the tap at this index. */
    private fun lasted(bud: Bud, at: Long): Int {
        val s = bud.jolts
        val middle = s.indexOfFirst { it.index == at }
        if (middle < 0) return 0
        var from = middle
        var to = middle
        while (true) from = (maxOf(0, from - APART) until from).firstOrNull { s[it].size >= STRONG } ?: break
        while (true) to = (to + 1..minOf(to + APART, s.size - 1)).lastOrNull { s[it].size >= STRONG } ?: break
        return to - from
    }

    private fun judge(bud: Bud, other: Bud, ready: Double) {
        val group = ArrayList<Bump>()
        fun close() {
            val end = group.lastOrNull() ?: return
            // Reaching up can bump the bud before the taps. Real taps are the stronger ones at the end.
            val began = group.first().t
            if (group.size == MOST + 1) {
                val top = group.maxOf { it.size }
                val from = group.indexOfFirst { it.size >= LEAD * top }
                if (from > 0 && group.size - from in 2..MOST) group.subList(0, from).clear()
            }
            if (group.size >= 2 && group.maxOf { it.size } >= FIRM && group.first().index > bud.fired && ready - end.t > GAP + SETTLE && ready - end.t < STALE &&
                group.sumOf { it.size } >= GROUP_RATIO * group.sumOf { it.other }) {
                bud.fired = end.index
                // Someone adjusting a bud keeps moving it. Around a real tap it's nearly still.
                before = unrest(bud, began - 1.08, began - 0.08)
                after = unrest(bud, end.t + AFTER, end.t + GAP + SETTLE)
                val moving = before > CALM_BEFORE || after > CALM_AFTER &&
                    // The head moving takes both buds along. A hand on one bud doesn't.
                    !(before <= HEAD_BEFORE && after <= HEAD_AFTER && unrest(other, end.t + AFTER, end.t + GAP + SETTLE) >= HEAD_SHARE * after)
                // A tap is over in a reading or two. Fingers settling a bud press for longer.
                val slow = bud.feel.slow && group.sumOf { it.held } >= SLOW * group.size
                // A third push that is weaker and comes sooner than the second did is the bud springing back after a double-tap.
                if (bud.feel.spring && group.size == 3) {
                    val (a, b, c) = group
                    if (c.index - b.index <= SOON && c.index - b.index < b.index - a.index && c.push < b.push) group.removeAt(2)
                }
                // A bud can wobble after a push, which adds a bump or two. If it was still before and after, those were taps.
                val wobbly = bud.feel.wobble && group.size in MOST + 1..WOBBLY && before <= STILL && after <= STILL
                reason = when {
                    moving -> "bud was moving"
                    group.size > MOST && !wobbly -> "too many bumps"
                    slow -> "pushed too slowly for taps"
                    group.first().t - bud.fussed < COOL -> "bud was just moving"
                    else -> ""
                }
                if (reason != "") {
                    // Only clear movement starts the wait, so a near miss can be tried again at once.
                    if (before > CALM_BEFORE || after > COOL_AFTER || slow) bud.fussed = end.t
                    onSkip?.invoke(bud === left, group.size, end.t); group.clear(); return
                }
                // A push the wrong way isn't counted, but the bud still moves for longer than in a double-tap.
                val missedOne = bud.feel.long && group.size == 2 && lasted(bud, group.maxBy { it.size }.index) >= LONG
                onTaps(bud === left, if (missedOne) 3 else minOf(group.size, MOST), end.t)
            }
            group.clear()
        }
        val s = bud.jolts
        var next = 0
        var top = 0.0
        for (i in s.indices) {
            val t = bud.time(s[i].index)
            if (t > ready) break
            if (group.isNotEmpty() && t - group.last().t > GAP) close()
            val push = s[i].push
            if (i < next) { top = max(top, abs(push)); continue }
            if (push < (if (group.isEmpty()) bud.least else max(bud.least, bud.share * top))) continue
            var peak = s[i].size
            for (k in i..minOf(i + 4, s.size - 1)) peak = max(peak, s[k].size)
            val nearby = other.jolts.filter { abs(other.time(it.index) - t) <= NEAR }
            val beside = if (nearby.isEmpty()) 1e9 else nearby.maxOf { it.size }
            if (peak < beside) continue
            top = if (group.isEmpty()) push else max(top, push)
            val push6 = s.subList(i, minOf(i + 6, s.size)).map { it.away }
            group.add(Bump(s[i].index, t, peak, beside, push6.count { it >= push6.max() / 2 }, push))
            // A soft press builds up over two readings. The spring back is timed from its peak.
            next = i + BLIND + (if (i + 1 < s.size && s[i + 1].push > push) 1 else 0)
        }
        close()
    }

    companion object {
        const val BLIND = 5           // samples
        const val AFTER = 0.38        // a tap has settled by then
        const val RECORD = 10
        const val PRESS = 40.0        // movement this strong (mg between readings) after QUIET readings without is shown as a tap
        const val QUIET = 8
        const val SHOWN = 60.0
        const val PERIOD = 0.04
        const val CLOCK = 12
        const val KEEP = 200
        const val RESTART = 2.5
        const val NEAR = 0.06
        const val WORN = 3.0          // mg, movement below this counts as still. See lastMotion
        const val FIRM = 90.0         // a group needs one hit this strong (mg between readings)
        const val GAP = 0.46          // counted taps so far: up to 0.36
        const val SETTLE = 0.1
        const val STALE = 4.0
        const val CALM_BEFORE = 50.0
        const val LEAD = 0.7          // bumps weaker than this share of the strongest, before the taps, are the hand arriving
        const val COOL_AFTER = 60.0   // a near miss doesn't start the wait, only clear movement
        const val CALM_AFTER = 50.0
        const val MOST = 3            // more bumps than this is handling, not tapping
        const val WOBBLY = 5
        const val SOON = 5            // readings
        const val STRONG = 75.0       // mg between readings
        const val APART = 7           // readings between strong movements of one gesture
        const val LONG = 12           // readings. None of 50 counted left doubles lasted this long, most triples did
        const val STILL = 25.0
        const val SLOW = 3            // readings per push, on average
        const val COOL = 5.0          // seconds a bud is ignored after being moved about
        const val HEAD_BEFORE = 25.0
        const val HEAD_AFTER = 60.0
        const val HEAD_SHARE = 0.7    // how much the other bud must move too
        const val GROUP_RATIO = 3.0
    }
}
