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
private const val LONG_MS = 500L     // held longer than this -> long press

/**
 * Bottom (Back) button:
 *  - Hold (~0.5 s) -> rotate / rotate back (short vibration)
 *  - Short press   -> Back as usual (handled by the system)
 * Fallback: if the system doesn't pass the key to the app and opens Samsung Pay on hold,
 * the service sees Pay open -> rotates -> closes Pay.
 */
class ButtonService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())

    // --- key ---
    private var longFired = false
    private var lastLong = 0L
    private val longRunnable = Runnable {
        longFired = true
        lastLong = SystemClock.elapsedRealtime()
        Log.i(TAG, "long press -> toggle")
        doToggle()
    }

    // --- Samsung Pay fallback ---
    private var lastPayTrigger = 0L
    private var backsLeft = 0

    override fun onKeyEvent(event: KeyEvent): Boolean {
        Log.i(TAG, "key code=${event.keyCode} action=${event.action} repeat=${event.repeatCount}")
        // Bottom button on Galaxy Watch (Wear OS 6) = STEM_PRIMARY (264).
        // The system handles a short press (Back) before the app sees the key, so here
        // we only catch the LONG PRESS and always return false so the button keeps working.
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
        // Samsung Pay only - Google Wallet is NOT touched (so payments still work)
        val isPay = pkg.contains("samsungpay", true) || pkg.contains("samsung.android.spay", true)
        if (!isPay) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastPayTrigger > 2000) {
            lastPayTrigger = now
            backsLeft = 3
            if (now - lastLong > 3000) doToggle() // avoid rotating twice if the long press was already caught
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
