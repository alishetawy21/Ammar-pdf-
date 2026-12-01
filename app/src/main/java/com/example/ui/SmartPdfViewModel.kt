package com.example.ui

import android.app.Application
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.ExtractedCalendarDraft
import com.example.ai.SmartAiRepository
import com.example.ai.TtsPlaybackState
import com.example.ai.TtsPronunciationManager
import com.example.calendar.CalendarIntegrationHelper
import com.example.data.local.AnnotationType
import com.example.data.local.AppLanguage
import com.example.data.local.AppPreferencesRepository
import com.example.data.local.AppThemeMode
import com.example.data.local.BookmarkEntity
import com.example.data.local.ClinicalNoteEntity
import com.example.data.local.ExtractedEventEntity
import com.example.data.local.FitMode
import com.example.data.local.FolderEntity
import com.example.data.local.MedicalSpecialty
import com.example.data.local.NormalizedPoint
import com.example.data.local.NoteOriginType
import com.example.data.local.PageAnnotationEntity
import com.example.data.local.PdfDocumentEntity
import com.example.data.local.PenPreset
import com.example.data.local.ReaderTool
import com.example.data.local.ScrollOrientation
import com.example.data.local.ShapeType
import com.example.data.local.SmartPdfDatabase
import com.example.data.local.TranslationHistoryEntity
import com.example.floating.FloatingTextBus
import com.example.pdf.PdfAnnotationCodec
import com.example.pdf.PdfEngine
import com.example.pdf.PdfExporter
import java.io.File
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "SmartPdfViewModel"

private sealed interface UndoAction {
  data class Added(val annotation: PageAnnotationEntity) : UndoAction
  data class Deleted(val annotation: PageAnnotationEntity) : UndoAction
  data class Updated(val before: PageAnnotationEntity, val after: PageAnnotationEntity) :
    UndoAction
}

@OptIn(ExperimentalCoroutinesApi::class)
class SmartPdfViewModel(application: Application) : AndroidViewModel(application) {

  private val db = SmartPdfDatabase.getInstance(application)
  private val dao = db.smartPdfDao()
  private val prefsRepo = AppPreferencesRepository(application)
  val pdfEngine = PdfEngine(application)
  private val pdfExporter = PdfExporter(application, pdfEngine)
  private val aiRepo = SmartAiRepository()
  val ttsManager = TtsPronunciationManager(application)

  private val activeDocId = MutableStateFlow<String?>(null)
  private val readerState = MutableStateFlow(ReaderUiState())
  private val aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
  private val aiMessages = MutableStateFlow<List<Pair<Boolean, String>>>(emptyList())

  private val translationSourceText = MutableStateFlow("")
  private val translationOutputText = MutableStateFlow("")
  private val translationNote = MutableStateFlow("")
  private val translationSourceLang = MutableStateFlow("English")
  private val translationTargetLang = MutableStateFlow("Arabic")
  private val isTranslating = MutableStateFlow(false)

  private val pronunciationWord = MutableStateFlow("Cardiomyopathy")
  private val pronunciationGuidance = MutableStateFlow("")

  private val calendarInputText = MutableStateFlow("")
  private val calendarDraft = MutableStateFlow<ExtractedCalendarDraft?>(null)
  private val isExtractingEvent = MutableStateFlow(false)

  private val statusBanner = MutableStateFlow<String?>(null)
  private val settingsUnlockedForSession = MutableStateFlow(false)

  private val undoStack = mutableListOf<UndoAction>()
  private val redoStack = mutableListOf<UndoAction>()
  private var pageSyncJob: kotlinx.coroutines.Job? = null

  val ttsState: StateFlow<TtsPlaybackState> = ttsManager.state

  private val activeAnnotationsFlow =
    activeDocId.flatMapLatest { id ->
      if (id == null) flowOf(emptyList()) else dao.observeDocumentAnnotations(id)
    }

  private val activeBookmarksFlow =
    activeDocId.flatMapLatest { id ->
      if (id == null) flowOf(emptyList()) else dao.observeDocumentBookmarks(id)
    }

  private val coreDataFlow =
    combine(
      prefsRepo.preferencesFlow,
      dao.observeAllDocuments(),
      dao.observeMedicalDocuments(),
      dao.observeFolders(),
      dao.observeAllClinicalNotes(),
    ) { prefs, docs, medDocs, folders, notes ->
      CoreBundle(prefs, docs, medDocs, folders, notes)
    }

  private val docMetaFlow =
    combine(
      activeAnnotationsFlow,
      activeBookmarksFlow,
      dao.observeAllBookmarks(),
      dao.observeTranslationHistory(),
      dao.observeExtractedEvents(),
    ) { anns, docBookmarks, allBookmarks, translations, events ->
      DocMetaBundle(anns, docBookmarks, allBookmarks, translations, events)
    }

  private val transientUiFlow =
    combine(
      readerState,
      aiState,
      aiMessages,
      statusBanner,
      settingsUnlockedForSession,
    ) { reader, ai, msgs, banner, unlocked ->
      TransientBundle(reader, ai, msgs, banner, unlocked)
    }

  private val toolFlow =
    combine(
      translationSourceText,
      translationOutputText,
      translationNote,
      translationSourceLang,
      translationTargetLang,
      isTranslating,
      pronunciationWord,
      pronunciationGuidance,
      calendarInputText,
      calendarDraft,
      isExtractingEvent,
    ) { values ->
      ToolBundle(
        srcText = values[0] as String,
        outText = values[1] as String,
        note = values[2] as String,
        srcLang = values[3] as String,
        dstLang = values[4] as String,
        translating = values[5] as Boolean,
        pronWord = values[6] as String,
        pronGuide = values[7] as String,
        calInput = values[8] as String,
        calDraft = values[9] as ExtractedCalendarDraft?,
        calLoading = values[10] as Boolean,
      )
    }

  val uiState: StateFlow<SmartPdfMainState> =
    combine(coreDataFlow, docMetaFlow, transientUiFlow, toolFlow) { core, meta, trans, tools ->
        val activeDoc =
          core.docs.firstOrNull { it.id == activeDocId.value }
            ?: trans.reader.activeDocument?.takeIf { it.id == activeDocId.value }
        SmartPdfMainState(
          prefs = core.prefs,
          documents = core.docs,
          medicalDocuments = core.medDocs,
          folders = core.folders,
          activeAnnotations = meta.annotations,
          activeBookmarks = meta.docBookmarks,
          allBookmarks = meta.allBookmarks,
          clinicalNotes = core.notes,
          translationHistory = meta.translations,
          extractedEvents = meta.events,
          reader = trans.reader.copy(activeDocument = activeDoc),
          aiState = trans.aiState,
          aiMessages = trans.aiMessages,
          translationSourceText = tools.srcText,
          translationOutputText = tools.outText,
          translationNote = tools.note,
          translationSourceLang = tools.srcLang,
          translationTargetLang = tools.dstLang,
          isTranslating = tools.translating,
          pronunciationWord = tools.pronWord,
          pronunciationGuidance = tools.pronGuide,
          calendarInputText = tools.calInput,
          calendarDraft = tools.calDraft,
          isExtractingEvent = tools.calLoading,
          statusBanner = trans.banner,
          settingsUnlockedForSession = trans.settingsUnlocked,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SmartPdfMainState(),
      )

  init {
    viewModelScope.launch {
      FloatingTextBus.capturedText.collect { text ->
        if (text.isNotBlank()) {
          translationSourceText.value = text
          calendarInputText.value = text
        }
      }
    }
  }

  fun dismissBanner() {
    statusBanner.value = null
  }

  fun postBanner(message: String) {
    statusBanner.value = message
  }

  // --- PDF Library & Documents ---
  fun importPdf(
    uri: Uri,
    folderId: String? = null,
    specialty: MedicalSpecialty = MedicalSpecialty.NONE,
    isMedical: Boolean = false,
    onOpened: (() -> Unit)? = null,
  ) {
    viewModelScope.launch {
      val result = pdfEngine.importPdfFromUri(uri, folderId, specialty, isMedical)
      result
        .onSuccess { doc ->
          dao.upsertDocument(doc)
          openDocument(doc)
          statusBanner.value = "Imported \"${doc.title}\" (${doc.pageCount} pages)"
          onOpened?.invoke()
        }
        .onFailure { err ->
          statusBanner.value = "Import failed: ${err.localizedMessage ?: "Invalid PDF"}"
        }
    }
  }

  fun createBlankStudyNotebook(
    title: String,
    pageCount: Int,
    specialty: MedicalSpecialty,
    onOpened: (() -> Unit)? = null,
  ) {
    viewModelScope.launch {
      pdfEngine
        .createBlankStudyPdf(title, pageCount, specialty, isMedicalDocument = true)
        .onSuccess { doc ->
          dao.upsertDocument(doc)
          openDocument(doc)
          statusBanner.value = "Created study notebook \"${doc.title}\""
          onOpened?.invoke()
        }
        .onFailure { err ->
          statusBanner.value = "Failed to create notebook: ${err.localizedMessage}"
        }
    }
  }

  fun openDocument(doc: PdfDocumentEntity) {
    activeDocId.value = doc.id
    undoStack.clear()
    redoStack.clear()
    readerState.update {
      ReaderUiState(
        activeDocument = doc,
        currentPage = doc.lastOpenedPage.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0)),
        zoomScale = doc.zoomScale.coerceIn(0.6f, 4.0f),
        fitMode = runCatching { FitMode.valueOf(doc.fitMode) }.getOrDefault(FitMode.FIT_WIDTH),
        scrollOrientation =
          runCatching { ScrollOrientation.valueOf(doc.scrollOrientation) }
            .getOrDefault(ScrollOrientation.VERTICAL),
        canUndo = false,
        canRedo = false,
      )
    }
    viewModelScope.launch {
      dao.updateReadingPosition(
        docId = doc.id,
        page = doc.lastOpenedPage,
        zoom = doc.zoomScale,
        fitMode = doc.fitMode,
        orientation = doc.scrollOrientation,
      )
      val text = pdfEngine.extractPageText(doc.filePath, doc.lastOpenedPage.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0)))
      readerState.update { it.copy(extractedPageText = text) }
      refreshDockedPanelInsights(text, doc)
    }
  }

  fun renameDocument(doc: PdfDocumentEntity, newTitle: String) {
    val clean = newTitle.trim()
    if (clean.isEmpty()) return
    viewModelScope.launch { dao.updateDocument(doc.copy(title = clean)) }
  }

  fun updateDocumentOrganization(
    doc: PdfDocumentEntity,
    folderId: String?,
    specialty: MedicalSpecialty,
    isMedical: Boolean,
  ) {
    viewModelScope.launch {
      dao.updateDocument(
        doc.copy(
          folderId = folderId,
          specialty = specialty.name,
          isMedicalDocument = isMedical,
        )
      )
    }
  }

  fun toggleFavorite(doc: PdfDocumentEntity) {
    viewModelScope.launch { dao.updateDocument(doc.copy(isFavorite = !doc.isFavorite)) }
  }

  fun deleteDocument(doc: PdfDocumentEntity) {
    viewModelScope.launch {
      pdfEngine.clearCacheForDocument(doc.filePath)
      runCatching { File(doc.filePath).delete() }
      dao.deleteAllAnnotationsForDocument(doc.id)
      dao.deleteDocument(doc.id)
      if (activeDocId.value == doc.id) activeDocId.value = null
      statusBanner.value = "Removed \"${doc.title}\""
    }
  }

  fun createFolder(name: String, specialty: MedicalSpecialty) {
    val clean = name.trim()
    if (clean.isEmpty()) return
    viewModelScope.launch {
      dao.upsertFolder(FolderEntity(name = clean, specialty = specialty.name))
    }
  }

  fun deleteFolder(folderId: String) {
    viewModelScope.launch { dao.deleteFolder(folderId) }
  }

  // --- Reader Controls ---
  suspend fun renderPage(
    doc: PdfDocumentEntity,
    pageIndex: Int,
    widthPx: Int,
    nightMode: Boolean,
  ): Bitmap? = pdfEngine.renderPageBitmap(doc.filePath, pageIndex, widthPx, nightMode)

  fun setCurrentPage(pageIndex: Int) {
    val doc = uiState.value.reader.activeDocument ?: return
    val clamped = pageIndex.coerceIn(0, (doc.pageCount - 1).coerceAtLeast(0))
    if (clamped == readerState.value.currentPage && readerState.value.extractedPageText.isNotEmpty()) {
      return
    }
    readerState.update { it.copy(currentPage = clamped, selectedAnnotationIds = emptySet()) }
    pageSyncJob?.cancel()
    pageSyncJob =
      viewModelScope.launch {
        kotlinx.coroutines.delay(140L)
        val r = readerState.value
        dao.updateReadingPosition(
          docId = doc.id,
          page = clamped,
          zoom = r.zoomScale,
          fitMode = r.fitMode.name,
          orientation = r.scrollOrientation.name,
        )
        val text = pdfEngine.extractPageText(doc.filePath, clamped)
        readerState.update { it.copy(extractedPageText = text) }
        refreshDockedPanelInsights(text, doc)
      }
  }

  fun setZoomScale(scale: Float) {
    val clamped = scale.coerceIn(0.6f, 4.0f)
    readerState.update { it.copy(zoomScale = clamped, fitMode = FitMode.CUSTOM) }
    persistReadingPosition()
  }

  fun setFitMode(mode: FitMode) {
    val resetZoom = if (mode == FitMode.CUSTOM) readerState.value.zoomScale else 1.0f
    readerState.update { it.copy(fitMode = mode, zoomScale = resetZoom) }
    persistReadingPosition()
  }

  fun setScrollOrientation(orientation: ScrollOrientation) {
    readerState.update { it.copy(scrollOrientation = orientation) }
    persistReadingPosition()
  }

  fun toggleFullScreen() {
    readerState.update { it.copy(isFullScreen = !it.isFullScreen) }
  }

  fun toggleNightReadingInvert() {
    readerState.update { it.copy(nightReadingInvert = !it.nightReadingInvert) }
  }

  fun toggleThumbnails() {
    readerState.update { it.copy(showThumbnails = !it.showThumbnails) }
  }

  fun toggleScrollLockForWriting() {
    readerState.update { it.copy(scrollLockedForWriting = !it.scrollLockedForWriting) }
  }

  private fun persistReadingPosition() {
    val doc = uiState.value.reader.activeDocument ?: return
    val r = readerState.value
    viewModelScope.launch {
      dao.updateReadingPosition(
        docId = doc.id,
        page = r.currentPage,
        zoom = r.zoomScale,
        fitMode = r.fitMode.name,
        orientation = r.scrollOrientation.name,
      )
    }
  }

  fun refreshCurrentPageText() {
    val doc = uiState.value.reader.activeDocument ?: return
    val page = readerState.value.currentPage
    viewModelScope.launch {
      val text = pdfEngine.extractPageText(doc.filePath, page)
      readerState.update { it.copy(extractedPageText = text) }
      refreshDockedPanelInsights(text, doc)
    }
  }

  private suspend fun refreshDockedPanelInsights(
    extractedText: String,
    doc: PdfDocumentEntity,
  ) {
    val clean = extractedText.trim()
    if (clean.isEmpty()) {
      readerState.update {
        it.copy(
          aiPanelExplanation =
            "Open a text-selectable page or tap Extract Text to summarize, explain, and translate this page.",
          aiPanelIsExplaining = false,
        )
      }
      return
    }
    val specialty =
      runCatching { MedicalSpecialty.valueOf(doc.specialty) }
        .getOrDefault(MedicalSpecialty.INTERNAL_MEDICINE)
    val offlineSummary = aiRepo.buildOfflineStudyAids(clean, specialty).summaryText
    readerState.update {
      it.copy(aiPanelExplanation = offlineSummary, aiPanelIsExplaining = false)
    }
    if (translationSourceText.value.isBlank()) {
      prepareTranslateAndListen(clean.take(500), autoTranslate = true, speakResult = false)
    }
  }

  fun explainCurrentPageInPanel() {
    val doc = uiState.value.reader.activeDocument ?: return
    val text = readerState.value.extractedPageText.trim()
    if (text.isEmpty()) {
      refreshCurrentPageText()
      return
    }
    val allowCloud = uiState.value.prefs.allowCloudAiForMedicalDocs
    val specialty =
      runCatching { MedicalSpecialty.valueOf(doc.specialty) }
        .getOrDefault(MedicalSpecialty.INTERNAL_MEDICINE)
    if (!allowCloud) {
      val offlineSummary = aiRepo.buildOfflineStudyAids(text, specialty).summaryText
      readerState.update {
        it.copy(
          aiPanelExplanation = "$offlineSummary\n\n(Enable Cloud AI Consent in Settings for deeper Gemini explanations.)",
          aiPanelIsExplaining = false,
        )
      }
      return
    }
    readerState.update { it.copy(aiPanelIsExplaining = true) }
    viewModelScope.launch {
      try {
        var latest = ""
        aiRepo
          .streamReadingAssistant(
            userPrompt = "Give a crisp 2-3 sentence study explanation of the key concepts on this page.",
            documentContext = text,
            isMedicalContext = doc.isMedicalDocument,
          )
          .collect { partial ->
            latest = partial
            readerState.update { it.copy(aiPanelExplanation = partial, aiPanelIsExplaining = true) }
          }
        readerState.update {
          it.copy(
            aiPanelExplanation = latest.ifBlank { aiRepo.buildOfflineStudyAids(text, specialty).summaryText },
            aiPanelIsExplaining = false,
          )
        }
      } catch (_: Exception) {
        val fallback = aiRepo.buildOfflineStudyAids(text, specialty).summaryText
        readerState.update { it.copy(aiPanelExplanation = fallback, aiPanelIsExplaining = false) }
      }
    }
  }

  fun searchInActivePdf(query: String) {
    val doc = uiState.value.reader.activeDocument ?: return
    readerState.update { it.copy(searchQuery = query, isSearching = true) }
    viewModelScope.launch {
      val matches = pdfEngine.searchDocument(doc.filePath, query)
      readerState.update { it.copy(searchMatches = matches, isSearching = false) }
    }
  }

  fun toggleBookmarkForCurrentPage(label: String = "") {
    val doc = uiState.value.reader.activeDocument ?: return
    val page = readerState.value.currentPage
    val existing = uiState.value.activeBookmarks.firstOrNull { it.pageIndex == page }
    viewModelScope.launch {
      if (existing != null) {
        dao.deleteBookmark(existing.id)
        statusBanner.value = "Bookmark removed (page ${page + 1})"
      } else {
        dao.upsertBookmark(
          BookmarkEntity(
            documentId = doc.id,
            pageIndex = page,
            label = label.ifBlank { "${doc.title} · Page ${page + 1}" },
            specialty = doc.specialty,
            isMedicalImportant = doc.isMedicalDocument,
          )
        )
        statusBanner.value = "Bookmarked page ${page + 1}"
      }
    }
  }

  // --- Stylus & Annotations ---
  fun selectTool(tool: ReaderTool) {
    readerState.update { it.copy(activeTool = tool, selectedAnnotationIds = emptySet()) }
  }

  fun selectShapeType(shape: ShapeType) {
    readerState.update { it.copy(activeShapeType = shape, activeTool = ReaderTool.SHAPE) }
  }

  fun updateIndependentPenPreset(slotIndex: Int, preset: PenPreset) {
    viewModelScope.launch { prefsRepo.updatePenPreset(slotIndex, preset) }
  }

  fun updateHighlighter(colorArgb: Long, thicknessDp: Float, opacity: Float) {
    viewModelScope.launch { prefsRepo.updateHighlighter(colorArgb, thicknessDp, opacity) }
  }

  fun setStylusOnlyPalmRejection(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setStylusOnlyPalmRejection(enabled) }
  }

  fun addStrokeAnnotation(
    pageIndex: Int,
    points: List<NormalizedPoint>,
    tool: ReaderTool,
  ) {
    val doc = uiState.value.reader.activeDocument ?: return
    if (points.size < 2) return
    val prefs = uiState.value.prefs

    val ann =
      when (tool) {
        ReaderTool.PEN_1,
        ReaderTool.PEN_2,
        ReaderTool.PEN_3,
        ReaderTool.PEN_4 -> {
          val slotIdx =
            when (tool) {
              ReaderTool.PEN_1 -> 0
              ReaderTool.PEN_2 -> 1
              ReaderTool.PEN_3 -> 2
              else -> 3
            }
          val preset = prefs.penPresets[slotIdx]
          PageAnnotationEntity(
            documentId = doc.id,
            pageIndex = pageIndex,
            type = AnnotationType.INK.name,
            penSlotIndex = slotIdx,
            colorArgb = preset.colorArgb,
            strokeWidth = preset.thicknessDp,
            opacity = preset.opacity,
            penStyle = preset.penStyle.name,
            pointsJson = PdfAnnotationCodec.encodePoints(points),
          )
        }
        ReaderTool.HIGHLIGHTER ->
          PageAnnotationEntity(
            documentId = doc.id,
            pageIndex = pageIndex,
            type = AnnotationType.HIGHLIGHTER.name,
            colorArgb = prefs.highlighterColorArgb,
            strokeWidth = prefs.highlighterThicknessDp,
            opacity = prefs.highlighterOpacity,
            pointsJson = PdfAnnotationCodec.encodePoints(points),
          )
        ReaderTool.UNDERLINE -> {
          val p0 = points.first()
          val p1 = points.last()
          val flat = listOf(NormalizedPoint(p0.x, p0.y), NormalizedPoint(p1.x, p0.y))
          PageAnnotationEntity(
            documentId = doc.id,
            pageIndex = pageIndex,
            type = AnnotationType.UNDERLINE.name,
            colorArgb = 0xFF0284C7,
            strokeWidth = 3.0f,
            opacity = 1.0f,
            pointsJson = PdfAnnotationCodec.encodePoints(flat),
          )
        }
        ReaderTool.STRIKETHROUGH -> {
          val p0 = points.first()
          val p1 = points.last()
          val flat = listOf(NormalizedPoint(p0.x, p0.y), NormalizedPoint(p1.x, p0.y))
          PageAnnotationEntity(
            documentId = doc.id,
            pageIndex = pageIndex,
            type = AnnotationType.STRIKETHROUGH.name,
            colorArgb = 0xFFDC2626,
            strokeWidth = 3.0f,
            opacity = 0.95f,
            pointsJson = PdfAnnotationCodec.encodePoints(flat),
          )
        }
        else -> return
      }

    saveNewAnnotationWithUndo(ann)
  }

  fun addShapeAnnotation(
    pageIndex: Int,
    start: NormalizedPoint,
    end: NormalizedPoint,
    shapeType: ShapeType,
  ) {
    val doc = uiState.value.reader.activeDocument ?: return
    val preset = activeOrFirstPenPreset()
    val ann =
      PageAnnotationEntity(
        documentId = doc.id,
        pageIndex = pageIndex,
        type = AnnotationType.SHAPE.name,
        colorArgb = preset.colorArgb,
        strokeWidth = preset.thicknessDp,
        opacity = preset.opacity,
        shapeType = shapeType.name,
        xNorm = start.x,
        yNorm = start.y,
        widthNorm = end.x - start.x,
        heightNorm = end.y - start.y,
      )
    saveNewAnnotationWithUndo(ann)
  }

  private fun activeOrFirstPenPreset(): PenPreset {
    val presets = uiState.value.prefs.penPresets
    val idx =
      when (readerState.value.activeTool) {
        ReaderTool.PEN_1 -> 0
        ReaderTool.PEN_2 -> 1
        ReaderTool.PEN_3 -> 2
        ReaderTool.PEN_4 -> 3
        else -> 0
      }
    return presets.getOrElse(idx) { presets.first() }
  }

  fun addTextOrStickyAnnotation(
    pageIndex: Int,
    xNorm: Float,
    yNorm: Float,
    text: String,
    isSticky: Boolean,
  ) {
    val doc = uiState.value.reader.activeDocument ?: return
    if (text.isBlank()) return
    val ann =
      PageAnnotationEntity(
        documentId = doc.id,
        pageIndex = pageIndex,
        type =
          if (isSticky) AnnotationType.STICKY_NOTE.name else AnnotationType.TEXT_COMMENT.name,
        colorArgb = if (isSticky) 0xFFF59E0B else 0xFF0F2942,
        strokeWidth = 2f,
        opacity = 1.0f,
        textContent = text.trim(),
        xNorm = xNorm.coerceIn(0.02f, 0.92f),
        yNorm = yNorm.coerceIn(0.02f, 0.92f),
      )
    saveNewAnnotationWithUndo(ann)
  }

  fun eraseAt(pageIndex: Int, touchPoint: NormalizedPoint) {
    val candidates = uiState.value.activeAnnotations.filter { it.pageIndex == pageIndex }
    val hit =
      candidates.firstOrNull { ann ->
        val pts = PdfAnnotationCodec.decodePoints(ann.pointsJson)
        if (pts.isNotEmpty()) {
          pts.any { p ->
            val dx = p.x - touchPoint.x
            val dy = p.y - touchPoint.y
            (dx * dx + dy * dy) < 0.0022f
          }
        } else {
          val cx = ann.xNorm + ann.widthNorm / 2f
          val cy = ann.yNorm + ann.heightNorm / 2f
          val dx = cx - touchPoint.x
          val dy = cy - touchPoint.y
          (dx * dx + dy * dy) < 0.004f
        }
      } ?: return

    viewModelScope.launch {
      dao.deleteAnnotation(hit.id)
      undoStack += UndoAction.Deleted(hit)
      redoStack.clear()
      syncUndoRedoFlags()
    }
  }

  fun selectByLasso(pageIndex: Int, lassoPoints: List<NormalizedPoint>) {
    if (lassoPoints.size < 3) return
    val minX = lassoPoints.minOf { it.x }
    val maxX = lassoPoints.maxOf { it.x }
    val minY = lassoPoints.minOf { it.y }
    val maxY = lassoPoints.maxOf { it.y }

    val selectedIds =
      uiState.value.activeAnnotations
        .filter { it.pageIndex == pageIndex }
        .filter { ann ->
          val pts = PdfAnnotationCodec.decodePoints(ann.pointsJson)
          if (pts.isNotEmpty()) {
            pts.any { it.x in minX..maxX && it.y in minY..maxY }
          } else {
            ann.xNorm in minX..maxX && ann.yNorm in minY..maxY
          }
        }
        .map { it.id }
        .toSet()

    readerState.update { it.copy(selectedAnnotationIds = selectedIds) }
  }

  fun moveSelectedAnnotations(dxNorm: Float, dyNorm: Float) {
    val selectedIds = readerState.value.selectedAnnotationIds
    if (selectedIds.isEmpty()) return
    val targets = uiState.value.activeAnnotations.filter { it.id in selectedIds }
    viewModelScope.launch {
      targets.forEach { before ->
        val movedPts =
          PdfAnnotationCodec.decodePoints(before.pointsJson).map { pt ->
            pt.copy(
              x = (pt.x + dxNorm).coerceIn(0f, 1f),
              y = (pt.y + dyNorm).coerceIn(0f, 1f),
            )
          }
        val after =
          before.copy(
            pointsJson =
              if (movedPts.isEmpty()) before.pointsJson
              else PdfAnnotationCodec.encodePoints(movedPts),
            xNorm = (before.xNorm + dxNorm).coerceIn(0f, 1f),
            yNorm = (before.yNorm + dyNorm).coerceIn(0f, 1f),
            updatedAt = System.currentTimeMillis(),
          )
        dao.upsertAnnotation(after)
        undoStack += UndoAction.Updated(before, after)
      }
      redoStack.clear()
      syncUndoRedoFlags()
    }
  }

  fun deleteSelectedAnnotations() {
    val selectedIds = readerState.value.selectedAnnotationIds
    if (selectedIds.isEmpty()) return
    val targets = uiState.value.activeAnnotations.filter { it.id in selectedIds }
    viewModelScope.launch {
      targets.forEach { ann ->
        dao.deleteAnnotation(ann.id)
        undoStack += UndoAction.Deleted(ann)
      }
      redoStack.clear()
      readerState.update { it.copy(selectedAnnotationIds = emptySet()) }
      syncUndoRedoFlags()
    }
  }

  fun undo() {
    val action = undoStack.removeLastOrNull() ?: return
    viewModelScope.launch {
      when (action) {
        is UndoAction.Added -> dao.deleteAnnotation(action.annotation.id)
        is UndoAction.Deleted -> dao.upsertAnnotation(action.annotation)
        is UndoAction.Updated -> dao.upsertAnnotation(action.before)
      }
      redoStack += action
      syncUndoRedoFlags()
    }
  }

  fun redo() {
    val action = redoStack.removeLastOrNull() ?: return
    viewModelScope.launch {
      when (action) {
        is UndoAction.Added -> dao.upsertAnnotation(action.annotation)
        is UndoAction.Deleted -> dao.deleteAnnotation(action.annotation.id)
        is UndoAction.Updated -> dao.upsertAnnotation(action.after)
      }
      undoStack += action
      syncUndoRedoFlags()
    }
  }

  private fun saveNewAnnotationWithUndo(ann: PageAnnotationEntity) {
    viewModelScope.launch {
      dao.upsertAnnotation(ann)
      undoStack += UndoAction.Added(ann)
      redoStack.clear()
      syncUndoRedoFlags()
    }
  }

  private fun syncUndoRedoFlags() {
    readerState.update {
      it.copy(canUndo = undoStack.isNotEmpty(), canRedo = redoStack.isNotEmpty())
    }
  }

  fun exportAnnotatedPdfToUri(destinationUri: Uri) {
    val doc = uiState.value.reader.activeDocument ?: return
    viewModelScope.launch {
      val anns = dao.getAllAnnotationsForDocument(doc.id)
      pdfExporter
        .exportAnnotatedPdfToUri(doc.filePath, anns, destinationUri)
        .onSuccess { statusBanner.value = "Exported annotated PDF safely (original preserved)." }
        .onFailure { statusBanner.value = "Export failed: ${it.localizedMessage}" }
    }
  }

  fun exportAnnotatedPdfForShare(onReady: (File) -> Unit) {
    val doc = uiState.value.reader.activeDocument ?: return
    viewModelScope.launch {
      val anns = dao.getAllAnnotationsForDocument(doc.id)
      pdfExporter
        .exportAnnotatedPdfToLocalFile(doc.filePath, doc.title, anns)
        .onSuccess(onReady)
        .onFailure { statusBanner.value = "Export failed: ${it.localizedMessage}" }
    }
  }

  fun exportEditableAnnotationsJson(destinationUri: Uri) {
    val doc = uiState.value.reader.activeDocument ?: return
    viewModelScope.launch {
      val anns = dao.getAllAnnotationsForDocument(doc.id)
      val json = PdfAnnotationCodec.encodeBundle(doc.id, doc.title, anns)
      runCatching {
          getApplication<Application>().contentResolver.openOutputStream(destinationUri)?.use { out ->
            out.write(json.toByteArray())
          } ?: error("Cannot write annotation bundle.")
        }
        .onSuccess { statusBanner.value = "Saved editable annotation backup (.json)." }
        .onFailure { statusBanner.value = "Backup failed: ${it.localizedMessage}" }
    }
  }

  // --- Medical Study Mode ---
  fun saveClinicalNote(
    id: String? = null,
    title: String,
    content: String,
    sourceExcerpt: String,
    originType: NoteOriginType,
    specialty: MedicalSpecialty,
    tags: String,
    documentId: String? = uiState.value.reader.activeDocument?.id,
    pageIndex: Int? =
      if (uiState.value.reader.activeDocument != null) readerState.value.currentPage else null,
  ) {
    if (title.isBlank() && content.isBlank()) return
    val now = System.currentTimeMillis()
    viewModelScope.launch {
      dao.upsertClinicalNote(
        ClinicalNoteEntity(
          id = id ?: UUID.randomUUID().toString(),
          documentId = documentId,
          pageIndex = pageIndex,
          title = title.trim().ifBlank { "Clinical Study Note" },
          content = content.trim(),
          sourceExcerpt = sourceExcerpt.trim(),
          originType = originType.name,
          specialty = specialty.name,
          tags = tags.trim(),
          createdAt = now,
          updatedAt = now,
        )
      )
      statusBanner.value = "Clinical note saved."
    }
  }

  fun deleteClinicalNote(noteId: String) {
    viewModelScope.launch { dao.deleteClinicalNote(noteId) }
  }

  fun exportAllClinicalNotes(onReady: (File) -> Unit) {
    viewModelScope.launch {
      val notes = uiState.value.clinicalNotes
      val markdown = buildString {
        appendLine("# Smart PDF AI — Medical Study Notes Export")
        appendLine()
        notes.forEach { note ->
          val spec =
            runCatching { MedicalSpecialty.valueOf(note.specialty).displayNameEn }
              .getOrDefault(note.specialty)
          val origin =
            runCatching { NoteOriginType.valueOf(note.originType).labelEn }
              .getOrDefault(note.originType)
          appendLine("## ${note.title}")
          appendLine("- **Specialty:** $spec")
          appendLine("- **Source Classification:** $origin")
          if (note.tags.isNotBlank()) appendLine("- **Tags:** ${note.tags}")
          if (note.sourceExcerpt.isNotBlank()) {
            appendLine()
            appendLine("> Extracted Source: ${note.sourceExcerpt}")
          }
          appendLine()
          appendLine(note.content)
          appendLine()
          appendLine("---")
          appendLine()
        }
      }
      pdfExporter
        .exportNotesToLocalFile("clinical_study_notes", markdown)
        .onSuccess(onReady)
        .onFailure { statusBanner.value = "Notes export failed: ${it.localizedMessage}" }
    }
  }

  // --- AI Assistant ---
  fun setCloudAiConsent(allowed: Boolean) {
    viewModelScope.launch { prefsRepo.setAllowCloudAiForMedicalDocs(allowed) }
  }

  fun askAiAssistant(prompt: String, includeActivePdfContext: Boolean) {
    val trimmed = prompt.trim()
    if (trimmed.isEmpty()) return

    val activeDoc = uiState.value.reader.activeDocument
    val isMedical = activeDoc?.isMedicalDocument == true
    val allowCloud = uiState.value.prefs.allowCloudAiForMedicalDocs

    if (isMedical && !allowCloud && includeActivePdfContext) {
      aiState.value =
        AiUiState.Error(
          "Medical document privacy lock is active. Enable 'Cloud AI Consent' in the banner above or Settings before sending medical PDF excerpts to Gemini."
        )
      return
    }
    if (!allowCloud && includeActivePdfContext) {
      aiState.value =
        AiUiState.Error(
          "Enable Cloud AI Consent above to send PDF excerpts to Gemini AI."
        )
      return
    }

    val contextText = if (includeActivePdfContext) readerState.value.extractedPageText else ""
    aiMessages.update { it + (true to trimmed) }
    aiState.value = AiUiState.Loading

    viewModelScope.launch {
      try {
        var finalText = ""
        aiRepo.streamReadingAssistant(trimmed, contextText, isMedical).collect { partial ->
          finalText = partial
          aiState.value = AiUiState.Streaming(partial)
        }
        aiState.value = AiUiState.Success(finalText)
        aiMessages.update { it + (false to finalText) }
      } catch (e: TimeoutCancellationException) {
        Log.e(TAG, "AI request timed out", e)
        aiState.value = AiUiState.Error("Request timed out after 60 seconds. Please retry.")
      } catch (e: CancellationException) {
        throw e
      } catch (e: Exception) {
        Log.e(TAG, "AI assistant failed", e)
        aiState.value =
          AiUiState.Error(e.localizedMessage ?: "AI Assistant failed to reach Gemini.")
      }
    }
  }

  fun clearAiChat() {
    aiMessages.value = emptyList()
    aiState.value = AiUiState.Idle
  }

  // --- Translation (LinguaFloat) ---
  fun setTranslationInputs(sourceText: String, sourceLang: String, targetLang: String) {
    translationSourceText.value = sourceText
    translationSourceLang.value = sourceLang
    translationTargetLang.value = targetLang
  }

  fun swapTranslationLanguages() {
    val oldSrc = translationSourceLang.value
    val oldDst = translationTargetLang.value
    val oldOut = translationOutputText.value
    translationSourceLang.value = oldDst
    translationTargetLang.value = oldSrc
    if (oldOut.isNotBlank()) {
      translationSourceText.value = oldOut
      translationOutputText.value = ""
    }
  }

  fun translateNow() {
    val src = translationSourceText.value.trim()
    if (src.isEmpty()) return
    val srcLang = translationSourceLang.value
    val dstLang = translationTargetLang.value
    val allowCloud = uiState.value.prefs.allowCloudAiForMedicalDocs

    isTranslating.value = true
    viewModelScope.launch {
      val result = aiRepo.translateText(src, srcLang, dstLang, allowCloud)
      translationOutputText.value = result.translatedText
      translationNote.value = result.note
      isTranslating.value = false
      dao.insertTranslation(
        TranslationHistoryEntity(
          sourceText = src,
          translatedText = result.translatedText,
          sourceLang = srcLang,
          targetLang = dstLang,
          usedCloudAi = result.usedCloudAi,
        )
      )
    }
  }

  fun prepareTranslateAndListen(
    rawText: String,
    autoTranslate: Boolean = true,
    speakResult: Boolean = false,
  ) {
    val clean = rawText.trim()
    if (clean.isEmpty()) return
    val containsArabic = clean.any { it in '\u0600'..'\u06FF' }
    val srcLang = if (containsArabic) "Arabic" else "English"
    val dstLang = if (containsArabic) "English" else "Arabic"
    translationSourceText.value = clean
    translationSourceLang.value = srcLang
    translationTargetLang.value = dstLang
    translationOutputText.value = ""
    translationNote.value = ""
    if (!autoTranslate) {
      if (speakResult) {
        ttsManager.speakText(clean, if (containsArabic) "ar" else "en-GB")
      }
      return
    }
    val allowCloud = uiState.value.prefs.allowCloudAiForMedicalDocs
    isTranslating.value = true
    viewModelScope.launch {
      val result = aiRepo.translateText(clean, srcLang, dstLang, allowCloud)
      translationOutputText.value = result.translatedText
      translationNote.value = result.note
      isTranslating.value = false
      dao.insertTranslation(
        TranslationHistoryEntity(
          sourceText = clean,
          translatedText = result.translatedText,
          sourceLang = srcLang,
          targetLang = dstLang,
          usedCloudAi = result.usedCloudAi,
        )
      )
      if (speakResult && result.translatedText.isNotBlank()) {
        val targetLocale = if (dstLang == "Arabic") "ar" else "en-GB"
        ttsManager.speakText(result.translatedText, targetLocale)
      }
    }
  }

  fun translateAndListenNow() {
    val src = translationSourceText.value.trim()
    if (src.isEmpty()) return
    val srcLang = translationSourceLang.value
    val dstLang = translationTargetLang.value
    val allowCloud = uiState.value.prefs.allowCloudAiForMedicalDocs

    isTranslating.value = true
    viewModelScope.launch {
      val result = aiRepo.translateText(src, srcLang, dstLang, allowCloud)
      translationOutputText.value = result.translatedText
      translationNote.value = result.note
      isTranslating.value = false
      dao.insertTranslation(
        TranslationHistoryEntity(
          sourceText = src,
          translatedText = result.translatedText,
          sourceLang = srcLang,
          targetLang = dstLang,
          usedCloudAi = result.usedCloudAi,
        )
      )
      if (result.translatedText.isNotBlank()) {
        val locale = if (dstLang == "Arabic") "ar" else "en-GB"
        ttsManager.speakText(result.translatedText, locale)
      }
    }
  }

  fun clearTranslationHistory() {
    viewModelScope.launch { dao.clearTranslationHistory() }
  }

  // --- TTS & Pronunciation ---
  fun updateTtsVoiceAndSpeed(localeTag: String, rate: Float) {
    ttsManager.setVoiceAndSpeed(localeTag, rate)
    viewModelScope.launch { prefsRepo.setTtsSettings(localeTag, rate) }
  }

  fun speakText(text: String, localeOverride: String? = null) {
    ttsManager.speakText(text, localeOverride)
  }

  fun readActivePdfPageAloud() {
    val text = readerState.value.extractedPageText
    if (text.isBlank()) {
      statusBanner.value = "No selectable text found on this PDF page."
    } else {
      ttsManager.speakText(text)
    }
  }

  fun readCompleteActivePdfAloud() {
    val doc = uiState.value.reader.activeDocument ?: return
    viewModelScope.launch {
      val fullText = pdfEngine.extractFullText(doc.filePath, maxPages = 25)
      if (fullText.isBlank()) {
        statusBanner.value = "No extractable text found in \"${doc.title}\"."
      } else {
        ttsManager.speakText(fullText)
      }
    }
  }

  fun setPronunciationWord(word: String) {
    pronunciationWord.value = word
  }

  fun practicePronunciation(word: String, useBritishEnglish: Boolean) {
    pronunciationWord.value = word
    ttsManager.speakWord(word, useBritishEnglish)
    viewModelScope.launch {
      val accent = if (useBritishEnglish) "British English (RP / en-GB)" else "Arabic / Standard"
      val guide =
        aiRepo.getPronunciationGuidance(
          word = word,
          accentLabel = accent,
          allowCloudAi = uiState.value.prefs.allowCloudAiForMedicalDocs,
        )
      pronunciationGuidance.value = guide
    }
  }

  // --- Calendar Smart Assistant ---
  fun setCalendarInput(text: String) {
    calendarInputText.value = text
  }

  fun extractCalendarEventFromText() {
    val raw = calendarInputText.value.trim()
    if (raw.isEmpty()) return
    isExtractingEvent.value = true
    viewModelScope.launch {
      val draft =
        aiRepo.extractCalendarEvent(
          rawText = raw,
          allowCloudAi = uiState.value.prefs.allowCloudAiForMedicalDocs,
        )
      calendarDraft.value = draft
      isExtractingEvent.value = false
    }
  }

  fun updateCalendarDraft(updated: ExtractedCalendarDraft) {
    calendarDraft.value = updated
  }

  fun dismissCalendarDraft() {
    calendarDraft.value = null
  }

  fun saveConfirmedCalendarEvent(directInsertWithPermission: Boolean, onIntentReady: (Intent) -> Unit) {
    val draft = calendarDraft.value ?: return
    viewModelScope.launch {
      var savedToSystem = false
      if (directInsertWithPermission) {
        CalendarIntegrationHelper.insertDirectlyIntoCalendar(getApplication(), draft)
          .onSuccess {
            savedToSystem = true
            statusBanner.value = "Event added to Android Calendar."
          }
          .onFailure {
            onIntentReady(CalendarIntegrationHelper.buildInsertIntent(draft))
          }
      } else {
        onIntentReady(CalendarIntegrationHelper.buildInsertIntent(draft))
      }

      dao.upsertExtractedEvent(
        ExtractedEventEntity(
          title = draft.title,
          dateIso = draft.dateIso,
          startTime = draft.startTime,
          endTime = draft.endTime,
          location = draft.location,
          description = draft.description,
          reminderMinutes = draft.reminderMinutes,
          isAmbiguous = draft.isAmbiguous,
          clarificationPrompt = draft.clarificationPrompt,
          isSavedToCalendar = savedToSystem,
        )
      )
      calendarDraft.value = null
    }
  }

  fun deleteSavedExtractedEvent(id: String) {
    viewModelScope.launch { dao.deleteExtractedEvent(id) }
  }

  // --- Settings & Owner Access Control ---
  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch { prefsRepo.setThemeMode(mode) }
  }

  fun setAppLanguage(language: AppLanguage) {
    viewModelScope.launch { prefsRepo.setLanguage(language) }
  }

  fun setupOrChangeOwnerPin(newPin: String, onRecoveryGenerated: (String?) -> Unit) {
    if (newPin.length < 4) {
      statusBanner.value = "PIN must be at least 4 digits."
      return
    }
    viewModelScope.launch {
      val recovery = prefsRepo.setOwnerPin(newPin, regenerateRecoveryCode = true)
      settingsUnlockedForSession.value = true
      statusBanner.value = "Owner PIN updated securely."
      onRecoveryGenerated(recovery)
    }
  }

  fun unlockWithPasscode(candidate: String, onResult: (Boolean, String?) -> Unit) {
    viewModelScope.launch {
      val (ok, user) = prefsRepo.verifyAnyAuthorizedPasscode(candidate)
      if (ok) {
        prefsRepo.setAppLocked(false)
        if (user == "Owner") {
          settingsUnlockedForSession.value = true
        }
      }
      onResult(ok, user)
    }
  }

  fun unlockOwnerSettings(pin: String, onResult: (Boolean) -> Unit) {
    viewModelScope.launch {
      val ok = prefsRepo.verifyOwnerPin(pin)
      if (ok) settingsUnlockedForSession.value = true
      onResult(ok)
    }
  }

  fun lockAppNow() {
    if (!uiState.value.prefs.hasOwnerPin) {
      statusBanner.value = "Set an Owner PIN first before locking the app."
      return
    }
    settingsUnlockedForSession.value = false
    viewModelScope.launch { prefsRepo.setAppLocked(true) }
  }

  fun recoverPinWithCode(recoveryCode: String, newPin: String, onResult: (Boolean) -> Unit) {
    viewModelScope.launch {
      val ok = prefsRepo.recoverAndResetOwnerPin(recoveryCode, newPin)
      if (ok) {
        settingsUnlockedForSession.value = true
        statusBanner.value = "Owner PIN reset via Recovery Code."
      }
      onResult(ok)
    }
  }

  fun removeOwnerPin(currentPin: String, onResult: (Boolean) -> Unit) {
    viewModelScope.launch {
      val ok = prefsRepo.clearOwnerPin(currentPin)
      if (ok) settingsUnlockedForSession.value = false
      onResult(ok)
    }
  }

  fun addAuthorizedUser(name: String, passcode: String, canAnnotate: Boolean) {
    if (name.isBlank() || passcode.length < 4) {
      statusBanner.value = "Provide a name and 4+ digit passcode."
      return
    }
    viewModelScope.launch {
      prefsRepo.addAuthorizedUser(name, passcode, canAnnotate)
      statusBanner.value = "Authorized user \"$name\" added."
    }
  }

  fun removeAuthorizedUser(userId: String) {
    viewModelScope.launch { prefsRepo.removeAuthorizedUser(userId) }
  }

  fun setLockSettingsWithPin(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setLockSettingsWithPin(enabled) }
  }

  override fun onCleared() {
    ttsManager.shutdown()
    super.onCleared()
  }

  private data class CoreBundle(
    val prefs: com.example.data.local.AppPreferencesState,
    val docs: List<PdfDocumentEntity>,
    val medDocs: List<PdfDocumentEntity>,
    val folders: List<FolderEntity>,
    val notes: List<ClinicalNoteEntity>,
  )

  private data class DocMetaBundle(
    val annotations: List<PageAnnotationEntity>,
    val docBookmarks: List<BookmarkEntity>,
    val allBookmarks: List<BookmarkEntity>,
    val translations: List<TranslationHistoryEntity>,
    val events: List<ExtractedEventEntity>,
  )

  private data class TransientBundle(
    val reader: ReaderUiState,
    val aiState: AiUiState,
    val aiMessages: List<Pair<Boolean, String>>,
    val banner: String?,
    val settingsUnlocked: Boolean,
  )

  private data class ToolBundle(
    val srcText: String,
    val outText: String,
    val note: String,
    val srcLang: String,
    val dstLang: String,
    val translating: Boolean,
    val pronWord: String,
    val pronGuide: String,
    val calInput: String,
    val calDraft: ExtractedCalendarDraft?,
    val calLoading: Boolean,
  )
}
