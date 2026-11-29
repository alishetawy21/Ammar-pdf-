package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Event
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
import androidx.compose.material.icons.filled.TextSnippet
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.local.FitMode
import com.example.data.local.MedicalSpecialty
import com.example.data.local.NoteOriginType
import com.example.data.local.PdfDocumentEntity
import com.example.data.local.ReaderTool
import com.example.data.local.ScrollOrientation
import com.example.ui.AppDestination
import com.example.ui.SmartPdfMainState
import com.example.ui.SmartPdfViewModel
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

  if (doc == null) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
      Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary)
        Text("No PDF Open", style = MaterialTheme.typography.headlineSmall)
        Text("Select a document from your Library or Medical Study shelf.", style = MaterialTheme.typography.bodyMedium)
        Button(onClick = { onNavigate(AppDestination.LIBRARY) }) { Text("Open PDF Library") }
      }
    }
    return
  }

  var showMenu by remember { mutableStateOf(false) }
  var showSearchDialog by remember { mutableStateOf(false) }
  var showPageJumpDialog by remember { mutableStateOf(false) }
  var showPageTextDialog by remember { mutableStateOf(false) }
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

  LaunchedEffect(doc.id, reader.currentPage) {
    if (listState.firstVisibleItemIndex != reader.currentPage && !listState.isScrollInProgress) {
      listState.scrollToItem(reader.currentPage)
    }
  }

  val visiblePageIndex by remember { derivedStateOf { listState.firstVisibleItemIndex } }
  LaunchedEffect(visiblePageIndex, listState.isScrollInProgress) {
    if (listState.isScrollInProgress && visiblePageIndex != reader.currentPage) {
      viewModel.setCurrentPage(visiblePageIndex)
    }
  }

  Box(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceVariant)) {
    Column(modifier = Modifier.fillMaxSize()) {
      if (!reader.isFullScreen) {
        // Minimal distraction-free top reader header
        Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("reader_back_btn")) {
              Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f).clickable { showPageJumpDialog = true }) {
              Text(doc.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(
                "Page ${reader.currentPage + 1} / ${doc.pageCount} · ${reader.fitMode.label} (${(reader.zoomScale * 100).toInt()}%)",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = { showSearchDialog = true }, modifier = Modifier.testTag("reader_search_btn")) {
              Icon(Icons.Default.Search, contentDescription = "Search PDF")
            }
            IconButton(
              onClick = { viewModel.toggleBookmarkForCurrentPage() },
              modifier = Modifier.testTag("reader_bookmark_btn"),
            ) {
              Icon(
                if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                contentDescription = "Bookmark page",
                tint = if (isBookmarked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = {
                viewModel.refreshCurrentPageText()
                showPageTextDialog = true
              },
              modifier = Modifier.testTag("reader_extract_text_btn"),
            ) {
              Icon(Icons.Default.TextSnippet, contentDescription = "Page Text, Translate & AI")
            }
            IconButton(onClick = { viewModel.toggleFullScreen() }, modifier = Modifier.testTag("reader_fullscreen_btn")) {
              Icon(Icons.Default.Fullscreen, contentDescription = "Fullscreen")
            }
            Box {
              IconButton(onClick = { showMenu = true }, modifier = Modifier.testTag("reader_more_btn")) {
                Icon(Icons.Default.MoreVert, contentDescription = "Reader Options")
              }
              DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                DropdownMenuItem(
                  text = { Text("Fit Width") },
                  onClick = { showMenu = false; viewModel.setFitMode(FitMode.FIT_WIDTH) },
                )
                DropdownMenuItem(
                  text = { Text("Fit Screen") },
                  onClick = { showMenu = false; viewModel.setFitMode(FitMode.FIT_SCREEN) },
                )
                DropdownMenuItem(
                  text = {
                    Text(
                      if (reader.scrollOrientation == ScrollOrientation.VERTICAL) "Switch to Horizontal Paging"
                      else "Switch to Vertical Scroll"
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
                  text = { Text(if (reader.showThumbnails) "Hide Thumbnails" else "Show Thumbnails") },
                  leadingIcon = { Icon(Icons.Default.GridView, null) },
                  onClick = { showMenu = false; viewModel.toggleThumbnails() },
                )
                DropdownMenuItem(
                  text = { Text(if (reader.nightReadingInvert) "Day Paper Mode" else "Night Reading Invert") },
                  leadingIcon = { Icon(Icons.Default.DarkMode, null) },
                  onClick = { showMenu = false; viewModel.toggleNightReadingInvert() },
                )
                DropdownMenuItem(
                  text = { Text("Export Annotated PDF (Save Copy)") },
                  leadingIcon = { Icon(Icons.Default.SaveAlt, null) },
                  onClick = {
                    showMenu = false
                    exportPdfLauncher.launch("${doc.title}_annotated.pdf")
                  },
                )
                DropdownMenuItem(
                  text = { Text("Share Annotated PDF") },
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
                  text = { Text("Export Editable Annotations (.json)") },
                  onClick = {
                    showMenu = false
                    exportJsonLauncher.launch("${doc.title}_annotations.json")
                  },
                )
              }
            }
          }
        }

        // 2-Row Professional Stylus & Annotation Toolbar
        TwoRowStylusToolbar(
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
            modifier = Modifier.width(106.dp).fillMaxHeight(),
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
                  onClick = {
                    viewModel.setCurrentPage(pageIdx)
                    scope.launch { listState.animateScrollToItem(pageIdx) }
                  },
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
              FitMode.FIT_WIDTH -> (viewportWidthDp - 16.dp) * reader.zoomScale
              FitMode.FIT_SCREEN -> ((viewportHeightDp - 24.dp) * 0.707f).coerceAtMost(viewportWidthDp - 16.dp) * reader.zoomScale
              FitMode.CUSTOM -> (viewportWidthDp - 16.dp) * reader.zoomScale
            }
          val renderWidthPx = with(density) { pageTargetWidthDp.roundToPx().coerceIn(320, 1800) }

          val hScroll = rememberScrollState()
          val pageModifierBase = Modifier.width(pageTargetWidthDp)

          if (reader.scrollOrientation == ScrollOrientation.VERTICAL) {
            LazyColumn(
              state = listState,
              userScrollEnabled = !disableUserScroll,
              contentPadding = PaddingValues(12.dp),
              verticalArrangement = Arrangement.spacedBy(12.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier =
                Modifier.fillMaxSize().let {
                  if (pageTargetWidthDp > viewportWidthDp && !disableUserScroll) it.horizontalScroll(hScroll)
                  else it
                },
            ) {
              items(doc.pageCount, key = { it }) { pageIdx ->
                RenderedPageCard(
                  doc = doc,
                  pageIndex = pageIdx,
                  renderWidthPx = renderWidthPx,
                  nightMode = reader.nightReadingInvert,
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
          } else {
            LazyRow(
              state = listState,
              userScrollEnabled = !disableUserScroll,
              contentPadding = PaddingValues(12.dp),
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
        // Bottom Zoom & Page Navigation Bar
        Surface(tonalElevation = 2.dp, color = MaterialTheme.colorScheme.surface) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              IconButton(
                onClick = { viewModel.setZoomScale(reader.zoomScale - 0.2f) },
                modifier = Modifier.testTag("reader_zoom_out_btn"),
              ) {
                Icon(Icons.Default.ZoomOut, contentDescription = "Zoom out")
              }
              Text("${(reader.zoomScale * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
              IconButton(
                onClick = { viewModel.setZoomScale(reader.zoomScale + 0.2f) },
                modifier = Modifier.testTag("reader_zoom_in_btn"),
              ) {
                Icon(Icons.Default.ZoomIn, contentDescription = "Zoom in")
              }
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              OutlinedButton(
                enabled = reader.currentPage > 0,
                onClick = {
                  val target = (reader.currentPage - 1).coerceAtLeast(0)
                  viewModel.setCurrentPage(target)
                  scope.launch { listState.animateScrollToItem(target) }
                },
                modifier = Modifier.testTag("reader_prev_page_btn"),
              ) {
                Text("Prev")
              }
              TextButton(onClick = { showPageJumpDialog = true }) {
                Text("${reader.currentPage + 1} / ${doc.pageCount}")
              }
              OutlinedButton(
                enabled = reader.currentPage < doc.pageCount - 1,
                onClick = {
                  val target = (reader.currentPage + 1).coerceAtMost(doc.pageCount - 1)
                  viewModel.setCurrentPage(target)
                  scope.launch { listState.animateScrollToItem(target) }
                },
                modifier = Modifier.testTag("reader_next_page_btn"),
              ) {
                Text("Next")
              }
            }
          }
        }
      }
    }

    if (reader.isFullScreen) {
      SmallFloatingActionButton(
        onClick = { viewModel.toggleFullScreen() },
        modifier = Modifier.align(Alignment.TopEnd).padding(16.dp).testTag("reader_exit_fullscreen_btn"),
      ) {
        Icon(Icons.Default.FullscreenExit, contentDescription = "Exit Fullscreen")
      }
    }
  }

  // Add Text Comment / Sticky Note dialog
  pendingTextNoteCoord?.let { (pageIdx, x, y) ->
    var noteText by remember { mutableStateOf("") }
    AlertDialog(
      onDismissRequest = { pendingTextNoteCoord = null },
      title = { Text(if (pendingIsSticky) "Add Sticky Note" else "Add Text Comment") },
      text = {
        OutlinedTextField(
          value = noteText,
          onValueChange = { noteText = it },
          label = { Text("Note text") },
          maxLines = 4,
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(onClick = {
          viewModel.addTextOrStickyAnnotation(pageIdx, x, y, noteText, pendingIsSticky)
          pendingTextNoteCoord = null
        }) {
          Text("Place")
        }
      },
      dismissButton = { TextButton(onClick = { pendingTextNoteCoord = null }) { Text("Cancel") } },
    )
  }

  // Search Inside PDF Dialog
  if (showSearchDialog) {
    var query by remember { mutableStateOf(reader.searchQuery) }
    AlertDialog(
      onDismissRequest = { showSearchDialog = false },
      title = { Text("Search Inside PDF") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
              value = query,
              onValueChange = { query = it },
              label = { Text("Keyword") },
              singleLine = true,
              modifier = Modifier.weight(1f),
            )
            Button(onClick = { viewModel.searchInActivePdf(query) }) { Text("Find") }
          }
          if (reader.isSearching) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
          LazyColumn(modifier = Modifier.height(220.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(reader.searchMatches) { match ->
              Card(
                modifier =
                  Modifier.fillMaxWidth().clickable {
                    viewModel.setCurrentPage(match.pageIndex)
                    scope.launch { listState.animateScrollToItem(match.pageIndex) }
                    showSearchDialog = false
                  }
              ) {
                Column(modifier = Modifier.padding(10.dp)) {
                  Text("Page ${match.pageIndex + 1} (${match.matchCount} matches)", style = MaterialTheme.typography.labelLarge)
                  Text(match.snippet, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
              }
            }
          }
        }
      },
      confirmButton = { TextButton(onClick = { showSearchDialog = false }) { Text("Close") } },
    )
  }

  // Jump to Page Dialog
  if (showPageJumpDialog) {
    var pageInput by remember { mutableStateOf((reader.currentPage + 1).toString()) }
    AlertDialog(
      onDismissRequest = { showPageJumpDialog = false },
      title = { Text("Go to Page (1–${doc.pageCount})") },
      text = {
        OutlinedTextField(value = pageInput, onValueChange = { pageInput = it }, singleLine = true)
      },
      confirmButton = {
        Button(onClick = {
          val p = (pageInput.toIntOrNull() ?: 1) - 1
          val clamped = p.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
          viewModel.setCurrentPage(clamped)
          scope.launch { listState.animateScrollToItem(clamped) }
          showPageJumpDialog = false
        }) {
          Text("Go")
        }
      },
      dismissButton = { TextButton(onClick = { showPageJumpDialog = false }) { Text("Cancel") } },
    )
  }

  // Extracted Page Text & Quick Actions Dialog
  if (showPageTextDialog) {
    val pageText = reader.extractedPageText
    AlertDialog(
      onDismissRequest = { showPageTextDialog = false },
      title = { Text("Page ${reader.currentPage + 1} Text Actions") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Surface(
            color = MaterialTheme.colorScheme.surfaceVariant,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth().height(170.dp).verticalScroll(rememberScrollState()).padding(10.dp),
          ) {
            Text(
              text = pageText.ifBlank { "No embedded text extracted on this page (may be a scanned image)." },
              style = MaterialTheme.typography.bodyMedium,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            FilledTonalButton(
              onClick = {
                viewModel.setTranslationInputs(pageText, "English", "Arabic")
                showPageTextDialog = false
                onNavigate(AppDestination.TRANSLATION)
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Default.Translate, null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Translate")
            }
            FilledTonalButton(
              onClick = {
                showPageTextDialog = false
                viewModel.readActivePdfPageAloud()
                onNavigate(AppDestination.AUDIO)
              },
              modifier = Modifier.weight(1f),
            ) {
              Icon(Icons.Default.RecordVoiceOver, null, modifier = Modifier.size(16.dp))
              Spacer(Modifier.width(4.dp))
              Text("Speak")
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
              Text("Ask AI")
            }
            FilledTonalButton(
              onClick = {
                viewModel.saveClinicalNote(
                  title = "${doc.title} · Page ${reader.currentPage + 1}",
                  content = "Study notes from page ${reader.currentPage + 1}",
                  sourceExcerpt = pageText.take(600),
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
              Text("Med Note")
            }
          }
          OutlinedButton(
            onClick = {
              viewModel.setCalendarInput(pageText.take(500))
              showPageTextDialog = false
              onNavigate(AppDestination.CALENDAR)
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Default.Event, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Extract Calendar Event from Page")
          }
        }
      },
      confirmButton = { TextButton(onClick = { showPageTextDialog = false }) { Text("Close") } },
    )
  }
}

@Composable
private fun RenderedPageCard(
  doc: PdfDocumentEntity,
  pageIndex: Int,
  renderWidthPx: Int,
  nightMode: Boolean,
  state: SmartPdfMainState,
  viewModel: SmartPdfViewModel,
  modifier: Modifier,
  onRequestTextNote: (Float, Float, Boolean) -> Unit,
) {
  var bitmap by remember(doc.id, pageIndex, renderWidthPx, nightMode) { mutableStateOf<Bitmap?>(null) }

  LaunchedEffect(doc.id, pageIndex, renderWidthPx, nightMode) {
    bitmap = viewModel.renderPage(doc, pageIndex, renderWidthPx, nightMode)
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
