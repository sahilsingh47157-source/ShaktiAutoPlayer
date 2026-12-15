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

        val width = bitmap.width
        val height = bitmap.height

        val startX = (width * 0.10f).toInt()
        val endX = (width * 0.95f).toInt()
        val startY = (height * 0.60f).toInt()
        val endY = (height * 0.95f).toInt()

        // Find vertical dotted boundaries.
        val candidates = mutableListOf<Int>()

        for (x in startX until endX) {

            var blackCount = 0

            for (y in startY until endY step 4) {
                val pixel = bitmap.getPixel(x, y)

                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)

                if (r < 55 && g < 55 && b < 55) {
                    blackCount++
                }
            }

            if (blackCount in 3..25) {
                candidates.add(x)
            }
        }

        if (candidates.size < 2) {
            return notDetected()
        }

        // Choose the widest pair of candidate boundaries.
        val left = candidates.first()
        val right = candidates.last()

        if (right - left < width * 0.10f) {
            return notDetected()
        }

        // Find the colored moving bar.
        val targetY = (height * 0.78f).toInt()

        var minX = -1
        var maxX = -1
        var sumX = 0L
        var count = 0

        for (x in startX until endX) {

            val pixel = bitmap.getPixel(x, targetY)

            val r = Color.red(pixel)
            val g = Color.green(pixel)
            val b = Color.blue(pixel)

            val maxColor = maxOf(r, g, b)
            val minColor = minOf(r, g, b)

            val colored =
                maxColor > 120 &&
                maxColor - minColor > 40

            if (colored) {
                if (minX == -1) minX = x
                maxX = x
                sumX += x
                count++
            }
        }

        if (count < 5 || minX == -1 || maxX == -1) {
            return notDetected()
        }

        val center = sumX.toFloat() / count

        val aligned =
            minX >= left &&
            maxX <= right

        return DetectionResult(
            detected = true,
            aligned = aligned,
            tapX = center,
            tapY = targetY.toFloat(),
            leftBoundary = left,
            rightBoundary = right,
            movingCenter = center
        )
    }

    private fun notDetected() = DetectionResult(
        detected = false,
        aligned = false,
        tapX = 0f,
        tapY = 0f,
        leftBoundary = -1,
        rightBoundary = -1,
        movingCenter = 0f
    )
}
