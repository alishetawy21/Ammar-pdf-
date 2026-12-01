package com.example.ai

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class TtsPlaybackState(
  val isEngineReady: Boolean = false,
  val isSpeaking: Boolean = false,
  val isPaused: Boolean = false,
  val activeText: String = "",
  val sentences: List<String> = emptyList(),
  val currentSentenceIndex: Int = 0,
  val highlightedWordStart: Int = -1,
  val highlightedWordEnd: Int = -1,
  val selectedLocaleTag: String = "en-GB",
  val speechRate: Float = 1.0f,
  val ukEnglishAvailable: Boolean = false,
  val usEnglishAvailable: Boolean = false,
  val arabicAvailable: Boolean = false,
  val hasAudioFocus: Boolean = false,
  val statusMessage: String = "Initializing speech engine...",
)

class TtsPronunciationManager(context: Context) {

  private val appContext = context.applicationContext
  private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
  private val _state = MutableStateFlow(TtsPlaybackState())
  val state: StateFlow<TtsPlaybackState> = _state.asStateFlow()

  private var tts: TextToSpeech? = null
  private var pendingChunks: List<String> = emptyList()
  private var currentChunkIdx = 0
  private var focusRequest: AudioFocusRequest? = null

  private val focusChangeListener =
    AudioManager.OnAudioFocusChangeListener { focusChange ->
      when (focusChange) {
        AudioManager.AUDIOFOCUS_LOSS,
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
          if (_state.value.isSpeaking) {
            pause()
            _state.update {
              it.copy(
                hasAudioFocus = false,
                statusMessage = "Speech paused due to audio focus interruption.",
              )
            }
          }
        }
        AudioManager.AUDIOFOCUS_GAIN -> {
          _state.update { it.copy(hasAudioFocus = true) }
        }
      }
    }

  init {
    tts =
      TextToSpeech(appContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
          val engine = tts
          val ukAvail =
            engine?.isLanguageAvailable(Locale.UK)?.let {
              it >= TextToSpeech.LANG_AVAILABLE
            } == true
          val usAvail =
            engine?.isLanguageAvailable(Locale.US)?.let {
              it >= TextToSpeech.LANG_AVAILABLE
            } == true
          val arAvail =
            engine?.isLanguageAvailable(Locale("ar"))?.let {
              it >= TextToSpeech.LANG_AVAILABLE
            } == true

          configureListener(engine)
          val defaultTag =
            when {
              ukAvail -> "en-GB"
              usAvail -> "en-US"
              arAvail -> "ar"
              else -> "en-GB"
            }
          applyLocaleInternal(defaultTag)
          _state.update {
            it.copy(
              isEngineReady = true,
              ukEnglishAvailable = ukAvail,
              usEnglishAvailable = usAvail,
              arabicAvailable = arAvail,
              selectedLocaleTag = defaultTag,
              statusMessage = buildAvailabilitySummary(ukAvail, usAvail, arAvail),
            )
          }
        } else {
          _state.update {
            it.copy(
              isEngineReady = false,
              statusMessage = "System Text-to-Speech unavailable on this device.",
            )
          }
        }
      }
  }

  private fun configureListener(engine: TextToSpeech?) {
    engine?.setOnUtteranceProgressListener(
      object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String?) {
          _state.update { it.copy(isSpeaking = true, isPaused = false) }
        }

        override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
          _state.update { it.copy(highlightedWordStart = start, highlightedWordEnd = end) }
        }

        override fun onDone(utteranceId: String?) {
          val nextIdx = currentChunkIdx + 1
          if (nextIdx < pendingChunks.size && _state.value.isSpeaking && !_state.value.isPaused) {
            currentChunkIdx = nextIdx
            speakCurrentChunk()
          } else {
            abandonAudioFocus()
            _state.update {
              it.copy(
                isSpeaking = false,
                isPaused = false,
                highlightedWordStart = -1,
                highlightedWordEnd = -1,
              )
            }
          }
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
          abandonAudioFocus()
          _state.update {
            it.copy(
              isSpeaking = false,
              isPaused = false,
              statusMessage = "TTS playback error for selected voice.",
            )
          }
        }
      }
    )
  }

  fun setVoiceAndSpeed(localeTag: String, speechRate: Float) {
    val clampedRate = speechRate.coerceIn(0.5f, 2.0f)
    tts?.setSpeechRate(clampedRate)
    val available = applyLocaleInternal(localeTag)
    _state.update {
      it.copy(
        selectedLocaleTag = localeTag,
        speechRate = clampedRate,
        statusMessage =
          if (available) "Voice set to $localeTag (${"%.1f".format(clampedRate)}x)"
          else "Voice $localeTag is not installed on this device; using system fallback.",
      )
    }
  }

  fun speakText(text: String, localeTagOverride: String? = null) {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return
    if (!_state.value.isEngineReady) {
      _state.update { it.copy(statusMessage = "TTS engine is still initializing.") }
      return
    }
    requestAudioFocus()
    if (localeTagOverride != null) {
      applyLocaleInternal(localeTagOverride)
    }
    val chunks = splitIntoSentences(trimmed)
    pendingChunks = chunks
    currentChunkIdx = 0
    _state.update {
      it.copy(
        activeText = trimmed,
        sentences = chunks,
        currentSentenceIndex = 0,
        isSpeaking = true,
        isPaused = false,
        highlightedWordStart = -1,
        highlightedWordEnd = -1,
      )
    }
    speakCurrentChunk()
  }

  fun speakWord(word: String, useBritishEnglish: Boolean = true) {
    val targetTag = if (useBritishEnglish) "en-GB" else _state.value.selectedLocaleTag
    speakText(word.trim(), localeTagOverride = targetTag)
  }

  fun pause() {
    if (!_state.value.isSpeaking) return
    _state.update { it.copy(isSpeaking = false, isPaused = true) }
    tts?.stop()
    abandonAudioFocus()
  }

  fun resume() {
    if (!_state.value.isPaused || pendingChunks.isEmpty()) return
    requestAudioFocus()
    _state.update { it.copy(isSpeaking = true, isPaused = false) }
    speakCurrentChunk()
  }

  fun stop() {
    pendingChunks = emptyList()
    currentChunkIdx = 0
    tts?.stop()
    abandonAudioFocus()
    _state.update {
      it.copy(
        isSpeaking = false,
        isPaused = false,
        currentSentenceIndex = 0,
        highlightedWordStart = -1,
        highlightedWordEnd = -1,
      )
    }
  }

  fun shutdown() {
    tts?.stop()
    tts?.shutdown()
    tts = null
    abandonAudioFocus()
  }

  private fun requestAudioFocus(): Boolean {
    val am = audioManager ?: return false
    val result =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val req =
          focusRequest
            ?: AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
              .setAudioAttributes(
                AudioAttributes.Builder()
                  .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                  .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                  .build()
              )
              .setOnAudioFocusChangeListener(focusChangeListener)
              .build()
              .also { focusRequest = it }
        am.requestAudioFocus(req)
      } else {
        @Suppress("DEPRECATION")
        am.requestAudioFocus(
          focusChangeListener,
          AudioManager.STREAM_MUSIC,
          AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
        )
      }
    val granted = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
    _state.update { it.copy(hasAudioFocus = granted) }
    return granted
  }

  private fun abandonAudioFocus() {
    val am = audioManager ?: return
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      focusRequest?.let { am.abandonAudioFocusRequest(it) }
    } else {
      @Suppress("DEPRECATION")
      am.abandonAudioFocus(focusChangeListener)
    }
    _state.update { it.copy(hasAudioFocus = false) }
  }

  private fun speakCurrentChunk() {
    val chunk = pendingChunks.getOrNull(currentChunkIdx) ?: return
    _state.update {
      it.copy(
        currentSentenceIndex = currentChunkIdx,
        highlightedWordStart = -1,
        highlightedWordEnd = -1,
      )
    }
    val params = Bundle()
    tts?.setSpeechRate(_state.value.speechRate)
    tts?.speak(chunk, TextToSpeech.QUEUE_FLUSH, params, "chunk_$currentChunkIdx")
  }

  private fun applyLocaleInternal(localeTag: String): Boolean {
    val locale =
      when (localeTag) {
        "en-GB" -> Locale.UK
        "en-US" -> Locale.US
        "ar" -> Locale("ar")
        else -> Locale.forLanguageTag(localeTag)
      }
    val result = tts?.setLanguage(locale) ?: TextToSpeech.LANG_NOT_SUPPORTED
    return result >= TextToSpeech.LANG_AVAILABLE
  }

  private fun splitIntoSentences(text: String): List<String> {
    val raw = text.split(Regex("(?<=[.!?؟\\n])\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
    return if (raw.isEmpty()) listOf(text) else raw
  }

  private fun buildAvailabilitySummary(uk: Boolean, us: Boolean, ar: Boolean): String {
    val available = buildList {
      if (uk) add("en-GB")
      if (us) add("en-US")
      if (ar) add("Arabic")
    }
    return if (available.isEmpty()) {
      "TTS ready (system default voice; install offline voice packs in Android Settings if needed)."
    } else {
      "Available voices: ${available.joinToString(", ")}"
    }
  }
}
