package com.example.autoklikgambar

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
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
import android.util.DisplayMetrics
import android.view.WindowManager

class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var reader: ImageReader? = null
    private var display: VirtualDisplay? = null
    private var worker: HandlerThread? = null
    private var handler: Handler? = null
    private var target: Bitmap? = null
    private var interval = 1000L
    private var threshold = 0.88f
    private var lastTapAt = 0L
    private var running = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) { stopSelf(); return START_NOT_STICKY }
        startForeground(NOTIFICATION_ID, notification())
        try {
            val uri = android.net.Uri.parse(intent.getStringExtra(EXTRA_TARGET_URI) ?: "")
            target = contentResolver.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it) }
                ?: throw IllegalStateException("Gambar target tidak bisa dibaca")
            threshold = intent.getFloatExtra(EXTRA_THRESHOLD, 0.88f).coerceIn(0.5f, 0.99f)
            interval = intent.getLongExtra(EXTRA_INTERVAL, 1000L).coerceIn(300L, 10000L)
            val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
            val data = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(EXTRA_DATA, Intent::class.java)
                else @Suppress("DEPRECATION") intent.getParcelableExtra(EXTRA_DATA)
            if (data == null) throw IllegalStateException("Data izin rekam layar tidak tersedia")
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            projection = manager.getMediaProjection(resultCode, data)
            beginCapture()
        } catch (e: Exception) {
            android.util.Log.e("AutoKlik", "Tidak dapat memulai pemindaian", e)
            stopCapture()
            stopSelf()
        }
        return START_NOT_STICKY
    }

    private fun beginCapture() {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        reader = ImageReader.newInstance(metrics.widthPixels, metrics.heightPixels, PixelFormat.RGBA_8888, 2)
        worker = HandlerThread("AutoKlikScanner").also { it.start() }
        handler = Handler(worker!!.looper)
        projection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() { stopCapture(); stopSelf() }
        }, handler)
        display = projection?.createVirtualDisplay(
            "AutoKlikScreen", metrics.widthPixels, metrics.heightPixels, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, reader!!.surface, null, handler
        )
        running = true
        handler?.post(scanTask)
    }

    private val scanTask = object : Runnable {
        override fun run() {
            if (!running) return
            var image: Image? = null
            try {
                image = reader?.acquireLatestImage()
                if (image != null) {
                    val plane = image.planes[0]
                    val paddedWidth = image.width + (plane.rowStride - plane.pixelStride * image.width) / plane.pixelStride
                    val padded = Bitmap.createBitmap(paddedWidth, image.height, Bitmap.Config.ARGB_8888)
                    padded.copyPixelsFromBuffer(plane.buffer)
                    val frame = Bitmap.createBitmap(padded, 0, 0, image.width, image.height)
                    padded.recycle()
                    val match = target?.let { ImageMatcher.find(frame, it, threshold) }
                    frame.recycle()
                    if (match != null && System.currentTimeMillis() - lastTapAt >= 1500L) {
                        AutoTapAccessibilityService.instance?.tap(match.x, match.y)
                        lastTapAt = System.currentTimeMillis()
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("AutoKlik", "Kesalahan saat memindai", e)
            } finally { image?.close() }
            if (running) handler?.postDelayed(this, interval)
        }
    }

    private fun notification(): Notification {
        val channelId = "auto_click_scan"
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(channelId, "Pemindaian layar", NotificationManager.IMPORTANCE_LOW)
            (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(channel)
            return Notification.Builder(this, channelId).setContentTitle("Auto Klik Deteksi Gambar")
                .setContentText("Pemindaian layar sedang aktif").setSmallIcon(android.R.drawable.ic_media_play).setOngoing(true).build()
        }
        @Suppress("DEPRECATION")
        return Notification.Builder(this).setContentTitle("Auto Klik Deteksi Gambar")
            .setContentText("Pemindaian layar sedang aktif").setSmallIcon(android.R.drawable.ic_media_play).setOngoing(true).build()
    }

    private fun stopCapture() {
        running = false
        handler?.removeCallbacksAndMessages(null)
        display?.release(); display = null
        reader?.close(); reader = null
        projection?.stop(); projection = null
        target?.recycle(); target = null
        worker?.quitSafely(); worker = null
    }

    override fun onDestroy() { stopCapture(); super.onDestroy() }

    companion object {
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "result_data"
        const val EXTRA_TARGET_URI = "target_uri"
        const val EXTRA_THRESHOLD = "threshold"
        const val EXTRA_INTERVAL = "interval"
        private const val NOTIFICATION_ID = 7101
    }
}
