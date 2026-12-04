package com.hung.compass

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Surface
import kotlin.math.roundToInt

/**
 * Tính hướng la bàn + độ nghiêng THEO MÀN HÌNH (có bù hướng xoay),
 * không theo thân đồng hồ. Vì vậy vẫn đúng khi app "Xoay màn hình" xoay 90°.
 */
object Heading {

    data class Reading(
        val azimuth: Float, // 0..360, 0 = Bắc, hướng "lên" của màn hình
        val pitch: Float,   // độ, nghiêng trước/sau theo màn hình
        val roll: Float,    // độ, nghiêng trái/phải theo màn hình
    )

    private val rot = FloatArray(9)
    private val remapped = FloatArray(9)
    private val orient = FloatArray(3)

    /** Hướng màn hình theo cài đặt user_rotation (app Xoay màn hình ghi vào đây). */
    fun displayRotation(ctx: Context): Int =
        Settings.System.getInt(ctx.contentResolver, Settings.System.USER_ROTATION, Surface.ROTATION_0)

    fun compute(rotationVector: FloatArray, displayRotation: Int): Reading {
        SensorManager.getRotationMatrixFromVector(rot, rotationVector)
        val (x, y) = when (displayRotation) {
            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
        }
        SensorManager.remapCoordinateSystem(rot, x, y, remapped)
        SensorManager.getOrientation(remapped, orient)
        val az = (Math.toDegrees(orient[0].toDouble()).toFloat() + 360f) % 360f
        return Reading(
            azimuth = az,
            pitch = Math.toDegrees(orient[1].toDouble()).toFloat(),
            roll = Math.toDegrees(orient[2].toDouble()).toFloat(),
        )
    }

    fun label(deg: Float): String {
        val names = arrayOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        return names[(((deg + 22.5f) % 360f) / 45f).toInt() % 8]
    }

    fun text(deg: Float): String = if (deg.isNaN()) "--°" else "${deg.roundToInt() % 360}°"

    fun sensor(sm: SensorManager): Sensor? =
        sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            ?: sm.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)

    /** Đọc nhanh 1 lần (cho tile / complication). Gọi callback với null nếu hết thời gian. */
    fun oneShot(ctx: Context, timeoutMs: Long = 900, cb: (Reading?) -> Unit) {
        val app = ctx.applicationContext
        val sm = app.getSystemService(SensorManager::class.java)
        val s = sm?.let { sensor(it) }
        if (sm == null || s == null) { cb(null); return }
        val h = Handler(Looper.getMainLooper())
        var done = false
        var n = 0
        val l = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                if (done || ++n < 4) return // bỏ vài mẫu đầu cho ổn định
                done = true
                sm.unregisterListener(this)
                cb(compute(e.values, displayRotation(app)))
            }
            override fun onAccuracyChanged(x: Sensor?, a: Int) {}
        }
        sm.registerListener(l, s, SensorManager.SENSOR_DELAY_GAME, h)
        h.postDelayed({
            if (!done) { done = true; sm.unregisterListener(l); cb(null) }
        }, timeoutMs)
    }
}
