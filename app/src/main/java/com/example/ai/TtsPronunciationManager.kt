package com.example.ai

import android.content.Context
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
  val statusMessage: String = "Initializing speech engine...",
)

class TtsPronunciationManager(context: Context) {

  private val appContext = context.applicationContext
  private val _state = MutableStateFlow(TtsPlaybackState())
  val state: StateFlow<TtsPlaybackState> = _state.asStateFlow()

  private var tts: TextToSpeech? = null
  private var pendingChunks: List<String> = emptyList()
  private var currentChunkIdx = 0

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
  }

  fun resume() {
    if (!_state.value.isPaused || pendingChunks.isEmpty()) return
    _state.update { it.copy(isSpeaking = true, isPaused = false) }
    speakCurrentChunk()
  }

  fun stop() {
    pendingChunks = emptyList()
    currentChunkIdx = 0
    tts?.stop()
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
