package local.budscope

import android.bluetooth.*
import android.content.Context
import android.os.*
import android.util.Log
import java.time.LocalDateTime
import java.util.UUID

/**
 * Finds what makes the case talk without the Ozlo app. Adds the Ozlo app's startup steps one group at a time.
 * After each group it greets the case, turns the sensors on and counts replies. Ends by turning the sensors off.
 */
class Solo(private val context: Context, private val say: (String) -> Unit) {
    private val handler = Handler(Looper.getMainLooper())
    private val steps = ArrayDeque<String>()
    private var link: BluetoothGatt? = null
    private var stage = -1
    private var replies = 0
    private var motion = 0
    private var ending = false

    private val stages = listOf(
        "baseline" to listOf("sub:bb6c", "sub:c22e"),
        "mtu and priority" to listOf("mtu:512", "fast:1"),
        "second message channel" to listOf("sub:c346"),
        "device info and features" to listOf("info:2a29", "info:2a24", "info:2a25", "info:2a26", "info:2a27", "info:2a28", "read:c446", "read:b6a8"),
        "all notifications" to listOf("read:b93c", "sub:ba5e", "read:bc66", "read:bd56", "sub:be5a", "sub:bd56", "sub:c446", "sub:b6a8"),
        "app questions" to listOf("0000040500", "00000f0100", "0004090100", "0001140100", "0001010500", "0002010500").map { "osp:$it" },
        "clock" to listOf("osp:time"))

    fun start() {
        val d = context.getSystemService(BluetoothManager::class.java).adapter.bondedDevices
            .singleOrNull { it.name?.trim().equals("Ozlo Sleepbuds 2", true) } ?: return log("Not paired")
        log("Connecting")
        link = d.connectGatt(context, false, callback, BluetoothDevice.TRANSPORT_LE, BluetoothDevice.PHY_LE_1M_MASK, handler)
    }
    fun close() { handler.removeCallbacksAndMessages(null); link?.close(); link = null }
    private fun log(s: String) { Log.i("BudSolo", s); say(s) }

    private fun nextStage() {
        if (stage >= 0) log("RESULT ${stages[stage].first}: replies=$replies motion=$motion")
        stage++; replies = 0; motion = 0
        if (stage == stages.size) { ending = true; steps.add("cfg:${TapService.OFF}"); return next() }
        log("STAGE ${stages[stage].first}")
        steps.addAll(stages[stage].second + listOf("osp:${TapService.HELLO}", "cfg:${TapService.OFF}", "cfg:${TapService.ON}"))
        next()
    }

    private fun char(id: String) = link?.getService(UUID.fromString("0000fcbc-0000-1000-8000-00805f9b34fb"))
        ?.getCharacteristic(UUID.fromString("1732$id-048b-11ee-be56-0242ac120002"))
    private val timeout = Runnable { log("TIMEOUT ${steps.firstOrNull()}"); done(-1) }

    private fun next() {
        val g = link ?: return
        val step = steps.firstOrNull() ?: return if (ending) { log("FINISHED"); close() } else { handler.postDelayed({ nextStage() }, 7_000); Unit }
        val (kind, arg) = step.split(":")
        handler.postDelayed(timeout, 4_000)
        fun write(id: String, hex: String) = char(id)?.let {
            g.writeCharacteristic(it, hex.chunked(2).map { b -> b.toInt(16).toByte() }.toByteArray(), BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT) == 0 } ?: false
        val ok = when (kind) {
            "sub" -> char(arg)?.let { c ->
                val d = c.getDescriptor(UUID.fromString("00002902-0000-1000-8000-00805f9b34fb"))
                d != null && g.setCharacteristicNotification(c, true) && g.writeDescriptor(d, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE) == 0 } ?: false
            "read" -> char(arg)?.let { g.readCharacteristic(it) } ?: false
            "info" -> g.getService(UUID.fromString("0000180a-0000-1000-8000-00805f9b34fb"))
                ?.getCharacteristic(UUID.fromString("0000$arg-0000-1000-8000-00805f9b34fb"))?.let { g.readCharacteristic(it) } ?: false
            "mtu" -> g.requestMtu(512)
            "fast" -> { val r = g.requestConnectionPriority(1); log("fast $r"); handler.postDelayed({ done(0) }, 600); true }
            "osp" -> write("c22e", if (arg == "time") clock() else arg)
            else -> write("ba5e", arg)
        }
        if (!ok) { log("SKIPPED $step"); done(-2) }
    }
    /** Same message the Ozlo app sends to set the case clock. */
    private fun clock() = LocalDateTime.now().let {
        "0001160207" + listOf(it.year % 100, it.monthValue, it.dayOfMonth, it.dayOfWeek.value % 7, it.hour, it.minute, it.second).joinToString("") { v -> "%02x".format(v) } }
    private fun done(status: Int, value: String = "") {
        handler.removeCallbacks(timeout)
        log("${steps.removeFirstOrNull()} -> $status $value")
        handler.post { next() }
    }
    private fun hex(b: ByteArray) = b.joinToString("") { "%02x".format(it) }

    private val callback = object : BluetoothGattCallback() {
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, state: Int) {
            log("Connection status=$status state=$state")
            if (state == BluetoothProfile.STATE_CONNECTED) g.discoverServices()
            else if (state == BluetoothProfile.STATE_DISCONNECTED) close()
        }
        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) { if (stage < 0) nextStage() }
        override fun onMtuChanged(g: BluetoothGatt, mtu: Int, status: Int) { if (steps.firstOrNull() == "mtu:512") done(status, "mtu=$mtu") else log("MTU $mtu") }
        override fun onDescriptorWrite(g: BluetoothGatt, d: BluetoothGattDescriptor, status: Int) = done(status)
        override fun onCharacteristicWrite(g: BluetoothGatt, c: BluetoothGattCharacteristic, status: Int) = done(status)
        override fun onCharacteristicRead(g: BluetoothGatt, c: BluetoothGattCharacteristic, v: ByteArray, status: Int) =
            done(status, if (c.uuid.toString().startsWith("00002a25")) "(serial hidden)" else hex(v))
        override fun onCharacteristicChanged(g: BluetoothGatt, c: BluetoothGattCharacteristic, v: ByteArray) {
            val id = c.uuid.toString().substring(4, 8)
            if (id == "bb6c") { if (motion++ == 0) log("FIRST MOTION ${hex(v).take(20)}") }
            else { if (id != "ba5e") replies++; log("DATA $id ${hex(v).take(60)}") }
        }
    }
}
