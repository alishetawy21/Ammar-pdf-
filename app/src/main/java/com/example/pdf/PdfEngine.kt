package com.example.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.LruCache
import com.example.data.local.MedicalSpecialty
import com.example.data.local.PdfDocumentEntity
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class PdfSearchMatch(
  val pageIndex: Int,
  val snippet: String,
  val matchCount: Int,
)

class PdfEngine(private val context: Context) {

  private val pdfBoxInitialized = java.util.concurrent.atomic.AtomicBoolean(false)
  private val renderMutex = Mutex()
  private val textCache = LruCache<String, String>(350)
  private val aspectRatioCache = LruCache<String, Float>(600)

  private val bitmapCache: LruCache<String, Bitmap> by lazy {
    val maxMemoryKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
    val cacheSizeKb = (maxMemoryKb / 8).coerceIn(8 * 1024, 48 * 1024)
    object : LruCache<String, Bitmap>(cacheSizeKb) {
      override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }
  }

  fun ensurePdfBoxReady() {
    if (pdfBoxInitialized.compareAndSet(false, true)) {
      runCatching { PDFBoxResourceLoader.init(context.applicationContext) }
    }
  }

  private fun pdfStorageDir(): File {
    val dir = File(context.filesDir, "pdfs")
    if (!dir.exists()) dir.mkdirs()
    return dir
  }

  suspend fun importPdfFromUri(
    uri: Uri,
    folderId: String? = null,
    specialty: MedicalSpecialty = MedicalSpecialty.NONE,
    isMedicalDocument: Boolean = specialty != MedicalSpecialty.NONE,
  ): Result<PdfDocumentEntity> =
    withContext(Dispatchers.IO) {
      runCatching {
        val resolver = context.contentResolver
        val displayName = resolveDisplayName(uri) ?: "Imported_${System.currentTimeMillis()}.pdf"
        val cleanTitle = displayName.removeSuffix(".pdf").removeSuffix(".PDF")
        val targetFile = File(pdfStorageDir(), "${UUID.randomUUID()}.pdf")

        resolver.openInputStream(uri)?.use { input ->
          FileOutputStream(targetFile).use { output -> input.copyTo(output) }
        } ?: error("Unable to open PDF stream from storage.")

        val pageCount = countPages(targetFile)
        if (pageCount <= 0) {
          targetFile.delete()
          error("The selected file is not a valid or readable PDF.")
        }

        PdfDocumentEntity(
          title = cleanTitle,
          filePath = targetFile.absolutePath,
          fileSizeBytes = targetFile.length(),
          pageCount = pageCount,
          folderId = folderId,
          specialty = specialty.name,
          isMedicalDocument = isMedicalDocument,
        )
      }
    }

  suspend fun createBlankStudyPdf(
    title: String,
    pageCount: Int = 6,
    specialty: MedicalSpecialty = MedicalSpecialty.INTERNAL_MEDICINE,
    isMedicalDocument: Boolean = true,
  ): Result<PdfDocumentEntity> =
    withContext(Dispatchers.IO) {
      runCatching {
        ensurePdfBoxReady()
        val targetFile = File(pdfStorageDir(), "${UUID.randomUUID()}.pdf")
        val clampedPages = pageCount.coerceIn(1, 50)
        val safeTitle = title.filter { it.code in 32..126 }.ifBlank { "Clinical Study Notebook" }

        PDDocument().use { doc ->
          for (i in 0 until clampedPages) {
            val page = PDPage(PDRectangle.A4)
            doc.addPage(page)
            val box = page.mediaBox
            PDPageContentStream(doc, page).use { cs ->
              cs.beginText()
              cs.setFont(PDType1Font.HELVETICA_BOLD, 16f)
              cs.setNonStrokingColor(15, 41, 66)
              cs.newLineAtOffset(48f, box.height - 52f)
              cs.showText(safeTitle.take(70))
              cs.endText()

              cs.beginText()
              cs.setFont(PDType1Font.HELVETICA, 10f)
              cs.setNonStrokingColor(100, 116, 139)
              cs.newLineAtOffset(48f, box.height - 70f)
              cs.showText("${specialty.displayNameEn} - Study Sheet ${i + 1}/$clampedPages")
              cs.endText()

              // Ruled lines + clinical margin
              cs.setStrokingColor(248, 113, 113)
              cs.setLineWidth(1.0f)
              cs.moveTo(76f, 40f)
              cs.lineTo(76f, box.height - 84f)
              cs.stroke()

              cs.setStrokingColor(226, 232, 240)
              cs.setLineWidth(0.75f)
              var y = box.height - 96f
              while (y > 44f) {
                cs.moveTo(42f, y)
                cs.lineTo(box.width - 42f, y)
                cs.stroke()
                y -= 24f
              }
            }
          }
          doc.save(targetFile)
        }

        PdfDocumentEntity(
          title = title.ifBlank { "Clinical Study Notebook" },
          filePath = targetFile.absolutePath,
          fileSizeBytes = targetFile.length(),
          pageCount = clampedPages,
          specialty = specialty.name,
          isMedicalDocument = isMedicalDocument,
        )
      }
    }

  suspend fun renderPageBitmap(
    filePath: String,
    pageIndex: Int,
    targetWidthPx: Int,
    nightMode: Boolean = false,
  ): Bitmap? =
    withContext(Dispatchers.IO) {
      val clampedWidth = targetWidthPx.coerceIn(180, 2200)
      val cacheKey = "${filePath}_${pageIndex}_${clampedWidth}_${nightMode}"
      bitmapCache.get(cacheKey)?.let { cached ->
        if (!cached.isRecycled) return@withContext cached
      }

      renderMutex.withLock {
        bitmapCache.get(cacheKey)?.let { cached ->
          if (!cached.isRecycled) return@withLock cached
        }

        val file = File(filePath)
        if (!file.exists()) return@withLock null

        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        var page: PdfRenderer.Page? = null
        try {
          pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
          renderer = PdfRenderer(pfd)
          if (pageIndex < 0 || pageIndex >= renderer.pageCount) return@withLock null
          page = renderer.openPage(pageIndex)
          val ratio = (page.width.toFloat() / page.height.coerceAtLeast(1).toFloat()).coerceIn(0.35f, 2.5f)
          aspectRatioCache.put("${filePath}#${pageIndex}", ratio)
          val aspect = page.height.toFloat() / page.width.coerceAtLeast(1).toFloat()
          val outHeight = (clampedWidth * aspect).toInt().coerceIn(100, 3400)
          val bitmap = Bitmap.createBitmap(clampedWidth, outHeight, Bitmap.Config.ARGB_8888)
          val canvas = Canvas(bitmap)
          canvas.drawColor(Color.WHITE)
          page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)

          val finalBitmap =
            if (nightMode) {
              invertForNightReading(bitmap).also { if (it !== bitmap) bitmap.recycle() }
            } else {
              bitmap
            }
          bitmapCache.put(cacheKey, finalBitmap)
          finalBitmap
        } catch (_: Throwable) {
          null
        } finally {
          runCatching { page?.close() }
          runCatching { renderer?.close() }
          runCatching { pfd?.close() }
        }
      }
    }

  suspend fun getPageAspectRatio(filePath: String, pageIndex: Int): Float =
    withContext(Dispatchers.IO) {
      val key = "${filePath}#${pageIndex}"
      aspectRatioCache.get(key)?.let { return@withContext it }
      val file = File(filePath)
      if (!file.exists()) return@withContext 0.707f
      var pfd: ParcelFileDescriptor? = null
      var renderer: PdfRenderer? = null
      var page: PdfRenderer.Page? = null
      val ratio =
        try {
          pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
          renderer = PdfRenderer(pfd)
          if (pageIndex in 0 until renderer.pageCount) {
            page = renderer.openPage(pageIndex)
            (page.width.toFloat() / page.height.coerceAtLeast(1).toFloat()).coerceIn(0.35f, 2.5f)
          } else {
            0.707f
          }
        } catch (_: Throwable) {
          0.707f
        } finally {
          runCatching { page?.close() }
          runCatching { renderer?.close() }
          runCatching { pfd?.close() }
        }
      aspectRatioCache.put(key, ratio)
      ratio
    }

  fun cacheExtractedPageText(filePath: String, pageIndex: Int, text: String) {
    if (text.isNotBlank()) {
      textCache.put("${filePath}#${pageIndex}", text)
    }
  }

  suspend fun extractPageText(filePath: String, pageIndex: Int): String =
    withContext(Dispatchers.IO) {
      val key = "${filePath}#${pageIndex}"
      textCache.get(key)?.let { return@withContext it }

      val file = File(filePath)
      if (!file.exists()) return@withContext ""
      ensurePdfBoxReady()

      runCatching {
          PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly()).use { doc ->
            if (pageIndex < 0 || pageIndex >= doc.numberOfPages) return@use ""
            val page = doc.getPage(pageIndex)
            val box = page.cropBox ?: page.mediaBox
            if (box != null && box.height > 0f) {
              aspectRatioCache.put(key, (box.width / box.height).coerceIn(0.35f, 2.5f))
            }
            val stripper =
              PDFTextStripper().apply {
                startPage = pageIndex + 1
                endPage = pageIndex + 1
              }
            stripper.getText(doc).trim()
          }
        }
        .getOrDefault("")
        .also { textCache.put(key, it) }
    }

  suspend fun extractFullText(filePath: String, maxPages: Int = 30): String =
    withContext(Dispatchers.IO) {
      val file = File(filePath)
      if (!file.exists()) return@withContext ""
      ensurePdfBoxReady()

      runCatching {
          PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly()).use { doc ->
            val limit = doc.numberOfPages.coerceAtMost(maxPages)
            val stripper =
              PDFTextStripper().apply {
                startPage = 1
                endPage = limit
              }
            stripper.getText(doc).trim()
          }
        }
        .getOrDefault("")
    }

  suspend fun searchDocument(filePath: String, query: String): List<PdfSearchMatch> =
    withContext(Dispatchers.IO) {
      val trimmed = query.trim()
      if (trimmed.isEmpty()) return@withContext emptyList()
      val file = File(filePath)
      if (!file.exists()) return@withContext emptyList()
      ensurePdfBoxReady()

      val results = mutableListOf<PdfSearchMatch>()
      runCatching {
        PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly()).use { doc ->
          val stripper = PDFTextStripper()
          val lowerQuery = trimmed.lowercase()
          for (i in 0 until doc.numberOfPages) {
            val key = "${filePath}#${i}"
            val pageText =
              textCache.get(key)
                ?: run {
                  stripper.startPage = i + 1
                  stripper.endPage = i + 1
                  stripper.getText(doc).trim().also { textCache.put(key, it) }
                }
            val lowerPage = pageText.lowercase()
            val firstIdx = lowerPage.indexOf(lowerQuery)
            if (firstIdx >= 0) {
              var count = 0
              var searchIdx = 0
              while (true) {
                val found = lowerPage.indexOf(lowerQuery, searchIdx)
                if (found < 0) break
                count++
                searchIdx = found + lowerQuery.length.coerceAtLeast(1)
              }
              val start = (firstIdx - 40).coerceAtLeast(0)
              val end = (firstIdx + trimmed.length + 80).coerceAtMost(pageText.length)
              val snippet = pageText.substring(start, end).replace('\n', ' ')
              results += PdfSearchMatch(pageIndex = i, snippet = snippet, matchCount = count)
            }
          }
        }
      }
      results
    }

  fun clearLowMemoryCaches() {
    bitmapCache.evictAll()
  }

  fun clearCacheForDocument(filePath: String) {
    textCache.snapshot().keys.filter { it.startsWith("$filePath#") }.forEach { textCache.remove(it) }
    aspectRatioCache.snapshot().keys.filter { it.startsWith("$filePath#") }.forEach { aspectRatioCache.remove(it) }
    val keysToRemove = bitmapCache.snapshot().keys.filter { it.startsWith("${filePath}_") }
    keysToRemove.forEach { bitmapCache.remove(it) }
  }

  private fun countPages(file: File): Int {
    var pfd: ParcelFileDescriptor? = null
    var renderer: PdfRenderer? = null
    val nativeCount =
      try {
        pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
        renderer = PdfRenderer(pfd)
        renderer.pageCount
      } catch (_: Throwable) {
        0
      } finally {
        runCatching { renderer?.close() }
        runCatching { pfd?.close() }
      }
    if (nativeCount > 0) return nativeCount
    ensurePdfBoxReady()
    return runCatching {
        PDDocument.load(file, MemoryUsageSetting.setupTempFileOnly()).use { it.numberOfPages }
      }
      .getOrDefault(0)
  }

  private fun resolveDisplayName(uri: Uri): String? {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
      ?.use { cursor ->
        if (cursor.moveToFirst()) {
          val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          if (index >= 0) return cursor.getString(index)
        }
      }
    return uri.lastPathSegment
  }

  private fun invertForNightReading(src: Bitmap): Bitmap {
    val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(out)
    val paint =
      Paint().apply {
        colorFilter =
          ColorMatrixColorFilter(
            ColorMatrix(
              floatArrayOf(
                -0.88f, 0f, 0f, 0f, 240f,
                0f, -0.88f, 0f, 0f, 244f,
                0f, 0f, -0.85f, 0f, 248f,
                0f, 0f, 0f, 1f, 0f,
              )
            )
          )
      }
    canvas.drawBitmap(src, 0f, 0f, paint)
    return out
  }
}
