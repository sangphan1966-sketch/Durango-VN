package com.durango.autodraw

import android.graphics.Bitmap
import android.graphics.Color
import kotlin.math.sqrt

object ImageProcessor {

    val DURANGO_DYES = listOf(
        Color.rgb(28, 28, 30),     // 0: Than Đen
        Color.rgb(242, 238, 228),  // 1: Trắng Xương
        Color.rgb(185, 45, 42),    // 2: Đỏ Quả Mọng
        Color.rgb(218, 175, 45),   // 3: Vàng Đất Son
        Color.rgb(58, 128, 62),    // 4: Xanh Lá Rừng
        Color.rgb(122, 76, 44),    // 5: Nâu Bùn Đất
        Color.rgb(56, 132, 196),   // 6: Xanh Da Trời
        Color.rgb(214, 102, 42)    // 7: Cam Đất Nung
    )

    fun quantizeBitmapToGrid(source: Bitmap, gridSize: Int = 32): Array<IntArray> {
        val scaled = Bitmap.createScaledBitmap(source, gridSize, gridSize, true)
        val grid = Array(gridSize) { IntArray(gridSize) }

        for (y in 0 until gridSize) {
            for (x in 0 until gridSize) {
                val pixel = scaled.getPixel(x, y)
                if (Color.alpha(pixel) < 128) {
                    grid[y][x] = -1
                } else {
                    grid[y][x] = findNearestDyeIndex(pixel)
                }
            }
        }
        return grid
    }

    private fun findNearestDyeIndex(pixel: Int): Int {
        val r = Color.red(pixel)
        val g = Color.green(pixel)
        val b = Color.blue(pixel)

        var bestIdx = 0
        var minDist = Double.MAX_VALUE

        for (i in DURANGO_DYES.indices) {
            val dye = DURANGO_DYES[i]
            val dr = (r - Color.red(dye)).toDouble()
            val dg = (g - Color.green(dye)).toDouble()
            val db = (b - Color.blue(dye)).toDouble()
            val dist = sqrt(dr * dr + dg * dg + db * db)
            if (dist < minDist) {
                minDist = dist
                bestIdx = i
            }
        }
        return bestIdx
    }
}
