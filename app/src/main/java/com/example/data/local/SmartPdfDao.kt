package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SmartPdfDao {

  // Folders
  @Query("SELECT * FROM folders ORDER BY createdAt ASC")
  fun observeFolders(): Flow<List<FolderEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertFolder(folder: FolderEntity)

  @Query("DELETE FROM folders WHERE id = :folderId")
  suspend fun deleteFolder(folderId: String)

  // Documents
  @Query("SELECT * FROM pdf_documents ORDER BY lastOpenedAt DESC")
  fun observeAllDocuments(): Flow<List<PdfDocumentEntity>>

  @Query("SELECT * FROM pdf_documents WHERE isMedicalDocument = 1 ORDER BY lastOpenedAt DESC")
  fun observeMedicalDocuments(): Flow<List<PdfDocumentEntity>>

  @Query("SELECT * FROM pdf_documents WHERE id = :docId LIMIT 1")
  fun observeDocument(docId: String): Flow<PdfDocumentEntity?>

  @Query("SELECT * FROM pdf_documents WHERE id = :docId LIMIT 1")
  suspend fun getDocumentById(docId: String): PdfDocumentEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertDocument(doc: PdfDocumentEntity)

  @Update
  suspend fun updateDocument(doc: PdfDocumentEntity)

  @Query(
    "UPDATE pdf_documents SET lastOpenedPage = :page, zoomScale = :zoom, fitMode = :fitMode, scrollOrientation = :orientation, lastOpenedAt = :timestamp WHERE id = :docId"
  )
  suspend fun updateReadingPosition(
    docId: String,
    page: Int,
    zoom: Float,
    fitMode: String,
    orientation: String,
    timestamp: Long = System.currentTimeMillis(),
  )

  @Query("DELETE FROM pdf_documents WHERE id = :docId")
  suspend fun deleteDocument(docId: String)

  // Annotations
  @Query("SELECT * FROM page_annotations WHERE documentId = :docId ORDER BY createdAt ASC")
  fun observeDocumentAnnotations(docId: String): Flow<List<PageAnnotationEntity>>

  @Query(
    "SELECT * FROM page_annotations WHERE documentId = :docId AND pageIndex = :pageIndex ORDER BY createdAt ASC"
  )
  suspend fun getAnnotationsForPage(docId: String, pageIndex: Int): List<PageAnnotationEntity>

  @Query("SELECT * FROM page_annotations WHERE documentId = :docId ORDER BY pageIndex ASC, createdAt ASC")
  suspend fun getAllAnnotationsForDocument(docId: String): List<PageAnnotationEntity>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAnnotation(annotation: PageAnnotationEntity)

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertAnnotations(annotations: List<PageAnnotationEntity>)

  @Query("DELETE FROM page_annotations WHERE id = :annotationId")
  suspend fun deleteAnnotation(annotationId: String)

  @Query("DELETE FROM page_annotations WHERE documentId = :docId")
  suspend fun deleteAllAnnotationsForDocument(docId: String)

  // Bookmarks
  @Query("SELECT * FROM bookmarks WHERE documentId = :docId ORDER BY pageIndex ASC")
  fun observeDocumentBookmarks(docId: String): Flow<List<BookmarkEntity>>

  @Query("SELECT * FROM bookmarks ORDER BY createdAt DESC")
  fun observeAllBookmarks(): Flow<List<BookmarkEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertBookmark(bookmark: BookmarkEntity)

  @Query("DELETE FROM bookmarks WHERE id = :bookmarkId")
  suspend fun deleteBookmark(bookmarkId: String)

  // Clinical Notes
  @Query("SELECT * FROM clinical_notes ORDER BY updatedAt DESC")
  fun observeAllClinicalNotes(): Flow<List<ClinicalNoteEntity>>

  @Query(
    "SELECT * FROM clinical_notes WHERE title LIKE '%' || :query || '%' OR content LIKE '%' || :query || '%' OR tags LIKE '%' || :query || '%' OR sourceExcerpt LIKE '%' || :query || '%' ORDER BY updatedAt DESC"
  )
  fun searchClinicalNotes(query: String): Flow<List<ClinicalNoteEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertClinicalNote(note: ClinicalNoteEntity)

  @Query("DELETE FROM clinical_notes WHERE id = :noteId")
  suspend fun deleteClinicalNote(noteId: String)

  // Translation History
  @Query("SELECT * FROM translation_history ORDER BY createdAt DESC LIMIT 50")
  fun observeTranslationHistory(): Flow<List<TranslationHistoryEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertTranslation(item: TranslationHistoryEntity)

  @Query("DELETE FROM translation_history")
  suspend fun clearTranslationHistory()

  // Extracted Events
  @Query("SELECT * FROM extracted_events ORDER BY createdAt DESC LIMIT 50")
  fun observeExtractedEvents(): Flow<List<ExtractedEventEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertExtractedEvent(event: ExtractedEventEntity)

  @Query("DELETE FROM extracted_events WHERE id = :eventId")
  suspend fun deleteExtractedEvent(eventId: String)
}
