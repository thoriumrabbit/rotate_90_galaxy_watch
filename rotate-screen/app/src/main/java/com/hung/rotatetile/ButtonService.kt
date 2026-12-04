package com.hung.rotatetile

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

private const val TAG = "RotateBtn"
private const val LONG_MS = 500L     // giữ lâu hơn -> long press

/**
 * Nút dưới (Back):
 *  - Ấn giữ (~0.5s) -> xoay / quay về (rung nhẹ)
 *  - Nhấn 1 lần     -> Back như bình thường (hệ thống tự xử lý)
 * Dự phòng: nếu hệ thống không chuyển phím cho app mà mở Samsung Pay khi ấn giữ,
 * service thấy Pay mở -> xoay -> đóng Pay.
 */
class ButtonService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())

    // --- phím ---
    private var longFired = false
    private var lastLong = 0L
    private val longRunnable = Runnable {
        longFired = true
        lastLong = SystemClock.elapsedRealtime()
        Log.i(TAG, "long press -> toggle")
        doToggle()
    }

    // --- dự phòng Samsung Pay ---
    private var lastPayTrigger = 0L
    private var backsLeft = 0

    override fun onKeyEvent(event: KeyEvent): Boolean {
        Log.i(TAG, "key code=${event.keyCode} action=${event.action} repeat=${event.repeatCount}")
        // Nút dưới trên Galaxy Watch (Wear OS 6) = STEM_PRIMARY (264).
        // Hệ thống tự xử lý nhấn ngắn (Back) trước khi app thấy phím, nên ở đây
        // chỉ bắt ẤN GIỮ và luôn trả false để không làm hỏng nút.
        if (event.keyCode != KeyEvent.KEYCODE_STEM_PRIMARY) return false
        when (event.action) {
            KeyEvent.ACTION_DOWN -> if (event.repeatCount == 0) {
                longFired = false
                handler.postDelayed(longRunnable, LONG_MS)
            }
            KeyEvent.ACTION_UP -> handler.removeCallbacks(longRunnable)
        }
        return false
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        // Chỉ Samsung Pay - KHÔNG đụng Google Wallet (để thanh toán được)
        val isPay = pkg.contains("samsungpay", true) || pkg.contains("samsung.android.spay", true)
        if (!isPay) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastPayTrigger > 2000) {
            lastPayTrigger = now
            backsLeft = 3
            if (now - lastLong > 3000) doToggle() // tránh xoay 2 lần nếu long press đã bắt được
        }
        if (backsLeft > 0) {
            backsLeft--
            handler.postDelayed({ performGlobalAction(GLOBAL_ACTION_BACK) }, 150)
        }
    }

    private fun doToggle() {
        Rotation.toggle(this)
        try {
            getSystemService(Vibrator::class.java)
                ?.vibrate(VibrationEffect.createOneShot(60, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {}
    }

    override fun onInterrupt() {}
}
