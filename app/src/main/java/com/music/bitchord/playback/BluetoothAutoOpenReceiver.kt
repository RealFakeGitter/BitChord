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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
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
 *
 * Nothing here may be assumed ready on the first frame, and nothing may be let
 * go early either:
 *
 *  - the car's ACL link comes up seconds before A2DP is routed;
 *  - a controller that has just bound sees the service's queue only once the
 *    service has restored it;
 *  - after `play()`, the first track still has to resolve before the service
 *    enters the foreground. Releasing the controller while it buffers destroys
 *    the service that was only bound to, which stops the very playback just
 *    started. Once `isPlaying`, Media3 has called `startForeground` and the
 *    bind can be dropped.
 *
 * So the broadcast result is finished inside its window, while the controller is
 * kept until `isPlaying` (with a little grace) or a hard backstop.
 */
class BluetoothAutoOpenReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (!isConnect(intent)) return
        val app = context.applicationContext
        val prefs = app.getSharedPreferences("bitchord_settings", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("auto_play_on_bluetooth_connection", false)) return
        trace(app, "connect: ${intent.action}")

        // Held open across the connect: a controller that arrives after the
        // broadcast has returned arrives in a process that may already be gone.
        val pending = goAsync()
        val handler = Handler(Looper.getMainLooper())
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        val broadcastDone = AtomicBoolean(false)
        val released = AtomicBoolean(false)
        val started = AtomicBoolean(false)
        var attempts = 0
        var playCalls = 0
        var poll: Runnable = Runnable { }
        var release: () -> Unit = { }
        var finishBroadcast: () -> Unit = { }

        finishBroadcast = {
            if (broadcastDone.compareAndSet(false, true)) {
                trace(app, "broadcast finished after $attempts polls")
                runCatching { pending.finish() }
            }
        }
        release = {
            if (released.compareAndSet(false, true)) {
                trace(app, "release controller after $attempts polls, playCalls=$playCalls")
                MediaController.releaseFuture(future)
            }
            finishBroadcast()
        }

        poll = Runnable {
            if (released.get()) return@Runnable
            attempts++
            val controller = runCatching { if (future.isDone) future.get() else null }.getOrNull()
            val routed = hasBluetoothAudioOutput(app)
            val playing = controller?.isPlaying == true
            trace(
                app,
                "poll $attempts controller=${controller != null} routed=$routed " +
                    "items=${controller?.mediaItemCount ?: -1} state=${controller?.playbackState} " +
                    "playWhenReady=${controller?.playWhenReady} playing=$playing",
            )
            if (controller != null && playing) {
                // Media3 has promoted the session to the foreground by now; the
                // bind is no longer what holds the service up.
                if (started.compareAndSet(false, true)) {
                    handler.postDelayed(release, GRACE_MS)
                }
                finishBroadcast()
                return@Runnable
            }
            if (controller != null && routed && controller.mediaItemCount > 0 && !started.get()) {
                playCalls++
                runCatching { controller.resumeIfPaused() }
            }
            if (attempts < MAX_ATTEMPTS) {
                handler.postDelayed(poll, POLL_MS)
            } else {
                release()
            }
        }

        future.addListener({ poll.run() }, ContextCompat.getMainExecutor(app))
        // The broadcast itself must not hang: the system waits PendingResult out
        // and then reports the app as not responding. Playback, once started,
        // keeps the process alive on its own.
        handler.postDelayed({ finishBroadcast() }, BROADCAST_WINDOW_MS)
        // Backstop for a session that never plays.
        handler.postDelayed({ release() }, HARD_GIVE_UP_MS)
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
        if (playbackState == Player.STATE_ENDED) seekTo(0L)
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

    /**
     * What happened, on disk.
     *
     * Release builds strip `Log.*`, and a connect that does nothing is the one
     * thing that cannot be reproduced on demand — the car is where it shows up.
     * A short file in the app's own storage is readable afterwards (`adb` or, on
     * a rooted phone, `su`).
     */
    private fun trace(context: Context, message: String) {
        runCatching {
            val file = File(context.filesDir, TRACE_FILE)
            if (file.length() > MAX_TRACE_BYTES) file.delete()
            val stamp = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US).format(Date())
            file.appendText("$stamp $message\n")
        }
    }

    companion object {

        /** How often the queue, the route and playback are re-checked. */
        private const val POLL_MS = 300L

        /** Polls before giving up: about ten seconds. */
        private const val MAX_ATTEMPTS = 34

        /** When the broadcast's PendingResult is finished: inside its window. */
        private const val BROADCAST_WINDOW_MS = 9_000L

        /** How long the bind is kept after playback is confirmed. */
        private const val GRACE_MS = 1_500L

        /** Backstop when playback never starts; the controller is dropped. */
        private const val HARD_GIVE_UP_MS = 14_000L

        private const val TRACE_FILE = "bluetooth-trace.log"
        private const val MAX_TRACE_BYTES = 64 * 1024
    }
}
