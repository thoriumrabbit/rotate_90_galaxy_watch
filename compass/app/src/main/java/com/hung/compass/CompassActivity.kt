package com.hung.compass

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.Typeface
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Samsung-style compass: rotating dial on the outer ring, one fixed orange needle for the
 * direction you're facing, degrees in the middle. Incline mode: bubble level + target ring +
 * two signed values. Stays correct even while the screen is rotated 90°.
 * Tap the centre to switch between "Compass" and "Incline".
 */
class CompassActivity : Activity(), SensorEventListener {

    private lateinit var view: CompassView
    private var sm: SensorManager? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        view = CompassView(this)
        view.setOnClickListener { view.showIncline = !view.showIncline; view.invalidate() }
        setContentView(view)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
    }

    override fun onResume() {
        super.onResume()
        sm = getSystemService(SensorManager::class.java)
        sm?.let { m -> Heading.sensor(m)?.let { m.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME) } }
    }

    override fun onPause() {
        sm?.unregisterListener(this)
        super.onPause()
    }

    override fun onSensorChanged(e: SensorEvent) {
        @Suppress("DEPRECATION")
        val r = Heading.compute(e.values, windowManager.defaultDisplay.rotation)
        view.update(r)
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        view.lowAccuracy = accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW
    }

    private class CompassView(ctx: Context) : View(ctx) {
        var showIncline = false
        var lowAccuracy = false
        private var az = Float.NaN
        private var pitch = 0f
        private var roll = 0f

        fun update(r: Heading.Reading) {
            az = if (az.isNaN()) r.azimuth else {
                var d = r.azimuth - az
                if (d > 180) d -= 360f
                if (d < -180) d += 360f
                (az + d * 0.18f + 360f) % 360f
            }
            pitch += (r.pitch - pitch) * 0.2f
            roll += (r.roll - roll) * 0.2f
            invalidate()
        }

        private val tickMinor = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x99FFFFFF.toInt(); strokeWidth = 2f }
        private val tickMajor = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; strokeWidth = 4f }
        private val num = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
        }
        private val letter = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        private val ringBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF0E1622.toInt() }
        private val disc = Paint(Paint.ANTI_ALIAS_FLAG)
        private val centerBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF10161F.toInt() }
        private val orange = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFF6D2D.toInt() }
        private val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        private val bubble = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF7CFC9A.toInt() }
        private val targetRing = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 4f }
        private val cross = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x44FFFFFF; strokeWidth = 2f }
        private val valTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD }
        private val bubbleEdge = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCC000000.toInt() }
        private val bubbleRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; color = 0x66FFFFFF; strokeWidth = 2f
        }
        private val big = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textAlign = Paint.Align.CENTER; typeface = Typeface.DEFAULT_BOLD
        }
        private val mid = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER }
        private val warn = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFB74D.toInt(); textAlign = Paint.Align.CENTER }

        private val arrowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }

        /** Double-headed arrow drawn with strokes (no glyphs, so it doesn't depend on the font). */
        private fun drawArrow(c: Canvas, x1: Float, y1: Float, x2: Float, y2: Float, head: Float) {
            arrowPaint.strokeWidth = head * 0.42f
            val ang = kotlin.math.atan2(y2 - y1, x2 - x1)
            c.drawLine(x1, y1, x2, y2, arrowPaint)
            for ((px, py, a) in listOf(Triple(x2, y2, ang), Triple(x1, y1, ang + Math.PI.toFloat()))) {
                val p = Path()
                p.moveTo(px - head * kotlin.math.cos(a - 0.6f), py - head * kotlin.math.sin(a - 0.6f))
                p.lineTo(px, py)
                p.lineTo(px - head * kotlin.math.cos(a + 0.6f), py - head * kotlin.math.sin(a + 0.6f))
                c.drawPath(p, arrowPaint)
            }
        }

        override fun onDraw(c: Canvas) {
            c.drawColor(Color.BLACK)
            val cx = width / 2f
            val cy = height / 2f
            val R = min(cx, cy)
            val ringOuter = R * 0.98f
            val ringInner = R * 0.70f
            val h = if (az.isNaN()) 0f else az

            // ---- dial (rotates opposite to the heading) ----
            c.drawCircle(cx, cy, ringOuter, ringBg)
            c.save()
            c.rotate(-h, cx, cy)
            for (d in 0 until 360 step 2) {
                val major = d % 10 == 0
                val len = if (d % 30 == 0) R * 0.075f else if (major) R * 0.055f else R * 0.035f
                c.drawLine(cx, cy - ringOuter + R * 0.02f, cx, cy - ringOuter + R * 0.02f + len,
                    if (major) tickMajor else tickMinor)
                c.rotate(2f, cx, cy)
            }
            num.textSize = R * 0.085f
            letter.textSize = R * 0.13f
            for (d in 0 until 360 step 30) {
                val yText = cy - ringOuter + R * 0.20f
                when (d) {
                    0 -> { letter.color = 0xFFFF3D2E.toInt(); c.drawText("N", cx, yText + R * 0.02f, letter) }
                    90 -> { letter.color = Color.WHITE; c.drawText("E", cx, yText + R * 0.02f, letter) }
                    180 -> { letter.color = 0xFF29B6F6.toInt(); c.drawText("S", cx, yText + R * 0.02f, letter) }
                    270 -> { letter.color = Color.WHITE; c.drawText("W", cx, yText + R * 0.02f, letter) }
                    else -> c.drawText(d.toString(), cx, yText, num)
                }
                c.rotate(30f, cx, cy)
            }
            c.restore()

            // ---- grey centre disc (bubble level) ----
            disc.shader = RadialGradient(cx, cy, ringInner, 0xFF5E6672.toInt(), 0xFF3A414B.toInt(), Shader.TileMode.CLAMP)
            c.drawCircle(cx, cy, ringInner, disc)

            if (!showIncline) {
                // ---- Compass: one FIXED orange needle at the top = direction the watch is facing ----
                val tip = cy - ringInner + R * 0.01f
                c.drawPath(Path().apply {
                    moveTo(cx, tip); lineTo(cx - R * 0.05f, tip + R * 0.17f); lineTo(cx, tip + R * 0.135f)
                    lineTo(cx + R * 0.05f, tip + R * 0.17f); close()
                }, orange)
                // dark centre circle: direction + degrees
                c.drawCircle(cx, cy, R * 0.30f, centerBg)
                mid.textSize = R * 0.11f
                c.drawText(if (az.isNaN()) "" else Heading.label(az), cx, cy - R * 0.06f, mid)
                big.textSize = R * 0.2f
                c.drawText(Heading.text(az), cx, cy + R * 0.14f, big)
            } else {
                // ---- Incline: target ring in the centre, two fixed values (signed +/-) ----
                val level = abs(pitch) < 2f && abs(roll) < 2f
                val maxOff = ringInner * 0.78f
                var bx = (roll / 30f) * maxOff
                var by = (-pitch / 30f) * maxOff
                val dist = hypot(bx, by)
                if (dist > maxOff) { bx *= maxOff / dist; by *= maxOff / dist }

                c.drawCircle(cx, cy, ringInner * 0.62f, bubbleRing)
                c.drawLine(cx - ringInner * 0.3f, cy, cx + ringInner * 0.3f, cy, cross)
                c.drawLine(cx, cy - ringInner * 0.3f, cx, cy + ringInner * 0.3f, cross)
                targetRing.color = if (level) 0xFF7CFC9A.toInt() else 0xCCFFFFFF.toInt()
                c.drawCircle(cx, cy, R * 0.11f, targetRing)

                valTxt.textSize = R * 0.13f
                fun sv(v: Float) = "%+d°".format(v.roundToInt())
                val fm = valTxt.fontMetrics
                val capH = -fm.ascent * 0.72f
                // disc-coloured backing behind each value so the ring doesn't cross the text
                fun backing(l: Float, t: Float, r: Float, b: Float) =
                    c.drawRoundRect(l, t, r, b, R * 0.04f, R * 0.04f, disc)
                val aw = R * 0.075f   // arrow length
                val head = R * 0.03f
                // top: forward/back tilt  [up-down arrow +5°]
                val topTxt = sv(pitch)
                val tw = valTxt.measureText(topTxt)
                val gap = R * 0.025f
                val groupW = head * 2 + gap + tw
                val gy = cy - ringInner * 0.79f            // between the ring and the edge of the disc
                val gx = cx - groupW / 2
                backing(gx - R * 0.025f, gy - aw / 2 - R * 0.02f, gx + groupW + R * 0.025f, gy + aw / 2 + R * 0.02f)
                drawArrow(c, gx + head, gy - aw / 2, gx + head, gy + aw / 2, head)
                c.drawText(topTxt, gx + head * 2 + gap + tw / 2, gy + capH / 2, valTxt)
                // right: left/right tilt  [left-right arrow above, value below]
                val rTxt = sv(roll)
                val rw = valTxt.measureText(rTxt)
                val rx = cx + ringInner * 0.76f
                val ay = cy - R * 0.06f
                val ny = cy + R * 0.03f + capH
                backing(rx - max(rw, aw + head * 2) / 2 - R * 0.025f, ay - head - R * 0.02f,
                    rx + max(rw, aw + head * 2) / 2 + R * 0.025f, ny + R * 0.025f)
                drawArrow(c, rx - aw / 2 - head / 2, ay, rx + aw / 2 + head / 2, ay, head)
                c.drawText(rTxt, rx, ny, valTxt)
                if (level) {
                    mid.textSize = R * 0.07f
                    mid.color = 0xFF7CFC9A.toInt()
                    c.drawText(context.getString(com.hung.compass.R.string.level), cx, cy + ringInner * 0.45f, mid)
                    mid.color = Color.WHITE
                }
                // bubble: only shown in this mode
                bubble.alpha = 255
                bubble.color = if (level) 0xFF7CFC9A.toInt() else 0xFFFFD54F.toInt()
                c.drawCircle(cx + bx, cy + by, R * 0.068f, bubbleEdge)
                c.drawCircle(cx + bx, cy + by, R * 0.06f, bubble)
            }

            if (lowAccuracy) {
                warn.textSize = R * 0.065f
                c.drawText(context.getString(com.hung.compass.R.string.calibrate), cx, cy + ringInner * 0.82f, warn)
            }
        }
    }
}
