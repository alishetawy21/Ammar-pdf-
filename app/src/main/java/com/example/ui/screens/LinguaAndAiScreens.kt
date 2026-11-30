package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.ai.TtsPlaybackState
import com.example.data.local.MedicalSpecialty
import com.example.data.local.NoteOriginType
import com.example.ui.AiUiState
import com.example.ui.AppDestination
import com.example.ui.SmartPdfMainState
import com.example.ui.SmartPdfViewModel

@Composable
fun AiAssistantScreen(
  state: SmartPdfMainState,
  viewModel: SmartPdfViewModel,
) {
  var promptInput by remember { mutableStateOf("") }
  var includePageContext by remember { mutableStateOf(true) }
  val activeDoc = state.reader.activeDocument

  Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
    // Explicit Privacy Consent & Medical Disclaimer Card
    Surface(
      color =
        if (state.prefs.allowCloudAiForMedicalDocs) MaterialTheme.colorScheme.secondaryContainer
        else MaterialTheme.colorScheme.errorContainer,
      shape = MaterialTheme.shapes.medium,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(Icons.Default.Shield, contentDescription = null)
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text =
              if (state.prefs.allowCloudAiForMedicalDocs)
                "Cloud AI Consent Enabled · AI outputs are unverified study aids, not clinical advice."
              else
                "Medical Privacy Lock Active · Enable consent to send PDF text to Gemini AI.",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
        Switch(
          checked = state.prefs.allowCloudAiForMedicalDocs,
          onCheckedChange = viewModel::setCloudAiConsent,
          modifier = Modifier.testTag("ai_cloud_consent_switch"),
        )
      }
    }

    if (activeDoc != null) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          "Active PDF: ${activeDoc.title} (p.${state.reader.currentPage + 1})",
          style = MaterialTheme.typography.labelLarge,
          modifier = Modifier.weight(1f),
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Text("Include page", style = MaterialTheme.typography.labelMedium)
          Spacer(Modifier.width(6.dp))
          Switch(checked = includePageContext, onCheckedChange = { includePageContext = it })
        }
      }
    }

    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      val quickPrompts =
        listOf(
          "Summarize this page cleanly",
          "Explain key medical terms in Arabic & English",
          "Create 3 study flashcards from this excerpt",
        )
      items(quickPrompts) { qp ->
        AssistChip(
          onClick = { viewModel.askAiAssistant(qp, includePageContext) },
          label = { Text(qp) },
        )
      }
    }

    LazyColumn(
      modifier = Modifier.weight(1f).fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(8.dp),
      contentPadding = PaddingValues(vertical = 4.dp),
    ) {
      items(state.aiMessages) { (isUser, msg) ->
        Card(
          colors =
            CardDefaults.cardColors(
              containerColor =
                if (isUser) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surface,
            ),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
              text = if (isUser) "You" else "AI Reading Assistant (Unverified Study Aid)",
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.primary,
            )
            Text(msg, style = MaterialTheme.typography.bodyLarge)
            if (!isUser) {
              Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = { viewModel.speakText(msg) }) { Text("Speak") }
                TextButton(onClick = {
                  viewModel.saveClinicalNote(
                    title = "AI Study Explanation",
                    content = msg,
                    sourceExcerpt = if (includePageContext) state.reader.extractedPageText.take(300) else "",
                    originType = NoteOriginType.AI_EXPLANATION,
                    specialty =
                      activeDoc?.specialty?.let { runCatching { MedicalSpecialty.valueOf(it) }.getOrNull() }
                        ?: MedicalSpecialty.INTERNAL_MEDICINE,
                    tags = "ai-explanation",
                  )
                }) {
                  Text("Save to Medical Notes")
                }
              }
            }
          }
        }
      }

      when (val st = state.aiState) {
        AiUiState.Loading ->
          item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp))
              Text("Consulting Gemini 3.8 Flash...")
            }
          }
        is AiUiState.Streaming ->
          item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text("Streaming...", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                Text(st.text, style = MaterialTheme.typography.bodyLarge)
              }
            }
          }
        is AiUiState.Error ->
          item {
            Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.medium) {
              Text(st.message, color = MaterialTheme.colorScheme.onErrorContainer, modifier = Modifier.padding(12.dp))
            }
          }
        else -> Unit
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      OutlinedTextField(
        value = promptInput,
        onValueChange = { promptInput = it },
        placeholder = { Text("Ask about this PDF or medical concept...") },
        modifier = Modifier.weight(1f).testTag("ai_prompt_input"),
        maxLines = 3,
      )
      Button(
        onClick = {
          viewModel.askAiAssistant(promptInput, includePageContext)
          promptInput = ""
        },
        modifier = Modifier.testTag("ai_send_btn"),
      ) {
        Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send")
      }
    }
  }
}

@Composable
fun TranslationScreen(
  state: SmartPdfMainState,
  viewModel: SmartPdfViewModel,
  onNavigate: (AppDestination) -> Unit,
) {
  val context = LocalContext.current
  val languages = listOf("English", "Arabic", "French", "Spanish", "German", "Turkish")

  val srcIsRtl = state.translationSourceLang == "Arabic"
  val dstIsRtl = state.translationTargetLang == "Arabic"

  val isArabicUi = state.prefs.language == com.example.data.local.AppLanguage.AR

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(languages) { lang ->
            FilterChip(
              selected = state.translationSourceLang == lang,
              onClick = {
                viewModel.setTranslationInputs(state.translationSourceText, lang, state.translationTargetLang)
              },
              label = { Text(lang) },
            )
          }
        }
        IconButton(
          onClick = viewModel::swapTranslationLanguages,
          modifier = Modifier.testTag("translate_swap_btn"),
        ) {
          Icon(Icons.Default.SwapHoriz, contentDescription = "Swap languages")
        }
        LazyRow(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(languages) { lang ->
            FilterChip(
              selected = state.translationTargetLang == lang,
              onClick = {
                viewModel.setTranslationInputs(state.translationSourceText, state.translationSourceLang, lang)
              },
              label = { Text(lang) },
            )
          }
        }
      }
    }

    item {
      CompositionLocalProvider(
        LocalLayoutDirection provides if (srcIsRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
      ) {
        OutlinedTextField(
          value = state.translationSourceText,
          onValueChange = {
            viewModel.setTranslationInputs(it, state.translationSourceLang, state.translationTargetLang)
          },
          label = { Text("${state.translationSourceLang} Input") },
          minLines = 4,
          maxLines = 8,
          modifier = Modifier.fillMaxWidth().testTag("translate_source_input"),
        )
      }
    }

    item {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Button(
          onClick = viewModel::translateNow,
          enabled = !state.isTranslating,
          modifier = Modifier.weight(1f).testTag("translate_run_btn"),
        ) {
          Icon(Icons.Default.Translate, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(
            if (state.isTranslating) (if (isArabicUi) "جارٍ الترجمة..." else "Translating...")
            else (if (isArabicUi) "ترجمة" else "Translate")
          )
        }
        FilledTonalButton(
          onClick = viewModel::translateAndListenNow,
          enabled = !state.isTranslating,
          modifier = Modifier.weight(1.2f).testTag("translate_and_listen_btn"),
        ) {
          Icon(Icons.Default.RecordVoiceOver, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(6.dp))
          Text(if (isArabicUi) "ترجمة واستماع" else "Translate & Listen")
        }
        OutlinedButton(onClick = {
          val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
          val clip = cm.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString().orEmpty()
          if (clip.isNotBlank()) {
            viewModel.setTranslationInputs(clip, state.translationSourceLang, state.translationTargetLang)
          }
        }) {
          Icon(Icons.Default.ContentPaste, null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.width(4.dp))
          Text(if (isArabicUi) "لصق" else "Paste")
        }
      }
    }

    if (state.translationOutputText.isNotBlank()) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("${state.translationTargetLang} Output", style = MaterialTheme.typography.titleMedium)
              Row {
                IconButton(
                  onClick = {
                    val locale = if (state.translationTargetLang == "Arabic") "ar" else "en-GB"
                    viewModel.speakText(state.translationOutputText, locale)
                  },
                  modifier = Modifier.testTag("translate_speak_output_btn"),
                ) {
                  Icon(Icons.Default.VolumeUp, contentDescription = "Speak translation")
                }
                IconButton(
                  onClick = {
                    val locale = if (state.translationTargetLang == "Arabic") "ar" else "en-GB"
                    viewModel.speakText(state.translationOutputText, locale)
                    onNavigate(AppDestination.AUDIO)
                  },
                  modifier = Modifier.testTag("translate_open_audio_btn"),
                ) {
                  Icon(Icons.Default.RecordVoiceOver, contentDescription = "Open Audio & Speech player")
                }
                IconButton(onClick = {
                  val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                  cm.setPrimaryClip(ClipData.newPlainText("Translation", state.translationOutputText))
                  viewModel.postBanner("Translation copied.")
                }) {
                  Icon(Icons.Default.ContentCopy, contentDescription = "Copy translation")
                }
                IconButton(onClick = {
                  viewModel.setCalendarInput(state.translationOutputText)
                  onNavigate(AppDestination.CALENDAR)
                }) {
                  Icon(Icons.Default.Event, contentDescription = "Extract event")
                }
              }
            }
            if (state.translationNote.isNotBlank()) {
              Text(
                state.translationNote,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            CompositionLocalProvider(
              LocalLayoutDirection provides if (dstIsRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
            ) {
              Text(
                state.translationOutputText,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.fillMaxWidth().testTag("translate_output_text"),
              )
            }
          }
        }
      }
    }

    if (state.translationHistory.isNotEmpty()) {
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Recent Translations", style = MaterialTheme.typography.titleMedium)
          TextButton(onClick = viewModel::clearTranslationHistory) { Text("Clear") }
        }
      }
      items(state.translationHistory.take(10), key = { it.id }) { hist ->
        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
          Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            Text(
              "${hist.sourceLang} → ${hist.targetLang} · ${if (hist.usedCloudAi) "Cloud AI" else "Offline Glossary"}",
              style = MaterialTheme.typography.labelSmall,
            )
            Text(hist.sourceText, style = MaterialTheme.typography.bodyMedium, maxLines = 2)
            Spacer(Modifier.height(4.dp))
            Text(hist.translatedText, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
          }
        }
      }
    }
  }
}

@Composable
fun AudioPronunciationScreen(
  state: SmartPdfMainState,
  ttsState: TtsPlaybackState,
  viewModel: SmartPdfViewModel,
) {
  var customText by remember { mutableStateOf(state.reader.extractedPageText.ifBlank { "Myocardial perfusion improves rapidly after targeted reperfusion therapy." }) }
  var speed by remember(ttsState.speechRate) { mutableFloatStateOf(ttsState.speechRate) }

  LazyColumn(
    modifier = Modifier.fillMaxSize().testTag("audio_screen_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // Voice availability & speed card
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Text-to-Speech Voice Engine", style = MaterialTheme.typography.titleLarge)
          Text(ttsState.statusMessage, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

          LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
              FilterChip(
                selected = ttsState.selectedLocaleTag == "en-GB",
                onClick = { viewModel.updateTtsVoiceAndSpeed("en-GB", speed) },
                label = { Text("British English${if (ttsState.ukEnglishAvailable) " ✓" else " (Device check)"}") },
              )
            }
            item {
              FilterChip(
                selected = ttsState.selectedLocaleTag == "en-US",
                onClick = { viewModel.updateTtsVoiceAndSpeed("en-US", speed) },
                label = { Text("US English${if (ttsState.usEnglishAvailable) " ✓" else ""}") },
              )
            }
            item {
              FilterChip(
                selected = ttsState.selectedLocaleTag == "ar",
                onClick = { viewModel.updateTtsVoiceAndSpeed("ar", speed) },
                label = { Text("Arabic${if (ttsState.arabicAvailable) " ✓" else " (Check device)"}") },
              )
            }
          }

          Text("Speech Speed: ${"%.1f".format(speed)}x", style = MaterialTheme.typography.labelLarge)
          Slider(
            value = speed,
            onValueChange = { speed = it },
            onValueChangeFinished = { viewModel.updateTtsVoiceAndSpeed(ttsState.selectedLocaleTag, speed) },
            valueRange = 0.5f..2.0f,
          )
        }
      }
    }

    // Active Reading / Highlighting Player
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Document & Paragraph Reader", style = MaterialTheme.typography.titleLarge)
          OutlinedTextField(
            value = customText,
            onValueChange = { customText = it },
            label = { Text("Text to read aloud") },
            minLines = 3,
            maxLines = 6,
            modifier = Modifier.fillMaxWidth().testTag("tts_text_input"),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = { viewModel.speakText(customText) },
              modifier = Modifier.testTag("tts_play_btn"),
            ) {
              Icon(Icons.Default.PlayArrow, null)
              Spacer(Modifier.width(4.dp))
              Text("Speak")
            }
            if (ttsState.isSpeaking) {
              FilledTonalButton(onClick = { viewModel.ttsManager.pause() }, modifier = Modifier.testTag("tts_pause_btn")) {
                Icon(Icons.Default.Pause, null)
                Spacer(Modifier.width(4.dp))
                Text("Pause")
              }
            } else if (ttsState.isPaused) {
              FilledTonalButton(onClick = { viewModel.ttsManager.resume() }, modifier = Modifier.testTag("tts_resume_btn")) {
                Icon(Icons.Default.PlayArrow, null)
                Spacer(Modifier.width(4.dp))
                Text("Resume")
              }
            }
            OutlinedButton(onClick = { viewModel.ttsManager.stop() }, modifier = Modifier.testTag("tts_stop_btn")) {
              Icon(Icons.Default.Stop, null)
            }
          }

          if (state.reader.activeDocument != null) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              OutlinedButton(onClick = viewModel::readActivePdfPageAloud) {
                Text("Read Current PDF Page")
              }
              OutlinedButton(onClick = viewModel::readCompleteActivePdfAloud) {
                Text("Read Complete PDF")
              }
            }
          }

          if (ttsState.sentences.isNotEmpty()) {
            Surface(
              color = MaterialTheme.colorScheme.surfaceVariant,
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Live Reading Highlight", style = MaterialTheme.typography.labelLarge)
                val activeSentence = ttsState.sentences.getOrNull(ttsState.currentSentenceIndex).orEmpty()
                val start = ttsState.highlightedWordStart
                val end = ttsState.highlightedWordEnd
                val annotated = buildAnnotatedString {
                  if (start in 0 until end && end <= activeSentence.length) {
                    append(activeSentence.substring(0, start))
                    withStyle(
                      SpanStyle(
                        background = MaterialTheme.colorScheme.primaryContainer,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                      )
                    ) {
                      append(activeSentence.substring(start, end))
                    }
                    append(activeSentence.substring(end))
                  } else {
                    append(activeSentence)
                  }
                }
                Text(annotated, style = MaterialTheme.typography.bodyLarge)
              }
            }
          }
        }
      }
    }

    // Pronunciation Assistant
    item {
      Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Default.RecordVoiceOver, null, tint = MaterialTheme.colorScheme.primary)
            Text("Pronunciation Assistant (British English & Medical Terms)", style = MaterialTheme.typography.titleLarge)
          }
          OutlinedTextField(
            value = state.pronunciationWord,
            onValueChange = viewModel::setPronunciationWord,
            label = { Text("Word or medical term") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("pronunciation_word_input"),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
              onClick = { viewModel.practicePronunciation(state.pronunciationWord, useBritishEnglish = true) },
              modifier = Modifier.testTag("pronunciation_uk_btn"),
            ) {
              Icon(Icons.Default.VolumeUp, null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(6.dp))
              Text("British English")
            }
            FilledTonalButton(
              onClick = { viewModel.ttsManager.speakWord(state.pronunciationWord, useBritishEnglish = true) },
            ) {
              Icon(Icons.Default.Replay, null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(4.dp))
              Text("Repeat")
            }
          }
          if (state.pronunciationGuidance.isNotBlank()) {
            Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
              Text(
                state.pronunciationGuidance,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
              )
            }
          }
        }
      }
    }
  }
}
