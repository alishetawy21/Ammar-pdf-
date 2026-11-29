package com.example.floating

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

object FloatingTextBus {
  private val _capturedText = MutableStateFlow("")
  val capturedText: StateFlow<String> = _capturedText.asStateFlow()

  private val _pendingActionRoute = MutableStateFlow<String?>(null)
  val pendingActionRoute: StateFlow<String?> = _pendingActionRoute.asStateFlow()

  private val _isServiceRunning = MutableStateFlow(false)
  val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

  fun updateCapturedText(text: String) {
    if (text.isNotBlank()) {
      _capturedText.value = text.trim()
    }
  }

  fun dispatchOpenRoute(route: String, text: String) {
    if (text.isNotBlank()) {
      _capturedText.value = text.trim()
    }
    _pendingActionRoute.value = route
  }

  fun consumePendingRoute() {
    _pendingActionRoute.value = null
  }

  fun setServiceRunning(running: Boolean) {
    _isServiceRunning.value = running
  }
}
