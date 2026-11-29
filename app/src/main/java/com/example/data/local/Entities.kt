package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "folders")
data class FolderEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val name: String,
  val specialty: String = MedicalSpecialty.NONE.name,
  val colorArgb: Long = 0xFF0284C7,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "pdf_documents")
data class PdfDocumentEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val title: String,
  val filePath: String,
  val fileSizeBytes: Long,
  val pageCount: Int,
  val lastOpenedPage: Int = 0,
  val zoomScale: Float = 1.0f,
  val fitMode: String = FitMode.FIT_WIDTH.name,
  val scrollOrientation: String = ScrollOrientation.VERTICAL.name,
  val folderId: String? = null,
  val specialty: String = MedicalSpecialty.NONE.name,
  val isMedicalDocument: Boolean = false,
  val isFavorite: Boolean = false,
  val lastOpenedAt: Long = System.currentTimeMillis(),
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "page_annotations")
data class PageAnnotationEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val documentId: String,
  val pageIndex: Int,
  val type: String,
  val penSlotIndex: Int = 0,
  val colorArgb: Long,
  val strokeWidth: Float,
  val opacity: Float,
  val penStyle: String = PenStyle.BALLPOINT.name,
  val shapeType: String = ShapeType.RECTANGLE.name,
  val pointsJson: String = "[]",
  val textContent: String = "",
  val xNorm: Float = 0f,
  val yNorm: Float = 0f,
  val widthNorm: Float = 0f,
  val heightNorm: Float = 0f,
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val documentId: String,
  val pageIndex: Int,
  val label: String,
  val specialty: String = MedicalSpecialty.NONE.name,
  val isMedicalImportant: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "clinical_notes")
data class ClinicalNoteEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val documentId: String? = null,
  val pageIndex: Int? = null,
  val title: String,
  val content: String,
  val sourceExcerpt: String = "",
  val originType: String = NoteOriginType.USER_NOTE.name,
  val specialty: String = MedicalSpecialty.INTERNAL_MEDICINE.name,
  val tags: String = "",
  val createdAt: Long = System.currentTimeMillis(),
  val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "translation_history")
data class TranslationHistoryEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val sourceText: String,
  val translatedText: String,
  val sourceLang: String,
  val targetLang: String,
  val usedCloudAi: Boolean,
  val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "extracted_events")
data class ExtractedEventEntity(
  @PrimaryKey val id: String = UUID.randomUUID().toString(),
  val title: String,
  val dateIso: String,
  val startTime: String,
  val endTime: String,
  val location: String,
  val description: String,
  val reminderMinutes: Int = 15,
  val isAmbiguous: Boolean = false,
  val clarificationPrompt: String = "",
  val isSavedToCalendar: Boolean = false,
  val createdAt: Long = System.currentTimeMillis(),
)
