package com.example.motoup.ocr

import android.accessibilityservice.AccessibilityService
import android.util.Log
import android.view.accessibility.AccessibilityEvent

class MotoUpOcrTriggerAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val type = event?.eventType ?: return
        if (type != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            type != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) {
            return
        }
        val packageName = event.packageName?.toString() ?: return
        Log.d("MotoUpOCR", "Accessibility trigger recebido: $packageName")
        OcrCaptureCoordinator.triggerFromAccessibility(this, packageName)
    }

    override fun onInterrupt() {
        Log.d("MotoUpOCR", "Accessibility trigger interrompido")
    }
}
