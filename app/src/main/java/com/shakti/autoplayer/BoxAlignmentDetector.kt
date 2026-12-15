package com.shakti.autoplayer

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color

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

        val leftSaved = prefs.getFloat(
            "left_line", width * 0.35f
        )
        val rightSaved = prefs.getFloat(
            "right_line", width * 0.65f
        )

        val left = minOf(leftSaved, rightSaved)
            .toInt().coerceIn(0, width - 1)

        val right = maxOf(leftSaved, rightSaved)
            .toInt().coerceIn(0, width - 1)

        if (right - left < 10) {
            return notDetected(left, right)
        }

        val centerX = (left + right) / 2
        val scanRadius = 12

        val startY = (height * 0.12f).toInt()
        val endY = (height * 0.90f).toInt()

        var bestY = -1
        var bestScore = 0

        for (y in startY until endY step 2) {

            var score = 0

            val fromX = (centerX - scanRadius).coerceAtLeast(0)
            val toX = (centerX + scanRadius).coerceAtMost(width - 1)

            for (x in fromX..toX) {

                val pixel = bitmap.getPixel(x, y)

                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)

                val maxColor = maxOf(r, g, b)
                val minColor = minOf(r, g, b)

                if (maxColor > 150 && maxColor - minColor > 65) {
                    score++
                }
            }

            if (score > bestScore) {
                bestScore = score
                bestY = y
            }
        }

        if (bestScore < 4 || bestY < 0) {
            return notDetected(left, right)
        }

        return DetectionResult(
            detected = true,
            aligned = true,
            tapX = centerX.toFloat(),
            tapY = bestY.toFloat(),
            leftBoundary = left,
            rightBoundary = right,
            movingCenter = centerX.toFloat()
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
