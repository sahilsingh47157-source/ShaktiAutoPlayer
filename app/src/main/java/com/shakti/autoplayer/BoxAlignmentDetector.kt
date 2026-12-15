package com.shakti.autoplayer

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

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
    }

    data class DetectionResult(
        val movingBox: Box?,
        val fixedBox: Box?,
        val difference: Float,
        val aligned: Boolean,
        val detected: Boolean
    )

    fun detect(bitmap: Bitmap): DetectionResult {

        val width = bitmap.width
        val height = bitmap.height

        val leftLimit = (width * 0.20f).toInt()
        val rightLimit = (width * 0.80f).toInt()

        val startY = (height * 0.70f).toInt()
        val endY = (height * 0.90f).toInt()

        val rows = mutableListOf<Box>()

        for (y in startY until endY) {

            var left = -1
            var right = -1

            for (x in leftLimit until rightLimit) {

                val pixel = bitmap.getPixel(x, y)

                val hsv = FloatArray(3)
                Color.colorToHSV(pixel, hsv)

                // Ignore background and detect colored box pixels.
                if (hsv[1] > 0.25f && hsv[2] > 0.25f) {

                    if (left == -1) left = x
                    right = x
                }
            }

            if (left >= 0 && right - left > width * 0.10f) {
                rows.add(Box(left, right, y, y))
            }
        }

        if (rows.isEmpty()) {
            return DetectionResult(
                null, null, Float.MAX_VALUE, false, false
            )
        }

        val groups = mutableListOf<Box>()

        var current = rows.first()

        for (row in rows.drop(1)) {

            if (row.top <= current.bottom + 2) {
                current = Box(
                    minOf(current.left, row.left),
                    maxOf(current.right, row.right),
                    current.top,
                    row.bottom
                )
            } else {
                groups.add(current)
                current = row
            }
        }

        groups.add(current)

        val boxes = groups.filter {
            it.width > width * 0.15f &&
            it.bottom - it.top > 5
        }.sortedByDescending { it.bottom }

        if (boxes.size < 2) {
            return DetectionResult(
                null, null, Float.MAX_VALUE, false, false
            )
        }

        val fixed = boxes[0]
        val moving = boxes[1]

        val difference = abs(
            fixed.centerX - moving.centerX
        )

        val aligned = difference <= width * 0.01f

        return DetectionResult(
            moving,
            fixed,
            difference,
            aligned,
            true
        )
    }
}
