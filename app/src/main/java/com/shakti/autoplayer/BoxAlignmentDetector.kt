package com.shakti.autoplayer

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

    fun detect(bitmap: Bitmap): DetectionResult {

        val prefs = AppContext.instance
            ?.getSharedPreferences("shakti_settings", 0)

        val width = bitmap.width
        val height = bitmap.height

        val leftSaved = prefs?.getFloat("left_line", width * 0.35f)
            ?: width * 0.35f

        val rightSaved = prefs?.getFloat("right_line", width * 0.65f)
            ?: width * 0.65f

        val scaleX = width / AppContext.screenWidth.toFloat()

        val left = (minOf(leftSaved, rightSaved) * scaleX).toInt()
        val right = (maxOf(leftSaved, rightSaved) * scaleX).toInt()

        if (right <= left || right - left < 10) {
            return notDetected(left, right)
        }

        val centerX = (left + right) / 2

        val scanRadius = 8
        val startY = (height * 0.12f).toInt()
        val endY = (height * 0.90f).toInt()

        var bestY = -1
        var bestScore = 0

        for (y in startY until endY step 2) {

            var score = 0

            for (x in (centerX - scanRadius).coerceAtLeast(0)..
                (centerX + scanRadius).coerceAtMost(width - 1)) {

                val pixel = bitmap.getPixel(x, y)

                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)

                val maxColor = maxOf(r, g, b)
                val minColor = minOf(r, g, b)

                val colorful =
                    maxColor > 150 &&
                    maxColor - minColor > 65

                if (colorful) score++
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
