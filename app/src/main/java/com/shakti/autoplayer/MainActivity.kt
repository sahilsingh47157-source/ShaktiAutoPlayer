package com.shakti.autoplayer

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color

class MainActivity : Activity() {

    private lateinit var status: TextView

    companion object {
        private const val CAPTURE_REQUEST = 100
        private const val OVERLAY_REQUEST = 101
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(25, 25, 25, 25)
            setBackgroundColor(Color.WHITE)
        }

        val title = TextView(this).apply {
            text = "SHAKTI AUTO PLAYER"
            textSize = 25f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
        }

        status = TextView(this).apply {
            text = "Status: Ready"
            textSize = 16f
            setTextColor(Color.DKGRAY)
            gravity = Gravity.CENTER
            setPadding(10, 20, 10, 20)
        }

        val accessibility = Button(this).apply {
            text = "1. ENABLE ACCESSIBILITY"
            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                )
            }
        }

        val overlay = Button(this).apply {
            text = "2. ENABLE FLOATING PANEL"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= 23 &&
                    !Settings.canDrawOverlays(this@MainActivity)
                ) {
                    startActivityForResult(
                        Intent(
                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:$packageName")
                        ),
                        OVERLAY_REQUEST
                    )
                } else {
                    enableFloatingPanel()
                }
            }
        }

        val start = Button(this).apply {
            text = "3. ENABLE AUTO PLAYER"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= 23 &&
                    !Settings.canDrawOverlays(this@MainActivity)
                ) {
                    status.text = "First enable Floating Panel permission"
                    return@setOnClickListener
                }

                requestCapture()
            }
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(accessibility)
        layout.addView(overlay)
        layout.addView(start)

        setContentView(layout)
    }

    private fun enableFloatingPanel() {
        try {
            startService(
                Intent(this, FloatingControlService::class.java)
            )
            status.text = "Floating Panel enabled"
        } catch (e: Exception) {
            status.text = "Panel error: ${e.message}"
        }
    }

    private fun requestCapture() {
        val manager = getSystemService(
            MEDIA_PROJECTION_SERVICE
        ) as MediaProjectionManager

        startActivityForResult(
            manager.createScreenCaptureIntent(),
            CAPTURE_REQUEST
        )
    }

    @Deprecated("Deprecated Android API")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == OVERLAY_REQUEST) {
            if (Build.VERSION.SDK_INT < 23 ||
                Settings.canDrawOverlays(this)
            ) {
                enableFloatingPanel()
            }
        }

        if (requestCode == CAPTURE_REQUEST) {
            if (resultCode == RESULT_OK && data != null) {

                val serviceIntent = Intent(
                    this,
                    ScreenCaptureService::class.java
                ).apply {
                    action = ScreenCaptureService.ACTION_START
                    putExtra(
                        ScreenCaptureService.EXTRA_RESULT_CODE,
                        resultCode
                    )
                    putExtra(
                        ScreenCaptureService.EXTRA_DATA,
                        data
                    )
                }

                if (Build.VERSION.SDK_INT >= 26) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }

                enableFloatingPanel()
                status.text = "Screen capture enabled"
            } else {
                status.text = "Screen permission denied"
            }
        }
    }
}
