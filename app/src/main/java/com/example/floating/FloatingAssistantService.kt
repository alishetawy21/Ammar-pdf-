package com.example.floating

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.ai.SmartAiRepository
import com.example.ai.TtsPronunciationManager
import com.example.data.local.AppPreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class FloatingAssistantService : Service() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var windowManager: WindowManager? = null
  private var bubbleView: View? = null
  private var panelView: View? = null
  private var isExpanded = false

  private val aiRepository by lazy { SmartAiRepository() }
  private lateinit var ttsManager: TtsPronunciationManager
  private lateinit var prefsRepository: AppPreferencesRepository

  override fun onCreate() {
    super.onCreate()
    ttsManager = TtsPronunciationManager(this)
    prefsRepository = AppPreferencesRepository(this)
    createNotificationChannel()
    startForeground(NOTIFICATION_ID, buildNotification())
    FloatingTextBus.setServiceRunning(true)

    if (Settings.canDrawOverlays(this)) {
      windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
      showBubbleOverlay()
    } else {
      Toast.makeText(this, "Overlay permission required for floating bubble.", Toast.LENGTH_SHORT)
        .show()
      stopSelf()
    }
  }

  override fun onDestroy() {
    removeViews()
    ttsManager.shutdown()
    FloatingTextBus.setServiceRunning(false)
    serviceScope.cancel()
    super.onDestroy()
  }

  override fun onBind(intent: Intent?): IBinder? = null

  private fun showBubbleOverlay() {
    val wm = windowManager ?: return
    val layoutType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      } else {
        @Suppress("DEPRECATION")
        WindowManager.LayoutParams.TYPE_PHONE
      }

    val bubbleParams =
      WindowManager.LayoutParams(
          WindowManager.LayoutParams.WRAP_CONTENT,
          WindowManager.LayoutParams.WRAP_CONTENT,
          layoutType,
          WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
          PixelFormat.TRANSLUCENT,
        )
        .apply {
          gravity = Gravity.TOP or Gravity.START
          x = 40
          y = 260
        }

    val bubble =
      TextView(this).apply {
        text = "AI"
        setTextColor(Color.WHITE)
        textSize = 15f
        gravity = Gravity.CENTER
        val sizePx = (52 * resources.displayMetrics.density).toInt()
        width = sizePx
        height = sizePx
        background =
          GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor("#0F2942"))
            setStroke((2 * resources.displayMetrics.density).toInt(), Color.parseColor("#38BDF8"))
          }
        contentDescription = "Smart PDF Floating Assistant"
      }

    var startX = 0
    var startY = 0
    var touchX = 0f
    var touchY = 0f
    bubble.setOnTouchListener { _, event ->
      when (event.action) {
        MotionEvent.ACTION_DOWN -> {
          startX = bubbleParams.x
          startY = bubbleParams.y
          touchX = event.rawX
          touchY = event.rawY
          true
        }
        MotionEvent.ACTION_MOVE -> {
          bubbleParams.x = startX + (event.rawX - touchX).toInt()
          bubbleParams.y = startY + (event.rawY - touchY).toInt()
          wm.updateViewLayout(bubble, bubbleParams)
          true
        }
        MotionEvent.ACTION_UP -> {
          val moved = kotlin.math.abs(event.rawX - touchX) + kotlin.math.abs(event.rawY - touchY)
          if (moved < 18f) {
            toggleExpandedPanel()
          }
          true
        }
        else -> false
      }
    }

    bubbleView = bubble
    wm.addView(bubble, bubbleParams)
  }

  private fun toggleExpandedPanel() {
    val wm = windowManager ?: return
    if (isExpanded) {
      panelView?.let { runCatching { wm.removeView(it) } }
      panelView = null
      isExpanded = false
      return
    }

    val layoutType =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
      } else {
        @Suppress("DEPRECATION")
        WindowManager.LayoutParams.TYPE_PHONE
      }

    val panelParams =
      WindowManager.LayoutParams(
          (320 * resources.displayMetrics.density).toInt(),
          WindowManager.LayoutParams.WRAP_CONTENT,
          layoutType,
          WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
          PixelFormat.TRANSLUCENT,
        )
        .apply { gravity = Gravity.CENTER }

    val container =
      LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val pad = (16 * resources.displayMetrics.density).toInt()
        setPadding(pad, pad, pad, pad)
        background =
          GradientDrawable().apply {
            cornerRadius = 24f
            setColor(Color.parseColor("#0F172A"))
            setStroke(2, Color.parseColor("#38BDF8"))
          }
      }

    val titleRow =
      TextView(this).apply {
        text = "LinguaFloat · Smart PDF Assistant"
        setTextColor(Color.WHITE)
        textSize = 15f
      }
    container.addView(titleRow)

    val inputBox =
      EditText(this).apply {
        setText(
          FloatingTextBus.capturedText.value.ifBlank { readClipboardText() },
        )
        hint = "Paste or capture text (EN / AR)..."
        setHintTextColor(Color.LTGRAY)
        setTextColor(Color.WHITE)
        maxLines = 4
      }
    container.addView(inputBox)

    val outputView =
      TextView(this).apply {
        setTextColor(Color.parseColor("#BAE6FD"))
        textSize = 13f
        setPadding(0, 8, 0, 8)
      }
    container.addView(outputView)

    fun makeActionButton(label: String, onClick: () -> Unit): Button =
      Button(this).apply {
        text = label
        textSize = 12f
        setOnClickListener { onClick() }
      }

    val row1 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    row1.addView(
      makeActionButton("Paste") {
        val clip = readClipboardText()
        if (clip.isNotBlank()) inputBox.setText(clip)
      }
    )
    row1.addView(
      makeActionButton("AR ↔ EN") {
        val src = inputBox.text.toString().trim()
        if (src.isEmpty()) return@makeActionButton
        val isArabic = src.any { it in '\u0600'..'\u06FF' }
        val srcLang = if (isArabic) "Arabic" else "English"
        val dstLang = if (isArabic) "English" else "Arabic"
        outputView.text = "Translating..."
        serviceScope.launch {
          val prefs = prefsRepository.preferencesFlow.first()
          val res = aiRepository.translateText(src, srcLang, dstLang, prefs.allowCloudAiForMedicalDocs)
          outputView.text = res.translatedText
        }
      }
    )
    row1.addView(
      makeActionButton("Speak") {
        val textToSpeak = outputView.text.toString().ifBlank { inputBox.text.toString() }
        val isArabic = textToSpeak.any { it in '\u0600'..'\u06FF' }
        ttsManager.speakText(textToSpeak, if (isArabic) "ar" else "en-GB")
      }
    )
    container.addView(row1)

    val row2 = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
    row2.addView(
      makeActionButton("Copy") {
        val out = outputView.text.toString().ifBlank { inputBox.text.toString() }
        if (out.isNotBlank()) {
          val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
          cm.setPrimaryClip(ClipData.newPlainText("Smart PDF Translation", out))
          Toast.makeText(this, "Copied", Toast.LENGTH_SHORT).show()
        }
      }
    )
    row2.addView(
      makeActionButton("Open App") {
        FloatingTextBus.updateCapturedText(inputBox.text.toString())
        val launch =
          Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
          }
        startActivity(launch)
        toggleExpandedPanel()
      }
    )
    row2.addView(makeActionButton("Close") { toggleExpandedPanel() })
    container.addView(row2)

    panelView = container
    isExpanded = true
    wm.addView(container, panelParams)
  }

  private fun readClipboardText(): String {
    val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    return cm.primaryClip?.getItemAt(0)?.coerceToText(this)?.toString()?.trim().orEmpty()
  }

  private fun removeViews() {
    val wm = windowManager ?: return
    bubbleView?.let { runCatching { wm.removeView(it) } }
    panelView?.let { runCatching { wm.removeView(it) } }
    bubbleView = null
    panelView = null
  }

  private fun createNotificationChannel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val channel =
        NotificationChannel(
          CHANNEL_ID,
          getString(R.string.floating_channel_name),
          NotificationManager.IMPORTANCE_LOW,
        )
      channel.description = getString(R.string.floating_channel_desc)
      val nm = getSystemService(NotificationManager::class.java)
      nm.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(): Notification {
    val openIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(getString(R.string.floating_notification_title))
      .setContentText(getString(R.string.floating_notification_text))
      .setContentIntent(openIntent)
      .setOngoing(true)
      .build()
  }

  companion object {
    private const val CHANNEL_ID = "smart_pdf_floating_channel"
    private const val NOTIFICATION_ID = 4102
  }
}
