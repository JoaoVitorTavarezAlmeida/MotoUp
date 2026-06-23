package com.example.motoup.ocr

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.Looper
import android.util.Log

class ScreenCaptureManager(private val context: Context) {
    private val projectionManager =
        context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager

    fun permissionIntent(): Intent = projectionManager.createScreenCaptureIntent()

    fun captureOnce(
        resultCode: Int,
        data: Intent,
        onSuccess: (Bitmap) -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        runCatching {
            val projection = projectionManager.getMediaProjection(resultCode, data)
                ?: error("Permissao de captura indisponivel")
            startSingleFrameCapture(
                projection = projection,
                stopProjectionOnRelease = true,
                onSuccess = onSuccess,
                onError = onError,
            )
        }.onFailure { error ->
            Log.e("MotoUpOCR", "erro ao iniciar captura", error)
            onError(error)
        }
    }

    fun captureOnceFromActiveSession(
        projection: MediaProjection,
        onSuccess: (Bitmap) -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        startSingleFrameCapture(
            projection = projection,
            stopProjectionOnRelease = false,
            onSuccess = onSuccess,
            onError = onError,
        )
    }

    private fun startSingleFrameCapture(
        projection: MediaProjection,
        stopProjectionOnRelease: Boolean,
        onSuccess: (Bitmap) -> Unit,
        onError: (Throwable) -> Unit,
    ) {
        val metrics = context.resources.displayMetrics
        val width = metrics.widthPixels
        val height = metrics.heightPixels
        val density = metrics.densityDpi
        Log.d("MotoUpOCR", "captura iniciada: ${width}x$height")
        val reader = ImageReader.newInstance(width, height, android.graphics.PixelFormat.RGBA_8888, 2)
        var released = false
        var display: android.hardware.display.VirtualDisplay? = null
        val handler = Handler(Looper.getMainLooper())
        lateinit var projectionCallback: MediaProjection.Callback

        fun release() {
            if (released) return
            released = true
            reader.setOnImageAvailableListener(null, null)
            runCatching { display?.release() }
            runCatching { reader.close() }
            runCatching { projection.unregisterCallback(projectionCallback) }
            if (stopProjectionOnRelease) runCatching { projection.stop() }
        }

        projectionCallback = object : MediaProjection.Callback() {
            override fun onStop() {
                release()
            }
        }
        projection.registerCallback(projectionCallback, handler)
        reader.setOnImageAvailableListener({ imageReader ->
            if (released) return@setOnImageAvailableListener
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
                release()
                onSuccess(bitmap)
            }.onFailure { error ->
                release()
                Log.e("MotoUpOCR", "erro de captura", error)
                onError(error)
            }
        }, handler)

        display = projection.createVirtualDisplay(
            "MotoUpOCR",
            width,
            height,
            density,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            null,
        ) ?: error("Nao foi possivel criar a captura de tela")

        handler.postDelayed({
            if (!released) {
                release()
                onError(IllegalStateException("Nao consegui capturar a tela. Tente novamente."))
            }
        }, CAPTURE_TIMEOUT_MS)
    }

    companion object {
        private const val CAPTURE_TIMEOUT_MS = 2_500L
    }
}
