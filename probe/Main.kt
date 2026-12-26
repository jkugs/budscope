package local.budscope

import android.app.Activity
import android.app.AlertDialog
import android.bluetooth.*
import android.content.Intent
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.*
import android.widget.*
import android.util.Log
import java.util.UUID

/** Scrolls by itself inside the page, and grows no taller than `most` pixels. */
class LogBox(c: android.content.Context, private val most: Int) : ScrollView(c) {
    override fun onMeasure(w: Int, h: Int) = super.onMeasure(w, MeasureSpec.makeMeasureSpec(most, MeasureSpec.AT_MOST))
    override fun dispatchTouchEvent(e: android.view.MotionEvent): Boolean {
        // Without this the page takes the drag. A log that fits needs no scrolling, so the page may have it.
        if (e.actionMasked == android.view.MotionEvent.ACTION_DOWN && (canScrollVertically(1) || canScrollVertically(-1))) parent.requestDisallowInterceptTouchEvent(true)
        return super.dispatchTouchEvent(e)
    }
}

class Main : Activity() {
    private val handler = Handler(Looper.getMainLooper())
    private val serviceId = UUID.fromString("0000fcbc-0000-1000-8000-00805f9b34fb")
    private val cccd = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")
    private val tasks = ArrayDeque<String>()
    private val lines = ArrayDeque<String>()
    private lateinit var console: TextView
    private lateinit var logBox: LogBox
    private var link: BluetoothGatt? = null
    private var samples = 0
    private var gestures = 0
    // ba5e needs the full 27-byte table: 3-byte writes drop the Bluetooth link.
    // Only these exact ba5e values can be written, and only via `am start --es trial NAME`.
    private val trials = mapOf(
        "left40" to "010028",
        "full40" to "1200001300001400001500001600000100280300000900000b0000",
        "buds40" to "0100280300000900280b0000",
        "both40" to "1200001300001400001500001600000100280300000900280b0000",
        "alloff" to "1200001300001400001500001600000100000300000900000b0000")
    private val gestureTrials = mapOf("gestOn" to "880189018a018b01", "gestOff" to "880089008a008b00")
    private var trial: String? = null
    private var solo: Solo? = null
    private var rate: Rate? = null
    private val ink = 0xffe7edf5.toInt()
    private val dim = 0xff8fa3b8.toInt()
    private val mint = 0xff7fe0cf.toInt()
    private val card = 0xff1a2738.toInt()
    private lateinit var status: TextView
    private lateinit var last: TextView
    private lateinit var toggle: Button
    private lateinit var buds: List<TextView>
    private var stopping = false

    private fun report(s: String) {
        Log.i("Budscope",s)
        runOnUiThread {
            lines.addFirst(s)
            if (lines.size > 50) lines.removeLast()
            refresh()
        }
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun round(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun text(s: String, size: Float, color: Int) = TextView(this).apply { text = s; textSize = size; setTextColor(color) }

    private var showLog = false
    private var rawLog: ArrayDeque<Pair<Long, String>>? = null
    private var shown = ""
    private fun showLog() {
        val test = intent.hasExtra("trial")      // test runs started from the computer have their own log
        logBox.visibility = if (showLog || test) android.view.View.VISIBLE else android.view.View.GONE
        if (!showLog && !test) return
        if (shown != "" && logBox.scrollY > 0) return     // hold still while reading further down
        val clock = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US)
        val day = java.text.SimpleDateFormat("MMM d ", java.util.Locale.US)
        val today = day.format(System.currentTimeMillis())
        val all = rawLog?.let { (TapService.events + it).sortedBy { row -> row.first } } ?: TapService.events
        val s = if (test) lines.joinToString("\n\n")
            else all.toList().asReversed().joinToString("\n") { day.format(it.first).let { d -> if (d == today) "" else d } + clock.format(it.first) + "  " + it.second }.ifEmpty { "Nothing logged yet" }
        if (s != shown) { shown = s; console.text = s }
    }

    /** Shows whether tap controls are running. Called on every change and once a second. */
    private fun refresh() {
        val on = TapService.running
        if (!on) stopping = false
        val now = SystemClock.elapsedRealtime()
        val live = TapService.lastBud.map { on && it > 0 && now - it < 5_000 }
        status.text = when {
            stopping -> "Stopping…"
            !on -> if (TapService.status == "Stopped") "Off" else TapService.status
            live.all { it } -> "On, listening for taps"
            live.any { it } -> "On, waiting for the ${if (live[0]) "right" else "left"} bud"
            TapService.status.startsWith("Buds") || TapService.status.startsWith("No motion") || TapService.status.startsWith("Out of range") || TapService.status.startsWith("Bluetooth") -> TapService.status
            else -> "Starting…"
        }
        status.setTextColor(if (on && live.all { it } && !stopping) mint else ink)
        toggle.text = if (on) "Stop" else "Start"
        toggle.isEnabled = !stopping
        toggle.setTextColor(if (on) 0xffe3a9a9.toInt() else mint)
        toggle.background = round(if (on) 0xff33262f.toInt() else 0xff1d3f42.toInt(), 25)
        buds.forEachIndexed { i, v ->
            v.text = (if (i == 0) "Left bud" else "Right bud") + "\n" + if (live[i]) "● Connected" else if (on) "○ Waiting" else "○ Off"
            v.setTextColor(if (live[i]) mint else dim)
        }
        last.text = if (TapService.lastAction.isEmpty()) "No taps yet" else "Last tap: " + TapService.lastAction
        showLog()
    }
    private val tick = object : Runnable { override fun run() { refresh(); ui.postDelayed(this, 1000) } }
    private val ui = Handler(Looper.getMainLooper())
    override fun onStart() {
        super.onStart()
        TapService.raw = rawLog
        ui.post(tick)
    }
    override fun onStop() { ui.removeCallbacks(tick); super.onStop() }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        // Reopening from recent apps repeats the old request. Don't run a computer-started test or start taps again.
        if (intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0) intent = Intent()
        window.statusBarColor = 0xff0d1722.toInt()
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(24), dp(64), dp(24), dp(40)) }
        fun add(v: android.view.View, top: Int, height: Int = -2) = box.addView(v, LinearLayout.LayoutParams(-1, height).apply { topMargin = dp(top) })
        add(text("Budscope", 28f, ink).apply { typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL) }, 0)
        status = text("", 16f, ink); add(status, 4)
        toggle = Button(this).apply {
            textSize = 16f; isAllCaps = false; stateListAnimator = null
            setOnClickListener {
                if (TapService.running) { stopping = true; startService(Intent(this@Main, TapService::class.java).setAction(TapService.STOP)) }
                else { closeLink(); startTaps() }
                refresh()
            }
        }
        add(toggle, 20, dp(50))
        val row = LinearLayout(this)
        buds = List(2) { i -> text("", 15f, dim).apply {
            background = round(card, 16); setPadding(dp(16), dp(12), dp(16), dp(12)); setLineSpacing(0f, 1.2f)
            row.addView(this, LinearLayout.LayoutParams(0, -2, 1f).apply { if (i == 1) leftMargin = dp(12) })
        } }
        add(row, 16)
        val help = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; background = round(card, 16); setPadding(dp(16), dp(14), dp(12), dp(4)) }
        fun line(vararg cells: TextView) = help.addView(LinearLayout(this).apply {
            cells.forEachIndexed { i, v -> addView(v.apply { maxLines = 1 }, LinearLayout.LayoutParams(0, -2, if (i == 0) 0.9f else 1f)) }
        })
        fun gesture(name: String, triple: Boolean) = line(text(name, 14f, dim).apply { setPadding(0, dp(12), 0, dp(12)) }, *listOf(true, false).map { left ->
            text(Controls.get(this, left, triple).label + " ▾", 14f, ink).apply {
                setPadding(0, dp(12), 0, dp(12))
                setOnClickListener {
                    val all = Action.entries
                    AlertDialog.Builder(this@Main).setTitle("${if (left) "Left" else "Right"} ${name.lowercase()}")
                        .setSingleChoiceItems(all.map { it.label }.toTypedArray(), all.indexOf(Controls.get(this@Main, left, triple))) { box, i ->
                            Controls.set(this@Main, left, triple, all[i]); text = all[i].label + " ▾"; box.dismiss()
                        }.setNegativeButton("Cancel", null).show()
                }
            }
        }.toTypedArray())
        line(text("Controls", 14f, ink), text("Left", 14f, dim), text("Right", 14f, dim))
        help.addView(android.view.View(this).apply { setBackgroundColor(0xff2a3a4e.toInt()) }, LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(10); rightMargin = dp(4) })
        gesture("Double-tap", false)
        gesture("Triple-tap", true)
        add(help, 12)
        val step = LinearLayout(this).apply { gravity = android.view.Gravity.CENTER_VERTICAL; background = round(card, 16); setPadding(dp(16), dp(8), dp(8), dp(8)) }
        step.addView(text("Volume step", 14f, ink), LinearLayout.LayoutParams(0, -2, 1f))
        val choices = List(2) { i -> text("${i + 1}", 14f, dim).apply {
            gravity = android.view.Gravity.CENTER; contentDescription = "Volume step ${i + 1}"
            step.addView(this, LinearLayout.LayoutParams(dp(52), dp(40)))
        } }
        fun showStep() = choices.forEachIndexed { i, v ->
            val on = Controls.step(this) == i + 1
            v.isSelected = on; v.setTextColor(if (on) mint else dim); v.background = round(if (on) 0xff1d3f42.toInt() else 0, 12)
        }
        choices.forEachIndexed { i, v -> v.setOnClickListener { Controls.setStep(this, i + 1); showStep() } }
        showStep()
        add(step, 12)
        fun setting(name: String, now: Boolean, f: (Boolean) -> Unit) = add(Switch(this).apply {
            text = name; textSize = 14f; setTextColor(ink); isChecked = now
            background = round(card, 16); setPadding(dp(16), dp(14), dp(12), dp(14))
            setOnCheckedChangeListener { _, on -> f(on) }
        }, 12)
        setting("Tap sound", Controls.sound(this)) { on ->
            Controls.setSound(this, on)
            if (on) Click.play(getSystemService(android.media.AudioManager::class.java), 1)    // so you hear what it's like
        }
        setting("Start when buds come out of the case", Controls.auto(this)) { on ->
            Controls.setAuto(this, on)
            // It can't ask for these later, when the app isn't open.
            val need = listOf(android.Manifest.permission.BLUETOOTH_CONNECT, android.Manifest.permission.POST_NOTIFICATIONS).filter { checkSelfPermission(it) != 0 }
            if (on && need.isNotEmpty()) requestPermissions(need.toTypedArray(), 3)
        }
        val tuning = LinearLayout(this).apply { gravity = android.view.Gravity.CENTER_VERTICAL; background = round(card, 16); setPadding(dp(16), dp(18), dp(20), dp(18)) }
        tuning.addView(text("Tuning", 14f, ink), LinearLayout.LayoutParams(0, -2, 1f)); tuning.addView(text("›", 18f, dim))
        tuning.setOnClickListener { startActivity(Intent(this, Tuning::class.java)) }
        add(tuning, 12)
        last = text("", 14f, dim); add(last, 16)
        val bar = LinearLayout(this).apply { gravity = android.view.Gravity.CENTER_VERTICAL }
        fun option(name: String, f: (Boolean) -> Unit) = Switch(this).apply {
            text = name; textSize = 15f; setTextColor(ink); switchPadding = dp(10)
            setOnCheckedChangeListener { _, on -> f(on); refresh() }
        }
        val rawOption = option("Raw data") { enabled ->
            rawLog = if (enabled && showLog) ArrayDeque() else null
            TapService.raw = rawLog
            shown = ""
            logBox.scrollTo(0, 0)
        }.apply { visibility = android.view.View.INVISIBLE }
        val logOption = option("Log") { enabled ->
            showLog = enabled
            if (!enabled) rawOption.isChecked = false
            rawOption.visibility = if (enabled) android.view.View.VISIBLE else android.view.View.INVISIBLE
            shown = ""
            logBox.scrollTo(0, 0)
        }
        bar.addView(logOption)
        bar.addView(rawOption, LinearLayout.LayoutParams(-2, -2).apply { leftMargin = dp(32) })
        add(bar, 24, dp(48))
        console = text("", 12f, ink).apply {
            typeface = Typeface.MONOSPACE; setTextIsSelectable(true)
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        logBox = LogBox(this, dp(300)).apply { background = round(card, 16); clipToOutline = true; isScrollbarFadingEnabled = false; addView(console) }
        add(logBox, 8)
        if (intent.getBooleanExtra("log", false)) logOption.isChecked = true
        setContentView(ScrollView(this).apply { setBackgroundColor(0xff0d1722.toInt()); isFillViewport = true; addView(box)
            // Keep the end of the page clear of Android's own buttons.
            setOnApplyWindowInsetsListener { _, i ->
                box.setPadding(box.paddingLeft, box.paddingTop, box.paddingRight, i.getInsets(android.view.WindowInsets.Type.navigationBars()).bottom + dp(24)); i
            }
        })
        if(state==null) trial=intent.getStringExtra("trial")?.takeIf{it in trials || it in gestureTrials}
        TapService.onStatus={report(it);runOnUiThread{refresh()}}
        report("Tap controls: "+TapService.status)
        if(state==null && intent.getStringExtra("trial")=="solo") solo=Solo(this){report(it)}.also{it.start()}
        else if(state==null && intent.getStringExtra("trial")=="rate20") rate=Rate(this){report(it)}.also{it.start()}
        else if(trial!=null) connect() else if(state==null && intent.getBooleanExtra("taps",false)) startTaps()
        if(state==null && intent.getBooleanExtra("tuning",false)) startActivity(Intent(this,Tuning::class.java))
    }
    private fun startTaps(){
        val need=listOf(android.Manifest.permission.BLUETOOTH_CONNECT,android.Manifest.permission.POST_NOTIFICATIONS).filter{checkSelfPermission(it)!=0}
        if(android.Manifest.permission.BLUETOOTH_CONNECT in need) return requestPermissions(need.toTypedArray(),2)
        startForegroundService(Intent(this,TapService::class.java))
    }
    override fun onRequestPermissionsResult(code:Int,permissions:Array<out String>,results:IntArray){
        super.onRequestPermissionsResult(code,permissions,results)
        if(code==3)return
        if(code==2){if(results.firstOrNull()==0)startTaps() else report("Bluetooth permission needed");return}
        if(code==1 && results.firstOrNull()==0)connect() else report("Bluetooth permission needed")
    }
    private fun closeLink(){handler.removeCallbacksAndMessages(null);val old=link;link=null;old?.close()}
    override fun onDestroy() {
        if (TapService.raw === rawLog) TapService.raw = null
        solo?.close()
        rate?.close()
        TapService.onStatus = null
        closeLink()
        super.onDestroy()
    }
    private fun connect(){
        closeLink()
        if(checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT)!=0){
            requestPermissions(arrayOf(android.Manifest.permission.BLUETOOTH_CONNECT),1);return
        }
        val d=getSystemService(BluetoothManager::class.java).adapter.bondedDevices.singleOrNull{
            it.name?.trim()?.equals("Ozlo Sleepbuds 2",true)==true
        } ?: return report("Expected one paired Ozlo Sleepbuds 2")
        tasks.clear()
        tasks.addAll(listOf("b6a8","b93c","ba5e","bc66","bd56","+bb6c","+be5a","+c22e","!hello"))
        trial?.let{val c=if(it in gestureTrials)"bd56" else "ba5e";tasks.addAll(listOf("+$c","!$it",c))}
        trial=null
        samples=0;gestures=0
        report("Connecting to Sleepbuds 2")
        link=d.connectGatt(this,false,callback,BluetoothDevice.TRANSPORT_LE,BluetoothDevice.PHY_LE_1M_MASK,handler)
    }
    private fun next(g:BluetoothGatt){
        if(link!==g)return
        val task=tasks.removeFirstOrNull()?:return report("Listening for live packets")
        if(task.startsWith("!")){
            val name=task.drop(1);// hello: the version request the Ozlo app sends after subscribing (xc/h.java initOSPService)
            val target=if(name=="hello")"c22e" else if(name in gestureTrials)"bd56" else "ba5e"
            val value=if(name=="hello")"0000010100" else trials[name]?:gestureTrials.getValue(name)
            val c=g.getService(serviceId)?.getCharacteristic(UUID.fromString("1732$target-048b-11ee-be56-0242ac120002"))?:return report("Unavailable $target")
            report("WRITE $target $value")
            val rc=g.writeCharacteristic(c,value.chunked(2).map{it.toInt(16).toByte()}.toByteArray(),BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
            if(rc!=0)report("Write not queued $rc")
            return
        }
        val id=task.takeLast(4)
        val uuid=UUID.fromString("1732$id-048b-11ee-be56-0242ac120002")
        val c=g.getService(serviceId)?.getCharacteristic(uuid)?:return report("Unavailable $id")
        if(task.startsWith("+")){
            val desc=c.getDescriptor(cccd)?:return report("No CCCD $id")
            if(!g.setCharacteristicNotification(c,true)||g.writeDescriptor(desc,BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)!=0)report("Subscribe failed $id")
        }else if(!g.readCharacteristic(c))report("Read rejected $id")
    }
    private fun hex(bytes:ByteArray)=bytes.joinToString(""){(it.toInt() and 255).toString(16).padStart(2,'0')}
    private fun id(c:BluetoothGattCharacteristic)=c.uuid.toString().substring(4,8)
    private val callback=object:BluetoothGattCallback(){
        override fun onConnectionStateChange(g:BluetoothGatt,status:Int,state:Int){
            if(g!==link)return
            report("Connection status=$status state=$state")
            if(state==2)g.discoverServices() else if(state==0)closeLink()
        }
        override fun onServicesDiscovered(g:BluetoothGatt,status:Int){if(status==0)next(g) else report("Discovery failed $status")}
        override fun onCharacteristicRead(g:BluetoothGatt,c:BluetoothGattCharacteristic,v:ByteArray,status:Int){
            if(g!==link)return
            report("READ ${id(c)} status=$status ${hex(v)}")
            next(g)
        }
        override fun onCharacteristicWrite(g:BluetoothGatt,c:BluetoothGattCharacteristic,status:Int){
            if(g!==link)return
            report("WROTE ${id(c)} status=$status")
            next(g)
        }
        override fun onDescriptorWrite(g:BluetoothGatt,d:BluetoothGattDescriptor,status:Int){
            if(g!==link)return
            report("SUB ${id(d.characteristic)} status=$status")
            if(status!=0) return report("Subscription failed, reconnect")
            next(g)
        }
        override fun onCharacteristicChanged(g:BluetoothGatt,c:BluetoothGattCharacteristic,v:ByteArray){
            if(g!==link)return
            when(id(c)){"bb6c"->samples++;"be5a"->gestures++;"ba5e","bd56","c22e"->{};else->return}
            report("DATA ${id(c)} ${hex(v)}")
        }
    }
}
