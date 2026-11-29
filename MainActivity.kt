package com.durango.autodraw

import android.app.Activity
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private val PICK_IMAGE_REQ = 1001
    private lateinit var infoText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 40, 40, 40)
        }

        infoText = TextView(this).apply {
            text = "Durango: Wild Lands - AutoDraw\n1. Chọn ảnh mẫu từ thư viện\n2. Cấp quyền Menu Nổi & Trợ năng\n3. Chỉnh tọa độ bảng vẽ theo màn hình máy bạn\n4. Bật Menu Nổi và vào game"
            textSize = 14f
        }

        val btnPick = Button(this).apply {
            text = "1. Chọn Ảnh Mẫu"
            setOnClickListener {
                val intent = Intent(Intent.ACTION_PICK).apply { type = "image/*" }
                startActivityForResult(intent, PICK_IMAGE_REQ)
            }
        }

        val btnOverlayPerm = Button(this).apply {
            text = "2. Cấp quyền Menu Nổi (Overlay)"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this@MainActivity)) {
                    val intent = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                    startActivity(intent)
                } else {
                    Toast.makeText(this@MainActivity, "Đã có quyền Menu Nổi!", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val btnAccPerm = Button(this).apply {
            text = "3. Bật Trợ năng Tự Chạm (Accessibility)"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }

        fun makeNumberInput(label: String, defaultVal: Float): Pair<TextView, EditText> {
            val tv = TextView(this).apply { text = label }
            val et = EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
                setText(defaultVal.toInt().toString())
            }
            return Pair(tv, et)
        }

        val (tvCanvasX, etCanvasX) = makeNumberInput("Tọa độ X góc trái bảng vẽ (px):", FloatingControlService.canvasStartX)
        val (tvCanvasY, etCanvasY) = makeNumberInput("Tọa độ Y góc trên bảng vẽ (px):", FloatingControlService.canvasStartY)
        val (tvCanvasSize, etCanvasSize) = makeNumberInput("Kích thước cạnh bảng vẽ (px):", FloatingControlService.canvasSizePx)
        val (tvPalX, etPalX) = makeNumberInput("Tọa độ X ô màu đầu tiên (px):", FloatingControlService.paletteStartX)
        val (tvPalY, etPalY) = makeNumberInput("Tọa độ Y ô màu đầu tiên (px):", FloatingControlService.paletteStartY)
        val (tvPalGap, etPalGap) = makeNumberInput("Khoảng cách giữa các ô màu (px):", FloatingControlService.paletteGapPx)

        val btnLaunch = Button(this).apply {
            text = "4. Lưu Tọa Độ & Khởi Chạy Menu Nổi"
            setOnClickListener {
                FloatingControlService.canvasStartX = etCanvasX.text.toString().toFloatOrNull() ?: 520f
                FloatingControlService.canvasStartY = etCanvasY.text.toString().toFloatOrNull() ?: 180f
                FloatingControlService.canvasSizePx = etCanvasSize.text.toString().toFloatOrNull() ?: 640f
                FloatingControlService.paletteStartX = etPalX.text.toString().toFloatOrNull() ?: 220f
                FloatingControlService.paletteStartY = etPalY.text.toString().toFloatOrNull() ?: 220f
                FloatingControlService.paletteGapPx = etPalGap.text.toString().toFloatOrNull() ?: 90f

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this@MainActivity)) {
                    Toast.makeText(this@MainActivity, "Hãy cấp quyền Menu Nổi trước!", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                startService(Intent(this@MainActivity, FloatingControlService::class.java))
                Toast.makeText(this@MainActivity, "Menu nổi đã bật! Hãy mở game Durango.", Toast.LENGTH_LONG).show()
            }
        }

        root.addView(infoText)
        root.addView(btnPick)
        root.addView(btnOverlayPerm)
        root.addView(btnAccPerm)
        root.addView(tvCanvasX); root.addView(etCanvasX)
        root.addView(tvCanvasY); root.addView(etCanvasY)
        root.addView(tvCanvasSize); root.addView(etCanvasSize)
        root.addView(tvPalX); root.addView(etPalX)
        root.addView(tvPalY); root.addView(etPalY)
        root.addView(tvPalGap); root.addView(etPalGap)
        root.addView(btnLaunch)
        scroll.addView(root)
        setContentView(scroll)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == PICK_IMAGE_REQ && resultCode == Activity.RESULT_OK) {
            val uri = data?.data ?: return
            val stream = contentResolver.openInputStream(uri)
            val bitmap = BitmapFactory.decodeStream(stream)
            if (bitmap != null) {
                FloatingControlService.currentGrid = ImageProcessor.quantizeBitmapToGrid(bitmap, 32)
                infoText.text = "Đã xử lý ảnh sang lưới 32x32 (8 màu Durango)!"
            }
        }
    }
}
