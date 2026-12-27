package com.example.sensescroll

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class ScrollAccessibilityService : AccessibilityService() {

    companion object {
        var instance: ScrollAccessibilityService? = null
            private set
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun swipeDown(stepPx: Float = 520f, durationMs: Long = 220L) {
        val w = resources.displayMetrics.widthPixels.toFloat()
        val h = resources.displayMetrics.heightPixels.toFloat()
        val startY = h * 0.70f
        val endY = (startY - stepPx).coerceAtLeast(h * 0.14f)
        dispatchSwipe(w / 2f, startY, w / 2f, endY, durationMs)
    }

    fun swipeUp(stepPx: Float = 520f, durationMs: Long = 220L) {
        val w = resources.displayMetrics.widthPixels.toFloat()
        val h = resources.displayMetrics.heightPixels.toFloat()
        val startY = h * 0.30f
        val endY = (startY + stepPx).coerceAtMost(h * 0.86f)
        dispatchSwipe(w / 2f, startY, w / 2f, endY, durationMs)
    }

    fun scrollToBottom(burstCount: Int = 6) {
        val h = resources.displayMetrics.heightPixels.toFloat()
        repeat(burstCount) { i ->
            mainHandler.postDelayed({
                swipeDown(stepPx = h * 0.58f, durationMs = 150L)
            }, i * 190L)
        }
    }

    fun scrollToTop(burstCount: Int = 6) {
        val h = resources.displayMetrics.heightPixels.toFloat()
        repeat(burstCount) { i ->
            mainHandler.postDelayed({
                swipeUp(stepPx = h * 0.58f, durationMs = 150L)
            }, i * 190L)
        }
    }

    private fun dispatchSwipe(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long) {
        val path = Path().apply {
            moveTo(x1, y1)
            lineTo(x2, y2)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }
}
