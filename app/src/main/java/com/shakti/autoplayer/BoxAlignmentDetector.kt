package com.shakti.autoplayer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

object BoxAlignmentDetector {

    data class DetectionResult(
        val detected: Boolean,
        val aligned: Boolean,
        val tapX: Float,
        val tapY: Float,
        val leftBoundary: Int,
        val rightBoundary: Int,
        val movingCenter: Float
    )

    private var previousCenter = -1f
    private var previousY = -1f
    private var lastTapTime = 0L
    private var armed = true

    fun detect(
        bitmap: Bitmap,
        context: Context
    ): DetectionResult {

        val width = bitmap.width
        val height = bitmap.height

        val prefs = context.getSharedPreferences(
            "shakti_settings",
            Context.MODE_PRIVATE
        )

        val scaleX = width.toFloat() /
            context.resources.displayMetrics.widthPixels

        val left = (
            prefs.getFloat("left_line", width * 0.35f) * scaleX
        ).toInt().coerceIn(0, width - 1)

        val right = (
            prefs.getFloat("right_line", width * 0.65f) * scaleX
        ).toInt().coerceIn(0, width - 1)

        val targetCenter = (left + right) / 2f

        if (right - left < 10) {
            return result(false, false, left, right)
        }

        var bestX = -1f
        var bestY = -1f
        var bestWidth = 0

        val minRun = 8
        val maxRun = (width * 0.35f).toInt()

        for (y in (height * 0.12f).toInt() until
            (height * 0.90f).toInt() step 2) {

            var runStart = -1

            for (x in 0 until width) {

                val pixel = bitmap.getPixel(x, y)

                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)

                val colorful =
                    maxOf(r, g, b) > 150 &&
                    maxOf(r, g, b) - minOf(r, g, b) > 65

                if (colorful) {
                    if (runStart == -1) runStart = x
                } else if (runStart != -1) {

                    val runWidth = x - runStart

                    if (runWidth in minRun..maxRun &&
                        runWidth > bestWidth) {

                        val center = (runStart + x) / 2f

                        val yMatches =
                            previousY < 0 ||
                            abs(y - previousY) < 35

                        val xMatches =
                            previousCenter < 0 ||
                            abs(center - previousCenter) < width * 0.25f

                        if (yMatches && xMatches) {
                            bestWidth = runWidth
                            bestX = center
                            bestY = y.toFloat()
                        }
                    }

                    runStart = -1
                }
            }
        }

        if (bestX < 0) {
            return result(false, false, left, right)
        }

        val now = System.currentTimeMillis()
        var shouldTap = false

        if (previousCenter >= 0) {

            val crossedCenter =
                (previousCenter < targetCenter &&
                 bestX >= targetCenter) ||
                (previousCenter > targetCenter &&
                 bestX <= targetCenter)

            if (crossedCenter && armed &&
                now - lastTapTime > 700) {

                shouldTap = true
                armed = false
                lastTapTime = now
            }
        }

        if (abs(bestX - targetCenter) >
            (right - left) / 2f + 20f) {
            armed = true
        }

        previousCenter = bestX
        previousY = bestY

        return DetectionResult(
            detected = true,
            aligned = shouldTap,
            tapX = targetCenter,
            tapY = bestY,
            leftBoundary = left,
            rightBoundary = right,
            movingCenter = bestX
        )
    }

    private fun result(
        detected: Boolean,
        aligned: Boolean,
        left: Int,
        right: Int
    ) = DetectionResult(
        detected = detected,
        aligned = aligned,
        tapX = 0f,
        tapY = 0f,
        leftBoundary = left,
        rightBoundary = right,
        movingCenter = 0f
    )
}
