package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities =
    [
      FolderEntity::class,
      PdfDocumentEntity::class,
      PageAnnotationEntity::class,
      BookmarkEntity::class,
      ClinicalNoteEntity::class,
      TranslationHistoryEntity::class,
      ExtractedEventEntity::class,
    ],
  version = 1,
  exportSchema = false,
)
abstract class SmartPdfDatabase : RoomDatabase() {
  abstract fun smartPdfDao(): SmartPdfDao

  companion object {
    @Volatile private var INSTANCE: SmartPdfDatabase? = null

    fun getInstance(context: Context): SmartPdfDatabase {
      return INSTANCE
        ?: synchronized(this) {
          val instance =
            Room.databaseBuilder(
                context.applicationContext,
                SmartPdfDatabase::class.java,
                "smart_pdf_ai_v1.db",
              )
              .build()
          INSTANCE = instance
          instance
        }
    }
  }
}
