package local.budscope

import android.app.*
import android.bluetooth.*
import android.content.*
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.*
import android.util.Log
import android.view.KeyEvent
import java.util.UUID

/** Listens for taps and does what Controls says. Stops by itself only after both buds go in the case: sensors off at once, the rest AWAY later. */
class TapService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private var link: BluetoothGatt? = null
    private val steps = ArrayDeque<String>()
    private var stopping = false
    private var lastData = 0L
    private var restarts = 0
    private var lost = 0L           // when the case went out of reach, or 0
    private var asked = 0L          // when a silent case was last asked for data
    private var docked = 0L         // when both buds went in the case, or 0
    private var sensorsOff = false
    private var why: String? = null // set when it stops by itself
    private lateinit var detector: TapDetector     // made in connect(), once saved settings can be read

    private fun now() = SystemClock.elapsedRealtime() / 1000.0
    private fun newDetector() = TapDetector { left, count, t ->
        val audio = getSystemService(AudioManager::class.java)
        val action = Controls.get(this, left, count == 3)
        val did = if (paused) "${action.label.lowercase()}, paused for tuning" else action.run(audio, Controls.step(this))
        // Sound is an extra: if it fails, the tap must still work.
        if (Controls.sound(this) && action != Action.NOTHING) try { Click.play(audio, count - 1) } catch (e: Exception) { Log.w("BudTaps", "Couldn't click", e) }
        read(left, t, if (count == 3) "Read as a triple-tap" else "Read as a double-tap")
        lastAction = "${if (left) "Left" else "Right"} ×$count: $did"
        // Not in the notification, which only shows how things are now. The app shows the last tap.
        val what = "${if (left) "LEFT" else "RIGHT"} x$count: $did (%.1fs after last tap)".format(now() - t)
        Log.i("BudTaps", what); record(what); onStatus?.invoke(what)
    }.also { d ->
        for (left in listOf(true, false)) { d.tune(left, Controls.tune(this, left)); if (Controls.tune(this, left) != Tune()) logTune(left) }
        d.onPress = { left, p -> p.read = "Working out the gesture…"; lastPress[if (left) 0 else 1] = p
            handler.postDelayed({ if (p.read.startsWith("Working")) p.read = "Not read as a gesture" }, 2_500) }
        d.onSkip = { left, count, t ->
        read(left, t, "Ignored: ${d.reason}")
        // Log only, so last tap keeps showing real taps.
        val what = "${if (left) "LEFT" else "RIGHT"} x$count skipped, ${d.reason} (%.0f before, %.0f after)".format(d.before, d.after)
        Log.i("BudTaps", what); record(what)
    } }

    private fun read(left: Boolean, t: Double, s: String) { lastPress[if (left) 0 else 1]?.let { if (t > it.t - 0.1) it.read = s } }
    private fun logTune(left: Boolean) {
        val t = Controls.tune(this, left)
        val s = "Tuning ${if (left) "left" else "right"} (slot ${Controls.slot(this)}): sensitivity ${t.sense}, later taps ${t.later}, side ${t.side * Tune.DEGREES}°, up ${t.up * Tune.DEGREES}°"
        Log.i("BudTaps", s); record(s)
    }
    private fun say(s: String) {
        Log.i("BudTaps", s)
        record(s)
        status = s
        onStatus?.invoke(s)
        if (!stopping) getSystemService(NotificationManager::class.java).notify(1, note(s))
    }
    private fun note(s: String): Notification {
        val open = PendingIntent.getActivity(this, 0, Intent(this, Main::class.java), PendingIntent.FLAG_IMMUTABLE)
        val stop = PendingIntent.getService(this, 1, Intent(this, TapService::class.java).setAction(STOP), PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, "taps").setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("Bud tap controls").setContentText(s).setContentIntent(open).setOngoing(true).setOnlyAlertOnce(true)
            .addAction(Notification.Action.Builder(null, "Stop", stop).build()).build()
    }

    override fun onBind(i: Intent?): IBinder? = null
    override fun onStartCommand(i: Intent?, flags: Int, id: Int): Int {
        if (i?.action == STOP) { shutDown(); return START_NOT_STICKY }
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(NotificationChannel("taps", "Bud tap controls", NotificationManager.IMPORTANCE_LOW))
        startForeground(1, note("Starting"), ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        if (link == null && !stopping) { Saved.tidy(); running = true; lost = SystemClock.elapsedRealtime(); docked = 0; getSystemService(NotificationManager::class.java).cancel(2); lastBud.fill(0); lastPress.fill(null); lastAction = ""; retune = { left -> detector.tune(left, Controls.tune(this, left)); logTune(left) }; connect(); handler.postDelayed(watch, 10_000) }
        return START_NOT_STICKY
    }

    private fun connect() {
        link?.close()
        detector = newDetector()
        val adapter = getSystemService(BluetoothManager::class.java).adapter
        if (!adapter.isEnabled) {
            link = null
            if (status != "Bluetooth is off") say("Bluetooth is off")
            handler.postDelayed({ if (!stopping && link == null) connect() }, 30_000)
            return
        }
        val d = adapter.bondedDevices.singleOrNull { isOurs(it) }
        if (d == null) { say("Ozlo Sleepbuds 2 isn't paired"); finish(); return }
        // After a while out of reach, let Android wait for the case instead of searching again and again.
        // When it's back, the sensors get switched off if the buds aren't in.
        val wait = lost > 0 && SystemClock.elapsedRealtime() - lost > AWAY
        if (docked == 0L) say(if (wait) "Out of range, waiting for the case" else "Connecting")
        link = d.connectGatt(this, wait, callback, BluetoothDevice.TRANSPORT_LE, BluetoothDevice.PHY_LE_1M_MASK, handler)
    }

    /** The case only talks once c22e and c346 are both subscribed. If it is still silent, ask again. */
    private val watch = object : Runnable {
        override fun run() {
            if (stopping) return
            val time = SystemClock.elapsedRealtime()
            // Turning Bluetooth off can drop a waiting connection without saying so.
            if (link != null && lost > 0 && !getSystemService(BluetoothManager::class.java).adapter.isEnabled) connect()
            if (docked > 0) {
                if (time - docked > AWAY) shutDown("Stopped by itself, buds are in the case") else handler.postDelayed(this, 10_000)
                return
            }
            if (link != null && lost == 0L && steps.isEmpty() && time - lastData > 8_000) {
                // Ask at once, then once a minute, so buds that are put away are mostly left alone.
                if (time - asked > 55_000) {
                    asked = time
                    say("No motion data. Put both buds in and keep the case nearby")
                    steps.addAll(listOf("write:$ON"))
                    next()
                }
            }
            else if (link != null && lost == 0L && steps.isEmpty() && restarts < 3) {
                // One bud sometimes stops sending. Switching both off and on brings it back.
                val clock = SystemClock.elapsedRealtime()
                if (lastBud.any { clock - it > 6_000 }) {
                    restarts++
                    say("${if (clock - lastBud[0] > 6_000) "Left" else "Right"} $RESTARTING")
                    steps.addAll(listOf("write:$OFF", "wait:2500", "write:$ON"))
                    next()
                } else restarts = 0
            }
            else if (link != null && lost == 0L && steps.isEmpty() && status.endsWith(RESTARTING)) {
                // Tried three times, so stop saying it's restarting.
                val left = time - lastBud[0] > 6_000
                if (left || time - lastBud[1] > 6_000) say("Only the ${if (left) "right" else "left"} bud is sending")
            }
            handler.postDelayed(this, 10_000)
        }
    }

    private fun char(id: String) = link?.getService(UUID.fromString("0000fcbc-0000-1000-8000-00805f9b34fb"))
        ?.getCharacteristic(UUID.fromString("1732$id-048b-11ee-be56-0242ac120002"))

    private fun next() {
        val g = link ?: return
        val step = steps.firstOrNull() ?: return
        val (kind, arg) = step.split(":")
        if (step == "write:$ON") {
            if (docked > 0) { steps.removeFirst(); next(); return }
            sensorsOff = false
        }
        // A bud can miss "on" if it comes right after "off".
        if (kind == "wait") { handler.postDelayed({ if (steps.firstOrNull() == step) done(0) }, arg.toLong()); return }
        val ok = if (kind == "sub") {
            val c = char(arg)
            val d = c?.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"))
            d != null && g.setCharacteristicNotification(c, true) && g.writeDescriptor(d, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) == 0
        } else {
            val c = char(if (arg == HELLO) "c22e" else "ba5e")
            c != null && g.writeCharacteristic(c, arg.chunked(2).map { it.toInt(16).toByte() }.toByteArray(), BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) == 0
        }
        if (!ok) { steps.clear(); if (stopping) finish() else say("Couldn't run $step") }
    }
    private fun done(status: Int) {
        val step = steps.removeFirstOrNull()
        if (status != 0) Log.w("BudTaps", "$step failed $status")
        raw?.let { note(it, "sent $step, " + if (status == 0) "ok" else "failed $status") }
        if (step == "write:$OFF") sensorsOff = status == 0
        if (stopping && step == "write:$OFF") { Log.i("BudTaps", "Sensors off, status $status"); finish(); return }
        next()
    }

    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, state: Int) {
            if (g !== link) return
            if (state == BluetoothProfile.STATE_CONNECTED) {
                lost = 0; asked = SystemClock.elapsedRealtime()
                g.discoverServices(); return }
            if (state != BluetoothProfile.STATE_DISCONNECTED) return
            link = null; steps.clear(); g.close()
            if (lost == 0L) lost = SystemClock.elapsedRealtime()
            if (stopping) finish()
            else { if (docked == 0L) say("Buds disconnected ($status), retrying"); handler.postDelayed({ if (!stopping && link == null) connect() }, 10_000) }
        }
        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (g !== link || stopping) return
            steps.clear()
            steps.addAll(listOf("sub:bb6c", "sub:c22e", "sub:c346", "write:$HELLO", "write:$OFF", "wait:2500", "write:$ON"))
            next()
        }
        override fun onDescriptorWrite(g: BluetoothGatt, d: BluetoothGattDescriptor, status: Int) { if (g === link) done(status) }
        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) { if (g === link) done(status) }
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, v: ByteArray) {
            if (g !== link) return
            val id = c.uuid.toString().substring(4, 8)
            raw?.let { log ->
                val hex = v.joinToString("") { "%02x".format(it) }
                val from = if (id != "bb6c") "case message" else if (v.firstOrNull()?.toInt() == 1) "left motion" else "right motion"
                note(log, "$from ($id, ${v.size} bytes) " + if (hex.length > 60) hex.take(60) + "…" else hex)
                if (!stopping && id == "bb6c") Log.d("BudTaps", "DATA bb6c $hex")
            }
            if (id == "c22e" && v.size >= 8 && v[0].toInt() == 0 && v[1].toInt() == 2 &&
                v[2].toInt() == 2 && v[3].toInt() == 3 && v[4].toInt() == 6) {
                val level = "Battery: left ${v[6]}%, right ${v[7]}%, case ${v[5]}%"
                if (level != battery) { battery = level; record(level); Log.i("BudTaps", level) }
                // The last three bytes say what is charging: case, left, right. A bud charges when it's in the case.
                if (v.size >= 11 && !stopping) inCase(v[9].toInt() == 1 && v[10].toInt() == 1)
            }
            if (stopping || id != "bb6c") return
            val quiet = SystemClock.elapsedRealtime() - lastData > 8_000
            lastData = SystemClock.elapsedRealtime()
            for (p in v.indices step 10) when (v[p].toInt()) { 1 -> lastBud[0] = lastData; 9 -> lastBud[1] = lastData }
            // Any older message is out of date once both buds are sending again.
            if (docked == 0L && (quiet || status != LISTENING && lastBud.all { lastData - it < 2_000 })) say(LISTENING)
            detector.packet(v, now())
        }
    }

    /** The case falls asleep about 30 s after the buds go in, so the sensors are turned off while it still listens. */
    private fun inCase(both: Boolean) {
        val time = SystemClock.elapsedRealtime()
        if (both && docked == 0L) {
            docked = time
            handler.postDelayed({
                if (docked == time && !stopping) {
                    say("Buds are in the case")
                    if (link != null && lost == 0L) run("write:$OFF")
                }
            }, 3_000)
        } else if (!both && docked > 0) {
            docked = 0; asked = time - 45_000; restarts = 0
            say("Buds are out of the case")
            if (sensorsOff) run("write:$ON")
        }
    }
    private fun run(step: String) { steps.add(step); if (steps.size == 1) next() }

    private fun shutDown(reason: String? = null) {
        if (stopping) return
        why = reason
        stopping = true
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ finish() }, 4_000)
        if (link == null) { finish(); return }
        val busy = steps.isNotEmpty() && !steps.first().startsWith("wait")
        val current = steps.firstOrNull()
        steps.clear()
        if (busy) steps.add(current!!)
        steps.add("write:$OFF")
        if (!busy) next()
    }
    private fun finish() {
        stopping = true
        handler.removeCallbacksAndMessages(null)
        link?.close(); link = null
        running = false
        if (status.startsWith("Ozlo")) Log.w("BudTaps", status) else {
            status = why ?: "Stopped"
            val s = status + if (sensorsOff) ", sensors off" else ". Couldn't reach the case, so its sensors may still be on"
            Log.i("BudTaps", s); record(s)
            if (why != null) getSystemService(NotificationManager::class.java).notify(2, Notification.Builder(this, "taps")
                .setSmallIcon(android.R.drawable.ic_media_play).setContentTitle("Bud tap controls").setContentText(s).setAutoCancel(true)
                .setContentIntent(PendingIntent.getActivity(this, 0, Intent(this, Main::class.java), PendingIntent.FLAG_IMMUTABLE)).build())
        }
        onStatus?.invoke(status)
        stopForeground(STOP_FOREGROUND_REMOVE); stopSelf()
    }
    override fun onDestroy() { handler.removeCallbacksAndMessages(null); link?.close(); link = null; running = false; retune = null; super.onDestroy() }

    companion object {
        const val STOP = "local.budscope.STOP"
        const val HELLO = "0000010100"
        const val ON = "1200001300001400001500001600000100280300000900280b0000"
        const val OFF = "1200001300001400001500001600000100000300000900000b0000"
        const val AWAY = 300_000L       // 5 minutes
        const val LISTENING = "Listening for taps"
        const val RESTARTING = "bud went quiet, restarting sensors"
        fun isOurs(d: BluetoothDevice) = d.name?.trim().equals("Ozlo Sleepbuds 2", true)
        var status = "Stopped"
        var running = false
        val lastBud = longArrayOf(0, 0)     // when left and right last sent data
        var lastAction = ""
        var paused = false                  // the tuning screen is open, so taps are read but do nothing
        val lastPress = arrayOfNulls<Press>(2)
        var retune: ((left: Boolean) -> Unit)? = null
        private var battery = ""
        /** What the app shows in its log: (time, text), newest last. Saved keeps a longer copy in a file. */
        val events = ArrayDeque<Pair<Long, String>>()
        // Main and the BLE callbacks run on the main thread. Only an opted-in screen supplies a buffer.
        var raw: ArrayDeque<Pair<Long, String>>? = null
        const val SHOWN = 200
        /** Adds to the log, here and in the file. */
        fun record(s: String) { note(events, s); Saved.add(events.last().first, s) }
        fun note(list: ArrayDeque<Pair<Long, String>>, s: String) {
            list.addLast(System.currentTimeMillis() to s)
            if (list.size > SHOWN) list.removeFirst()
        }
        var onStatus: ((String) -> Unit)? = null
    }
}
