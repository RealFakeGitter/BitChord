package com.music.bitchord.playback

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.music.bitchord.MainActivity

/**
 * Opens BitChord when an audio Bluetooth device connects, so the restored queue
 * can actually resume (the in-service resume only runs while the service is up).
 *
 * Gated by the same "Auto-play on Bluetooth connection" setting the playback
 * service uses. Reads the pref directly because this may run before the app's
 * settings singleton is loaded.
 */
class BluetoothAutoOpenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (!isConnect(intent)) return
        val prefs = context.getSharedPreferences("bitchord_settings", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("auto_play_on_bluetooth_connection", false)) return

        // Tell a starting service this connect is "fresh" so it may auto-resume,
        // instead of treating the already-connected device as pre-existing.
        markPendingAutoResume()
        val launch = Intent(context, MainActivity::class.java).apply {
            action = ACTION_OPEN_FROM_BLUETOOTH
            addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )
        }
        runCatching { context.startActivity(launch) }
        // Also nudge the service in case it's alive but idle.
        runCatching {
            val svc = Intent(context, PlaybackService::class.java).setAction(ACTION_BLUETOOTH_CONNECTED)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(svc)
            } else {
                context.startService(svc)
            }
        }
    }

    private fun isConnect(intent: Intent): Boolean = when (intent.action) {
        BluetoothDevice.ACTION_ACL_CONNECTED -> true
        "android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED",
        "android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED" -> {
            intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1) == BluetoothProfile.STATE_CONNECTED
        }
        else -> false
    }

    companion object {
        const val ACTION_OPEN_FROM_BLUETOOTH = "com.majic.bitchord.action.OPEN_FROM_BLUETOOTH"
        const val ACTION_BLUETOOTH_CONNECTED = "com.majic.bitchord.action.BLUETOOTH_CONNECTED"

        @Volatile
        private var pendingAutoResume: Boolean = false

        fun markPendingAutoResume() {
            pendingAutoResume = true
        }

        /** One-shot: returns whether a BT-connect auto-resume was just requested. */
        fun consumePendingAutoResume(): Boolean {
            val v = pendingAutoResume
            pendingAutoResume = false
            return v
        }
    }
}
