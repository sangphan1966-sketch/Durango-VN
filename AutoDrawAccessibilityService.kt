package com.durango.autodraw

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class AutoDrawAccessibilityService : AccessibilityService() {

    companion object {
        var instance: AutoDrawAccessibilityService? = null
        var isDrawing = false
    }

    private val handler = Handler(Looper.getMainLooper())

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {
        isDrawing = false
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }

    fun tapAt(x: Float, y: Float, durationMs: Long = 25L, onDone: (() -> Unit)? = null) {
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, durationMs)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) {
                onDone?.invoke()
            }
            override fun onCancelled(gestureDescription: GestureDescription?) {
                onDone?.invoke()
            }
        }, null)
    }

    fun executeDrawQueue(
        points: List<Triple<Float, Float, Long>>,
        onProgress: (Int, Int) -> Unit,
        onFinished: () -> Unit
    ) {
        isDrawing = true
        var index = 0

        fun step() {
            if (!isDrawing || index >= points.size) {
                isDrawing = false
                onFinished()
                return
            }
            val (px, py, delayMs) = points[index]
            onProgress(index + 1, points.size)
            tapAt(px, py, 20L) {
                index++
                handler.postDelayed({ step() }, delayMs)
            }
        }
        step()
    }

    fun stopDrawing() {
        isDrawing = false
    }
}
