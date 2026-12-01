package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.TtsPlaybackState
import com.example.data.local.PdfDocumentEntity
import com.example.ui.AppDestination
import com.example.ui.SmartPdfMainState
import com.example.ui.SmartPdfViewModel

@Composable
fun ThumbnailStripRail(
  doc: PdfDocumentEntity,
  currentPage: Int,
  isArabic: Boolean,
  viewModel: SmartPdfViewModel,
  onSelectPage: (Int) -> Unit,
  onAddNewClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = MaterialTheme.colorScheme.surfaceContainerLow,
    modifier = modifier.width(102.dp).fillMaxHeight().testTag("reader_thumbnails_rail"),
  ) {
    Row(modifier = Modifier.fillMaxSize()) {
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.weight(1f).fillMaxHeight(),
      ) {
        LazyColumn(
          contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
          modifier = Modifier.weight(1f).fillMaxWidth(),
        ) {
          items(doc.pageCount, key = { it }) { pageIdx ->
            RailThumbnailItem(
              doc = doc,
              pageIndex = pageIdx,
              isCurrent = pageIdx == currentPage,
              viewModel = viewModel,
              onClick = { onSelectPage(pageIdx) },
            )
          }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
        Box(
          contentAlignment = Alignment.Center,
          modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = Color(0xFF475569),
            shadowElevation = 2.dp,
            modifier =
              Modifier.size(38.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(onClick = onAddNewClick)
                .testTag("reader_add_sheet_or_pdf_btn"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.Add,
                contentDescription = if (isArabic) "إنشاء دفتر أو فتح ملف" else "Create study sheet or open PDF",
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        }
      }
      Box(
        modifier =
          Modifier.width(1.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.24f))
      )
    }
  }
}

@Composable
private fun RailThumbnailItem(
  doc: PdfDocumentEntity,
  pageIndex: Int,
  isCurrent: Boolean,
  viewModel: SmartPdfViewModel,
  onClick: () -> Unit,
) {
  var thumb by remember(doc.id, pageIndex) { mutableStateOf<Bitmap?>(null) }
  LaunchedEffect(doc.id, pageIndex) {
    thumb = viewModel.renderPage(doc, pageIndex, 180, false)
  }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(5.dp),
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .clickable(onClick = onClick)
        .testTag("reader_thumb_$pageIndex"),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(92.dp)
          .clip(RoundedCornerShape(6.dp))
          .background(Color.White)
          .border(
            width = if (isCurrent) 2.5.dp else 1.dp,
            color =
              if (isCurrent) Color(0xFF2563EB)
              else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
            shape = RoundedCornerShape(6.dp),
          )
    ) {
      if (thumb != null && !thumb!!.isRecycled) {
        Image(
          bitmap = thumb!!.asImageBitmap(),
          contentDescription = "Thumbnail page ${pageIndex + 1}",
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Column(
          verticalArrangement = Arrangement.Center,
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.fillMaxSize().padding(8.dp),
        ) {
          Box(
            modifier =
              Modifier.fillMaxWidth(0.75f)
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFFDBEAFE))
          )
          Spacer(Modifier.height(6.dp))
          Box(
            modifier =
              Modifier.fillMaxWidth(0.9f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFFE2E8F0))
          )
          Spacer(Modifier.height(4.dp))
          Box(
            modifier =
              Modifier.fillMaxWidth(0.65f)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFFE2E8F0))
          )
        }
      }
    }

    if (isCurrent) {
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xFF2563EB),
      ) {
        Text(
          text = "${pageIndex + 1}",
          color = Color.White,
          fontSize = 11.sp,
          fontWeight = FontWeight.Bold,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
        )
      }
    } else {
      Text(
        text = "${pageIndex + 1}",
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
fun DockedAiAssistantPanel(
  state: SmartPdfMainState,
  ttsState: TtsPlaybackState,
  isArabic: Boolean,
  viewModel: SmartPdfViewModel,
  onNavigate: (AppDestination) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 1.dp,
    shadowElevation = 3.dp,
    modifier =
      modifier
        .border(
          width = 1.dp,
          color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
          shape = RoundedCornerShape(16.dp),
        )
        .testTag("reader_ai_panel"),
  ) {
    AiAssistantPanelContent(
      state = state,
      ttsState = ttsState,
      isArabic = isArabic,
      viewModel = viewModel,
      onNavigate = onNavigate,
      onClose = onClose,
      modifier = Modifier.fillMaxSize(),
    )
  }
}

@Composable
fun AiAssistantPanelContent(
  state: SmartPdfMainState,
  ttsState: TtsPlaybackState,
  isArabic: Boolean,
  viewModel: SmartPdfViewModel,
  onNavigate: (AppDestination) -> Unit,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val reader = state.reader
  var selectedTab by remember { mutableIntStateOf(0) } // 0=Explain, 1=Translate, 2=Read
  var showMoreActionsMenu by remember { mutableStateOf(false) }

  val sharePayload =
    buildString {
      if (reader.aiPanelExplanation.isNotBlank()) {
        appendLine(reader.aiPanelExplanation)
      }
      if (state.translationOutputText.isNotBlank()) {
        appendLine()
        appendLine(state.translationOutputText)
      }
    }.ifBlank { reader.extractedPageText }

  Column(modifier = modifier.padding(14.dp)) {
    // Panel Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(30.dp)
              .clip(RoundedCornerShape(9.dp))
              .background(
                Brush.linearGradient(
                  listOf(Color(0xFF4F46E5), Color(0xFF2563EB))
                )
              ),
        ) {
          Icon(
            imageVector = Icons.Default.SmartToy,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
        }
        Text(
          text = if (isArabic) "المساعد الذكي" else "AI Assistant",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
      IconButton(
        onClick = onClose,
        modifier = Modifier.size(36.dp).minimumInteractiveComponentSize().testTag("ai_panel_close_btn"),
      ) {
        Icon(
          imageVector = Icons.Default.Close,
          contentDescription = if (isArabic) "إغلاق المساعد الذكي" else "Close AI Assistant",
        )
      }
    }

    Spacer(Modifier.height(10.dp))

    // Segment Tabs: Explain | Translate | Read
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      AiPanelTabButton(
        label = if (isArabic) "شرح" else "Explain",
        selected = selectedTab == 0,
        testTag = "ai_panel_tab_explain",
        modifier = Modifier.weight(1f),
        onClick = { selectedTab = 0 },
      )
      AiPanelTabButton(
        label = if (isArabic) "ترجمة" else "Translate",
        selected = selectedTab == 1,
        testTag = "ai_panel_tab_translate",
        modifier = Modifier.weight(1f),
        onClick = { selectedTab = 1 },
      )
      AiPanelTabButton(
        label = if (isArabic) "قراءة" else "Read",
        selected = selectedTab == 2,
        testTag = "ai_panel_tab_read",
        modifier = Modifier.weight(1f),
        onClick = { selectedTab = 2 },
      )
    }

    HorizontalDivider(
      modifier = Modifier.padding(top = 6.dp, bottom = 10.dp),
      color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
    )

    when (selectedTab) {
      0 -> {
        // EXPLAIN TAB (Matches screenshot layout: Explanation + Translation + Text-to-Speech)
        Column(
          modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          // Explanation Card
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier =
              Modifier.fillMaxWidth()
                .border(
                  1.dp,
                  MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                  RoundedCornerShape(12.dp),
                ),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Lightbulb,
                    contentDescription = null,
                    tint = Color(0xFFD97706),
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = if (isArabic) "الشرح" else "Explanation",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                }
                TextButton(
                  onClick = { viewModel.explainCurrentPageInPanel() },
                  contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                  modifier = Modifier.testTag("ai_panel_explain_btn"),
                ) {
                  Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                  )
                  Spacer(Modifier.width(4.dp))
                  Text(
                    text = if (isArabic) "تحديث" else "Explain",
                    fontSize = 12.sp,
                  )
                }
              }

              if (reader.aiPanelIsExplaining) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
              }

              Text(
                text =
                  reader.aiPanelExplanation.ifBlank {
                    if (isArabic)
                      "افتح صفحة تحتوي على نص أو اضغط شرح لتلخيص المفاهيم الطبية الرئيسية."
                    else
                      "Open a text-selectable page or tap Explain for a concise concept breakdown."
                  },
                style = MaterialTheme.typography.bodySmall,
                lineHeight = 19.sp,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }

          // Inline Translation Card (with target language badge + RTL output + Speak CTA)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Language,
                contentDescription = null,
                tint = Color(0xFF2563EB),
                modifier = Modifier.size(18.dp),
              )
              Text(
                text = if (isArabic) "الترجمة" else "Translation",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
            }
            Surface(
              shape = RoundedCornerShape(16.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier =
                Modifier.border(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
                    RoundedCornerShape(16.dp),
                  )
                  .clickable { viewModel.swapTranslationLanguages() },
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              ) {
                Text(
                  text = state.translationTargetLang,
                  fontSize = 12.sp,
                  fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.width(2.dp))
                Icon(Icons.Default.ArrowDropDown, contentDescription = null, modifier = Modifier.size(16.dp))
              }
            }
          }

          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier =
              Modifier.fillMaxWidth()
                .border(
                  1.dp,
                  MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                  RoundedCornerShape(12.dp),
                ),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              modifier = Modifier.fillMaxWidth().padding(12.dp),
            ) {
              val translatedPreview =
                state.translationOutputText.ifBlank {
                  if (isArabic) "اضغط زر السماعة للترجمة والاستماع الفوري."
                  else "Tap the speaker button to translate & listen to this page."
                }
              val outputIsRtl =
                state.translationTargetLang == "Arabic" ||
                  translatedPreview.any { it in '\u0600'..'\u06FF' }
              CompositionLocalProvider(
                LocalLayoutDirection provides
                  if (outputIsRtl) LayoutDirection.Rtl else LayoutDirection.Ltr
              ) {
                Text(
                  text = translatedPreview,
                  style = MaterialTheme.typography.bodyMedium,
                  lineHeight = 20.sp,
                  maxLines = 6,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
              }

              Surface(
                shape = CircleShape,
                color = Color(0xFFDBEAFE),
                modifier =
                  Modifier.size(40.dp)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable {
                      val src =
                        reader.extractedPageText.trim().ifBlank {
                          reader.aiPanelExplanation.trim()
                        }
                      if (src.isNotEmpty()) {
                        viewModel.prepareTranslateAndListen(
                          src.take(500),
                          autoTranslate = true,
                          speakResult = true,
                        )
                      }
                    }
                    .testTag("ai_panel_translate_listen_btn"),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = if (isArabic) "ترجمة واستماع" else "Translate and listen",
                    tint = Color(0xFF2563EB),
                    modifier = Modifier.size(20.dp),
                  )
                }
              }
            }
          }

          // Text-to-Speech Player Card
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier =
              Modifier.fillMaxWidth()
                .border(
                  1.dp,
                  MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                  RoundedCornerShape(12.dp),
                ),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                  contentDescription = null,
                  tint = Color(0xFF2563EB),
                  modifier = Modifier.size(16.dp),
                )
                Text(
                  text = if (isArabic) "تحويل النص إلى كلام" else "Text-to-Speech",
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                )
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth(),
              ) {
                Surface(
                  shape = CircleShape,
                  color = Color(0xFF5B4FE9),
                  modifier =
                    Modifier.size(36.dp)
                      .minimumInteractiveComponentSize()
                      .clip(CircleShape)
                      .clickable {
                        when {
                          ttsState.isSpeaking -> viewModel.ttsManager.pause()
                          ttsState.isPaused -> viewModel.ttsManager.resume()
                          reader.extractedPageText.isNotBlank() -> viewModel.readActivePdfPageAloud()
                          reader.aiPanelExplanation.isNotBlank() ->
                            viewModel.speakText(reader.aiPanelExplanation, "en-GB")
                          else -> viewModel.readActivePdfPageAloud()
                        }
                      }
                      .testTag("ai_panel_tts_play_btn"),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector =
                        if (ttsState.isSpeaking) Icons.Default.Pause else Icons.Default.PlayArrow,
                      contentDescription = if (ttsState.isSpeaking) "Pause speech" else "Play speech",
                      tint = Color.White,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }

                val totalSentences = ttsState.sentences.size.coerceAtLeast(1)
                val progress =
                  if (ttsState.sentences.isEmpty()) 0f
                  else ((ttsState.currentSentenceIndex + 1).toFloat() / totalSentences.toFloat())
                    .coerceIn(0f, 1f)

                LinearProgressIndicator(
                  progress = { progress },
                  color = Color(0xFF2563EB),
                  trackColor = Color(0xFFDBEAFE),
                  modifier = Modifier.weight(1f).height(6.dp).clip(RoundedCornerShape(3.dp)),
                )

                Text(
                  text =
                    if (ttsState.sentences.isEmpty()) "0 / 0"
                    else "${ttsState.currentSentenceIndex + 1} / $totalSentences",
                  fontSize = 11.sp,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              // Action Strip: Copy | Share | More
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                PanelActionChip(
                  icon = Icons.Default.ContentCopy,
                  label = if (isArabic) "نسخ" else "Copy",
                  testTag = "ai_panel_copy_btn",
                  modifier = Modifier.weight(1f),
                  onClick = {
                    val clipboard =
                      context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    clipboard.setPrimaryClip(
                      ClipData.newPlainText("Smart PDF Insight", sharePayload.ifBlank { "Smart PDF" })
                    )
                    viewModel.postBanner(
                      if (isArabic) "تم نسخ الملخص والترجمة" else "Copied insight to clipboard."
                    )
                  },
                )
                PanelActionChip(
                  icon = Icons.Default.IosShare,
                  label = if (isArabic) "مشاركة" else "Share",
                  testTag = "ai_panel_share_btn",
                  modifier = Modifier.weight(1f),
                  onClick = {
                    val sendIntent =
                      Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, sharePayload.ifBlank { reader.activeDocument?.title ?: "Smart PDF" })
                      }
                    context.startActivity(Intent.createChooser(sendIntent, "Share Study Insight"))
                  },
                )
                Box(modifier = Modifier.weight(1f)) {
                  PanelActionChip(
                    icon = Icons.Default.MoreHoriz,
                    label = if (isArabic) "المزيد" else "More",
                    testTag = "ai_panel_more_btn",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { showMoreActionsMenu = true },
                  )
                  DropdownMenu(
                    expanded = showMoreActionsMenu,
                    onDismissRequest = { showMoreActionsMenu = false },
                  ) {
                    DropdownMenuItem(
                      text = { Text(if (isArabic) "محادثة الذكاء الكاملة" else "Full AI Assistant Chat") },
                      leadingIcon = { Icon(Icons.Default.AutoAwesome, null) },
                      onClick = {
                        showMoreActionsMenu = false
                        onNavigate(AppDestination.AI_ASSISTANT)
                      },
                    )
                    DropdownMenuItem(
                      text = { Text(if (isArabic) "فتح المترجم الكامل" else "Open Full Translator") },
                      leadingIcon = { Icon(Icons.Default.Translate, null) },
                      onClick = {
                        showMoreActionsMenu = false
                        onNavigate(AppDestination.TRANSLATION)
                      },
                    )
                    DropdownMenuItem(
                      text = { Text(if (isArabic) "استوديو الصوت والنطق" else "Audio & Pronunciation Studio") },
                      leadingIcon = { Icon(Icons.Default.RecordVoiceOver, null) },
                      onClick = {
                        showMoreActionsMenu = false
                        onNavigate(AppDestination.AUDIO)
                      },
                    )
                  }
                }
              }
            }
          }
        }
      }

      1 -> {
        // TRANSLATE TAB
        var inputDraft by remember(state.translationSourceText, reader.currentPage) {
          mutableStateOf(
            state.translationSourceText.ifBlank { reader.extractedPageText.take(500) }
          )
        }
        Column(
          modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = "${state.translationSourceLang} -> ${state.translationTargetLang}",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.SemiBold,
            )
            TextButton(onClick = { viewModel.swapTranslationLanguages() }) {
              Icon(Icons.Default.SwapHoriz, null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (isArabic) "تبديل" else "Swap")
            }
          }

          OutlinedTextField(
            value = inputDraft,
            onValueChange = {
              inputDraft = it
              viewModel.setTranslationInputs(
                it,
                state.translationSourceLang,
                state.translationTargetLang,
              )
            },
            label = { Text(if (isArabic) "النص للترجمة" else "Text to translate") },
            minLines = 3,
            maxLines = 5,
            modifier = Modifier.fillMaxWidth().testTag("ai_panel_translate_input"),
          )

          Button(
            onClick = {
              val target = inputDraft.trim()
              if (target.isNotEmpty()) {
                viewModel.prepareTranslateAndListen(target, autoTranslate = true, speakResult = true)
              }
            },
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
            modifier = Modifier.fillMaxWidth().testTag("ai_panel_translate_run_btn"),
          ) {
            Icon(Icons.Default.Translate, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isArabic) "ترجمة واستماع" else "Translate & Listen")
          }

          if (state.isTranslating) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
          }

          if (state.translationOutputText.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              val rtl = state.translationTargetLang == "Arabic"
              CompositionLocalProvider(
                LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr
              ) {
                Text(
                  text = state.translationOutputText,
                  style = MaterialTheme.typography.bodyMedium,
                  modifier = Modifier.fillMaxWidth().padding(12.dp),
                )
              }
            }
          }

          OutlinedButton(
            onClick = { onNavigate(AppDestination.TRANSLATION) },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(if (isArabic) "فتح شاشة الترجمة الكاملة" else "Open Full LinguaFloat Screen")
          }
        }
      }

      else -> {
        // READ / TTS TAB
        Column(
          modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Text(
            text = if (isArabic) "لهجة القراءة الصوتية" else "Voice Accent & Speed",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("en-GB" to "UK", "en-US" to "US", "ar" to "AR").forEach { (tag, label) ->
              FilterChip(
                selected = ttsState.selectedLocaleTag == tag,
                onClick = { viewModel.updateTtsVoiceAndSpeed(tag, ttsState.speechRate) },
                label = { Text(label) },
              )
            }
          }
          Text(
            text = "${if (isArabic) "السرعة" else "Speed"}: ${"%.1f".format(ttsState.speechRate)}x",
            style = MaterialTheme.typography.labelMedium,
          )
          Slider(
            value = ttsState.speechRate,
            onValueChange = { viewModel.updateTtsVoiceAndSpeed(ttsState.selectedLocaleTag, it) },
            valueRange = 0.6f..1.8f,
          )

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
              onClick = { viewModel.readActivePdfPageAloud() },
              colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
              modifier = Modifier.weight(1f).testTag("ai_panel_read_page_btn"),
            ) {
              Text(if (isArabic) "قراءة الصفحة" else "Read Page")
            }
            FilledTonalButton(
              onClick = { viewModel.readCompleteActivePdfAloud() },
              modifier = Modifier.weight(1f).testTag("ai_panel_read_full_btn"),
            ) {
              Text(if (isArabic) "قراءة الملف" else "Read PDF")
            }
          }

          if (ttsState.activeText.isNotBlank()) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.surfaceContainerLow,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text(
                text = ttsState.activeText.take(400),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(12.dp),
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun AiPanelTabButton(
  label: String,
  selected: Boolean,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      modifier
        .clip(RoundedCornerShape(8.dp))
        .background(if (selected) Color(0xFFEFF6FF) else Color(0xFFF1F5F9))
        .clickable(onClick = onClick)
        .testTag(testTag)
        .padding(top = 7.dp),
  ) {
    Text(
      text = label,
      fontSize = 13.sp,
      fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
      color = if (selected) Color(0xFF1D4ED8) else Color(0xFF475569),
      maxLines = 1,
    )
    Spacer(Modifier.height(5.dp))
    Box(
      modifier =
        Modifier.fillMaxWidth(0.7f)
          .height(2.5.dp)
          .clip(RoundedCornerShape(2.dp))
          .background(if (selected) Color(0xFF2563EB) else Color.Transparent)
    )
  }
}

@Composable
private fun PanelActionChip(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  label: String,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = Color(0xFFF1F5F9),
    modifier =
      modifier
        .height(38.dp)
        .minimumInteractiveComponentSize()
        .clip(RoundedCornerShape(10.dp))
        .clickable(onClick = onClick)
        .testTag(testTag),
  ) {
    Row(
      horizontalArrangement = Arrangement.Center,
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.padding(horizontal = 6.dp),
    ) {
      Icon(icon, contentDescription = label, tint = Color(0xFF2563EB), modifier = Modifier.size(14.dp))
      Spacer(Modifier.width(4.dp))
      Text(
        text = label,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        color = Color(0xFF1E293B),
        maxLines = 1,
      )
    }
  }
}
