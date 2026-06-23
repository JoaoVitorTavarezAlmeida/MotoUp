package com.example.motoup.ocr

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast

object OcrCaptureCoordinator {
    private const val MIN_AUTO_OCR_INTERVAL_MS = 4_000L
    private const val AUTO_OCR_CAPTURE_DELAY_MS = 400L
    private const val MANUAL_CAPTURE_DELAY_MS = 500L

    private val authorizedPackages = setOf(
        "com.app99.driver",
        "com.ubercab.driver",
        "com.ifood.entregador",
        "com.lalamove.driver",
    )
    private val handler = Handler(Looper.getMainLooper())
    private val lastCaptureByPackage = mutableMapOf<String, Long>()

    fun triggerFromManualStreetMode(context: Context) {
        val appContext = context.applicationContext
        val settings = OcrSettingsManager(appContext)
        if (!settings.isManualOcrEnabled()) {
            Log.d("MotoUpOCR", "OCR manual desativado")
            Toast.makeText(appContext, "OCR manual desativado nas configuracoes.", Toast.LENGTH_SHORT).show()
            return
        }
        Log.d("MotoUpOCR", "Sessao MediaProjection ativa: ${ScreenCaptureService.isSessionActive()}")
        handler.postDelayed({
            if (ScreenCaptureService.isSessionActive()) {
                ScreenCaptureService.requestCapture(appContext, OcrTriggerSource.MANUAL_MODO_RUA, null, null)
            } else {
                requestPermission(appContext, OcrTriggerSource.MANUAL_MODO_RUA, null)
            }
        }, MANUAL_CAPTURE_DELAY_MS)
    }

    fun triggerFromAccessibility(context: Context, packageName: String) {
        val appContext = context.applicationContext
        val settings = OcrSettingsManager(appContext)
        val autoEnabled = settings.isAutoTriggerOcrEnabled()
        val packageAllowed = packageName in authorizedPackages
        val sessionActive = ScreenCaptureService.isSessionActive()
        Log.d("MotoUpOCR", "OCR por gatilho ativo $autoEnabled")
        Log.d("MotoUpOCR", "Pacote autorizado $packageAllowed: $packageName")
        Log.d("MotoUpOCR", "MediaProjection ativa $sessionActive")
        if (!autoEnabled || !packageAllowed || !sessionActive) return

        val pending = PendingOcrSuggestionRepository(appContext).getPendingSuggestion()
        if (pending != null) {
            Log.d("MotoUpOCR", "Captura ignorada: sugestao pendente sem resolver")
            return
        }

        val now = System.currentTimeMillis()
        val last = lastCaptureByPackage[packageName] ?: 0L
        if (now - last < MIN_AUTO_OCR_INTERVAL_MS) {
            Log.d("MotoUpOCR", "Captura ignorada por debounce")
            return
        }
        lastCaptureByPackage[packageName] = now
        Log.d("MotoUpOCR", "Agendando OCR por gatilho")
        handler.postDelayed({
            Log.d("MotoUpOCR", "Capturando tela por gatilho")
            ScreenCaptureService.requestCapture(appContext, OcrTriggerSource.ACCESSIBILITY_TRIGGER, packageName, appNameFor(packageName))
        }, AUTO_OCR_CAPTURE_DELAY_MS)
    }

    fun triggerFromQuickTile(context: Context) {
        val appContext = context.applicationContext
        Log.d("MotoUpOCR", "Quick Tile OCR acionado")
        val settings = OcrSettingsManager(appContext)
        if (!settings.isQuickTileOcrEnabled()) {
            Log.d("MotoUpOCR", "Configuracao Quick Tile ativada/desativada: false")
            Toast.makeText(appContext, "Ative o botao MotoUp OCR nas configuracoes.", Toast.LENGTH_SHORT).show()
            return
        }
        if (ScreenCaptureService.isSessionActive()) {
            ScreenCaptureService.requestCapture(appContext, OcrTriggerSource.QUICK_SETTINGS_TILE, null, null)
        } else {
            requestPermission(appContext, OcrTriggerSource.QUICK_SETTINGS_TILE, null)
        }
    }

    private fun requestPermission(context: Context, source: OcrTriggerSource, packageName: String?) {
        Log.d("MotoUpOCR", "Permissao solicitada")
        context.startActivity(
            Intent(context, OcrCaptureActivity::class.java)
                .putExtra(OcrCaptureActivity.EXTRA_SOURCE, source.name)
                .putExtra(OcrCaptureActivity.EXTRA_PACKAGE_NAME, packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION),
        )
    }

    private fun appNameFor(packageName: String): String? =
        when (packageName) {
            "com.app99.driver" -> "99 Motorista"
            "com.ubercab.driver" -> "Uber Driver"
            "com.ifood.entregador" -> "iFood Entregador"
            "com.lalamove.driver" -> "Lalamove"
            else -> null
        }
}
