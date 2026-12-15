package com.shakti.autoplayer

import android.app.Service
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import kotlin.math.abs

class CalibrationOverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private var calibrationView: CalibrationView? = null

    override fun onCreate() {
        super.onCreate()

        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        val view = CalibrationView()
        calibrationView = view

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= 26)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.START

        try {
            windowManager.addView(view, params)
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Overlay error: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
            stopSelf()
        }
    }

    private inner class CalibrationView :
        View(this@CalibrationOverlayService) {

        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        private var leftX = 0f
        private var rightX = 0f
        private var trackY = 0f

        private var activeLine = 0
        private var initialized = false

        private val prefs by lazy {
            getSharedPreferences(
                "shakti_settings",
                MODE_PRIVATE
            )
        }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)

            if (!initialized) {
                leftX = prefs.getFloat("left_line", width * 0.35f)
                rightX = prefs.getFloat("right_line", width * 0.65f)
                trackY = prefs.getFloat("track_y", height * 0.55f)
                initialized = true
            }

            paint.color = Color.YELLOW
            paint.strokeWidth = 6f
            canvas.drawLine(
                leftX, 0f,
                leftX, height.toFloat(),
                paint
            )

            paint.color = Color.CYAN
            canvas.drawLine(
                rightX, 0f,
                rightX, height.toFloat(),
                paint
            )

            paint.color = Color.MAGENTA
            paint.strokeWidth = 5f
            canvas.drawLine(
                0f, trackY,
                width.toFloat(), trackY,
                paint
            )

            paint.color = Color.argb(220, 0, 0, 0)
            canvas.drawRect(
                0f, 0f,
                width.toFloat(), 115f,
                paint
            )

            paint.color = Color.WHITE
            paint.textSize = 25f
            canvas.drawText(
                "DRAG YELLOW / BLUE / PINK LINES",
                15f, 35f, paint
            )

            paint.color = Color.GREEN
            paint.textSize = 32f
            canvas.drawText(
                "DONE",
                width - 125f, 85f, paint
            )
        }

        override fun onTouchEvent(event: MotionEvent): Boolean {

            when (event.action) {

                MotionEvent.ACTION_DOWN -> {

                    if (event.y < 115f &&
                        event.x > width - 170f) {
                        saveLines()
                        stopSelf()
                        return true
                    }

                    val distances = listOf(
                        abs(event.x - leftX),
                        abs(event.x - rightX),
                        abs(event.y - trackY)
                    )

                    activeLine = distances.indexOf(
                        distances.minOrNull() ?: 0f
                    ) + 1

                    moveLine(event.x, event.y)
                    return true
                }

                MotionEvent.ACTION_MOVE -> {
                    moveLine(event.x, event.y)
                    return true
                }

                MotionEvent.ACTION_UP,
                MotionEvent.ACTION_CANCEL -> {
                    activeLine = 0
                    return true
                }
            }

            return true
        }

        private fun moveLine(x: Float, y: Float) {

            when (activeLine) {
                1 -> leftX = x.coerceIn(0f, width.toFloat())
                2 -> rightX = x.coerceIn(0f, width.toFloat())
                3 -> trackY = y.coerceIn(115f, height.toFloat())
            }

            invalidate()
        }

        private fun saveLines() {

            val left = minOf(leftX, rightX)
            val right = maxOf(leftX, rightX)

            prefs.edit()
                .putFloat("left_line", left)
                .putFloat("right_line", right)
                .putFloat("track_y", trackY)
                .apply()

            Toast.makeText(
                this@CalibrationOverlayService,
                "All three lines saved",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onDestroy() {
        calibrationView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }

        calibrationView = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
