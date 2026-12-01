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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.automirrored.filled.TextSnippet
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EditOff
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WidthFull
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.ai.TtsPlaybackState
import com.example.data.local.AppLanguage
import com.example.data.local.AppThemeMode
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderScreen(
  state: SmartPdfMainState,
  ttsState: TtsPlaybackState,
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
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Icon(
          Icons.Default.Description,
          contentDescription = null,
          modifier = Modifier.size(48.dp),
          tint = MaterialTheme.colorScheme.primary,
        )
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
  var showDocSwitcherMenu by remember { mutableStateOf(false) }
  var showSearchDialog by remember { mutableStateOf(false) }
  var showPageJumpDialog by remember { mutableStateOf(false) }
  var showPageTextDialog by remember { mutableStateOf(false) }
  var showHistoryDialog by remember { mutableStateOf(false) }
  var showAddSheetDialog by remember { mutableStateOf(false) }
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

  val isBookmarked =
    remember(state.activeBookmarks, reader.currentPage) {
      state.activeBookmarks.any { it.pageIndex == reader.currentPage }
    }

  val isWritingTool = reader.activeTool != ReaderTool.PAN_SELECT
  val disableUserScroll = isWritingTool && reader.scrollLockedForWriting

  val listState = rememberLazyListState(initialFirstVisibleItemIndex = reader.currentPage)
  val latestCurrentPage by rememberUpdatedState(reader.currentPage)
  var programmaticTargetPage by remember { mutableStateOf<Int?>(null) }

  LaunchedEffect(doc.id, reader.currentPage) {
    val target = reader.currentPage.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
    if (!listState.isScrollInProgress && listState.firstVisibleItemIndex != target) {
      listState.scrollToItem(target)
    }
  }

  LaunchedEffect(listState, doc.id) {
    snapshotFlow {
      Triple(listState.firstVisibleItemIndex, listState.isScrollInProgress, programmaticTargetPage)
    }
      .distinctUntilChanged()
      .collect { (visibleIdx, scrolling, progTarget) ->
        if (progTarget != null) {
          if (visibleIdx == progTarget && !scrolling) {
            programmaticTargetPage = null
          }
          return@collect
        }
        if (scrolling && visibleIdx != latestCurrentPage) {
          viewModel.setCurrentPage(visibleIdx)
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
    programmaticTargetPage = clamped
    viewModel.setCurrentPage(clamped)
    scope.launch {
      try {
        listState.animateScrollToItem(clamped)
      } finally {
        if (programmaticTargetPage == clamped) {
          programmaticTargetPage = null
        }
      }
    }
  }

  val isDark =
    when (state.prefs.themeMode) {
      AppThemeMode.SYSTEM -> isSystemInDarkTheme()
      AppThemeMode.LIGHT -> false
      AppThemeMode.DARK -> true
    }

  BoxWithConstraints(
    modifier =
      Modifier.fillMaxSize()
        .background(if (isDark) Color(0xFF0B1120) else Color(0xFFEBF0F7))
  ) {
    val isTabletWide = maxWidth >= 840.dp
    val isWideHeader = maxWidth >= 720.dp

    var showThumbnailsPane by remember(doc.id, isTabletWide) { mutableStateOf(isTabletWide) }
    var showAiPanel by remember(doc.id, isTabletWide) { mutableStateOf(isTabletWide) }

    Column(modifier = Modifier.fillMaxSize()) {
      if (!reader.isFullScreen) {
        // 1. Screenshot-Matched Deep-Navy Brand Header Bar
        ReaderNavyHeaderBar(
          doc = doc,
          allDocuments = state.documents,
          isWideHeader = isWideHeader,
          isArabic = isArabic,
          nightReadingInvert = reader.nightReadingInvert,
          showThumbnailsPane = showThumbnailsPane,
          showMenu = showMenu,
          onShowMenuChange = { showMenu = it },
          showDocSwitcher = showDocSwitcherMenu,
          onShowDocSwitcherChange = { showDocSwitcherMenu = it },
          onSelectDocument = { selected -> viewModel.openDocument(selected) },
          onBrandHome = { onNavigate(AppDestination.HOME) },
          onMedicalStudyMode = { onNavigate(AppDestination.MEDICAL_STUDY) },
          onSearch = { showSearchDialog = true },
          onToggleNightInvert = { viewModel.toggleNightReadingInvert() },
          onSettings = { onNavigate(AppDestination.SETTINGS) },
          onExtractPageText = {
            viewModel.refreshCurrentPageText()
            showPageTextDialog = true
          },
          onToggleFullscreen = { viewModel.toggleFullScreen() },
          onFitWidth = { viewModel.setFitMode(FitMode.FIT_WIDTH) },
          onFitScreen = { viewModel.setFitMode(FitMode.FIT_SCREEN) },
          onToggleScrollOrientation = {
            val next =
              if (reader.scrollOrientation == ScrollOrientation.VERTICAL) ScrollOrientation.HORIZONTAL
              else ScrollOrientation.VERTICAL
            viewModel.setScrollOrientation(next)
          },
          scrollOrientation = reader.scrollOrientation,
          onToggleThumbnails = {
            showThumbnailsPane = !showThumbnailsPane
            viewModel.toggleThumbnails()
          },
          onExportPdf = { exportPdfLauncher.launch("${doc.title}_annotated.pdf") },
          onSharePdf = {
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
          onExportJson = { exportJsonLauncher.launch("${doc.title}_annotations.json") },
          onOpenLibrary = onBack,
        )

        // 2. Single-Row Crisp White Annotation Ribbon (ONE horizontal scrollable row)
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
          fitMode = reader.fitMode,
          isFullScreen = false,
          onHome = { onNavigate(AppDestination.HOME) },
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
          onZoomOut = { viewModel.setZoomScale(reader.zoomScale - 0.2f) },
          onZoomIn = { viewModel.setZoomScale(reader.zoomScale + 0.2f) },
          onFitWidth = { viewModel.setFitMode(FitMode.FIT_WIDTH) },
          onFitScreen = { viewModel.setFitMode(FitMode.FIT_SCREEN) },
          onToggleFullScreen = null, // Fullscreen lives in top navy bar for 1-tap access
        )
      }

      // 3. Three-Pane Workspace: Left Thumbnails + Center Continuous PDF + Right Docked AI Assistant
      Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
        if (showThumbnailsPane && !reader.isFullScreen) {
          ThumbnailStripRail(
            doc = doc,
            currentPage = reader.currentPage,
            isArabic = isArabic,
            viewModel = viewModel,
            onSelectPage = { jumpToPage(it) },
            onAddNewClick = { showAddSheetDialog = true },
          )
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxHeight()) {
          val density = LocalDensity.current
          val viewportWidthDp = maxWidth
          val viewportHeightDp = maxHeight

          val pageTargetWidthDp =
            when (reader.fitMode) {
              FitMode.FIT_WIDTH ->
                (viewportWidthDp - 20.dp).coerceAtLeast(180.dp) * reader.zoomScale
              FitMode.FIT_SCREEN,
              FitMode.FIT_HEIGHT,
              FitMode.FIT_PAGE ->
                ((viewportHeightDp - 24.dp) * 0.707f)
                  .coerceAtMost(viewportWidthDp - 20.dp)
                  .coerceAtLeast(180.dp) * reader.zoomScale
              FitMode.CUSTOM ->
                (viewportWidthDp - 20.dp).coerceAtLeast(180.dp) * reader.zoomScale
            }
          val renderWidthPx = with(density) { pageTargetWidthDp.roundToPx().coerceIn(320, 2000) }
          val hScroll = rememberScrollState()
          val needsHorizontalPan = pageTargetWidthDp > viewportWidthDp - 8.dp
          val pageModifierBase = Modifier.width(pageTargetWidthDp)

          val topContentPad = if (reader.isFullScreen && showFullscreenToolbar) 74.dp else 12.dp
          val bottomContentPad = if (reader.isFullScreen) 80.dp else 14.dp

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
                contentPadding =
                  PaddingValues(
                    start = 10.dp,
                    end = 10.dp,
                    top = topContentPad,
                    bottom = bottomContentPad,
                  ),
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
              contentPadding =
                PaddingValues(
                  start = 12.dp,
                  end = 12.dp,
                  top = topContentPad,
                  bottom = bottomContentPad,
                ),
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

        // Right Docked AI Assistant Card on Tablets
        if (isTabletWide && showAiPanel && !reader.isFullScreen) {
          DockedAiAssistantPanel(
            state = state,
            ttsState = ttsState,
            isArabic = isArabic,
            viewModel = viewModel,
            onNavigate = onNavigate,
            onClose = { showAiPanel = false },
            modifier =
              Modifier.width(320.dp)
                .fillMaxHeight()
                .padding(top = 8.dp, end = 10.dp, bottom = 8.dp),
          )
        }
      }

      // 4. Screenshot-Matched Bottom Navigation & Action Bar
      if (!reader.isFullScreen) {
        ReaderBottomNavigationBar(
          currentPage = reader.currentPage,
          pageCount = doc.pageCount,
          zoomScale = reader.zoomScale,
          isBookmarked = isBookmarked,
          isWideHeader = isWideHeader,
          showAiOpenChip = !showAiPanel,
          isArabic = isArabic,
          onPrevPage = { jumpToPage(reader.currentPage - 1) },
          onNextPage = { jumpToPage(reader.currentPage + 1) },
          onGoToPage = { showPageJumpDialog = true },
          onResetZoom = { viewModel.setFitMode(FitMode.FIT_WIDTH) },
          onToggleBookmark = { viewModel.toggleBookmarkForCurrentPage() },
          onOpenHistory = { showHistoryDialog = true },
          onExtractCalendar = {
            val seed = reader.extractedPageText.ifBlank { doc.title }
            viewModel.setCalendarInput(seed.take(500))
            onNavigate(AppDestination.CALENDAR)
          },
          onTranslate = triggerTranslateAndListen,
          onExtractPageText = {
            viewModel.refreshCurrentPageText()
            showPageTextDialog = true
          },
          onOpenAiPanel = { showAiPanel = true },
          onSaveExport = { exportPdfLauncher.launch("${doc.title}_annotated.pdf") },
        )
      }
    }

    // Compact Phone AI Assistant Bottom Sheet (when opened on < 840dp screens)
    if (!isTabletWide && showAiPanel && !reader.isFullScreen) {
      val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
      ModalBottomSheet(
        onDismissRequest = { showAiPanel = false },
        sheetState = sheetState,
      ) {
        AiAssistantPanelContent(
          state = state,
          ttsState = ttsState,
          isArabic = isArabic,
          viewModel = viewModel,
          onNavigate = {
            showAiPanel = false
            onNavigate(it)
          },
          onClose = { showAiPanel = false },
          modifier = Modifier.fillMaxWidth().height(520.dp).testTag("reader_ai_panel"),
        )
      }
    }

    // 5. Fullscreen Overlay Controls: Single-Row Annotation Toolbar + Essential Page/Zoom/Translate/Exit Capsule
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
          fitMode = reader.fitMode,
          isFullScreen = true,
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

      Surface(
        tonalElevation = 6.dp,
        shadowElevation = 6.dp,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .windowInsetsPadding(bottomSafeInsets)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("fullscreen_control_capsule"),
      ) {
        Row(
          modifier =
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp, vertical = 2.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          IconButton(
            enabled = reader.currentPage > 0,
            onClick = { jumpToPage(reader.currentPage - 1) },
            modifier = Modifier.testTag("fullscreen_prev_page_btn"),
          ) {
            Icon(
              Icons.AutoMirrored.Filled.KeyboardArrowLeft,
              contentDescription = if (isArabic) "الصفحة السابقة" else "Previous page",
            )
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
            Icon(
              Icons.AutoMirrored.Filled.KeyboardArrowRight,
              contentDescription = if (isArabic) "الصفحة التالية" else "Next page",
            )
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
              contentDescription =
                if (isArabic) "إظهار/إخفاء شريط الأدوات" else "Toggle Annotation Toolbar",
            )
          }
          IconButton(
            onClick = { viewModel.toggleFullScreen() },
            modifier = Modifier.testTag("reader_exit_fullscreen_btn"),
          ) {
            Icon(
              Icons.Default.FullscreenExit,
              contentDescription = if (isArabic) "إنهاء ملء الشاشة" else "Exit Fullscreen",
            )
          }
        }
      }
    }
  }

  // --- Dialogs ---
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
        Button(
          onClick = {
            viewModel.addTextOrStickyAnnotation(pageIdx, x, y, noteText, pendingIsSticky)
            pendingTextNoteCoord = null
          }
        ) {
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

  if (showSearchDialog) {
    var query by remember { mutableStateOf(reader.searchQuery) }
    AlertDialog(
      onDismissRequest = { showSearchDialog = false },
      title = { Text(if (isArabic) "البحث داخل الملف" else "Search Inside PDF") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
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
          LazyColumn(
            modifier = Modifier.height(220.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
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
                  Text(
                    match.snippet,
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                  )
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
        Column(
          modifier = Modifier.widthIn(max = 520.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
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

  if (showHistoryDialog) {
    AlertDialog(
      onDismissRequest = { showHistoryDialog = false },
      title = { Text(if (isArabic) "سجل القراءة والترجمة" else "Reading & Translation History") },
      text = {
        LazyColumn(
          modifier = Modifier.height(260.dp).fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          if (state.documents.isNotEmpty()) {
            item {
              Text(
                if (isArabic) "المستندات المفتوحة مؤخراً" else "Recent Documents",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            items(state.documents.take(5), key = { "hist_doc_${it.id}" }) { item ->
              Card(
                modifier =
                  Modifier.fillMaxWidth().clickable {
                    viewModel.openDocument(item)
                    showHistoryDialog = false
                  }
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                  modifier = Modifier.fillMaxWidth().padding(10.dp),
                ) {
                  Text(item.title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                  Spacer(Modifier.width(8.dp))
                  Text("P.${item.lastOpenedPage + 1}/${item.pageCount}", style = MaterialTheme.typography.labelSmall)
                }
              }
            }
          }
          if (state.translationHistory.isNotEmpty()) {
            item {
              Spacer(Modifier.height(4.dp))
              Text(
                if (isArabic) "سجل الترجمات" else "Recent Translations",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            items(state.translationHistory.take(5), key = { "hist_tr_${it.id}" }) { tr ->
              Card(
                modifier =
                  Modifier.fillMaxWidth().clickable {
                    viewModel.prepareTranslateAndListen(tr.sourceText, autoTranslate = true, speakResult = false)
                    showHistoryDialog = false
                    onNavigate(AppDestination.TRANSLATION)
                  }
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text(tr.sourceText, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelMedium)
                  Text(tr.translatedText, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall)
                }
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showHistoryDialog = false }) {
          Text(if (isArabic) "إغلاق" else "Close")
        }
      },
    )
  }

  if (showAddSheetDialog) {
    var titleInput by remember { mutableStateOf("${doc.title} Notes") }
    AlertDialog(
      onDismissRequest = { showAddSheetDialog = false },
      title = { Text(if (isArabic) "إضافة دفتر دراسة أو فتح ملف" else "Create Study Sheet or Open PDF") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          OutlinedTextField(
            value = titleInput,
            onValueChange = { titleInput = it },
            label = { Text(if (isArabic) "عنوان الدفتر الجديد" else "New notebook title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          FilledTonalButton(
            onClick = {
              showAddSheetDialog = false
              onNavigate(AppDestination.LIBRARY)
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Default.FolderOpen, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(if (isArabic) "استيراد أو فتح من المكتبة" else "Browse & Import from Library")
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val clean = titleInput.trim().ifBlank { "Clinical Study Sheet" }
            val spec = runCatching { MedicalSpecialty.valueOf(doc.specialty) }.getOrDefault(MedicalSpecialty.INTERNAL_MEDICINE)
            showAddSheetDialog = false
            viewModel.createBlankStudyNotebook(clean, 5, spec)
          }
        ) {
          Icon(Icons.AutoMirrored.Filled.NoteAdd, null, modifier = Modifier.size(16.dp))
          Spacer(Modifier.width(4.dp))
          Text(if (isArabic) "إنشاء" else "Create")
        }
      },
      dismissButton = {
        TextButton(onClick = { showAddSheetDialog = false }) {
          Text(if (isArabic) "إلغاء" else "Cancel")
        }
      },
    )
  }
}

@Composable
private fun ReaderNavyHeaderBar(
  doc: PdfDocumentEntity,
  allDocuments: List<PdfDocumentEntity>,
  isWideHeader: Boolean,
  isArabic: Boolean,
  nightReadingInvert: Boolean,
  showThumbnailsPane: Boolean,
  showMenu: Boolean,
  onShowMenuChange: (Boolean) -> Unit,
  showDocSwitcher: Boolean,
  onShowDocSwitcherChange: (Boolean) -> Unit,
  onSelectDocument: (PdfDocumentEntity) -> Unit,
  onBrandHome: () -> Unit,
  onMedicalStudyMode: () -> Unit,
  onSearch: () -> Unit,
  onToggleNightInvert: () -> Unit,
  onSettings: () -> Unit,
  onExtractPageText: () -> Unit,
  onToggleFullscreen: () -> Unit,
  onFitWidth: () -> Unit,
  onFitScreen: () -> Unit,
  onToggleScrollOrientation: () -> Unit,
  scrollOrientation: ScrollOrientation,
  onToggleThumbnails: () -> Unit,
  onExportPdf: () -> Unit,
  onSharePdf: () -> Unit,
  onExportJson: () -> Unit,
  onOpenLibrary: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .background(
          Brush.horizontalGradient(
            listOf(Color(0xFF091936), Color(0xFF102A56), Color(0xFF163870))
          )
        )
        .padding(horizontal = 10.dp, vertical = 6.dp)
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      // Brand: Open Book Logo + Smart PDF + Tagline
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier =
          Modifier.clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onBrandHome)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag("reader_brand_home_btn"),
      ) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(34.dp)
              .clip(RoundedCornerShape(9.dp))
              .background(
                Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB)))
              ),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.MenuBook,
            contentDescription = if (isArabic) "الرئيسية" else "Smart PDF Home",
            tint = Color.White,
            modifier = Modifier.size(20.dp),
          )
        }
        if (isWideHeader) {
          Column {
            Text(
              text = "Smart PDF",
              color = Color.White,
              fontSize = 15.sp,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
            )
            Text(
              text = if (isArabic) "اقرأ • دوّن • تعلّم" else "Read • Annotate • Learn",
              color = Color(0xFF93C5FD),
              fontSize = 10.sp,
              maxLines = 1,
            )
          }
        }
      }

      // Center Document Switcher Dropdown
      Box(
        modifier = Modifier.weight(1f),
        contentAlignment = if (isWideHeader) Alignment.Center else Alignment.CenterStart,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier =
            Modifier.clip(RoundedCornerShape(10.dp))
              .clickable { onShowDocSwitcherChange(true) }
              .padding(horizontal = 8.dp, vertical = 6.dp)
              .testTag("reader_doc_switcher_btn"),
        ) {
          Text(
            text = doc.title,
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 260.dp),
          )
          Spacer(Modifier.width(2.dp))
          Icon(
            imageVector = Icons.Default.ArrowDropDown,
            contentDescription = if (isArabic) "تبديل الملف" else "Switch document",
            tint = Color.White,
            modifier = Modifier.size(18.dp),
          )
        }

        DropdownMenu(
          expanded = showDocSwitcher,
          onDismissRequest = { onShowDocSwitcherChange(false) },
        ) {
          allDocuments.forEach { candidate ->
            DropdownMenuItem(
              text = {
                Text(
                  candidate.title,
                  fontWeight =
                    if (candidate.id == doc.id) FontWeight.Bold else FontWeight.Normal,
                )
              },
              leadingIcon = {
                Icon(
                  Icons.Default.Description,
                  null,
                  tint =
                    if (candidate.id == doc.id) Color(0xFF2563EB)
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              },
              onClick = {
                onShowDocSwitcherChange(false)
                onSelectDocument(candidate)
              },
            )
          }
          HorizontalDivider()
          DropdownMenuItem(
            text = { Text(if (isArabic) "فتح مكتبة PDF" else "Open PDF Library") },
            leadingIcon = { Icon(Icons.Default.FolderOpen, null) },
            onClick = {
              onShowDocSwitcherChange(false)
              onOpenLibrary()
            },
          )
        }
      }

      // Medical Study Mode Gradient Pill
      Surface(
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        modifier =
          Modifier.clip(RoundedCornerShape(50))
            .background(
              Brush.horizontalGradient(listOf(Color(0xFF5B4FE9), Color(0xFF2563EB)))
            )
            .clickable(onClick = onMedicalStudyMode)
            .minimumInteractiveComponentSize()
            .testTag("reader_medical_study_btn"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = if (isWideHeader) 12.dp else 8.dp, vertical = 7.dp),
        ) {
          Icon(
            imageVector = Icons.Default.MedicalServices,
            contentDescription = if (isArabic) "وضع الدراسة الطبية" else "Medical Study Mode",
            tint = Color.White,
            modifier = Modifier.size(16.dp),
          )
          if (isWideHeader) {
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (isArabic) "وضع الدراسة الطبية" else "Medical Study Mode",
              color = Color.White,
              fontSize = 12.sp,
              fontWeight = FontWeight.SemiBold,
              maxLines = 1,
            )
          }
        }
      }

      // Utility Icons Row
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(
          onClick = onSearch,
          modifier = Modifier.testTag("reader_search_btn"),
        ) {
          Icon(
            Icons.Default.Search,
            contentDescription = if (isArabic) "بحث" else "Search PDF",
            tint = Color.White,
          )
        }

        if (isWideHeader) {
          IconButton(
            onClick = onToggleNightInvert,
            modifier = Modifier.testTag("reader_night_invert_btn"),
          ) {
            Icon(
              if (nightReadingInvert) Icons.Default.LightMode else Icons.Default.DarkMode,
              contentDescription =
                if (isArabic) "وضع القراءة الليلي/النهاري" else "Toggle Day/Night Reading",
              tint = Color.White,
            )
          }
          IconButton(
            onClick = onSettings,
            modifier = Modifier.testTag("reader_settings_btn"),
          ) {
            Icon(
              Icons.Default.Settings,
              contentDescription = if (isArabic) "الإعدادات" else "Settings",
              tint = Color.White,
            )
          }
        } else {
          // On compact phones keep Page Text 1-tap accessible right in top bar
          IconButton(
            onClick = onExtractPageText,
            modifier = Modifier.testTag("reader_extract_text_btn"),
          ) {
            Icon(
              Icons.AutoMirrored.Filled.TextSnippet,
              contentDescription = if (isArabic) "نص الصفحة والإجراءات" else "Page Text & Translate",
              tint = Color.White,
            )
          }
        }

        IconButton(
          onClick = onToggleFullscreen,
          modifier = Modifier.testTag("reader_fullscreen_btn"),
        ) {
          Icon(
            Icons.Default.Fullscreen,
            contentDescription = if (isArabic) "ملء الشاشة" else "Fullscreen",
            tint = Color.White,
          )
        }

        Box {
          IconButton(
            onClick = { onShowMenuChange(true) },
            modifier = Modifier.testTag("reader_more_btn"),
          ) {
            Icon(
              Icons.Default.MoreVert,
              contentDescription = if (isArabic) "خيارات القارئ" else "Reader Options",
              tint = Color.White,
            )
          }
          DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { onShowMenuChange(false) },
          ) {
            if (!isWideHeader) {
              DropdownMenuItem(
                text = { Text(if (isArabic) "عكس الألوان للقراءة الليلية" else "Night Reading Invert") },
                leadingIcon = { Icon(Icons.Default.DarkMode, null) },
                onClick = {
                  onShowMenuChange(false)
                  onToggleNightInvert()
                },
              )
              DropdownMenuItem(
                text = { Text(if (isArabic) "الإعدادات" else "Settings") },
                leadingIcon = { Icon(Icons.Default.Settings, null) },
                onClick = {
                  onShowMenuChange(false)
                  onSettings()
                },
              )
            } else {
              DropdownMenuItem(
                text = { Text(if (isArabic) "نص الصفحة والاستخراج" else "Page Text & Translate") },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.TextSnippet, null) },
                onClick = {
                  onShowMenuChange(false)
                  onExtractPageText()
                },
              )
            }
            DropdownMenuItem(
              text = { Text(if (isArabic) "ملء العرض" else "Fit Width") },
              leadingIcon = { Icon(Icons.Default.WidthFull, null) },
              onClick = {
                onShowMenuChange(false)
                onFitWidth()
              },
            )
            DropdownMenuItem(
              text = { Text(if (isArabic) "ملء الشاشة" else "Fit Screen") },
              leadingIcon = { Icon(Icons.Default.FitScreen, null) },
              onClick = {
                onShowMenuChange(false)
                onFitScreen()
              },
            )
            DropdownMenuItem(
              text = {
                Text(
                  if (scrollOrientation == ScrollOrientation.VERTICAL) {
                    if (isArabic) "تبديل إلى التمرير الأفقي" else "Switch to Horizontal Paging"
                  } else {
                    if (isArabic) "تبديل إلى التمرير العمودي" else "Switch to Vertical Scroll"
                  }
                )
              },
              leadingIcon = {
                Icon(
                  if (scrollOrientation == ScrollOrientation.VERTICAL) Icons.Default.SwapHoriz
                  else Icons.Default.SwapVert,
                  null,
                )
              },
              onClick = {
                onShowMenuChange(false)
                onToggleScrollOrientation()
              },
            )
            DropdownMenuItem(
              text = {
                Text(
                  if (showThumbnailsPane) {
                    if (isArabic) "إخفاء المصغرات" else "Hide Thumbnails"
                  } else {
                    if (isArabic) "عرض المصغرات" else "Show Thumbnails"
                  }
                )
              },
              leadingIcon = { Icon(Icons.Default.GridView, null) },
              onClick = {
                onShowMenuChange(false)
                onToggleThumbnails()
              },
            )
            DropdownMenuItem(
              text = { Text(if (isArabic) "تصدير PDF مع التعليقات" else "Export Annotated PDF (Save Copy)") },
              leadingIcon = { Icon(Icons.Default.SaveAlt, null) },
              onClick = {
                onShowMenuChange(false)
                onExportPdf()
              },
            )
            DropdownMenuItem(
              text = { Text(if (isArabic) "مشاركة PDF مع التعليقات" else "Share Annotated PDF") },
              leadingIcon = { Icon(Icons.Default.IosShare, null) },
              onClick = {
                onShowMenuChange(false)
                onSharePdf()
              },
            )
            DropdownMenuItem(
              text = { Text(if (isArabic) "تصدير التعليقات (.json)" else "Export Editable Annotations (.json)") },
              onClick = {
                onShowMenuChange(false)
                onExportJson()
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun ReaderBottomNavigationBar(
  currentPage: Int,
  pageCount: Int,
  zoomScale: Float,
  isBookmarked: Boolean,
  isWideHeader: Boolean,
  showAiOpenChip: Boolean,
  isArabic: Boolean,
  onPrevPage: () -> Unit,
  onNextPage: () -> Unit,
  onGoToPage: () -> Unit,
  onResetZoom: () -> Unit,
  onToggleBookmark: () -> Unit,
  onOpenHistory: () -> Unit,
  onExtractCalendar: () -> Unit,
  onTranslate: () -> Unit,
  onExtractPageText: () -> Unit,
  onOpenAiPanel: () -> Unit,
  onSaveExport: () -> Unit,
) {
  Surface(
    tonalElevation = 2.dp,
    shadowElevation = 4.dp,
    color = MaterialTheme.colorScheme.surface,
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
      Row(
        modifier =
          Modifier.fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Left Group: < | 12 / 245 | > | Go to Page | Zoom%
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier =
              Modifier.size(38.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(enabled = currentPage > 0, onClick = onPrevPage)
                .testTag("reader_prev_page_btn"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = if (isArabic) "السابق" else "Previous Page",
                tint =
                  if (currentPage > 0) Color(0xFF2563EB)
                  else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
              )
            }
          }

          Text(
            text = "${currentPage + 1} / $pageCount",
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            modifier =
              Modifier.clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onGoToPage)
                .padding(horizontal = 8.dp, vertical = 6.dp)
                .testTag("reader_bottom_page_btn"),
          )

          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier =
              Modifier.size(38.dp)
                .minimumInteractiveComponentSize()
                .clip(CircleShape)
                .clickable(enabled = currentPage < pageCount - 1, onClick = onNextPage)
                .testTag("reader_next_page_btn"),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = if (isArabic) "التالي" else "Next Page",
                tint =
                  if (currentPage < pageCount - 1) Color(0xFF2563EB)
                  else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
              )
            }
          }

          Surface(
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            modifier =
              Modifier.clip(RoundedCornerShape(10.dp))
                .border(
                  1.dp,
                  MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                  RoundedCornerShape(10.dp),
                )
                .clickable(onClick = onGoToPage)
                .minimumInteractiveComponentSize()
                .testTag("reader_page_indicator_btn"),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
              Icon(
                Icons.Default.Description,
                contentDescription = null,
                tint = Color(0xFF2563EB),
                modifier = Modifier.size(16.dp),
              )
              Spacer(Modifier.width(6.dp))
              Text(
                text = if (isArabic) "انتقال إلى صفحة" else "Go to Page",
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
              )
            }
          }

          TextButton(
            onClick = onResetZoom,
            modifier = Modifier.testTag("reader_zoom_reset_btn"),
          ) {
            Text(
              text = "${(zoomScale * 100).toInt()}%",
              fontSize = 12.sp,
              fontWeight = FontWeight.Medium,
            )
          }
        }

        Spacer(Modifier.width(12.dp))

        // Right Group: Bookmarks | History | Calendar | Translate | Text | (AI) | Save
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          BottomBarTextAction(
            icon = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
            label = if (isArabic) "الإشارات" else "Bookmarks",
            active = isBookmarked,
            testTag = "reader_bookmark_btn",
            onClick = onToggleBookmark,
          )
          BottomBarTextAction(
            icon = Icons.Default.History,
            label = if (isArabic) "السجل" else "History",
            active = false,
            testTag = "reader_history_btn",
            onClick = onOpenHistory,
          )
          BottomBarTextAction(
            icon = Icons.Default.CalendarMonth,
            label = if (isArabic) "التقويم" else "Calendar",
            active = false,
            testTag = "reader_calendar_btn",
            onClick = onExtractCalendar,
          )
          BottomBarTextAction(
            icon = Icons.Default.Translate,
            label = if (isArabic) "ترجمة" else "Translate",
            active = false,
            testTag = "reader_translate_listen_btn",
            onClick = onTranslate,
          )

          if (isWideHeader) {
            BottomBarTextAction(
              icon = Icons.AutoMirrored.Filled.TextSnippet,
              label = if (isArabic) "النص" else "Text",
              active = false,
              testTag = "reader_extract_text_btn",
              onClick = onExtractPageText,
            )
          }

          if (showAiOpenChip) {
            BottomBarTextAction(
              icon = Icons.Default.AutoAwesome,
              label = if (isArabic) "المساعد" else "AI",
              active = true,
              testTag = "reader_open_ai_panel_btn",
              onClick = onOpenAiPanel,
            )
          }

          Button(
            onClick = onSaveExport,
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D63EB)),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            modifier = Modifier.minimumInteractiveComponentSize().testTag("reader_save_export_btn"),
          ) {
            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
            Text(
              text = if (isArabic) "حفظ" else "Save",
              fontWeight = FontWeight.SemiBold,
              fontSize = 13.sp,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun BottomBarTextAction(
  icon: ImageVector,
  label: String,
  active: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  Row(
    verticalAlignment = Alignment.CenterVertically,
    modifier =
      Modifier.clip(RoundedCornerShape(8.dp))
        .background(if (active) Color(0xFFEFF6FF) else Color.Transparent)
        .clickable(onClick = onClick)
        .minimumInteractiveComponentSize()
        .padding(horizontal = 8.dp, vertical = 6.dp)
        .testTag(testTag),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = label,
      tint = Color(0xFF2563EB),
      modifier = Modifier.size(18.dp),
    )
    Spacer(Modifier.width(5.dp))
    Text(
      text = label,
      fontSize = 12.sp,
      fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
      color =
        if (active) Color(0xFF1D4ED8)
        else MaterialTheme.colorScheme.onSurface,
      maxLines = 1,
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
    shape = RoundedCornerShape(8.dp),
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
