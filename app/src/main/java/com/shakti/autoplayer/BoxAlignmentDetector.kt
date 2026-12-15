package com.shakti.autoplayer

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs
import kotlin.math.sqrt

object BoxAlignmentDetector {

    data class Box(
        val left: Int,
        val right: Int,
        val top: Int,
        val bottom: Int
    ) {
        val centerX: Float
            get() = (left + right) / 2f

        val width: Int
            get() = right - left + 1

        val height: Int
            get() = bottom - top + 1
    }

    data class DetectionResult(
        val movingBox: Box?,
        val fixedBox: Box?,
        val difference: Float,
        val aligned: Boolean,
        val detected: Boolean
    )

    private data class RowRun(
        val left: Int,
        val right: Int,
        val y: Int
    )

    fun detect(bitmap: Bitmap): DetectionResult {

        val width = bitmap.width
        val height = bitmap.height

        val leftLimit = (width * 0.15f).toInt()
        val rightLimit = (width * 0.98f).toInt()

        val startY = (height * 0.70f).toInt()
        val endY = (height * 0.91f).toInt()

        val rows = mutableListOf<RowRun>()

        for (y in startY until endY) {

            // Background color sample from the left edge.
            val bgX = (width * 0.05f).toInt()
            val background = bitmap.getPixel(bgX, y)

            var bestLeft = -1
            var bestRight = -1

            var runLeft = -1
            var lastDifferent = -1

            for (x in leftLimit until rightLimit) {

                val pixel = bitmap.getPixel(x, y)

                val r1 = Color.red(pixel)
                val g1 = Color.green(pixel)
                val b1 = Color.blue(pixel)

                val r2 = Color.red(background)
                val g2 = Color.green(background)
                val b2 = Color.blue(background)

                val distance = sqrt(
                    ((r1 - r2) * (r1 - r2) +
                    (g1 - g2) * (g1 - g2) +
                    (b1 - b2) * (b1 - b2)).toFloat()
                )

                if (distance > 45f) {

                    if (runLeft == -1) {
                        runLeft = x
                    }

                    lastDifferent = x

                } else if (
                    runLeft != -1 &&
                    x - lastDifferent > 3
                ) {

                    if (
                        lastDifferent - runLeft >
                        bestRight - bestLeft
                    ) {
                        bestLeft = runLeft
                        bestRight = lastDifferent
                    }

                    runLeft = -1
                }
            }

            if (
                runLeft != -1 &&
                lastDifferent - runLeft >
                bestRight - bestLeft
            ) {
                bestLeft = runLeft
                bestRight = lastDifferent
            }

            if (
                bestLeft >= 0 &&
                bestRight - bestLeft > width * 0.15f
            ) {
                rows.add(
                    RowRun(bestLeft, bestRight, y)
                )
            }
        }

        if (rows.isEmpty()) {
            return notDetected()
        }

        val groups = mutableListOf<Box>()

        var current = Box(
            rows.first().left,
            rows.first().right,
            rows.first().y,
            rows.first().y
        )

        for (row in rows.drop(1)) {

            val closeRows = row.y <= current.bottom + 3

            val similarPosition =
                row.left <= current.right + 15 &&
                row.right >= current.left - 15

            if (closeRows && similarPosition) {

                current = Box(
                    minOf(current.left, row.left),
                    maxOf(current.right, row.right),
                    current.top,
                    row.y
                )

            } else {

                groups.add(current)

                current = Box(
                    row.left,
                    row.right,
                    row.y,
                    row.y
                )
            }
        }

        groups.add(current)

        val boxes = groups.filter {
            it.width > width * 0.15f &&
            it.height > 5
        }.sortedByDescending {
            it.bottom
        }

        if (boxes.size < 2) {
            return notDetected()
        }

        // Lower bar is treated as fixed.
        val fixed = boxes[0]

        // Upper bar is treated as moving.
        val moving = boxes[1]

        val difference = abs(
            fixed.centerX - moving.centerX
        )

        val aligned = difference <= width * 0.01f

        return DetectionResult(
            movingBox = moving,
            fixedBox = fixed,
            difference = difference,
            aligned = aligned,
            detected = true
        )
    }

    private fun notDetected(): DetectionResult {
        return DetectionResult(
            movingBox = null,
            fixedBox = null,
            difference = Float.MAX_VALUE,
            aligned = false,
            detected = false
        )
    }
}
