package com.shakti.autoplayer

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import java.util.concurrent.atomic.AtomicBoolean

class AutoTapService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: AutoTapService? = null

        private val tapInProgress = AtomicBoolean(false)

        fun tapOnce(x: Float, y: Float) {
            instance?.performTap(x, y)
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(
        event: AccessibilityEvent?
    ) {
        // Screen events handled separately.
    }

    override fun onInterrupt() {
        tapInProgress.set(false)
    }

    fun performTap(x: Float, y: Float) {

        if (!tapInProgress.compareAndSet(false, true)) {
            return
        }

        val path = Path().apply {
            moveTo(x, y)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(
                GestureDescription.StrokeDescription(
                    path,
                    0,
                    50
                )
            )
            .build()

        val dispatched = dispatchGesture(
            gesture,
            object : GestureResultCallback() {

                override fun onCompleted(
                    gestureDescription: GestureDescription?
                ) {
                    tapInProgress.set(false)
                }

                override fun onCancelled(
                    gestureDescription: GestureDescription?
                ) {
                    tapInProgress.set(false)
                }
            },
            null
        )

        if (!dispatched) {
            tapInProgress.set(false)
        }
    }

    override fun onDestroy() {
        instance = null
        tapInProgress.set(false)
        super.onDestroy()
    }
}
