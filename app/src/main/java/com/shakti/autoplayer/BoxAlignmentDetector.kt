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

        val yStart = (height * 0.60f).toInt()
        val yEnd = (height * 0.95f).toInt()

        var leftLine = -1
        var rightLine = -1

        // Find two vertical dotted black lines.
        for (x in (width * 0.10f).toInt() until (width * 0.95f).toInt()) {

            var blackCount = 0

            for (y in yStart until yEnd step 4) {
                val pixel = bitmap.getPixel(x, y)

                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)

                if (r < 55 && g < 55 && b < 55) {
                    blackCount++
                }
            }

            if (blackCount >= 3) {
                if (leftLine == -1) {
                    leftLine = x
                } else {
                    rightLine = x
                }
            }
        }

        if (leftLine == -1 || rightLine == -1) {
            return notDetected()
        }

        // Find moving colored bar.
        val targetY = (height * 0.78f).toInt()

        var sumX = 0L
        var count = 0

        for (x in 0 until width) {
            val pixel = bitmap.getPixel(x, targetY)

            val r = Color.red(pixel)
            val g = Color.green(pixel)
            val b = Color.blue(pixel)

            val colored =
                maxOf(r, g, b) > 120 &&
                (maxOf(r, g, b) - minOf(r, g, b)) > 45

            if (colored) {
                sumX += x
                count++
            }
        }

        if (count < 5) {
            return notDetected()
        }

        val center = sumX.toFloat() / count

        val aligned =
            center > leftLine &&
            center < rightLine

        return DetectionResult(
            detected = true,
            aligned = aligned,
            tapX = center,
            tapY = targetY.toFloat(),
            leftBoundary = leftLine,
            rightBoundary = rightLine,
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
