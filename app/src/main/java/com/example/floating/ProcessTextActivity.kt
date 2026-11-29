package com.example.floating

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import com.example.MainActivity

/**
 * Receives selected text from any Android app via ACTION_PROCESS_TEXT and routes it cleanly into
 * Smart PDF AI's Translation / TTS / Calendar assistant.
 */
class ProcessTextActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val selectedText = intent?.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT)?.toString().orEmpty()
    if (selectedText.isNotBlank()) {
      FloatingTextBus.dispatchOpenRoute("translation", selectedText)
    }
    startActivity(
      Intent(this, MainActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
      }
    )
    finish()
  }
}
