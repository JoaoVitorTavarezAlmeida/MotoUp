package com.example.motoup.ocr

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log
import android.widget.Toast

class MotoUpOcrTileService : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        Log.d("MotoUpOCR", "Quick Tile clicado")
        val settings = OcrSettingsManager(this)
        if (!settings.isQuickTileOcrEnabled()) {
            Toast.makeText(this, "Ative o MotoUp OCR nas configuracoes.", Toast.LENGTH_SHORT).show()
            updateTileState()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            runCatching { qsTile?.state = Tile.STATE_ACTIVE }
            runCatching { qsTile?.updateTile() }
        }
        Log.d("MotoUpOCR", "Recolhendo barra rapida")
        val intent = Intent(this, QuickTileOcrTriggerActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val enabled = OcrSettingsManager(this).isQuickTileOcrEnabled()
        tile.label = "MotoUp OCR"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = "Ler tela"
        }
        tile.state = if (enabled && ScreenCaptureService.isSessionActive()) {
            Tile.STATE_ACTIVE
        } else {
            Tile.STATE_INACTIVE
        }
        tile.updateTile()
    }
}
