package com.example.motoup.ocr

import android.graphics.Bitmap
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions

class OcrManager {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)

    fun recognize(
        bitmap: Bitmap,
        onSuccess: (String) -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        recognizer.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { result ->
                Log.d("MotoUpOCR", "texto OCR bruto: ${result.text}")
                onSuccess(result.text)
            }
            .addOnFailureListener { error ->
                Log.e("MotoUpOCR", "erro de OCR", error)
                onError(error)
            }
    }

    fun recognizeDetailed(
        bitmap: Bitmap,
        onSuccess: (String, List<OcrLineResult>) -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        recognizer.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { result ->
                val lines = result.textBlocks.flatMap { block ->
                    block.lines.mapNotNull { line ->
                        val box = line.boundingBox ?: return@mapNotNull null
                        OcrLineResult(
                            text = line.text,
                            left = box.left,
                            top = box.top,
                            right = box.right,
                            bottom = box.bottom,
                        )
                    }
                }
                Log.d("MotoUpOCR", "texto OCR bruto: ${result.text}")
                onSuccess(result.text, lines)
            }
            .addOnFailureListener { error ->
                Log.e("MotoUpOCR", "erro de OCR", error)
                onError(error)
            }
    }
}
