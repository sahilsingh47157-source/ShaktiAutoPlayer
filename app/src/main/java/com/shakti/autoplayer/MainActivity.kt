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
        private const val SCREEN_CAPTURE_REQUEST = 100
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
            setPadding(10, 25, 10, 25)
        }

        val accessibility = Button(this).apply {
            text = "ENABLE ACCESSIBILITY"
            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                )
            }
        }

        val overlay = Button(this).apply {
            text = "ENABLE FLOATING PANEL"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= 23 &&
                    !Settings.canDrawOverlays(this@MainActivity)
                ) {
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivityForResult(intent, OVERLAY_REQUEST)
                } else {
                    startFloatingPanel()
                }
            }
        }

        val enable = Button(this).apply {
            text = "ENABLE AUTO PLAYER"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= 23 &&
                    !Settings.canDrawOverlays(this@MainActivity)
                ) {
                    status.text = "Enable Floating Panel permission first"
                    return@setOnClickListener
                }

                requestScreenCapture()
            }
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(accessibility)
        layout.addView(overlay)
        layout.addView(enable)

        setContentView(layout)
    }

    private fun startFloatingPanel() {
        try {
            val intent = Intent(
                this,
                FloatingControlService::class.java
            )

            if (Build.VERSION.SDK_INT >= 26) {
                startForegroundService(intent)
            } else {
                startService(intent)
            }

            status.text = "Status: Floating panel enabled"

        } catch (e: Exception) {
            status.text = "Panel error: ${e.message}"
        }
    }

    private fun requestScreenCapture() {
        val manager = getSystemService(
            MEDIA_PROJECTION_SERVICE
        ) as MediaProjectionManager

        startActivityForResult(
            manager.createScreenCaptureIntent(),
            SCREEN_CAPTURE_REQUEST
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
                startFloatingPanel()
            }
        }

        if (requestCode == SCREEN_CAPTURE_REQUEST) {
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

                startFloatingPanel()
                status.text = "Status: Auto Player enabled"

            } else {
                status.text = "Status: Screen permission denied"
            }
        }
    }
}
