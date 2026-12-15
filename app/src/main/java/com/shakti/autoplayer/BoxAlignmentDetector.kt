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
    private var previousTime = 0L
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

        val display = context.resources.displayMetrics

        val scaleX = width.toFloat() / display.widthPixels
        val scaleY = height.toFloat() / display.heightPixels

        val leftSaved = prefs.getFloat(
            "left_line",
            display.widthPixels * 0.35f
        )

        val rightSaved = prefs.getFloat(
            "right_line",
            display.widthPixels * 0.65f
        )

        val trackSaved = prefs.getFloat(
            "track_y",
            display.heightPixels * 0.55f
        )

        val left = (minOf(leftSaved, rightSaved) * scaleX)
            .toInt().coerceIn(0, width - 1)

        val right = (maxOf(leftSaved, rightSaved) * scaleX)
            .toInt().coerceIn(0, width - 1)

        val trackY = (trackSaved * scaleY)
            .toInt().coerceIn(0, height - 1)

        if (right - left < 10) {
            return notDetected(left, right)
        }

        val targetCenter = (left + right) / 2f

        val searchTop = (trackY - 18).coerceAtLeast(0)
        val searchBottom = (trackY + 18).coerceAtMost(height - 1)

        var bestX = -1f
        var bestY = -1f
        var bestWidth = 0

        val minRun = 8
        val maxRun = (width * 0.35f).toInt()

        for (y in searchTop..searchBottom step 2) {

            var runStart = -1

            for (x in 0..width) {

                var colorful = false

                if (x < width) {
                    val pixel = bitmap.getPixel(x, y)

                    val r = Color.red(pixel)
                    val g = Color.green(pixel)
                    val b = Color.blue(pixel)

                    colorful =
                        maxOf(r, g, b) > 150 &&
                        maxOf(r, g, b) - minOf(r, g, b) > 65
                }

                if (colorful && runStart == -1) {
                    runStart = x
                }

                if (!colorful && runStart != -1) {

                    val runWidth = x - runStart

                    if (runWidth in minRun..maxRun) {

                        val center = (runStart + x) / 2f

                        val recent =
                            System.currentTimeMillis() - previousTime < 500

                        val yMatches =
                            previousY < 0 ||
                            !recent ||
                            abs(y - previousY) < 20

                        val xMatches =
                            previousCenter < 0 ||
                            !recent ||
                            abs(center - previousCenter) < width * 0.20f

                        if (yMatches && xMatches &&
                            runWidth > bestWidth) {

                            bestWidth = runWidth
                            bestX = center
                            bestY = y.toFloat()
                        }
                    }

                    runStart = -1
                }
            }
        }

        val now = System.currentTimeMillis()

        if (bestX < 0) {
            if (now - previousTime > 500) {
                previousCenter = -1f
                previousY = -1f
            }
            return notDetected(left, right)
        }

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
        previousTime = now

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

    private fun notDetected(
        left: Int,
        right: Int
    ) = DetectionResult(
        detected = false,
        aligned = false,
        tapX = 0f,
        tapY = 0f,
        leftBoundary = left,
        rightBoundary = right,
        movingCenter = 0f
    )
}
