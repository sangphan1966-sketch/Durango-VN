package com.durango.autodraw

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class FloatingControlService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var floatingView: LinearLayout

    companion object {
        var currentGrid: Array<IntArray>? = null
        var canvasStartX = 520f
        var canvasStartY = 180f
        var canvasSizePx = 640f
        var gridResolution = 32
        var paletteStartX = 220f
        var paletteStartY = 220f
        var paletteGapPx = 90f
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        floatingView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#DD2C1E14"))
            setPadding(24, 24, 24, 24)
        }

        val statusText = TextView(this).apply {
            text = "✥ Durango AutoDraw"
            setTextColor(Color.parseColor("#F5E6C8"))
            textSize = 14f
        }

        val btnStart = Button(this).apply {
            text = "▶ Bắt đầu Vẽ"
            setOnClickListener { startAutoDraw(statusText) }
        }

        val btnStop = Button(this).apply {
            text = "⏹ Dừng"
            setOnClickListener {
                AutoDrawAccessibilityService.instance?.stopDrawing()
                statusText.text = "Đã dừng"
            }
        }

        val btnClose = Button(this).apply {
            text = "✖ Đóng Menu"
            setOnClickListener { stopSelf() }
        }

        floatingView.addView(statusText)
        floatingView.addView(btnStart)
        floatingView.addView(btnStop)
        floatingView.addView(btnClose)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        else
            WindowManager.LayoutParams.TYPE_PHONE

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 40
            y = 120
        }

        // Cho phép kéo thả menu nổi trên màn hình
        statusText.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f

            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        params.x = initialX + (event.rawX - initialTouchX).toInt()
                        params.y = initialY + (event.rawY - initialTouchY).toInt()
                        windowManager.updateViewLayout(floatingView, params)
                        return true
                    }
                }
                return false
            }
        })

        windowManager.addView(floatingView, params)
    }

    private fun startAutoDraw(statusText: TextView) {
        val service = AutoDrawAccessibilityService.instance
        if (service == null) {
            Toast.makeText(this, "Vui lòng bật Dịch vụ Trợ năng (Accessibility)!", Toast.LENGTH_LONG).show()
            return
        }
        val grid = currentGrid ?: run {
            Toast.makeText(this, "Chưa chọn ảnh trong app!", Toast.LENGTH_SHORT).show()
            return
        }

        val actions = mutableListOf<Triple<Float, Float, Long>>()
        val cellStep = canvasSizePx / gridResolution

        for (dyeIdx in 0..7) {
            var colorSelected = false
            for (row in 0 until gridResolution) {
                for (col in 0 until gridResolution) {
                    if (grid[row][col] == dyeIdx) {
                        if (!colorSelected) {
                            val px = paletteStartX + (dyeIdx % 2) * paletteGapPx
                            val py = paletteStartY + (dyeIdx / 2) * paletteGapPx
                            actions.add(Triple(px, py, 130L))
                            colorSelected = true
                        }
                        val targetX = canvasStartX + col * cellStep + cellStep / 2f
                        val targetY = canvasStartY + row * cellStep + cellStep / 2f
                        actions.add(Triple(targetX, targetY, 45L))
                    }
                }
            }
        }

        service.executeDrawQueue(
            points = actions,
            onProgress = { cur, total -> statusText.text = "Đang vẽ: $cur / $total" },
            onFinished = { statusText.text = "Hoàn thành!" }
        )
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::floatingView.isInitialized) {
            windowManager.removeView(floatingView)
        }
    }
}
