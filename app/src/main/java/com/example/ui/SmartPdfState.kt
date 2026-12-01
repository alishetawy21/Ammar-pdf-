package com.example.ui

import com.example.ai.ExtractedCalendarDraft
import com.example.data.local.AppPreferencesState
import com.example.data.local.BookmarkEntity
import com.example.data.local.ClinicalNoteEntity
import com.example.data.local.ExtractedEventEntity
import com.example.data.local.FitMode
import com.example.data.local.FolderEntity
import com.example.data.local.MedicalFlashcard
import com.example.data.local.MedicalSpecialty
import com.example.data.local.PageAnnotationEntity
import com.example.data.local.PdfDocumentEntity
import com.example.data.local.ReaderTool
import com.example.data.local.ScrollOrientation
import com.example.data.local.ShapeType
import com.example.data.local.TranslationHistoryEntity
import com.example.pdf.PdfSearchMatch

enum class AppDestination(
  val route: String,
  val labelEn: String,
  val labelAr: String,
) {
  HOME("home", "Home", "الرئيسية"),
  LIBRARY("library", "Library", "المكتبة"),
  READER("reader", "Reader", "القارئ"),
  MEDICAL_STUDY("medical", "Medical", "الدراسة الطبية"),
  AI_ASSISTANT("ai", "AI Assistant", "المساعد الذكي"),
  TRANSLATION("translation", "Translate", "الترجمة"),
  AUDIO("audio", "Audio & Speech", "الصوت والنطق"),
  CALENDAR("calendar", "Calendar", "التقويم"),
  SETTINGS("settings", "Settings", "الإعدادات"),
}

sealed interface AiUiState {
  data object Idle : AiUiState
  data object Loading : AiUiState
  data class Streaming(val text: String) : AiUiState
  data class Success(val text: String) : AiUiState
  data class Error(val message: String) : AiUiState
}

data class ReaderUiState(
  val activeDocument: PdfDocumentEntity? = null,
  val currentPage: Int = 0,
  val zoomScale: Float = 1.0f,
  val fitMode: FitMode = FitMode.FIT_WIDTH,
  val scrollOrientation: ScrollOrientation = ScrollOrientation.VERTICAL,
  val isFullScreen: Boolean = false,
  val nightReadingInvert: Boolean = false,
  val showThumbnails: Boolean = false,
  val activeTool: ReaderTool = ReaderTool.PAN_SELECT,
  val activeShapeType: ShapeType = ShapeType.ARROW,
  val selectedAnnotationIds: Set<String> = emptySet(),
  val canUndo: Boolean = false,
  val canRedo: Boolean = false,
  val extractedPageText: String = "",
  val pageAspectRatio: Float = 0.707f,
  val ocrInProgress: Boolean = false,
  val searchQuery: String = "",
  val searchMatches: List<PdfSearchMatch> = emptyList(),
  val isSearching: Boolean = false,
  val scrollLockedForWriting: Boolean = true,
  val aiPanelExplanation: String = "",
  val aiPanelIsExplaining: Boolean = false,
)

data class SmartPdfMainState(
  val prefs: AppPreferencesState = AppPreferencesState(),
  val documents: List<PdfDocumentEntity> = emptyList(),
  val medicalDocuments: List<PdfDocumentEntity> = emptyList(),
  val folders: List<FolderEntity> = emptyList(),
  val activeAnnotations: List<PageAnnotationEntity> = emptyList(),
  val activeBookmarks: List<BookmarkEntity> = emptyList(),
  val allBookmarks: List<BookmarkEntity> = emptyList(),
  val clinicalNotes: List<ClinicalNoteEntity> = emptyList(),
  val medicalFlashcards: List<MedicalFlashcard> = emptyList(),
  val medicalSummaryText: String = "",
  val medicalSummaryIsAi: Boolean = false,
  val isGeneratingStudyAids: Boolean = false,
  val translationHistory: List<TranslationHistoryEntity> = emptyList(),
  val extractedEvents: List<ExtractedEventEntity> = emptyList(),
  val reader: ReaderUiState = ReaderUiState(),
  val aiState: AiUiState = AiUiState.Idle,
  val aiMessages: List<Pair<Boolean, String>> = emptyList(), // isUser to text
  val translationSourceText: String = "",
  val translationOutputText: String = "",
  val translationNote: String = "",
  val translationSourceLang: String = "English",
  val translationTargetLang: String = "Arabic",
  val isTranslating: Boolean = false,
  val pronunciationWord: String = "Cardiomyopathy",
  val pronunciationGuidance: String = "",
  val calendarInputText: String = "",
  val calendarDraft: ExtractedCalendarDraft? = null,
  val isExtractingEvent: Boolean = false,
  val statusBanner: String? = null,
  val settingsUnlockedForSession: Boolean = false,
)
