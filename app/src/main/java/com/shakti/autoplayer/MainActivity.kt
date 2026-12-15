package com.shakti.autoplayer

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(30, 30, 30, 30)
            setBackgroundColor(Color.WHITE)
        }

        val title = TextView(this).apply {
            text = "SHAKTI AUTO PLAYER"
            textSize = 25f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
        }

        val status = TextView(this).apply {
            text = "Status: Ready"
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(10, 30, 10, 30)
        }

        val start = Button(this).apply {
            text = "START"
        }

        val stop = Button(this).apply {
            text = "STOP"
            isEnabled = false
        }

        layout.addView(title)
        layout.addView(status)
        layout.addView(start)
        layout.addView(stop)

        start.setOnClickListener {
            status.text = "Status: Ready for setup"
            start.isEnabled = false
            stop.isEnabled = true
        }

        stop.setOnClickListener {
            status.text = "Status: Stopped"
            start.isEnabled = true
            stop.isEnabled = false
        }

        setContentView(layout)
    }
}
