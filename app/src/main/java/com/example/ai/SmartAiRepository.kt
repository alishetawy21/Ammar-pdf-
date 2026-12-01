package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.MedicalFlashcard
import com.example.data.local.MedicalSpecialty
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONArray
import org.json.JSONObject

private const val TAG = "SmartAiRepository"

data class TranslationResult(
  val translatedText: String,
  val usedCloudAi: Boolean,
  val note: String = "",
)

data class OcrPageResult(
  val extractedText: String,
  val usedCloudAi: Boolean,
  val statusMessage: String,
)

data class StudySummaryResult(
  val summaryText: String,
  val flashcards: List<MedicalFlashcard>,
  val usedCloudAi: Boolean,
)

data class ExtractedCalendarDraft(
  val title: String,
  val dateIso: String,
  val startTime: String,
  val endTime: String,
  val location: String,
  val description: String,
  val reminderMinutes: Int,
  val isAmbiguous: Boolean,
  val clarificationPrompt: String,
  val usedCloudAi: Boolean,
)

class SmartAiRepository {

  private val generalModel by lazy {
    Firebase.ai.generativeModel(modelName = "gemini-3.8-flash")
  }

  private val calendarSchema by lazy {
    Schema.obj(
      properties =
        mapOf(
          "title" to Schema.string(description = "Concise calendar event title"),
          "dateIso" to Schema.string(description = "Event date in YYYY-MM-DD format if clear, else empty"),
          "startTime" to Schema.string(description = "Start time in HH:mm 24-hour format"),
          "endTime" to Schema.string(description = "End time in HH:mm 24-hour format"),
          "location" to Schema.string(description = "Location or room if mentioned"),
          "description" to Schema.string(description = "Event details or clinical/study agenda"),
          "reminderMinutes" to Schema.integer(description = "Suggested reminder minutes before start"),
          "isAmbiguous" to
            Schema.boolean(
              description = "True if date or time is missing, relative without anchor, or ambiguous"
            ),
          "clarificationPrompt" to
            Schema.string(
              description = "Clear question asking the user to clarify ambiguous date/time"
            ),
        ),
      optionalProperties = listOf("location", "endTime", "clarificationPrompt"),
    )
  }

  private val calendarModel by lazy {
    Firebase.ai.generativeModel(
      modelName = "gemini-3.8-flash",
      generationConfig =
        generationConfig {
          responseMimeType = "application/json"
          responseSchema = calendarSchema
        },
    )
  }

  fun streamReadingAssistant(
    userPrompt: String,
    documentContext: String,
    isMedicalContext: Boolean,
  ): Flow<String> = flow {
    val systemNote =
      if (isMedicalContext) {
        "You are a helpful medical study reading assistant. Always maintain an academic tone, never claim your output is verified clinical advice, and clearly summarize or explain the provided excerpt."
      } else {
        "You are a concise, accurate PDF reading assistant. Answer clearly in the language of the user's question (English or Arabic)."
      }
    val combinedPrompt = buildString {
      appendLine(systemNote)
      if (documentContext.isNotBlank()) {
        appendLine("\n--- Document Excerpt ---")
        appendLine(documentContext.take(8000))
      }
      appendLine("\n--- Question ---")
      appendLine(userPrompt)
    }

    val sb = StringBuilder()
    withTimeout(60_000L) {
      generalModel.generateContentStream(combinedPrompt).collect { chunk ->
        val chunkText = chunk.text.orEmpty()
        if (chunkText.isNotEmpty()) {
          sb.append(chunkText)
          emit(sb.toString())
        }
      }
    }
    if (sb.isBlank()) {
      error("AI returned an empty response.")
    }
  }

  suspend fun translateText(
    sourceText: String,
    sourceLang: String,
    targetLang: String,
    allowCloudAi: Boolean,
  ): TranslationResult {
    val trimmed = sourceText.trim()
    if (trimmed.isEmpty()) return TranslationResult("", usedCloudAi = false)

    if (!allowCloudAi) {
      return offlineFallbackTranslate(trimmed, sourceLang, targetLang)
    }

    return try {
      val prompt =
        """
        Translate the following text from $sourceLang to $targetLang.
        Preserve paragraph breaks, bullet formatting, and medical/academic terminology accurately.
        Return ONLY the translated text without commentary or markdown fences.

        Text:
        $trimmed
        """
          .trimIndent()
      val response = withTimeout(60_000L) { generalModel.generateContent(prompt) }
      val resultText = response.text?.trim()
      if (!resultText.isNullOrBlank()) {
        TranslationResult(translatedText = resultText, usedCloudAi = true)
      } else {
        offlineFallbackTranslate(trimmed, sourceLang, targetLang)
      }
    } catch (e: CancellationException) {
      if (e is TimeoutCancellationException) {
        Log.e(TAG, "Translation timed out; falling back to offline dictionary", e)
        offlineFallbackTranslate(trimmed, sourceLang, targetLang)
          .copy(note = "Cloud AI timed out — showing offline glossary match.")
      } else {
        throw e
      }
    } catch (e: Exception) {
      Log.e(TAG, "Cloud translation failed; using offline fallback", e)
      offlineFallbackTranslate(trimmed, sourceLang, targetLang)
        .copy(note = "Offline fallback used (${e.localizedMessage ?: "network unavailable"}). ")
    }
  }

  suspend fun getPronunciationGuidance(word: String, accentLabel: String, allowCloudAi: Boolean): String {
    val clean = word.trim()
    if (clean.isEmpty()) return ""
    val localBreakdown = buildLocalSyllableHint(clean)
    if (!allowCloudAi) return localBreakdown

    return try {
      val prompt =
        "Provide concise pronunciation guidance for \"$clean\" in $accentLabel (IPA, stressed syllable, and a short memory tip in 2 lines)."
      val response = withTimeout(30_000L) { generalModel.generateContent(prompt) }
      response.text?.trim()?.takeIf { it.isNotEmpty() } ?: localBreakdown
    } catch (e: CancellationException) {
      if (e is TimeoutCancellationException) localBreakdown else throw e
    } catch (_: Exception) {
      localBreakdown
    }
  }

  suspend fun performPageOcr(bitmap: Bitmap?, allowCloudAi: Boolean): OcrPageResult {
    if (bitmap == null || bitmap.isRecycled) {
      return OcrPageResult(
        extractedText = "",
        usedCloudAi = false,
        statusMessage = "Unable to render PDF page image for OCR.",
      )
    }
    if (!allowCloudAi) {
      return OcrPageResult(
        extractedText = "",
        usedCloudAi = false,
        statusMessage =
          "Scanned page detected. Enable Cloud AI Consent in Settings or AI Assistant to run Arabic/English Vision OCR.",
      )
    }
    return try {
      val input =
        content {
          image(bitmap)
          text(
            "Extract all printed or handwritten text from this scanned PDF page verbatim (preserve Arabic and English text, headings, and medical terminology). Return ONLY the extracted text."
          )
        }
      val response = withTimeout(60_000L) { generalModel.generateContent(input) }
      val extracted = response.text?.trim().orEmpty()
      if (extracted.isNotEmpty()) {
        OcrPageResult(
          extractedText = extracted,
          usedCloudAi = true,
          statusMessage = "OCR extracted ${extracted.length} characters from scanned page.",
        )
      } else {
        OcrPageResult(
          extractedText = "",
          usedCloudAi = true,
          statusMessage = "No readable text detected on this scanned page.",
        )
      }
    } catch (e: CancellationException) {
      if (e is TimeoutCancellationException) {
        OcrPageResult("", usedCloudAi = false, statusMessage = "OCR timed out. Please retry.")
      } else {
        throw e
      }
    } catch (e: Exception) {
      Log.e(TAG, "OCR failed", e)
      OcrPageResult(
        extractedText = "",
        usedCloudAi = false,
        statusMessage = "OCR failed: ${e.localizedMessage ?: "Network unavailable"}",
      )
    }
  }

  suspend fun generateMedicalStudyAids(
    sourceText: String,
    specialty: MedicalSpecialty,
    allowCloudAi: Boolean,
  ): StudySummaryResult {
    val clean = sourceText.trim()
    if (clean.isEmpty()) {
      return StudySummaryResult(
        summaryText = "Open a PDF page or add clinical notes first to generate study summaries and flashcards.",
        flashcards = emptyList(),
        usedCloudAi = false,
      )
    }

    if (allowCloudAi) {
      val cloudResult =
        runCatching {
            val prompt =
              """
              You are an academic medical study assistant for ${specialty.displayNameEn}.
              From the study material below, return strict JSON with:
              {"summary":"3-5 concise high-yield study bullets (academic only, not clinical advice)","flashcards":[{"q":"concise question","a":"concise answer"}]}
              Generate up to 5 flashcards.

              Study material:
              ${clean.take(6000)}
              """
                .trimIndent()
            val response = withTimeout(60_000L) { generalModel.generateContent(prompt) }
            val raw = response.text?.trim().orEmpty()
            val jsonStart = raw.indexOf('{')
            val jsonEnd = raw.lastIndexOf('}')
            if (jsonStart >= 0 && jsonEnd > jsonStart) {
              val obj = JSONObject(raw.substring(jsonStart, jsonEnd + 1))
              val summary = obj.optString("summary").trim()
              val arr = obj.optJSONArray("flashcards") ?: JSONArray()
              val cards =
                (0 until arr.length()).mapNotNull { idx ->
                  val item = arr.optJSONObject(idx) ?: return@mapNotNull null
                  val q = item.optString("q").trim()
                  val a = item.optString("a").trim()
                  if (q.isEmpty() || a.isEmpty()) null
                  else
                    MedicalFlashcard(
                      id = UUID.randomUUID().toString(),
                      question = q,
                      answer = a,
                      specialty = specialty,
                      isAiGenerated = true,
                    )
                }
              if (summary.isNotEmpty() || cards.isNotEmpty()) {
                StudySummaryResult(
                  summaryText = summary.ifBlank { clean.take(360) },
                  flashcards = cards,
                  usedCloudAi = true,
                )
              } else null
            } else null
          }
          .getOrNull()
      if (cloudResult != null) return cloudResult
    }

    return buildOfflineStudyAids(clean, specialty)
  }

  fun buildOfflineStudyAids(
    sourceText: String,
    specialty: MedicalSpecialty,
  ): StudySummaryResult {
    val sentences =
      sourceText
        .split(Regex("(?<=[.!?؟\\n])\\s+|\\n+"))
        .map { it.trim() }
        .filter { it.length >= 16 }
        .distinct()

    val summaryLines =
      if (sentences.isEmpty()) listOf(sourceText.take(280))
      else sentences.take(4).map { "• $it" }

    val cards =
      sentences.take(5).mapIndexed { index, sentence ->
        val colonIdx = sentence.indexOf(':')
        val dashIdx = sentence.indexOf(" - ")
        when {
          colonIdx in 4..45 ->
            MedicalFlashcard(
              id = "offline_fc_$index",
              question = "Define / explain: ${sentence.substring(0, colonIdx).trim()}",
              answer = sentence.substring(colonIdx + 1).trim(),
              specialty = specialty,
              isAiGenerated = false,
            )
          dashIdx in 4..45 ->
            MedicalFlashcard(
              id = "offline_fc_$index",
              question = "Key point on: ${sentence.substring(0, dashIdx).trim()}",
              answer = sentence.substring(dashIdx + 3).trim(),
              specialty = specialty,
              isAiGenerated = false,
            )
          else -> {
            val words = sentence.split(Regex("\\s+")).filter { it.length > 4 }
            val focus = words.firstOrNull() ?: "Concept ${index + 1}"
            MedicalFlashcard(
              id = "offline_fc_$index",
              question = "${specialty.displayNameEn} Review (${index + 1}): Key concept involving \"$focus\"?",
              answer = sentence,
              specialty = specialty,
              isAiGenerated = false,
            )
          }
        }
      }

    return StudySummaryResult(
      summaryText = summaryLines.joinToString("\n"),
      flashcards = cards,
      usedCloudAi = false,
    )
  }

  private fun formatCalendarIso(cal: Calendar): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)

  suspend fun extractCalendarEvent(
    rawText: String,
    allowCloudAi: Boolean,
  ): ExtractedCalendarDraft {
    val trimmed = rawText.trim()
    val today = formatCalendarIso(Calendar.getInstance())
    if (!allowCloudAi) {
      return offlineExtractCalendar(trimmed)
    }

    return try {
      val prompt =
        """
        Today's date is $today.
        Extract a calendar event from the following English or Arabic text.
        If the date or time is missing or ambiguous (e.g. "next week" or "morning" without an exact hour), set isAmbiguous = true and write a brief clarificationPrompt.

        Text:
        $trimmed
        """
          .trimIndent()
      val response = withTimeout(60_000L) { calendarModel.generateContent(content { text(prompt) }) }
      val jsonStr = response.text ?: return offlineExtractCalendar(trimmed)
      val json = JSONObject(jsonStr)
      ExtractedCalendarDraft(
        title = json.optString("title").ifBlank { trimmed.take(48) },
        dateIso = json.optString("dateIso").ifBlank { today },
        startTime = json.optString("startTime").ifBlank { "09:00" },
        endTime = json.optString("endTime").ifBlank { "10:00" },
        location = json.optString("location"),
        description = json.optString("description").ifBlank { trimmed },
        reminderMinutes = json.optInt("reminderMinutes", 15).coerceIn(0, 1440),
        isAmbiguous = json.optBoolean("isAmbiguous", false),
        clarificationPrompt = json.optString("clarificationPrompt"),
        usedCloudAi = true,
      )
    } catch (e: CancellationException) {
      if (e is TimeoutCancellationException) offlineExtractCalendar(trimmed) else throw e
    } catch (e: Exception) {
      Log.e(TAG, "Cloud calendar extraction failed; using offline parser", e)
      offlineExtractCalendar(trimmed)
    }
  }

  fun offlineExtractCalendar(rawText: String): ExtractedCalendarDraft {
    val todayCal = Calendar.getInstance()
    val lower = rawText.lowercase()
    var isAmbiguous = false
    val reasons = mutableListOf<String>()

    val isoRegex = Regex("""\b(20\d{2}-\d{2}-\d{2})\b""")
    val slashRegex = Regex("""\b(\d{1,2})/(\d{1,2})(?:/(20\d{2}))?\b""")
    val time24Regex = Regex("""\b([01]?\d|2[0-3]):([0-5]\d)\b""")
    val time12Regex = Regex("""\b(1[0-2]|0?\d)(?::([0-5]\d))?\s*(am|pm|صباحا|صباحاً|مساء|مساءً)\b""", RegexOption.IGNORE_CASE)

    val dateIso =
      when {
        isoRegex.containsMatchIn(rawText) -> isoRegex.find(rawText)!!.groupValues[1]
        slashRegex.containsMatchIn(rawText) -> {
          val m = slashRegex.find(rawText)!!
          val dayOrMonth1 = m.groupValues[1].toIntOrNull() ?: 1
          val dayOrMonth2 = m.groupValues[2].toIntOrNull() ?: 1
          val year = m.groupValues[3].toIntOrNull() ?: todayCal.get(Calendar.YEAR)
          val month = dayOrMonth1.coerceIn(1, 12)
          val day = dayOrMonth2.coerceIn(1, 28)
          "%04d-%02d-%02d".format(Locale.US, year, month, day)
        }
        lower.contains("tomorrow") || rawText.contains("غد") || rawText.contains("بكرة") -> {
          val tomorrow = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
          formatCalendarIso(tomorrow)
        }
        lower.contains("today") || rawText.contains("اليوم") ->
          formatCalendarIso(todayCal)
        else -> {
          isAmbiguous = true
          reasons += "Exact date not specified"
          formatCalendarIso(todayCal)
        }
      }

    var startTime = "09:00"
    var endTime = "10:00"
    val m12 = time12Regex.find(rawText)
    val m24 = time24Regex.find(rawText)
    when {
      m12 != null -> {
        var hour = m12.groupValues[1].toIntOrNull() ?: 9
        val min = m12.groupValues[2].toIntOrNull() ?: 0
        val meridiem = m12.groupValues[3].lowercase()
        val isPm = meridiem == "pm" || meridiem.startsWith("مساء")
        if (isPm && hour < 12) hour += 12
        if (!isPm && hour == 12) hour = 0
        startTime = "%02d:%02d".format(hour.coerceIn(0, 23), min.coerceIn(0, 59))
        endTime = "%02d:%02d".format(((hour + 1) % 24), min.coerceIn(0, 59))
      }
      m24 != null -> {
        val hour = m24.groupValues[1].toIntOrNull() ?: 9
        val min = m24.groupValues[2].toIntOrNull() ?: 0
        startTime = "%02d:%02d".format(hour, min)
        endTime = "%02d:%02d".format((hour + 1) % 24, min)
      }
      else -> {
        isAmbiguous = true
        reasons += "Start time not specified"
      }
    }

    val locMatch = Regex("""(?:at|in|في|بـ)\s+([A-Za-z0-9\u0600-\u06FF\s]{2,32})""").find(rawText)
    val location = locMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()
    val title = rawText.lineSequence().firstOrNull()?.trim()?.take(60).orEmpty().ifBlank { "Study / Clinical Event" }

    return ExtractedCalendarDraft(
      title = title,
      dateIso = dateIso,
      startTime = startTime,
      endTime = endTime,
      location = location,
      description = rawText,
      reminderMinutes = 15,
      isAmbiguous = isAmbiguous,
      clarificationPrompt =
        if (isAmbiguous) "${reasons.joinToString(" & ")}. Please confirm date and time before saving."
        else "",
      usedCloudAi = false,
    )
  }

  private fun offlineFallbackTranslate(
    text: String,
    sourceLang: String,
    targetLang: String,
  ): TranslationResult {
    val paragraphs = text.split("\n")
    val isEnToAr = targetLang.contains("Arabic", ignoreCase = true) || targetLang == "ar"
    val isArToEn = sourceLang.contains("Arabic", ignoreCase = true) || sourceLang == "ar"

    val dictionary =
      if (isEnToAr) {
        enToArMedicalGlossary
      } else if (isArToEn) {
        arToEnMedicalGlossary
      } else {
        emptyMap()
      }

    if (dictionary.isEmpty()) {
      return TranslationResult(
        translatedText = text,
        usedCloudAi = false,
        note = "Offline mode supports Arabic-English glossary translation; enable Cloud AI for $targetLang.",
      )
    }

    var matchedAny = false
    val translatedParagraphs =
      paragraphs.map { para ->
        var current = para
        for ((k, v) in dictionary) {
          val isAscii = k.all { it.code < 128 }
          val regex =
            if (isAscii) {
              Regex("\\b${Regex.escape(k)}\\b", RegexOption.IGNORE_CASE)
            } else {
              Regex(Regex.escape(k))
            }
          if (regex.containsMatchIn(current)) {
            current = regex.replace(current, v)
            matchedAny = true
          }
        }
        current
      }

    val output = translatedParagraphs.joinToString("\n")
    val note =
      if (matchedAny) {
        "Translated using offline Arabic-English medical/study glossary."
      } else {
        "No exact offline glossary match for full sentence. Connect to Cloud AI (Firebase AI Logic) for full neural translation."
      }
    return TranslationResult(translatedText = output, usedCloudAi = false, note = note)
  }

  private fun buildLocalSyllableHint(word: String): String {
    val vowels = setOf('a', 'e', 'i', 'o', 'u', 'y')
    val clean = word.lowercase()
    val chunks = mutableListOf<String>()
    val current = StringBuilder()
    for (i in clean.indices) {
      val ch = clean[i]
      current.append(ch)
      if (ch in vowels && i + 1 < clean.length && clean[i + 1] !in vowels && current.length >= 2) {
        chunks += current.toString()
        current.clear()
      }
    }
    if (current.isNotEmpty()) {
      if (chunks.isNotEmpty() && current.length == 1) {
        chunks[chunks.lastIndex] = chunks.last() + current.toString()
      } else {
        chunks += current.toString()
      }
    }
    val syllables = if (chunks.isEmpty()) word else chunks.joinToString(" · ")
    return "Syllables: $syllables (Tap Speak for British English / Arabic system voice)."
  }

  companion object {
    private val enToArMedicalGlossary =
      linkedMapOf(
        "intensive care unit" to "وحدة العناية المركزة",
        "emergency medicine" to "طب الطوارئ",
        "internal medicine" to "الطب الباطني",
        "blood pressure" to "ضغط الدم",
        "heart rate" to "معدل ضربات القلب",
        "cardiology" to "أمراض القلب",
        "myocardial infarction" to "احتشاء عضلة القلب",
        "pneumonia" to "الالتهاب الرئوي",
        "diabetes" to "داء السكري",
        "hypertension" to "ارتفاع ضغط الدم",
        "antibiotic" to "مضاد حيوي",
        "diagnosis" to "التشخيص",
        "treatment" to "العلاج",
        "patient" to "المريض",
        "surgery" to "الجراحة",
        "fever" to "الحمى",
        "pain" to "الألم",
        "summary" to "ملخص",
        "study" to "دراسة",
        "exam" to "اختبار",
        "meeting" to "اجتماع",
        "tomorrow" to "غداً",
        "today" to "اليوم",
      )

    private val arToEnMedicalGlossary =
      enToArMedicalGlossary.entries.associate { (en, ar) -> ar to en }
  }
}
