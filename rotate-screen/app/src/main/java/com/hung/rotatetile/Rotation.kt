package com.hung.rotatetile

import android.annotation.SuppressLint
import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.view.Surface

object Rotation {
    /**
     * Orientation when "rotated". Same as `settings put system user_rotation 1`.
     * If it turns the wrong way for you, change this to Surface.ROTATION_270 (= 3).
     */
    private const val ROTATED = Surface.ROTATION_90

    /**
     * Always-On Display is drawn by a separate low-power processor and can NOT rotate.
     * So while rotated, the app keeps the screen on (no AOD) for at most this long,
     * then lets it turn off again so a forgotten rotation doesn't drain the battery.
     */
    private const val KEEP_ON_MS = 30 * 60 * 1000L

    private const val PREFS = "rotation"
    private const val KEY_SAVED_TIMEOUT = "saved_screen_off_timeout"
    private const val TAG = "RotateBtn"

    private var wakeLock: PowerManager.WakeLock? = null

    fun canWrite(ctx: Context): Boolean = Settings.System.canWrite(ctx)

    fun isRotated(ctx: Context): Boolean =
        Settings.System.getInt(ctx.contentResolver, Settings.System.USER_ROTATION, Surface.ROTATION_0) !=
            Surface.ROTATION_0

    /** Toggle rotation; returns false if WRITE_SETTINGS hasn't been granted. */
    fun toggle(ctx: Context): Boolean {
        if (!canWrite(ctx)) return false
        val app = ctx.applicationContext
        val cr = app.contentResolver
        val goRotated = !isRotated(app)
        Settings.System.putInt(cr, Settings.System.ACCELEROMETER_ROTATION, 0)
        Settings.System.putInt(cr, Settings.System.USER_ROTATION, if (goRotated) ROTATED else Surface.ROTATION_0)
        if (goRotated) keepScreenOn(app) else restoreScreen(app)
        refreshAllTiles(app)
        return true
    }

    // ------------------------------------------------------------ keep screen on

    @SuppressLint("WakelockTimeout")
    @Suppress("DEPRECATION")
    private fun keepScreenOn(ctx: Context) {
        val cr = ctx.contentResolver
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Save the current screen-off timeout (only once, so the extended value never overwrites it)
        if (!prefs.contains(KEY_SAVED_TIMEOUT)) {
            val cur = Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 15_000)
            prefs.edit().putInt(KEY_SAVED_TIMEOUT, cur).apply()
        }
        runCatching {
            Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, KEEP_ON_MS.toInt())
        }.onFailure { Log.w(TAG, "set timeout failed", it) }

        // Wake lock as a fallback in case the watch caps the screen-off timeout
        runCatching {
            wakeLock?.let { if (it.isHeld) it.release() }
            val pm = ctx.getSystemService(PowerManager::class.java)
            wakeLock = pm.newWakeLock(
                PowerManager.SCREEN_BRIGHT_WAKE_LOCK or PowerManager.ON_AFTER_RELEASE,
                "rotatetile:keepOn"
            ).apply {
                setReferenceCounted(false)
                acquire(KEEP_ON_MS)
            }
        }.onFailure { Log.w(TAG, "wakelock failed", it) }
    }

    private fun restoreScreen(ctx: Context) {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.contains(KEY_SAVED_TIMEOUT)) {
            runCatching {
                Settings.System.putInt(
                    ctx.contentResolver, Settings.System.SCREEN_OFF_TIMEOUT,
                    prefs.getInt(KEY_SAVED_TIMEOUT, 15_000)
                )
            }
            prefs.edit().remove(KEY_SAVED_TIMEOUT).apply()
        }
        runCatching { wakeLock?.let { if (it.isHeld) it.release() } }
        wakeLock = null
    }
}
