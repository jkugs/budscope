package local.budscope

import android.app.Activity
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.view.*
import android.widget.*

/** Lets the user adjust how each bud recognizes a tap, and shows how the last one was read. */
class Tuning : Activity() {
    private val ink = 0xffe7edf5.toInt()
    private val dim = 0xff8fa3b8.toInt()
    private val mint = 0xff7fe0cf.toInt()
    private val card = 0xff1a2738.toInt()
    private val ui = Handler(Looper.getMainLooper())
    private var onLeft = true
    private var pause = true
    private lateinit var tabs: List<TextView>
    private lateinit var reading: TextView
    private lateinit var result: TextView
    private lateinit var reset: TextView
    private lateinit var bars: List<SeekBar>
    private lateinit var values: List<TextView>

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun round(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun text(s: String, size: Float, color: Int) = TextView(this).apply { text = s; textSize = size; setTextColor(color) }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.statusBarColor = 0xff0d1722.toInt()
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(56), dp(24), dp(40)) }
        fun add(v: View, top: Int, to: LinearLayout = box) = to.addView(v, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) })
        fun panel() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = round(card, 16); setPadding(dp(16), dp(14), dp(16), dp(14)) }
        add(text("‹  Tuning", 24f, ink).apply {
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL); setPadding(0, dp(8), 0, dp(8))
            contentDescription = "Back from Tuning"; setOnClickListener { finish() }
        }, 0)

        val pick = LinearLayout(this).apply { background = round(card, 16); setPadding(dp(4), dp(4), dp(4), dp(4)) }
        tabs = listOf("Left bud", "Right bud").mapIndexed { i, name -> text(name, 15f, dim).apply {
            gravity = Gravity.CENTER
            setOnClickListener { onLeft = i == 0; show() }
            pick.addView(this, LinearLayout.LayoutParams(0, dp(44), 1f))
        } }
        add(pick, 12)

        val tap = panel()
        add(text("Last tap", 14f, dim), 0, tap)
        reading = text("", 18f, ink); add(reading, 4, tap)
        result = text("", 14f, dim).apply { minLines = 2 }; add(result, 4, tap)
        add(tap, 12)

        val sliders = panel()
        val shown = ArrayList<TextView>()
        fun slider(name: String, low: String, high: String, most: Int, top: Int): SeekBar {
            val head = LinearLayout(this)
            head.addView(text(name, 15f, ink), LinearLayout.LayoutParams(0, -2, 1f))
            head.addView(text("", 14f, mint).also { shown.add(it) })
            add(head, top, sliders)
            val bar = SeekBar(this).apply {
                min = -most; max = most; contentDescription = name
                thumbTintList = ColorStateList.valueOf(mint)
                // The middle is the usual setting, so neither side is "filled".
                progressTintList = ColorStateList.valueOf(dim); progressBackgroundTintList = ColorStateList.valueOf(dim)
                setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                    override fun onProgressChanged(b: SeekBar, n: Int, user: Boolean) { label(); if (user && !held) save() }
                    override fun onStartTrackingTouch(b: SeekBar) { held = true }
                    override fun onStopTrackingTouch(b: SeekBar) { held = false; save() }
                })
            }
            add(bar, 8, sliders)
            val ends = LinearLayout(this)
            ends.addView(text(low, 12f, dim), LinearLayout.LayoutParams(0, -2, 1f)); ends.addView(text(high, 12f, dim))
            add(ends, 2, sliders)
            return bar
        }
        bars = listOf(slider("Sensitivity", "Firmer taps", "Lighter taps", Tune.SENSE, 0),
            slider("Direction, side to side", "−", "+", Tune.TURN, 22), slider("Direction, up and down", "−", "+", Tune.TURN, 22))
        values = shown
        add(sliders, 12)

        add(Switch(this).apply {
            text = "Pause actions while tuning"; textSize = 15f; setTextColor(ink); isChecked = pause
            background = round(card, 16); setPadding(dp(16), dp(12), dp(12), dp(12))
            setOnCheckedChangeListener { _, on -> pause = on; TapService.paused = on }
        }, 12)
        reset = text("", 15f, ink).apply {
            gravity = Gravity.CENTER; background = round(card, 16); setPadding(0, dp(14), 0, dp(14))
            setOnClickListener { change(Tune()); show() }
        }
        add(reset, 12)
        setContentView(ScrollView(this).apply { setBackgroundColor(0xff0d1722.toInt()); isFillViewport = true; addView(box)
            // Keep the end of the page clear of Android's own buttons.
            setOnApplyWindowInsetsListener { _, i ->
                box.setPadding(box.paddingLeft, box.paddingTop, box.paddingRight, i.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom + dp(24)); i
            }
        })
        show()
    }
    private var held = false
    private var loading = false

    private fun current() = Tune(bars[0].progress, bars[1].progress, bars[2].progress)
    private fun save() { if (!loading) change(current()) }
    private fun change(t: Tune) {
        if (t == Controls.tune(this, onLeft)) return
        Controls.setTune(this, onLeft, t)
        TapService.retune?.invoke(onLeft)
        label()
    }
    private fun label() {
        if (!::values.isInitialized) return
        val t = current()
        fun signed(n: Int, unit: String) = if (n == 0) "Usual" else (if (n > 0) "+" else "−") + kotlin.math.abs(n) + unit
        values[0].text = signed(t.sense, "")
        values[1].text = signed(t.side * Tune.DEGREES, "°")
        values[2].text = signed(t.up * Tune.DEGREES, "°")
        reset.alpha = if (t == Tune()) 0.4f else 1f
    }
    /** Fills the screen for the chosen bud. */
    private fun show() {
        tabs.forEachIndexed { i, v ->
            val on = onLeft == (i == 0)
            v.isSelected = on; v.setTextColor(if (on) mint else dim); v.background = round(if (on) 0xff1d3f42.toInt() else 0, 12)
        }
        loading = true
        val t = Controls.tune(this, onLeft)
        listOf(t.sense, t.side, t.up).forEachIndexed { i, n -> bars[i].progress = n }
        loading = false
        reset.text = "Reset ${if (onLeft) "left" else "right"} bud"
        label(); tapped()
    }
    private fun tapped() {
        val p = TapService.lastPress[if (onLeft) 0 else 1]
        reading.text = if (p == null) "Nothing yet" else "Match ${p.match}%   Strength ${p.strength}"
        result.text = when {
            !TapService.running -> "Start tap controls on the main screen first"
            p == null -> "Tap this bud. It shows up a second or two later"
            else -> (if (p.counts) "First tap counted" else "First tap missed") + ", needs ${p.needs}\n" + p.read
        }
        result.setTextColor(if (p != null && TapService.running && p.counts) mint else dim)
    }
    private val tick = object : Runnable { override fun run() { tapped(); ui.postDelayed(this, 300) } }
    override fun onStart() { super.onStart(); TapService.paused = pause; ui.post(tick) }
    override fun onStop() { ui.removeCallbacks(tick); TapService.paused = false; super.onStop() }
}
