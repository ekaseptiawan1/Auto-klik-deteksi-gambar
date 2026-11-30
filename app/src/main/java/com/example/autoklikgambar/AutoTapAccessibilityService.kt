package com.example.autoklikgambar

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Color
import android.graphics.Path
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.Button

class AutoTapAccessibilityService : AccessibilityService() {
    private var windowManager: WindowManager? = null
    private var floatingButton: Button? = null

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() { setAutoTapEnabled(false) }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        showFloatingButton()
    }

    private fun showFloatingButton() {
        if (floatingButton != null) return
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        floatingButton = Button(this).apply {
            text = "MULAI AUTO KLIK"
            textSize = 12f
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.rgb(30, 120, 70))
            setPadding(12, 8, 12, 8)
            setOnClickListener { setAutoTapEnabled(!autoTapEnabled) }
        }
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = 12
        }
        try {
            windowManager?.addView(floatingButton, params)
        } catch (e: Exception) {
            android.util.Log.e("AutoKlik", "Tidak dapat menampilkan tombol melayang", e)
            floatingButton = null
        }
    }

    private fun setAutoTapEnabled(enabled: Boolean) {
        autoTapEnabled = enabled
        floatingButton?.apply {
            text = if (enabled) "HENTIKAN AUTO KLIK" else "MULAI AUTO KLIK"
            setBackgroundColor(if (enabled) Color.rgb(180, 55, 45) else Color.rgb(30, 120, 70))
        }
    }

    fun tap(x: Float, y: Float) {
        if (!autoTapEnabled) return
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 70))
            .build()
        dispatchGesture(gesture, null, null)
    }

    override fun onDestroy() {
        autoTapEnabled = false
        try {
            floatingButton?.let { windowManager?.removeView(it) }
        } catch (_: Exception) {}
        floatingButton = null
        windowManager = null
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile var instance: AutoTapAccessibilityService? = null
            private set
        @Volatile var autoTapEnabled: Boolean = false
            private set
    }
}
