package com.shakti.autoplayer

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.util.Log
import android.widget.Toast

class ScreenCaptureService : Service() {

    companion object {
        const val ACTION_START =
            "com.shakti.autoplayer.START_CAPTURE"

        const val ACTION_STOP =
            "com.shakti.autoplayer.STOP_CAPTURE"

        const val ACTION_DETECTION_START =
            "com.shakti.autoplayer.DETECTION_START"

        const val ACTION_DETECTION_PAUSE =
            "com.shakti.autoplayer.DETECTION_PAUSE"

        const val ACTION_DETECTION_STOP =
            "com.shakti.autoplayer.DETECTION_STOP"

        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "result_data"

        private const val CHANNEL_ID = "shakti_capture"
        private const val NOTIFICATION_ID = 1001
        private const val TAG = "ShaktiAutoPlayer"
    }

    private var projection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private var workerThread: HandlerThread? = null
    private var workerHandler: Handler? = null

    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var isStopping = false

    @Volatile
    private var isPaused = true

    private var lastFrameTime = 0L

    override fun onCreate() {
        super.onCreate()

        createNotificationChannel()

        workerThread = HandlerThread("ShaktiScreenCapture")
        workerThread?.start()

        workerHandler = Handler(workerThread!!.looper)
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            ACTION_START -> {

                if (projection != null) {
                    showToast("Screen capture already active")
                    return START_NOT_STICKY
                }

                isStopping = false
                isPaused = true

                val resultCode = intent.getIntExtra(
                    EXTRA_RESULT_CODE,
                    0
                )

                val data: Intent? =
                    if (Build.VERSION.SDK_INT >= 33) {
                        intent.getParcelableExtra(
                            EXTRA_DATA,
                            Intent::class.java
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(EXTRA_DATA)
                    }

                if (resultCode == Activity.RESULT_OK && data != null) {
                    startForegroundNotification()
                    startCapture(resultCode, data)
                } else {
                    stopSelf()
                }
            }

            ACTION_DETECTION_START -> {
                if (projection != null && !isStopping) {
                    isPaused = false
                    showToast("Detection started")
                } else {
                    showToast("First enable screen capture")
                }
            }

            ACTION_DETECTION_PAUSE -> {
                isPaused = true
                showToast("Detection paused")
            }

            ACTION_DETECTION_STOP -> {
                isPaused = true
                showToast("Detection stopped")
            }

            ACTION_STOP -> {
                stopCapture()
            }
        }

        return START_NOT_STICKY
    }

    private fun startForegroundNotification() {

        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Shakti Auto Player")
            .setContentText("Screen capture is active")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true)
            .build()

        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun startCapture(
        resultCode: Int,
        data: Intent
    ) {

        try {
            val manager = getSystemService(
                MEDIA_PROJECTION_SERVICE
            ) as MediaProjectionManager

            val mediaProjection = manager.getMediaProjection(
                resultCode,
                data
            )

            projection = mediaProjection

            val metrics = resources.displayMetrics
            val width = metrics.widthPixels
            val height = metrics.heightPixels
            val density = metrics.densityDpi

            mediaProjection.registerCallback(
                object : MediaProjection.Callback() {
                    override fun onStop() {
                        stopCapture()
                    }
                },
                workerHandler
            )

            imageReader = ImageReader.newInstance(
                width,
                height,
                PixelFormat.RGBA_8888,
                2
            )

            imageReader?.setOnImageAvailableListener(
                { reader ->
                    processFrame(reader)
                },
                workerHandler
            )

            virtualDisplay = mediaProjection.createVirtualDisplay(
                "ShaktiAutoPlayerDisplay",
                width,
                height,
                density,
                DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
                imageReader?.surface,
                null,
                workerHandler
            )

            showToast("Screen capture ready. Press START.")

        } catch (e: Exception) {
            Log.e(TAG, "Capture error", e)
            showToast("Capture error: ${e.message}")
            stopCapture()
        }
    }

    private fun processFrame(reader: ImageReader) {

        var image: Image? = null
        var fullBitmap: Bitmap? = null
        var screenBitmap: Bitmap? = null

        try {
            image = reader.acquireLatestImage() ?: return

            if (isStopping || isPaused) return

            val now = System.currentTimeMillis()

            if (now - lastFrameTime < 100) return

            lastFrameTime = now

            val plane = image.planes[0]
            val buffer = plane.buffer

            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride

            val width = image.width
            val height = image.height

            val rowPadding =
                rowStride - pixelStride * width

            val bitmapWidth =
                width + rowPadding / pixelStride

            fullBitmap = Bitmap.createBitmap(
                bitmapWidth,
                height,
                Bitmap.Config.ARGB_8888
            )

            fullBitmap.copyPixelsFromBuffer(buffer)

            screenBitmap = Bitmap.createBitmap(
                fullBitmap,
                0,
                0,
                width,
                height
            )

            val bitmap = screenBitmap ?: return

            val result = BoxAlignmentDetector.detect(
                bitmap,
                this@ScreenCaptureService
            )

            if (result.detected) {

                Log.d(
                    TAG,
                    "DETECTED=${result.detected}, " +
                    "ALIGNED=${result.aligned}, " +
                    "LEFT=${result.leftBoundary}, " +
                    "RIGHT=${result.rightBoundary}, " +
                    "MOVING_CENTER=${result.movingCenter}, " +
                    "TAP_X=${result.tapX}, " +
                    "TAP_Y=${result.tapY}"
                )

                if (result.aligned && !isPaused && !isStopping) {

                    if (AutoTapService.instance != null) {

                        AutoTapService.tapOnce(
                            result.tapX,
                            result.tapY
                        )

                        Log.d(TAG, "AUTO TAP REQUESTED")

                    } else {

                        Log.w(
                            TAG,
                            "Accessibility service is not connected"
                        )
                    }
                }

            } else {

                Log.d(TAG, "Waiting for moving bar")
            }

        } catch (e: Exception) {

            Log.e(TAG, "Frame processing error", e)

        } finally {

            screenBitmap?.recycle()
            fullBitmap?.recycle()
            image?.close()
        }
    }

    private fun stopCapture() {

        if (isStopping) return

        isStopping = true
        isPaused = true

        try {
            imageReader?.setOnImageAvailableListener(null, null)

            virtualDisplay?.release()
            virtualDisplay = null

            imageReader?.close()
            imageReader = null

            val oldProjection = projection
            projection = null

            oldProjection?.stop()

            stopForeground(STOP_FOREGROUND_REMOVE)

        } catch (e: Exception) {

            Log.e(TAG, "Stop error", e)

        } finally {

            stopSelf()
            showToast("Screen capture stopped")
        }
    }

    private fun createNotificationChannel() {

        if (Build.VERSION.SDK_INT >= 26) {

            val channel = NotificationChannel(
                CHANNEL_ID,
                "Shakti Screen Capture",
                NotificationManager.IMPORTANCE_LOW
            )

            getSystemService(NotificationManager::class.java)
                .createNotificationChannel(channel)
        }
    }

    private fun showToast(message: String) {

        mainHandler.post {
            Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    override fun onDestroy() {

        if (!isStopping) {

            isStopping = true

            virtualDisplay?.release()
            imageReader?.close()
            projection?.stop()

            virtualDisplay = null
            imageReader = null
            projection = null
        }

        workerThread?.quitSafely()

        workerThread = null
        workerHandler = null

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
