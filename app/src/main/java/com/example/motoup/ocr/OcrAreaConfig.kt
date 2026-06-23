package com.example.motoup.ocr

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Log
import kotlin.math.roundToInt

data class OcrAreaConfig(
    val xPercent: Float,
    val yPercent: Float,
    val widthPercent: Float,
    val heightPercent: Float,
) {
    fun sanitize(): OcrAreaConfig {
        val width = widthPercent.coerceIn(MIN_SIZE, 1f)
        val height = heightPercent.coerceIn(MIN_SIZE, 1f)
        val x = xPercent.coerceIn(0f, 1f - width)
        val y = yPercent.coerceIn(0f, 1f - height)
        return copy(xPercent = x, yPercent = y, widthPercent = width, heightPercent = height)
    }

    fun toPixelRect(bitmap: Bitmap): Rect {
        val safe = sanitize()
        val left = (bitmap.width * safe.xPercent).roundToInt().coerceIn(0, bitmap.width - 1)
        val top = (bitmap.height * safe.yPercent).roundToInt().coerceIn(0, bitmap.height - 1)
        val right = (left + bitmap.width * safe.widthPercent).roundToInt().coerceIn(left + 1, bitmap.width)
        val bottom = (top + bitmap.height * safe.heightPercent).roundToInt().coerceIn(top + 1, bitmap.height)
        return Rect(left, top, right, bottom)
    }

    companion object {
        private const val MIN_SIZE = 0.08f
        const val KEY_X = "ocr_area_x_percent"
        const val KEY_Y = "ocr_area_y_percent"
        const val KEY_WIDTH = "ocr_area_width_percent"
        const val KEY_HEIGHT = "ocr_area_height_percent"

        val Default = OcrAreaConfig(
            xPercent = 0.05f,
            yPercent = 0.28f,
            widthPercent = 0.90f,
            heightPercent = 0.45f,
        )

        fun load(context: Context): OcrAreaConfig {
            val prefs = context.getSharedPreferences("motoup_preferences", Context.MODE_PRIVATE)
            return OcrAreaConfig(
                xPercent = prefs.getFloat(KEY_X, Default.xPercent),
                yPercent = prefs.getFloat(KEY_Y, Default.yPercent),
                widthPercent = prefs.getFloat(KEY_WIDTH, Default.widthPercent),
                heightPercent = prefs.getFloat(KEY_HEIGHT, Default.heightPercent),
            ).sanitize()
        }

        fun save(context: Context, config: OcrAreaConfig) {
            val safe = config.sanitize()
            Log.d("MotoUpOCR", "area OCR salva em percentuais: $safe")
            context.getSharedPreferences("motoup_preferences", Context.MODE_PRIVATE)
                .edit()
                .putFloat(KEY_X, safe.xPercent)
                .putFloat(KEY_Y, safe.yPercent)
                .putFloat(KEY_WIDTH, safe.widthPercent)
                .putFloat(KEY_HEIGHT, safe.heightPercent)
                .apply()
        }
    }
}
