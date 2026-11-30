package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditOff
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.automirrored.filled.TextSnippet
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WidthFull
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.local.AppLanguage
import com.example.data.local.FitMode
import com.example.data.local.MedicalSpecialty
import com.example.data.local.NoteOriginType
import com.example.data.local.PdfDocumentEntity
import com.example.data.local.ReaderTool
import com.example.data.local.ScrollOrientation
import com.example.ui.AppDestination
import com.example.ui.SmartPdfMainState
import com.example.ui.SmartPdfViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

@Composable
fun ReaderScreen(
  state: SmartPdfMainState,
  viewModel: SmartPdfViewModel,
  onNavigate: (AppDestination) -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val reader = state.reader
  val doc = reader.activeDocument
  val isArabic = state.prefs.language == AppLanguage.AR

  if (doc == null) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
        Text(
          if (isArabic) "لا يوجد ملف PDF مفتوح" else "No PDF Open",
          style = MaterialTheme.typography.headlineSmall,
        )
        Text(
          if (isArabic) "اختر مستنداً من المكتبة أو من رف الدراسة الطبية."
          else "Select a document from your Library or Medical Study shelf.",
          style = MaterialTheme.typography.bodyMedium,
        )
        Button(onClick = { onNavigate(AppDestination.LIBRARY) }) {
          Text(if (isArabic) "فتح المكتبة" else "Open PDF Library")
        }
      }
    }
    return
  }

  var showMenu by remember { mutableStateOf(false) }
  var showSearchDialog by remember { mutableStateOf(false) }
  var showPageJumpDialog by remember { mutableStateOf(false) }
  var showPageTextDialog by remember { mutableStateOf(false) }
  var showFullscreenToolbar by remember { mutableStateOf(true) }
  var pendingTextNoteCoord by remember { mutableStateOf<Triple<Int, Float, Float>?>(null) }
  var pendingIsSticky by remember { mutableStateOf(false) }

  val exportPdfLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri: Uri? ->
      if (uri != null) viewModel.exportAnnotatedPdfToUri(uri)
    }

  val exportJsonLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri: Uri? ->
      if (uri != null) viewModel.exportEditableAnnotationsJson(uri)
    }

  val isBookmarked = remember(state.activeBookmarks, reader.currentPage) {
    state.activeBookmarks.any { it.pageIndex == reader.currentPage }
  }

  val isWritingTool = reader.activeTool != ReaderTool.PAN_SELECT
  val disableUserScroll = isWritingTool && reader.scrollLockedForWriting

  val listState = rememberLazyListState(initialFirstVisibleItemIndex = reader.currentPage)

  // Keep list position synced when document opens or user jumps via Go-to-Page / Prev / Next / Search
  LaunchedEffect(doc.id, reader.currentPage) {
    val target = reader.currentPage.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
    if (!listState.isScrollInProgress && listState.firstVisibleItemIndex != target) {
      listState.scrollToItem(target)
    }
  }

  // Smooth continuous scroll page synchronization (updates when scrolling or settling)
  LaunchedEffect(listState, doc.id) {
    snapshotFlow { listState.firstVisibleItemIndex to listState.isScrollInProgress }
      .distinctUntilChanged()
      .collect { (visibleIdx, scrolling) ->
        if (scrolling || visibleIdx != reader.currentPage) {
          if (visibleIdx != reader.currentPage) {
            viewModel.setCurrentPage(visibleIdx)
          }
        }
      }
  }

  val triggerTranslateAndListen: () -> Unit = {
    val text = reader.extractedPageText.trim()
    if (text.isNotEmpty()) {
      viewModel.prepareTranslateAndListen(text, autoTranslate = true, speakResult = false)
      onNavigate(AppDestination.TRANSLATION)
    } else {
      viewModel.refreshCurrentPageText()
      showPageTextDialog = true
    }
  }

  val jumpToPage: (Int) -> Unit = { pageIdx ->
    val clamped = pageIdx.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
    viewModel.setCurrentPage(clamped)
    scope.launch { listState.animateScrollToItem(clamped) }
  }

  Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant)) {
    Column(modifier = Modifier.fillMaxSize()) {
      if (!reader.isFullScreen) {
        // Tablet-First Responsive Reader Top Header
        Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
          val moreMenuAnchor: @Composable () -> Unit = {
            Box {
              IconButton(onClick = { showMenu = true }, modifier = Modifier.testTag("reader_more_btn")) {
                Icon(Icons.Default.MoreVert, contentDescription = if (isArabic) "خيارات القارئ" else "Reader Options")
              }
              DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                  text = { Text(if (isArabic) "ملء العرض" else "Fit Width") },
                  leadingIcon = { Icon(Icons.Default.WidthFull, null) },
                  onClick = { showMenu = false; viewModel.setFitMode(FitMode.FIT_WIDTH) },
                )
                DropdownMenuItem(
                  text = { Text(if (isArabic) "ملء الشاشة" else "Fit Screen") },
                  leadingIcon = { Icon(Icons.Default.FitScreen, null) },
                  onClick = { showMenu = false; viewModel.setFitMode(FitMode.FIT_SCREEN) },
                )
                DropdownMenuItem(
                  text = {
                    Text(
                      if (reader.scrollOrientation == ScrollOrientation.VERTICAL) {
                        if (isArabic) "تبديل إلى التمرير الأفقي" else "Switch to Horizontal Paging"
                      } else {
                        if (isArabic) "تبديل إلى التمرير العمودي" else "Switch to Vertical Scroll"
                      }
                    )
                  },
                  leadingIcon = {
                    Icon(
                      if (reader.scrollOrientation == ScrollOrientation.VERTICAL) Icons.Default.SwapHoriz
                      else Icons.Default.SwapVert,
                      null,
                    )
                  },
                  onClick = {
                    showMenu = false
                    val next =
                      if (reader.scrollOrientation == ScrollOrientation.VERTICAL) ScrollOrientation.HORIZONTAL
                      else ScrollOrientation.VERTICAL
                    viewModel.setScrollOrientation(next)
                  },
                )
                DropdownMenuItem(
                  text = {
                    Text(
                      if (reader.showThumbnails) {
                        if (isArabic) "إخفاء المصغرات" else "Hide Thumbnails"
                      } else {
                        if (isArabic) "عرض المصغرات" else "Show Thumbnails"
                      }
                    )
                  },
                  leadingIcon = { Icon(Icons.Default.GridView, null) },
                  onClick = { showMenu = false; viewModel.toggleThumbnails() },
                )
                DropdownMenuItem(
                  text = {
                    Text(
                      if (reader.nightReadingInvert) {
                        if (isArabic) "وضع الورق النهاري" else "Day Paper Mode"
                      } else {
                        if (isArabic) "عكس الألوان للقراءة الليلية" else "Night Reading Invert"
                      }
                    )
                  },
                  leadingIcon = { Icon(Icons.Default.DarkMode, null) },
                  onClick = { showMenu = false; viewModel.toggleNightReadingInvert() },
                )
                DropdownMenuItem(
                  text = { Text(if (isArabic) "تصدير PDF مع التعليقات" else "Export Annotated PDF (Save Copy)") },
                  leadingIcon = { Icon(Icons.Default.SaveAlt, null) },
                  onClick = {
                    showMenu = false
                    exportPdfLauncher.launch("${doc.title}_annotated.pdf")
                  },
                )
                DropdownMenuItem(
                  text = { Text(if (isArabic) "مشاركة PDF مع التعليقات" else "Share Annotated PDF") },
                  leadingIcon = { Icon(Icons.Default.IosShare, null) },
                  onClick = {
                    showMenu = false
                    viewModel.exportAnnotatedPdfForShare { file ->
                      val shareUri =
                        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                      val shareIntent =
                        Intent(Intent.ACTION_SEND).apply {
                          type = "application/pdf"
                          putExtra(Intent.EXTRA_STREAM, shareUri)
                          addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                      context.startActivity(Intent.createChooser(shareIntent, "Share Annotated PDF"))
                    }
                  },
                )
                DropdownMenuItem(
                  text = { Text(if (isArabic) "تصدير التعليقات (.json)" else "Export Editable Annotations (.json)") },
                  onClick = {
                    showMenu = false
                    exportJsonLauncher.launch("${doc.title}_annotations.json")
                  },
                )
              }
            }
          }

          BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWideHeader = maxWidth >= 720.dp
            Column(modifier = Modifier.fillMaxWidth()) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_btn")) {
                  Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = if (isArabic) "رجوع" else "Back",
                  )
                }
                Column(
                  modifier =
                    Modifier.weight(1f)
                      .clip(RoundedCornerShape(8.dp))
                      .clickable { showPageJumpDialog = true }
                      .padding(horizontal = 4.dp, vertical = 2.dp)
                      .testTag("reader_page_indicator_btn")
                ) {
                  Text(
                    doc.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    if (isArabic)
                      "صفحة ${reader.currentPage + 1} / ${doc.pageCount} · ${reader.fitMode.label} (${(reader.zoomScale * 100).toInt()}%)"
                    else
                      "Page ${reader.currentPage + 1} / ${doc.pageCount} · ${reader.fitMode.label} (${(reader.zoomScale * 100).toInt()}%)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }

                if (isWideHeader) {
                  IconButton(
                    onClick = { viewModel.setFitMode(FitMode.FIT_WIDTH) },
                    modifier = Modifier.testTag("reader_fit_width_btn"),
                  ) {
                    Icon(
                      Icons.Default.WidthFull,
                      contentDescription = if (isArabic) "ملء العرض" else "Fit Width",
                      tint =
                        if (reader.fitMode == FitMode.FIT_WIDTH) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  IconButton(
                    onClick = { viewModel.setFitMode(FitMode.FIT_SCREEN) },
                    modifier = Modifier.testTag("reader_fit_screen_btn"),
                  ) {
                    Icon(
                      Icons.Default.FitScreen,
                      contentDescription = if (isArabic) "ملء الشاشة" else "Fit Screen",
                      tint =
                        if (reader.fitMode == FitMode.FIT_SCREEN) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  FilledTonalButton(
                    onClick = triggerTranslateAndListen,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("reader_translate_listen_btn"),
                  ) {
                    Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                      text = if (isArabic) "ترجمة واستماع" else "Translate & Listen",
                      style = MaterialTheme.typography.labelMedium,
                      maxLines = 1,
                    )
                  }
                }

                IconButton(
                  onClick = {
                    viewModel.refreshCurrentPageText()
                    showPageTextDialog = true
                  },
                  modifier = Modifier.testTag("reader_extract_text_btn"),
                ) {
                  Icon(
                    Icons.AutoMirrored.Filled.TextSnippet,
                    contentDescription = if (isArabic) "نص الصفحة والإجراءات" else "Page Text, Translate & AI",
                  )
                }
                if (isWideHeader) {
                  IconButton(onClick = { showSearchDialog = true }, modifier = Modifier.testTag("reader_search_btn")) {
                    Icon(Icons.Default.Search, contentDescription = if (isArabic) "بحث" else "Search PDF")
                  }
                  IconButton(
                    onClick = { viewModel.toggleBookmarkForCurrentPage() },
                    modifier = Modifier.testTag("reader_bookmark_btn"),
                  ) {
                    Icon(
                      if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                      contentDescription = if (isArabic) "إشارة مرجعية" else "Bookmark page",
                      tint =
                        if (isBookmarked) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
                IconButton(onClick = { viewModel.toggleFullScreen() }, modifier = Modifier.testTag("reader_fullscreen_btn")) {
                  Icon(Icons.Default.Fullscreen, contentDescription = if (isArabic) "ملء الشاشة" else "Fullscreen")
                }
                moreMenuAnchor()
              }

              if (!isWideHeader) {
                Row(
                  modifier =
                    Modifier.fillMaxWidth()
                      .horizontalScroll(rememberScrollState())
                      .padding(horizontal = 8.dp, vertical = 2.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  FilledTonalButton(
                    onClick = triggerTranslateAndListen,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("reader_translate_listen_btn"),
                  ) {
                    Icon(Icons.Default.Translate, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                      text = if (isArabic) "ترجمة واستماع" else "Translate & Listen",
                      style = MaterialTheme.typography.labelMedium,
                      maxLines = 1,
                    )
                  }
                  IconButton(
                    onClick = { viewModel.setFitMode(FitMode.FIT_WIDTH) },
                    modifier = Modifier.testTag("reader_fit_width_btn"),
                  ) {
                    Icon(
                      Icons.Default.WidthFull,
                      contentDescription = if (isArabic) "ملء العرض" else "Fit Width",
                      tint =
                        if (reader.fitMode == FitMode.FIT_WIDTH) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  IconButton(
                    onClick = { viewModel.setFitMode(FitMode.FIT_SCREEN) },
                    modifier = Modifier.testTag("reader_fit_screen_btn"),
                  ) {
                    Icon(
                      Icons.Default.FitScreen,
                      contentDescription = if (isArabic) "ملء الشاشة" else "Fit Screen",
                      tint =
                        if (reader.fitMode == FitMode.FIT_SCREEN) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                  IconButton(onClick = { showSearchDialog = true }, modifier = Modifier.testTag("reader_search_btn")) {
                    Icon(Icons.Default.Search, contentDescription = if (isArabic) "بحث" else "Search PDF")
                  }
                  IconButton(
                    onClick = { viewModel.toggleBookmarkForCurrentPage() },
                    modifier = Modifier.testTag("reader_bookmark_btn"),
                  ) {
                    Icon(
                      if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                      contentDescription = if (isArabic) "إشارة مرجعية" else "Bookmark page",
                      tint =
                        if (isBookmarked) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }
          }
        }

        // Single-Row Horizontal Scrollable Annotation Toolbar
        SingleRowStylusToolbar(
          activeTool = reader.activeTool,
          activeShapeType = reader.activeShapeType,
          penPresets = state.prefs.penPresets,
          highlighterColorArgb = state.prefs.highlighterColorArgb,
          highlighterThicknessDp = state.prefs.highlighterThicknessDp,
          highlighterOpacity = state.prefs.highlighterOpacity,
          stylusOnlyPalmRejection = state.prefs.stylusOnlyPalmRejection,
          scrollLockedForWriting = reader.scrollLockedForWriting,
          canUndo = reader.canUndo,
          canRedo = reader.canRedo,
          hasLassoSelection = reader.selectedAnnotationIds.isNotEmpty(),
          isArabic = isArabic,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          onSelectTool = viewModel::selectTool,
          onSelectShapeType = viewModel::selectShapeType,
          onUpdatePenPreset = viewModel::updateIndependentPenPreset,
          onUpdateHighlighter = viewModel::updateHighlighter,
          onTogglePalmRejection = {
            viewModel.setStylusOnlyPalmRejection(!state.prefs.stylusOnlyPalmRejection)
          },
          onToggleScrollLock = viewModel::toggleScrollLockForWriting,
          onUndo = viewModel::undo,
          onRedo = viewModel::redo,
          onDeleteSelected = viewModel::deleteSelectedAnnotations,
        )
      }

      // Main PDF Viewport + Optional Thumbnails Strip
      Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (reader.showThumbnails && !reader.isFullScreen) {
          Surface(
            tonalElevation = 2.dp,
            modifier = Modifier.width(108.dp).fillMaxHeight(),
          ) {
            LazyColumn(
              contentPadding = PaddingValues(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              items(doc.pageCount) { pageIdx ->
                ThumbnailItem(
                  doc = doc,
                  pageIndex = pageIdx,
                  isCurrent = pageIdx == reader.currentPage,
                  viewModel = viewModel,
                  onClick = { jumpToPage(pageIdx) },
                )
              }
            }
          }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight()) {
          val density = LocalDensity.current
          val viewportWidthDp = maxWidth
          val viewportHeightDp = maxHeight

          val pageTargetWidthDp =
            when (reader.fitMode) {
              FitMode.FIT_WIDTH -> (viewportWidthDp - 16.dp).coerceAtLeast(180.dp) * reader.zoomScale
              FitMode.FIT_SCREEN ->
                ((viewportHeightDp - 24.dp) * 0.707f)
                  .coerceAtMost(viewportWidthDp - 16.dp)
                  .coerceAtLeast(180.dp) * reader.zoomScale
              FitMode.CUSTOM -> (viewportWidthDp - 16.dp).coerceAtLeast(180.dp) * reader.zoomScale
            }
          val renderWidthPx = with(density) { pageTargetWidthDp.roundToPx().coerceIn(320, 2000) }
          val hScroll = rememberScrollState()
          val needsHorizontalPan = pageTargetWidthDp > viewportWidthDp - 8.dp
          val pageModifierBase = Modifier.width(pageTargetWidthDp)

          val topContentPad = if (reader.isFullScreen && showFullscreenToolbar) 72.dp else 10.dp
          val bottomContentPad = if (reader.isFullScreen) 76.dp else 12.dp

          if (reader.scrollOrientation == ScrollOrientation.VERTICAL) {
            val verticalContainerModifier =
              if (needsHorizontalPan && !disableUserScroll) {
                Modifier.fillMaxSize().horizontalScroll(hScroll)
              } else {
                Modifier.fillMaxSize()
              }
            Box(modifier = verticalContainerModifier) {
              LazyColumn(
                state = listState,
                userScrollEnabled = !disableUserScroll,
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, top = topContentPad, bottom = bottomContentPad),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier =
                  if (needsHorizontalPan) Modifier.width(pageTargetWidthDp + 24.dp).fillMaxHeight()
                  else Modifier.fillMaxSize(),
              ) {
                items(doc.pageCount, key = { it }) { pageIdx ->
                  RenderedPageCard(
                    doc = doc,
                    pageIndex = pageIdx,
                    renderWidthPx = renderWidthPx,
                    nightMode = reader.nightReadingInvert,
                    isArabic = isArabic,
                    state = state,
                    viewModel = viewModel,
                    modifier = pageModifierBase,
                    onRequestTextNote = { x, y, sticky ->
                      pendingTextNoteCoord = Triple(pageIdx, x, y)
                      pendingIsSticky = sticky
                    },
                  )
                }
              }
            }
          } else {
            LazyRow(
              state = listState,
              userScrollEnabled = !disableUserScroll,
              contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = topContentPad, bottom = bottomContentPad),
              horizontalArrangement = Arrangement.spacedBy(14.dp),
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.fillMaxSize(),
            ) {
              items(doc.pageCount, key = { it }) { pageIdx ->
                RenderedPageCard(
                  doc = doc,
                  pageIndex = pageIdx,
                  renderWidthPx = renderWidthPx,
                  nightMode = reader.nightReadingInvert,
                  isArabic = isArabic,
                  state = state,
                  viewModel = viewModel,
                  modifier = pageModifierBase,
                  onRequestTextNote = { x, y, sticky ->
                    pendingTextNoteCoord = Triple(pageIdx, x, y)
                    pendingIsSticky = sticky
                  },
                )
              }
            }
          }
        }
      }

      if (!reader.isFullScreen) {
        // Compact Tablet-First Bottom Zoom, Fit & Page Navigation Bar
        Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
              IconButton(
                onClick = { viewModel.setZoomScale(reader.zoomScale - 0.2f) },
                modifier = Modifier.testTag("reader_zoom_out_btn"),
              ) {
                Icon(Icons.Default.ZoomOut, contentDescription = if (isArabic) "تصغير" else "Zoom out")
              }
              TextButton(
                onClick = { viewModel.setFitMode(FitMode.FIT_WIDTH) },
                modifier = Modifier.testTag("reader_zoom_reset_btn"),
              ) {
                Text("${(reader.zoomScale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
              }
              IconButton(
                onClick = { viewModel.setZoomScale(reader.zoomScale + 0.2f) },
                modifier = Modifier.testTag("reader_zoom_in_btn"),
              ) {
                Icon(Icons.Default.ZoomIn, contentDescription = if (isArabic) "تكبير" else "Zoom in")
              }
              Spacer(Modifier.width(4.dp))
              FilterChip(
                selected = reader.fitMode == FitMode.FIT_WIDTH,
                onClick = { viewModel.setFitMode(FitMode.FIT_WIDTH) },
                label = { Text(if (isArabic) "ملء العرض" else "Fit Width") },
                modifier = Modifier.testTag("reader_bottom_fit_width_chip"),
              )
              Spacer(Modifier.width(4.dp))
              FilterChip(
                selected = reader.fitMode == FitMode.FIT_SCREEN,
                onClick = { viewModel.setFitMode(FitMode.FIT_SCREEN) },
                label = { Text(if (isArabic) "ملء الشاشة" else "Fit Screen") },
                modifier = Modifier.testTag("reader_bottom_fit_screen_chip"),
              )
            }

            Spacer(Modifier.width(12.dp))

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              OutlinedButton(
                enabled = reader.currentPage > 0,
                onClick = { jumpToPage(reader.currentPage - 1) },
                modifier = Modifier.testTag("reader_prev_page_btn"),
              ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, modifier = Modifier.size(18.dp))
                Text(if (isArabic) "السابق" else "Prev")
              }
              FilledTonalButton(
                onClick = { showPageJumpDialog = true },
                modifier = Modifier.testTag("reader_bottom_page_btn"),
              ) {
                Text("${reader.currentPage + 1} / ${doc.pageCount}")
              }
              OutlinedButton(
                enabled = reader.currentPage < doc.pageCount - 1,
                onClick = { jumpToPage(reader.currentPage + 1) },
                modifier = Modifier.testTag("reader_next_page_btn"),
              ) {
                Text(if (isArabic) "التالي" else "Next")
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }

    // Fullscreen Overlay Controls: Single-Row Annotation Toolbar + Essential Page/Zoom/Translate/Exit Capsule
    if (reader.isFullScreen) {
      val safeFullscreenInsets = WindowInsets.displayCutout.union(WindowInsets.statusBars)
      val bottomSafeInsets = WindowInsets.displayCutout.union(WindowInsets.navigationBars)

      AnimatedVisibility(
        visible = showFullscreenToolbar,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier =
          Modifier.align(Alignment.TopCenter)
            .windowInsetsPadding(safeFullscreenInsets)
            .padding(horizontal = 10.dp, vertical = 6.dp),
      ) {
        SingleRowStylusToolbar(
          activeTool = reader.activeTool,
          activeShapeType = reader.activeShapeType,
          penPresets = state.prefs.penPresets,
          highlighterColorArgb = state.prefs.highlighterColorArgb,
          highlighterThicknessDp = state.prefs.highlighterThicknessDp,
          highlighterOpacity = state.prefs.highlighterOpacity,
          stylusOnlyPalmRejection = state.prefs.stylusOnlyPalmRejection,
          scrollLockedForWriting = reader.scrollLockedForWriting,
          canUndo = reader.canUndo,
          canRedo = reader.canRedo,
          hasLassoSelection = reader.selectedAnnotationIds.isNotEmpty(),
          isArabic = isArabic,
          onSelectTool = viewModel::selectTool,
          onSelectShapeType = viewModel::selectShapeType,
          onUpdatePenPreset = viewModel::updateIndependentPenPreset,
          onUpdateHighlighter = viewModel::updateHighlighter,
          onTogglePalmRejection = {
            viewModel.setStylusOnlyPalmRejection(!state.prefs.stylusOnlyPalmRejection)
          },
          onToggleScrollLock = viewModel::toggleScrollLockForWriting,
          onUndo = viewModel::undo,
          onRedo = viewModel::redo,
          onDeleteSelected = viewModel::deleteSelectedAnnotations,
        )
      }

      // Bottom Fullscreen Essential Navigation & Action Capsule
      Surface(
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f),
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .windowInsetsPadding(bottomSafeInsets)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("fullscreen_control_capsule"),
      ) {
        Row(
          modifier = Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            enabled = reader.currentPage > 0,
            onClick = { jumpToPage(reader.currentPage - 1) },
            modifier = Modifier.testTag("fullscreen_prev_page_btn"),
          ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = if (isArabic) "الصفحة السابقة" else "Previous page")
          }
          TextButton(
            onClick = { showPageJumpDialog = true },
            modifier = Modifier.testTag("fullscreen_page_indicator_btn"),
          ) {
            Text("${reader.currentPage + 1} / ${doc.pageCount}", fontWeight = FontWeight.SemiBold)
          }
          IconButton(
            enabled = reader.currentPage < doc.pageCount - 1,
            onClick = { jumpToPage(reader.currentPage + 1) },
            modifier = Modifier.testTag("fullscreen_next_page_btn"),
          ) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = if (isArabic) "الصفحة التالية" else "Next page")
          }

          IconButton(
            onClick = { viewModel.setZoomScale(reader.zoomScale - 0.2f) },
            modifier = Modifier.testTag("fullscreen_zoom_out_btn"),
          ) {
            Icon(Icons.Default.ZoomOut, contentDescription = if (isArabic) "تصغير" else "Zoom out")
          }
          IconButton(
            onClick = { viewModel.setZoomScale(reader.zoomScale + 0.2f) },
            modifier = Modifier.testTag("fullscreen_zoom_in_btn"),
          ) {
            Icon(Icons.Default.ZoomIn, contentDescription = if (isArabic) "تكبير" else "Zoom in")
          }
          IconButton(
            onClick = {
              val nextFit =
                if (reader.fitMode == FitMode.FIT_WIDTH) FitMode.FIT_SCREEN else FitMode.FIT_WIDTH
              viewModel.setFitMode(nextFit)
            },
            modifier = Modifier.testTag("fullscreen_fit_toggle_btn"),
          ) {
            Icon(
              if (reader.fitMode == FitMode.FIT_WIDTH) Icons.Default.FitScreen else Icons.Default.WidthFull,
              contentDescription = if (isArabic) "تبديل الملاءمة" else "Toggle Fit Width / Fit Screen",
            )
          }
          IconButton(
            onClick = triggerTranslateAndListen,
            modifier = Modifier.testTag("fullscreen_translate_listen_btn"),
          ) {
            Icon(
              Icons.Default.Translate,
              contentDescription = if (isArabic) "ترجمة واستماع" else "Translate & Listen",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
          IconButton(
            onClick = { showFullscreenToolbar = !showFullscreenToolbar },
            modifier = Modifier.testTag("fullscreen_toggle_toolbar_btn"),
          ) {
            Icon(
              if (showFullscreenToolbar) Icons.Default.EditOff else Icons.Default.Tune,
              contentDescription = if (isArabic) "إظهار/إخفاء شريط الأدوات" else "Toggle Annotation Toolbar",
            )
          }
          IconButton(
            onClick = { viewModel.toggleFullScreen() },
            modifier = Modifier.testTag("reader_exit_fullscreen_btn"),
          ) {
            Icon(Icons.Default.FullscreenExit, contentDescription = if (isArabic) "إنهاء ملء الشاشة" else "Exit Fullscreen")
          }
        }
      }
    }
  }

  // Add Text Comment / Sticky Note dialog
  pendingTextNoteCoord?.let { (pageIdx, x, y) ->
    var noteText by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { pendingTextNoteCoord = null },
      title = {
        Text(
          if (pendingIsSticky) {
            if (isArabic) "إضافة ملاحظة لاصقة" else "Add Sticky Note"
          } else {
            if (isArabic) "إضافة تعليق نصي" else "Add Text Comment"
          }
        )
      },
      text = {
        OutlinedTextField(
          value = noteText,
          onValueChange = { noteText = it },
          label = { Text(if (isArabic) "نص الملاحظة" else "Note text") },
          maxLines = 4,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(onClick = {
          viewModel.addTextOrStickyAnnotation(pageIdx, x, y, noteText, pendingIsSticky)
          pendingTextNoteCoord = null
        }) {
          Text(if (isArabic) "إضافة" else "Place")
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingTextNoteCoord = null }) {
          Text(if (isArabic) "إلغاء" else "Cancel")
        }
      },
    )
  }

  // Search Inside PDF Dialog
  if (showSearchDialog) {
    var query by remember { mutableStateOf(reader.searchQuery) }
    AlertDialog(
      onDismissRequest = { showSearchDialog = false },
      title = { Text(if (isArabic) "البحث داخل الملف" else "Search Inside PDF") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = query,
              onValueChange = { query = it },
              label = { Text(if (isArabic) "كلمة البحث" else "Keyword") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            Button(onClick = { viewModel.searchInActivePdf(query) }) {
              Text(if (isArabic) "بحث" else "Find")
            }
          }
          if (reader.isSearching) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
          LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(reader.searchMatches) { match ->
              Card(
                modifier =
                  Modifier.fillMaxWidth().clickable {
                    jumpToPage(match.pageIndex)
                    showSearchDialog = false
                  }
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(
                    if (isArabic) "صفحة ${match.pageIndex + 1} (${match.matchCount} تطابق)"
                    else "Page ${match.pageIndex + 1} (${match.matchCount} matches)",
                    style = MaterialTheme.typography.labelLarge,
                  )
                  Text(match.snippet, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showSearchDialog = false }) {
          Text(if (isArabic) "إغلاق" else "Close")
        }
      },
    )
  }

  // Jump to Page Dialog
  if (showPageJumpDialog) {
    var pageInput by remember(reader.currentPage) { mutableStateOf((reader.currentPage + 1).toString()) }
    AlertDialog(
      onDismissRequest = { showPageJumpDialog = false },
      title = {
        Text(
          if (isArabic) "الانتقال إلى صفحة (1–${doc.pageCount})"
          else "Go to Page (1–${doc.pageCount})"
        )
      },
      text = {
        OutlinedTextField(
          value = pageInput,
          onValueChange = { input -> pageInput = input.filter { it.isDigit() } },
          label = { Text(if (isArabic) "رقم الصفحة" else "Page number") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("go_to_page_input"),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            val p = (pageInput.toIntOrNull() ?: 1) - 1
            jumpToPage(p)
            showPageJumpDialog = false
          },
          modifier = Modifier.testTag("go_to_page_confirm_btn"),
        ) {
          Text(if (isArabic) "انتقال" else "Go")
        }
      },
      dismissButton = {
        TextButton(onClick = { showPageJumpDialog = false }) {
          Text(if (isArabic) "إلغاء" else "Cancel")
        }
      },
    )
  }

  // Extracted Page Text & Translate & Listen Actions Dialog
  if (showPageTextDialog) {
    var editableExcerpt by remember(reader.extractedPageText, reader.currentPage) {
      mutableStateOf(reader.extractedPageText)
    }
    AlertDialog(
      onDismissRequest = { showPageTextDialog = false },
      title = {
        Text(
          if (isArabic) "نص الصفحة ${reader.currentPage + 1} · ترجمة واستماع"
          else "Page ${reader.currentPage + 1} · Text & Translate & Listen"
        )
      },
      text = {
        Column(modifier = Modifier.widthIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = editableExcerpt,
            onValueChange = { editableExcerpt = it },
            label = {
              Text(
                if (isArabic) "النص المستخرج (يمكنك تعديله أو تحديد جزء منه)"
                else "Extracted text (edit or trim to focus on a selection)"
              )
            },
            placeholder = {
              Text(
                if (isArabic) "لا يوجد نص مضمن في هذه الصفحة (قد تكون صورة ممسوحة ضوئياً)."
                else "No embedded text extracted on this page (may be a scanned image)."
              )
            },
            minLines = 4,
            maxLines = 7,
            modifier = Modifier.fillMaxWidth().testTag("page_text_editable_field"),
          )

          // Primary TRANSLATE & LISTEN CTA
          Button(
            onClick = {
              val targetText = editableExcerpt.trim()
              if (targetText.isNotEmpty()) {
                viewModel.prepareTranslateAndListen(targetText, autoTranslate = true, speakResult = true)
                showPageTextDialog = false
                onNavigate(AppDestination.TRANSLATION)
              }
            },
            enabled = editableExcerpt.isNotBlank(),
            modifier = Modifier.fillMaxWidth().testTag("page_text_translate_listen_btn"),
          ) {
            Icon(Icons.Default.Translate, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Default.RecordVoiceOver, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isArabic) "ترجمة واستماع" else "TRANSLATE & LISTEN")
          }

          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilledTonalButton(
              onClick = {
                viewModel.prepareTranslateAndListen(editableExcerpt, autoTranslate = false, speakResult = false)
                showPageTextDialog = false
                onNavigate(AppDestination.TRANSLATION)
              },
              enabled = editableExcerpt.isNotBlank(),
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Default.Translate, null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (isArabic) "ترجمة" else "Translate")
            }
            FilledTonalButton(
              onClick = {
                showPageTextDialog = false
                val target = editableExcerpt.trim()
                if (target.isNotEmpty()) {
                  val locale = if (target.any { it in '\u0600'..'\u06FF' }) "ar" else "en-GB"
                  viewModel.speakText(target, locale)
                } else {
                  viewModel.readActivePdfPageAloud()
                }
                onNavigate(AppDestination.AUDIO)
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Default.RecordVoiceOver, null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (isArabic) "استماع" else "Listen")
            }
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilledTonalButton(
              onClick = {
                showPageTextDialog = false
                onNavigate(AppDestination.AI_ASSISTANT)
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Default.AutoAwesome, null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (isArabic) "اسأل الذكاء" else "Ask AI")
            }
            FilledTonalButton(
              onClick = {
                viewModel.saveClinicalNote(
                  title = "${doc.title} · Page ${reader.currentPage + 1}",
                  content = "Study notes from page ${reader.currentPage + 1}",
                  sourceExcerpt = editableExcerpt.take(600),
                  originType = NoteOriginType.EXTRACTED_SOURCE,
                  specialty =
                    runCatching { MedicalSpecialty.valueOf(doc.specialty) }
                      .getOrDefault(MedicalSpecialty.INTERNAL_MEDICINE),
                  tags = doc.title,
                )
                showPageTextDialog = false
                onNavigate(AppDestination.MEDICAL_STUDY)
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Default.LocalHospital, null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text(if (isArabic) "ملاحظة طبية" else "Med Note")
            }
          }
          OutlinedButton(
            onClick = {
              viewModel.setCalendarInput(editableExcerpt.take(500))
              showPageTextDialog = false
              onNavigate(AppDestination.CALENDAR)
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Default.Event, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isArabic) "استخراج حدث تقويم من الصفحة" else "Extract Calendar Event from Page")
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showPageTextDialog = false }) {
          Text(if (isArabic) "إغلاق" else "Close")
        }
      },
    )
  }
}

@Composable
private fun RenderedPageCard(
  doc: PdfDocumentEntity,
  pageIndex: Int,
  renderWidthPx: Int,
  nightMode: Boolean,
  isArabic: Boolean,
  state: SmartPdfMainState,
  viewModel: SmartPdfViewModel,
  modifier: Modifier,
  onRequestTextNote: (Float, Float, Boolean) -> Unit,
) {
  // Preserve last valid bitmap across zoom changes so zooming never flashes a blank placeholder
  var bitmap by remember(doc.id, pageIndex) { mutableStateOf<Bitmap?>(null) }

  LaunchedEffect(doc.id, pageIndex, renderWidthPx, nightMode) {
    val rendered = viewModel.renderPage(doc, pageIndex, renderWidthPx, nightMode)
    if (rendered != null) {
      bitmap = rendered
    }
  }

  val pageAnnotations =
    remember(state.activeAnnotations, pageIndex) {
      state.activeAnnotations.filter { it.pageIndex == pageIndex }
    }

  Card(
    elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    shape = RoundedCornerShape(6.dp),
    modifier = modifier,
  ) {
    PdfAnnotatedPageCanvas(
      pageIndex = pageIndex,
      bitmap = bitmap,
      annotations = pageAnnotations,
      selectedAnnotationIds = state.reader.selectedAnnotationIds,
      activeTool = state.reader.activeTool,
      activeShapeType = state.reader.activeShapeType,
      penPresets = state.prefs.penPresets,
      highlighterColorArgb = state.prefs.highlighterColorArgb,
      highlighterThicknessDp = state.prefs.highlighterThicknessDp,
      highlighterOpacity = state.prefs.highlighterOpacity,
      stylusOnlyPalmRejection = state.prefs.stylusOnlyPalmRejection,
      isArabic = isArabic,
      modifier = Modifier.fillMaxWidth(),
      onStrokeComplete = { pts ->
        viewModel.addStrokeAnnotation(pageIndex, pts, state.reader.activeTool)
      },
      onShapeComplete = { start, end, shape ->
        viewModel.addShapeAnnotation(pageIndex, start, end, shape)
      },
      onEraseAt = { pt -> viewModel.eraseAt(pageIndex, pt) },
      onLassoComplete = { pts -> viewModel.selectByLasso(pageIndex, pts) },
      onMoveSelected = { dx, dy -> viewModel.moveSelectedAnnotations(dx, dy) },
      onRequestAddTextNote = onRequestTextNote,
    )
  }
}

@Composable
private fun ThumbnailItem(
  doc: PdfDocumentEntity,
  pageIndex: Int,
  isCurrent: Boolean,
  viewModel: SmartPdfViewModel,
  onClick: () -> Unit,
) {
  var thumb by remember(doc.id, pageIndex) { mutableStateOf<Bitmap?>(null) }
  LaunchedEffect(doc.id, pageIndex) { thumb = viewModel.renderPage(doc, pageIndex, 180, false) }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(8.dp))
        .border(
          width = if (isCurrent) 2.dp else 1.dp,
          color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
          shape = RoundedCornerShape(8.dp),
        )
        .clickable(onClick = onClick)
        .padding(4.dp),
  ) {
    if (thumb != null && !thumb!!.isRecycled) {
      Image(
        bitmap = thumb!!.asImageBitmap(),
        contentDescription = "Thumbnail page ${pageIndex + 1}",
        contentScale = ContentScale.FillWidth,
        modifier = Modifier.fillMaxWidth().height(90.dp),
      )
    } else {
      Box(modifier = Modifier.fillMaxWidth().height(90.dp).background(Color.White))
    }
    Text("${pageIndex + 1}", style = MaterialTheme.typography.labelSmall)
  }
}
