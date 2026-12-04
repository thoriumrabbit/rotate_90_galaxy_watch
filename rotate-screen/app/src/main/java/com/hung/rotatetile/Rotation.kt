package com.hung.rotatetile

import android.annotation.SuppressLint
import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import android.view.Surface

object Rotation {
    /**
     * Hướng khi "đã xoay". Tương đương `settings put system user_rotation 1`.
     * Nếu bị xoay ngược chiều mong muốn, đổi thành Surface.ROTATION_270 (= 3).
     */
    private const val ROTATED = Surface.ROTATION_90

    /**
     * Màn hình chờ (AOD) do bộ xử lý phụ vẽ nên KHÔNG xoay theo được.
     * Vì vậy khi đang xoay, app giữ màn hình sáng (không vào AOD) tối đa chừng này,
     * rồi tự trả lại bình thường để khỏi hết pin nếu quên.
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

    /** Đổi trạng thái; trả về false nếu chưa được cấp quyền WRITE_SETTINGS. */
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

    // ------------------------------------------------------------ giữ màn hình sáng

    @SuppressLint("WakelockTimeout")
    @Suppress("DEPRECATION")
    private fun keepScreenOn(ctx: Context) {
        val cr = ctx.contentResolver
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        // Lưu thời gian tắt màn hình hiện tại (chỉ lưu 1 lần, tránh ghi đè giá trị đã kéo dài)
        if (!prefs.contains(KEY_SAVED_TIMEOUT)) {
            val cur = Settings.System.getInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, 15_000)
            prefs.edit().putInt(KEY_SAVED_TIMEOUT, cur).apply()
        }
        runCatching {
            Settings.System.putInt(cr, Settings.System.SCREEN_OFF_TIMEOUT, KEEP_ON_MS.toInt())
        }.onFailure { Log.w(TAG, "set timeout failed", it) }

        // Khoá màn hình sáng (dự phòng nếu đồng hồ giới hạn thời gian tắt màn hình)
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
