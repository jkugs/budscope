package local.budscope

import android.bluetooth.*
import android.content.Context
import android.os.*
import android.util.Log
import java.util.UUID

/**
 * One-off test: do the motion sensors accept 20 ms instead of 40? Runs 20 ms for 40 s, then 40 ms for 10 s to compare.
 * Always finishes by writing the original table (sensors off). If the connection drops, it reconnects to do that.
 */
class Rate(private val context: Context, private val say: (String) -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private val steps = ArrayDeque<String>()
    private var link: BluetoothGatt? = null
    private var restoring = false       // only putting the original table back
    private var tries = 0
    private var restored = false
    private val samples = intArrayOf(0, 0)
    private val packets = intArrayOf(0, 0)
    private val first = longArrayOf(0, 0)
    private val last = longArrayOf(0, 0)

    fun start() { connect() }
    fun close() { handler.removeCallbacksAndMessages(null); link?.close(); link = null }
    private fun log(s: String) { Log.i("BudRate", s); say(s) }

    private fun connect() {
        val d = context.getSystemService(BluetoothManager::class.java).adapter.bondedDevices
            .singleOrNull { it.name?.trim().equals("Ozlo Sleepbuds 2", true) } ?: return log("Not paired")
        log("Connecting")
        link = d.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE, BluetoothDevice.PHY_LE_1M_MASK, handler)
    }
    private fun char(id: String) = link?.getService(UUID.fromString("0000fcbc-0000-1000-8000-00805f9b34fb"))
        ?.getCharacteristic(UUID.fromString("1732$id-048b-11ee-be56-0242ac120002"))
    private val timeout = Runnable { log("TIMEOUT ${steps.firstOrNull()}"); done(-1) }

    private fun next() {
        val g = link ?: return
        val step = steps.firstOrNull() ?: return
        val (kind, arg) = step.split(":")
        if (kind == "wait") { handler.postDelayed({ done(0) }, arg.toLong()); return }
        if (kind == "say") { log(arg); done(0); return }
        if (kind == "count") { samples.fill(0); packets.fill(0); first.fill(0); last.fill(0); done(0); return }
        if (kind == "result") {
            for (i in 0..1) {
                val s = (last[i] - first[i]) / 1000.0
                val each = if (packets[i] > 0) samples[i] / packets[i] else 0
                log("RESULT $arg ms ${if (i == 0) "left" else "right"}: ${packets[i]} packets, ${samples[i]} readings, " +
                    if (s > 0) "%.1f readings/s, %.2f s between packets".format((samples[i] - each) / s, s / (packets[i] - 1)) else "no rate")
            }
            done(0); return
        }
        if (kind == "end") { log(if (restored) "FINISHED, sensors off" else "FINISHED, but the original table was not confirmed"); close(); return }
        handler.postDelayed(timeout, 4_000)
        fun write(id: String, hex: String) = char(id)?.let {
            g.writeCharacteristic(it, hex.chunked(2).map { b -> b.toInt(16).toByte() }.toByteArray(), BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) == 0 } ?: false
        val ok = when (kind) {
            "sub" -> char(arg)?.let { c ->
                val d = c.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"))
                d != null && g.setCharacteristicNotification(c, true) && g.writeDescriptor(d, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) == 0 } ?: false
            "read" -> char(arg)?.let { g.readCharacteristic(it) } ?: false
            "osp" -> write("c22e", arg)
            else -> write("ba5e", arg)
        }
        if (!ok) { log("COULDN'T $step"); done(-2) }
    }
    private fun done(status: Int, value: String = "") {
        handler.removeCallbacks(timeout)
        val step = steps.removeFirstOrNull() ?: return
        if (step.startsWith("read:") || step.startsWith("cfg:") || status != 0) log("$step -> $status $value")
        if (step == "read:ba5e") restored = status == 0 && value == TapService.OFF
        handler.post { next() }
    }
    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, state: Int) {
            if (g !== link) return
            log("Connection status=$status state=$state")
            if (state == BluetoothProfile.STATE_CONNECTED) { g.discoverServices(); return }
            if (state != BluetoothProfile.STATE_DISCONNECTED) return
            handler.removeCallbacksAndMessages(null); steps.clear(); g.close(); link = null
            restoring = true
            if (tries++ < 6) { log("Dropped, reconnecting to restore the original table"); handler.postDelayed({ connect() }, 4_000) }
            else log("Gave up. Sensors may still be on")
        }
        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (g !== link) return
            steps.clear()
            if (!restoring) steps.addAll(listOf("sub:bb6c", "sub:c22e", "sub:c346", "osp:${TapService.HELLO}", "read:ba5e", "cfg:${TapService.OFF}", "wait:2500",
                "cfg:$FAST", "read:ba5e", "say:Setting 20 ms. Sit still", "wait:8000", "count:0", "say:TAP NOW, left then right", "wait:32000", "result:20",
                "cfg:${TapService.OFF}", "wait:2500", "cfg:${TapService.ON}", "read:ba5e", "say:Stop tapping. Comparing with 40 ms", "wait:5000", "count:0", "wait:10000", "result:40"))
            steps.addAll(listOf("cfg:${TapService.OFF}", "wait:500", "read:ba5e", "end:0"))
            next()
        }
        override fun onDescriptorWrite(g: BluetoothGatt, d: BluetoothGattDescriptor, status: Int) = done(status)
        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) = done(status)
        override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic, v: ByteArray, status: Int) = done(status, hex(v))
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, v: ByteArray) {
            if (g !== link || c.uuid.toString().substring(4, 8) != "bb6c") return
            Log.d("BudRate", "DATA bb6c ${hex(v)}")
            val now = SystemClock.elapsedRealtime()
            for ((i, id) in listOf(1, 9).withIndex()) {
                val n = (v.indices step 10).count { v[it].toInt() == id }
                if (n > 0) { samples[i] += n; packets[i]++; if (first[i] == 0L) first[i] = now; last[i] = now }
            }
        }
    }
    companion object { const val FAST = "1200001300001400001500001600000100140300000900140b0000" }
}
