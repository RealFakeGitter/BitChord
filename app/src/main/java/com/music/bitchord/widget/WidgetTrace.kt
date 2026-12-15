package com.music.bitchord.widget

import android.content.Context
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * A tiny on-disk trace of what the widget is told and what it pushes.
 *
 * Release builds have `android.util.Log` stripped by R8, so logcat shows nothing
 * from here and a widget bug could not be followed on a release install at all.
 * This writes to the app's own files directory instead, which is the one place a
 * release build can still be inspected. It is capped and swallows every error:
 * it must never be the reason a widget fails to update.
 */
internal object WidgetTrace {

    private const val FILE_NAME = "widget-trace.log"
    private const val MAX_BYTES = 128L * 1024L
    private val stamp = SimpleDateFormat("MM-dd HH:mm:ss.SSS", Locale.US)
    private val lock = Any()

    fun log(context: Context, message: String) {
        runCatching {
            synchronized(lock) {
                val file = File(context.applicationContext.filesDir, FILE_NAME)
                if (file.length() > MAX_BYTES) file.delete()
                file.appendText("${stamp.format(Date())} $message\n")
            }
        }
    }
}
