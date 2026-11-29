package com.example.floating

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Optional, user-enabled AccessibilityService that captures selected text on explicit selection
 * events so the Floating Smart Assistant can offer quick translation or TTS without bypassing
 * any Android security boundary.
 */
class SmartTextAccessibilityService : AccessibilityService() {

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event == null) return
    if (event.eventType == AccessibilityEvent.TYPE_VIEW_TEXT_SELECTION_CHANGED) {
      val text = event.text?.joinToString(" ")?.trim().orEmpty()
      val from = event.fromIndex
      val to = event.toIndex
      if (text.isNotEmpty() && from >= 0 && to > from && to <= text.length) {
        FloatingTextBus.updateCapturedText(text.substring(from, to))
      }
    }
  }

  override fun onInterrupt() = Unit
}
