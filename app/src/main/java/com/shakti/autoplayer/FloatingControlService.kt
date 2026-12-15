package com.shakti.autoplayer

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class FloatingControlService : Service() {

    private lateinit var windowManager: WindowManager
    private var panel: LinearLayout? = null
    private var status: TextView? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showPanel()
    }

    private fun showPanel() {
        if (panel != null) return

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(12, 10, 12, 10)
            setBackgroundColor(Color.rgb(30, 30, 30))
        }

        val heading = TextView(this).apply {
            text = "SHAKTI AUTO PLAYER"
            textSize = 14f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        status = TextView(this).apply {
            text = "READY"
            textSize = 13f
            setTextColor(Color.GREEN)
            gravity = Gravity.CENTER
            setPadding(5, 8, 5, 8)
        }

        val setLines = Button(this).apply {
            text = "SET LINES"
            setOnClickListener {
                try {
                    startService(
                        Intent(
                            this@FloatingControlService,
                            CalibrationOverlayService::class.java
                        )
                    )
                    status?.text = "ADJUST LINES"
                } catch (e: Exception) {
                    status?.text = "LINE ERROR"
                }
            }
        }

        val start = Button(this).apply {
            text = "START"
            setOnClickListener {
                sendAction(ScreenCaptureService.ACTION_DETECTION_START)
                status?.text = "RUNNING"
            }
        }

        val pause = Button(this).apply {
            text = "PAUSE"
            setOnClickListener {
                sendAction(ScreenCaptureService.ACTION_DETECTION_PAUSE)
                status?.text = "PAUSED"
            }
        }

        val stop = Button(this).apply {
            text = "STOP"
            setOnClickListener {
                sendAction(ScreenCaptureService.ACTION_DETECTION_STOP)
                status?.text = "STOPPED"
            }
        }

        val close = Button(this).apply {
            text = "CLOSE PANEL"
            setOnClickListener {
                stopSelf()
            }
        }

        layout.addView(heading)
        layout.addView(status)
        layout.addView(setLines)
        layout.addView(start)
        layout.addView(pause)
        layout.addView(stop)
        layout.addView(close)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= 26)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 15
            y = 150
        }

        try {
            windowManager.addView(layout, params)
            panel = layout
        } catch (e: Exception) {
            stopSelf()
        }
    }

    private fun sendAction(action: String) {
        val intent = Intent(this, ScreenCaptureService::class.java)
        intent.action = action
        startService(intent)
    }

    override fun onDestroy() {
        panel?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {
            }
        }
        panel = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
