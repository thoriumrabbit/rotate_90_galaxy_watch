package com.hung.compass

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
import android.provider.Settings
import android.view.Surface
import kotlin.math.roundToInt

/**
 * Computes compass heading + incline RELATIVE TO THE SCREEN (compensating for rotation),
 * not the watch body, so it stays correct while Rotate Screen has turned the display 90°.
 */
object Heading {

    data class Reading(
        val azimuth: Float, // 0..360, 0 = north, the screen's "up" direction
        val pitch: Float,   // degrees, forward/back tilt relative to the screen
        val roll: Float,    // degrees, left/right tilt relative to the screen
    )

    private val rot = FloatArray(9)
    private val remapped = FloatArray(9)
    private val orient = FloatArray(3)

    /** Screen orientation from the user_rotation setting (written by Rotate Screen). */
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
}
