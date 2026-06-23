package com.example.motoup.ocr

import android.graphics.Bitmap
import android.util.Log

object OcrBitmapCropper {
    fun cropBitmapByPercent(bitmap: Bitmap, config: OcrAreaConfig): Bitmap {
        val rect = config.toPixelRect(bitmap)
        Log.d("MotoUpOCR", "Bitmap original: width=${bitmap.width}, height=${bitmap.height}")
        Log.d(
            "MotoUpOCR",
            "Config percentual: x=${config.xPercent}, y=${config.yPercent}, w=${config.widthPercent}, h=${config.heightPercent}",
        )
        Log.d("MotoUpOCR", "Crop pixels: x=${rect.left}, y=${rect.top}, w=${rect.width()}, h=${rect.height()}")
        return Bitmap.createBitmap(bitmap, rect.left, rect.top, rect.width(), rect.height())
    }
}
