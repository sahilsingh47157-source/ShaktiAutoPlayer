package com.shakti.autoplayer

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.abs

object BoxAlignmentDetector {

    data class DetectionResult(
        val boxCenterX: Float,
        val targetCenterX: Float,
        val difference: Float,
        val aligned: Boolean,
        val detected: Boolean
    )

    // Target boundaries based on the supplied game screenshot.
    private const val TARGET_LEFT_RATIO = 0.244f
    private const val TARGET_RIGHT_RATIO = 0.754f

    // Moving box scan area.
    private const val SCAN_Y_RATIO = 0.768f

    // Alignment tolerance.
    private const val TOLERANCE_RATIO = 0.012f

    fun detect(bitmap: Bitmap): DetectionResult {

        val width = bitmap.width
        val height = bitmap.height

        val targetLeft =
            width * TARGET_LEFT_RATIO

        val targetRight =
            width * TARGET_RIGHT_RATIO

        val targetCenter =
            (targetLeft + targetRight) / 2f

        val scanY =
            (height * SCAN_Y_RATIO).toInt()
                .coerceIn(0, height - 1)

        var startX = -1
        var endX = -1
        var longestStart = -1
        var longestEnd = -1

        var longestWidth = 0

        for (x in 0 until width) {

            val pixel = bitmap.getPixel(x, scanY)

            val hsv = FloatArray(3)
            Color.colorToHSV(pixel, hsv)

            // Detect strongly colored box pixels.
            val isBoxPixel =
                hsv[1] > 0.55f &&
                hsv[2] > 0.30f

            if (isBoxPixel) {

                if (startX == -1) {
                    startX = x
                }

                endX = x

            } else {

                if (startX != -1) {

                    val segmentWidth =
                        endX - startX + 1

                    if (segmentWidth > longestWidth) {
                        longestWidth = segmentWidth
                        longestStart = startX
                        longestEnd = endX
                    }

                    startX = -1
                }
            }
        }

        if (startX != -1) {
            val segmentWidth = endX - startX + 1

            if (segmentWidth > longestWidth) {
                longestWidth = segmentWidth
                longestStart = startX
                longestEnd = endX
            }
        }

        if (longestStart == -1 || longestWidth < width * 0.10f) {
            return DetectionResult(
                0f,
                targetCenter,
                Float.MAX_VALUE,
                false,
                false
            )
        }

        val boxCenter =
            (longestStart + longestEnd) / 2f

        val difference =
            abs(boxCenter - targetCenter)

        val tolerance =
            width * TOLERANCE_RATIO

        return DetectionResult(
            boxCenterX = boxCenter,
            targetCenterX = targetCenter,
            difference = difference,
            aligned = difference <= tolerance,
            detected = true
        )
    }
}
