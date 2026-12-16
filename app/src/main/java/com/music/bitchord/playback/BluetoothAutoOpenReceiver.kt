package com.music.bitchord.playback

import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Resumes playback when an audio Bluetooth device connects, with the app not
 * running at all.
 *
 * The service's own device callback only exists while the service does, so this
 * is the piece that starts playback from a cold phone. It reaches the service the
 * same way the home-screen widget does: by **binding** a [MediaController]. That
 * matters more than it looks.
 *
 * `startForegroundService` was the obvious way to do this and it is a trap: the
 * system allows the start (an `ACL_CONNECTED` broadcast puts the app on a 20s
 * temporary allowlist), then demands `Service.startForeground()` within five
 * seconds. This service is a Media3 `MediaSessionService` and only goes
 * foreground once something is actually playing — and a YouTube track can spend
 * longer than that resolving — so every connect ended in
 * `ForegroundServiceDidNotStartInTimeException`, a killed process, and after a
 * few of those the app was marked as crashing and its broadcasts throttled.
 * Binding has no such deadline: it creates the service, the queue restores, and
 * Media3 promotes the session to the foreground itself once playback starts.
 */
class BluetoothAutoOpenReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!isConnect(intent)) return
        val app = context.applicationContext
        val prefs = app.getSharedPreferences("bitchord_settings", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("auto_play_on_bluetooth_connection", false)) return
        // Only audio outputs count: this also fires for a watch or a keyboard,
        // and resuming music because a watch paired is not what anyone asked for.
        if (!hasBluetoothAudioOutput(app)) return

        // Held open across the connect: a controller that arrives after the
        // broadcast has returned arrives in a process that may already be gone.
        val pending = goAsync()
        val handler = Handler(Looper.getMainLooper())
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        val done = AtomicBoolean(false)
        fun release() {
            if (!done.compareAndSet(false, true)) return
            MediaController.releaseFuture(future)
            runCatching { pending.finish() }
        }

        future.addListener(
            {
                runCatching { future.get() }.getOrNull()?.let { controller ->
                    runCatching { controller.resumeIfPaused() }
                }
                // Not released on the spot, for the same reason the widget waits:
                // a stream still has to resolve before the service goes
                // foreground and can hold itself up.
                handler.postDelayed(::release, SETTLE_MS)
            },
            ContextCompat.getMainExecutor(app),
        )
        // If the service never comes up, nothing above ever runs, and a
        // PendingResult that is never finished is a broadcast the system waits
        // out and then reports as not responding.
        handler.postDelayed(::release, GIVE_UP_MS)
    }

    /**
     * Starts the restored queue, unless it is already playing.
     *
     * Nothing happens with an empty queue: a phone that has never played
     * anything should not have a connect start a silent service.
     */
    private fun MediaController.resumeIfPaused() {
        if (mediaItemCount == 0) return
        if (isPlaying || playWhenReady) return
        // Sitting at the end of the queue, play() alone would set playWhenReady
        // on a player with nowhere left to go.
        if (playbackState == Player.STATE_ENDED) seekTo(0L, 0L)
        // A restored queue can sit idle; prepare so the command actually loads.
        if (playbackState == Player.STATE_IDLE) prepare()
        play()
    }

    private fun hasBluetoothAudioOutput(context: Context): Boolean {
        val manager = context.getSystemService(AudioManager::class.java) ?: return false
        return runCatching {
            manager.getDevices(AudioManager.GET_DEVICES_OUTPUTS).any(::isBluetoothAudioOutput)
        }.getOrDefault(false)
    }

    private fun isBluetoothAudioOutput(device: AudioDeviceInfo): Boolean =
        device.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            device.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
            device.type == AudioDeviceInfo.TYPE_BLE_SPEAKER

    private fun isConnect(intent: Intent): Boolean = when (intent.action) {
        BluetoothDevice.ACTION_ACL_CONNECTED -> true
        "android.bluetooth.a2dp.profile.action.CONNECTION_STATE_CHANGED",
        "android.bluetooth.headset.profile.action.CONNECTION_STATE_CHANGED" -> {
            intent.getIntExtra(BluetoothProfile.EXTRA_STATE, -1) == BluetoothProfile.STATE_CONNECTED
        }
        else -> false
    }

    companion object {

        /** How long the binding is kept after the command, so the service can settle. */
        private const val SETTLE_MS = 5_000L

        /** Backstop for a session that never connects. Inside the broadcast window. */
        private const val GIVE_UP_MS = 9_000L
    }
}
