package com.example.motoup.ocr

import android.content.Context
import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.os.Handler
import android.os.Looper
import android.util.Log

class ActiveScreenCaptureSession(
    context: Context,
    private val projection: MediaProjection,
) {
    private val metrics = context.resources.displayMetrics
    private val width = metrics.widthPixels
    private val height = metrics.heightPixels
    private val density = metrics.densityDpi
    private val handler = Handler(Looper.getMainLooper())
    private val reader = ImageReader.newInstance(width, height, android.graphics.PixelFormat.RGBA_8888, 2)
    private val display: VirtualDisplay = projection.createVirtualDisplay(
        "MotoUpOCR",
        width,
        height,
        density,
        DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
        reader.surface,
        null,
        null,
    ) ?: error("Nao foi possivel criar a captura de tela")

    private var released = false
    private var waitingFrame = false

    fun captureCurrentScreenOnce(
        onSuccess: (Bitmap) -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        if (released) {
            onError(IllegalStateException("Sessao de captura encerrada."))
            return
        }
        if (waitingFrame) {
            onError(IllegalStateException("Ja existe uma captura em andamento."))
            return
        }
        waitingFrame = true
        drainReader()
        reader.setOnImageAvailableListener({ imageReader ->
            if (released || !waitingFrame) return@setOnImageAvailableListener
            runCatching {
                val image = imageReader.acquireLatestImage() ?: error("Captura indisponivel")
                image.use {
                    val plane = it.planes.first()
                    val buffer = plane.buffer
                    val pixelStride = plane.pixelStride
                    val rowStride = plane.rowStride
                    val rowPadding = rowStride - pixelStride * width
                    val padded = Bitmap.createBitmap(
                        width + rowPadding / pixelStride,
                        height,
                        Bitmap.Config.ARGB_8888,
                    )
                    padded.copyPixelsFromBuffer(buffer)
                    val bitmap = Bitmap.createBitmap(padded, 0, 0, width, height)
                    padded.recycle()
                    Log.d("MotoUpOCR", "Bitmap capturado: width=${bitmap.width}, height=${bitmap.height}")
                    bitmap
                }
            }.onSuccess { bitmap ->
                waitingFrame = false
                reader.setOnImageAvailableListener(null, null)
                onSuccess(bitmap)
            }.onFailure { error ->
                waitingFrame = false
                reader.setOnImageAvailableListener(null, null)
                Log.e("MotoUpOCR", "erro de captura", error)
                onError(error)
            }
        }, handler)
        handler.postDelayed({
            if (!released && waitingFrame) {
                waitingFrame = false
                reader.setOnImageAvailableListener(null, null)
                onError(IllegalStateException("Nao consegui capturar a tela. Tente novamente."))
            }
        }, CAPTURE_TIMEOUT_MS)
    }

    fun release() {
        if (released) return
        released = true
        waitingFrame = false
        reader.setOnImageAvailableListener(null, null)
        runCatching { display.release() }
        runCatching { reader.close() }
    }

    private fun drainReader() {
        while (true) {
            val image = reader.acquireLatestImage() ?: break
            image.close()
        }
    }

    companion object {
        private const val CAPTURE_TIMEOUT_MS = 2_500L
    }
}
