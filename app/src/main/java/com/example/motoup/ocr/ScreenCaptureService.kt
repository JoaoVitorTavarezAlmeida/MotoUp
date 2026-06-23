package com.example.motoup.ocr

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.motoup.R
import java.io.File

class ScreenCaptureService : Service() {
    private var mediaProjection: MediaProjection? = null
    private var activeCaptureSession: ActiveScreenCaptureSession? = null
    private var isForegroundStarted = false
    private var isCapturing = false
    private var currentSource = OcrTriggerSource.MANUAL_MODO_RUA
    private var currentPackageName: String? = null
    private var currentAppName: String? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            Log.d("MotoUpOCR", "MediaProjection encerrada pelo sistema/usuario")
            clearSession()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START_SESSION -> handleStartSession(intent)
            ACTION_CAPTURE -> handleCaptureRequest(intent)
            ACTION_STOP_SESSION -> {
                Log.d("MotoUpOCR", "MediaProjection encerrada")
                clearSession()
                stopSelf()
            }
            else -> handleCaptureRequest(intent)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        clearSession()
        super.onDestroy()
    }

    private fun handleStartSession(intent: Intent) {
        startCaptureForeground()
        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, 0)
        val data = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(EXTRA_DATA, Intent::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableExtra(EXTRA_DATA)
        }

        Log.d("MotoUpOCR", "Resultado MediaProjection: resultCode=$resultCode, data=${data != null}")
        if (resultCode == 0 || data == null) {
            Log.d("MotoUpOCR", "Permissao negada ou data nulo")
            sessionState = ScreenCaptureSessionState.Inactive
            sendResult(success = false, rawText = "", error = "Permissao de captura de tela negada.")
            stopSelf()
            return
        }

        if (mediaProjection == null) {
            val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            mediaProjection = manager.getMediaProjection(resultCode, data)?.also { projection ->
                projection.registerCallback(projectionCallback, mainHandler)
                activeCaptureSession = ActiveScreenCaptureSession(this, projection)
                sessionState = ScreenCaptureSessionState.Active
                Log.d("MotoUpOCR", "MediaProjection ativa")
            }
        }

        if (mediaProjection == null) {
            sessionState = ScreenCaptureSessionState.Error
            sendResult(success = false, rawText = "", error = "Nao consegui iniciar a captura de tela.")
            stopSelf()
            return
        }

        Log.d("MotoUpOCR", "Permissao aceita")
        mainHandler.postDelayed({
            handleCaptureRequest(intent)
        }, CAPTURE_AFTER_PERMISSION_DELAY_MS)
    }

    private fun handleCaptureRequest(intent: Intent?) {
        currentSource = intent?.getStringExtra(EXTRA_SOURCE)
            ?.let { runCatching { OcrTriggerSource.valueOf(it) }.getOrNull() }
            ?: OcrTriggerSource.MANUAL_MODO_RUA
        currentPackageName = intent?.getStringExtra(EXTRA_PACKAGE_NAME)
        currentAppName = intent?.getStringExtra(EXTRA_APP_NAME)
        val captureSession = activeCaptureSession
        Log.d("MotoUpOCR", "Sessao MediaProjection ativa: ${captureSession != null && sessionState == ScreenCaptureSessionState.Active}")
        if (captureSession == null || sessionState != ScreenCaptureSessionState.Active) {
            sessionState = ScreenCaptureSessionState.Inactive
            sendResult(success = false, rawText = "", error = "Permissao de captura de tela expirada. Toque em Ler tela novamente.")
            return
        }
        if (isCapturing) {
            Log.d("MotoUpOCR", "Captura ignorada: ja existe captura em andamento")
            return
        }
        isCapturing = true
        Log.d("MotoUpOCR", "Capturando tela atual")
        captureSession.captureCurrentScreenOnce(
            onSuccess = { bitmap ->
                isCapturing = false
                runOcr(bitmap)
            },
            onError = { error ->
                isCapturing = false
                sendResult(success = false, rawText = "", error = error.message ?: "Nao consegui capturar a tela. Tente novamente.")
            },
        )
    }

    private fun runOcr(bitmap: Bitmap) {
        val config = OcrAreaConfig.load(this)
        saveLatestScreenshot(bitmap)
        val cropped = OcrBitmapCropper.cropBitmapByPercent(bitmap, config)
        Log.d("MotoUpOCR", "OCR iniciado")
        Log.d("MotoUpOCR", "Bitmap recortado: width=${cropped.width}, height=${cropped.height}")
        bitmap.recycle()
        OcrManager().recognizeDetailed(
            bitmap = cropped,
            onSuccess = { rawText, lines ->
                cropped.recycle()
                val parsed = OcrValueParser.extractPrimaryRideValue(lines)
                    ?: OcrValueParser.parseRideValue(rawText)
                Log.d("MotoUpOCR", "Valor detectado: ${parsed.formattedValue ?: parsed.reason}")
                if (rawText.contains("MotoUp", ignoreCase = true)) {
                    Log.w("MotoUpOCR", "Captura parece conter MotoUp; verificar se popup/activity foi fechado antes do print.")
                }
                if (currentSource != OcrTriggerSource.MANUAL_MODO_RUA && parsed.success && parsed.valueInCents != null && parsed.formattedValue != null) {
                    PendingOcrSuggestionRepository(this).setPendingSuggestion(
                        PendingOcrRideSuggestion(
                            id = System.currentTimeMillis(),
                            source = currentSource,
                            packageName = currentPackageName,
                            appName = currentAppName,
                            detectedValueInCents = parsed.valueInCents,
                            formattedValue = parsed.formattedValue,
                            rawOcrText = rawText,
                            detectedAt = System.currentTimeMillis(),
                        )
                    )
                } else if (currentSource != OcrTriggerSource.MANUAL_MODO_RUA) {
                    Log.d("MotoUpOCR", "Nenhum valor valido encontrado")
                }
                sendResult(success = true, rawText = rawText, error = null, valueCents = parsed.valueInCents)
                finishCaptureIfNeeded()
            },
            onError = { error ->
                cropped.recycle()
                sendResult(success = false, rawText = "", error = error.message ?: "Erro no OCR")
                finishCaptureIfNeeded()
            },
        )
    }

    private fun finishCaptureIfNeeded() {
        if (!OcrSettingsManager(this).shouldKeepCaptureSessionActive()) {
            Log.d("MotoUpOCR", "Encerrando MediaProjection para economizar bateria")
            clearSession()
            stopSelf()
        }
    }

    private fun sendResult(success: Boolean, rawText: String, error: String?, valueCents: Long? = null) {
        sendBroadcast(
            Intent(OcrCaptureActivity.ACTION_OCR_RESULT)
                .setPackage(packageName)
                .putExtra(OcrCaptureActivity.EXTRA_SUCCESS, success)
                .putExtra(OcrCaptureActivity.EXTRA_RAW_TEXT, rawText)
                .putExtra(OcrCaptureActivity.EXTRA_ERROR, error)
                .putExtra(OcrCaptureActivity.EXTRA_SOURCE, currentSource.name)
                .putExtra(OcrCaptureActivity.EXTRA_PACKAGE_NAME, currentPackageName)
                .putExtra(OcrCaptureActivity.EXTRA_VALUE_CENTS, valueCents ?: 0L),
        )
    }

    private fun startCaptureForeground() {
        if (isForegroundStarted) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(CHANNEL_ID, "Leitura de tela OCR", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_home_dashboard)
            .setContentTitle("MotoUp OCR ativo")
            .setContentText("Sessao de captura pronta para Ler tela")
            .setOngoing(true)
            .build()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        isForegroundStarted = true
    }

    private fun saveLatestScreenshot(bitmap: Bitmap) {
        runCatching {
            File(cacheDir, LATEST_SCREENSHOT_FILE).outputStream().use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 90, output)
            }
            Log.d("MotoUpOCR", "screenshot temporaria salva para calibracao")
        }.onFailure {
            Log.e("MotoUpOCR", "erro ao salvar screenshot temporaria", it)
        }
    }

    private fun clearSession() {
        isCapturing = false
        sessionState = ScreenCaptureSessionState.Inactive
        activeCaptureSession?.let { session ->
            runCatching { session.release() }
        }
        activeCaptureSession = null
        val projection = mediaProjection
        mediaProjection = null
        projection?.let {
            runCatching { projection.unregisterCallback(projectionCallback) }
            runCatching { projection.stop() }
        }
    }

    companion object {
        private const val CHANNEL_ID = "motoup_ocr_capture"
        private const val NOTIFICATION_ID = 43
        private const val ACTION_START_SESSION = "com.example.motoup.ocr.START_SESSION"
        private const val ACTION_CAPTURE = "com.example.motoup.ocr.CAPTURE"
        private const val ACTION_STOP_SESSION = "com.example.motoup.ocr.STOP_SESSION"
        private const val EXTRA_RESULT_CODE = "result_code"
        private const val EXTRA_DATA = "data"
        private const val EXTRA_SOURCE = "source"
        private const val EXTRA_PACKAGE_NAME = "package_name"
        private const val EXTRA_APP_NAME = "app_name"
        private const val CAPTURE_AFTER_PERMISSION_DELAY_MS = 700L
        const val LATEST_SCREENSHOT_FILE = "motoup_ocr_latest.png"

        @Volatile
        var sessionState: ScreenCaptureSessionState = ScreenCaptureSessionState.Inactive

        fun isSessionActive(): Boolean = sessionState == ScreenCaptureSessionState.Active

        fun startSessionAndCapture(
            context: Context,
            resultCode: Int,
            data: Intent,
            source: OcrTriggerSource = OcrTriggerSource.MANUAL_MODO_RUA,
            packageName: String? = null,
            appName: String? = null,
        ) {
            Log.d("MotoUpOCR", "Iniciando ScreenCaptureService")
            sessionState = ScreenCaptureSessionState.RequestingPermission
            val intent = Intent(context, ScreenCaptureService::class.java)
                .setAction(ACTION_START_SESSION)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_DATA, data)
                .putExtra(EXTRA_SOURCE, source.name)
                .putExtra(EXTRA_PACKAGE_NAME, packageName)
                .putExtra(EXTRA_APP_NAME, appName)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun requestCapture(
            context: Context,
            source: OcrTriggerSource = OcrTriggerSource.MANUAL_MODO_RUA,
            packageName: String? = null,
            appName: String? = null,
        ) {
            val intent = Intent(context, ScreenCaptureService::class.java)
                .setAction(ACTION_CAPTURE)
                .putExtra(EXTRA_SOURCE, source.name)
                .putExtra(EXTRA_PACKAGE_NAME, packageName)
                .putExtra(EXTRA_APP_NAME, appName)
            context.startService(intent)
        }

        fun stopSession(context: Context) {
            context.startService(Intent(context, ScreenCaptureService::class.java).setAction(ACTION_STOP_SESSION))
        }
    }
}

enum class ScreenCaptureSessionState {
    Inactive,
    RequestingPermission,
    Active,
    Error,
}
