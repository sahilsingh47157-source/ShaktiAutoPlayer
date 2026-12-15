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

    companion object {
        const val ACTION_START = "com.shakti.autoplayer.DETECTION_START"
        const val ACTION_PAUSE = "com.shakti.autoplayer.DETECTION_PAUSE"
        const val ACTION_STOP = "com.shakti.autoplayer.DETECTION_STOP"
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        showPanel()
    }

    private fun showPanel() {
        if (panel != null) return

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(14, 12, 14, 12)
            setBackgroundColor(Color.rgb(30, 30, 30))
        }

        val heading = TextView(this).apply {
            text = "SHAKTI AUTO PLAYER"
            textSize = 14f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        status = TextView(this).apply {
            text = "Status: Ready"
            textSize = 12f
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            setPadding(4, 8, 4, 8)
        }

        val start = Button(this).apply {
            text = "START"
            setOnClickListener {
                sendControl(ACTION_START)
                status?.text = "Status: Detection ON"
            }
        }

        val pause = Button(this).apply {
            text = "PAUSE"
            setOnClickListener {
                sendControl(ACTION_PAUSE)
                status?.text = "Status: Paused"
            }
        }

        val stop = Button(this).apply {
            text = "STOP"
            setOnClickListener {
                sendControl(ACTION_STOP)
                status?.text = "Status: Stopped"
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
            x = 20
            y = 150
        }

        try {
            windowManager.addView(layout, params)
            panel = layout
        } catch (e: Exception) {
            stopSelf()
        }
    }

    private fun sendControl(action: String) {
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
