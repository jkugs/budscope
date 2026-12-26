package local.budscope

import android.bluetooth.BluetoothDevice
import android.content.*
import android.util.Log

/** Starts tap controls when the buds come out of the case, if the user turned that on. The app doesn't have to be open. */
class AutoStart : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (i.action != BluetoothDevice.ACTION_ACL_CONNECTED || !Controls.auto(c)) return
        if (c.checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) != 0) return
        // The audio connection is only up while the buds are out. The other kind (LE) also comes from apps, this one included.
        if (i.getIntExtra(BluetoothDevice.EXTRA_TRANSPORT, 0) != BluetoothDevice.TRANSPORT_BREDR) return
        val d = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java) ?: return
        if (!TapService.isOurs(d) || TapService.running) return
        TapService.note(TapService.events, "Buds connected, starting by itself")
        Log.i("BudTaps", "Buds connected, starting by itself")
        try { c.startForegroundService(Intent(c, TapService::class.java)) }
        catch (e: Exception) { TapService.note(TapService.events, "Couldn't start by itself: ${e.message}"); Log.w("BudTaps", "Couldn't start by itself", e) }
    }
}
