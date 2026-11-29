package com.example.pdf

import android.content.Context
import android.net.Uri
import com.example.data.local.AnnotationType
import com.example.data.local.PageAnnotationEntity
import com.example.data.local.ShapeType
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import com.tom_roush.pdfbox.pdmodel.graphics.state.PDExtendedGraphicsState
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationText
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class PdfExporter(private val context: Context, private val pdfEngine: PdfEngine) {

  suspend fun exportAnnotatedPdfToUri(
    sourceFilePath: String,
    annotations: List<PageAnnotationEntity>,
    destinationUri: Uri,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      runCatching {
        context.contentResolver.openOutputStream(destinationUri)?.use { out ->
          writeAnnotatedPdf(sourceFilePath, annotations, out)
        } ?: error("Could not open destination output stream.")
      }
    }

  suspend fun exportAnnotatedPdfToLocalFile(
    sourceFilePath: String,
    title: String,
    annotations: List<PageAnnotationEntity>,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      runCatching {
        val dir = File(context.filesDir, "exports").apply { if (!exists()) mkdirs() }
        val safeName = title.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "Document" }
        val outFile = File(dir, "${safeName}_annotated_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { out -> writeAnnotatedPdf(sourceFilePath, annotations, out) }
        outFile
      }
    }

  suspend fun exportNotesToLocalFile(fileName: String, content: String): Result<File> =
    withContext(Dispatchers.IO) {
      runCatching {
        val dir = File(context.filesDir, "notes_exports").apply { if (!exists()) mkdirs() }
        val safeName = fileName.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "clinical_notes" }
        val file = File(dir, "${safeName}_${System.currentTimeMillis()}.md")
        file.writeText(content)
        file
      }
    }

  private fun writeAnnotatedPdf(
    sourceFilePath: String,
    annotations: List<PageAnnotationEntity>,
    outputStream: OutputStream,
  ) {
    pdfEngine.ensurePdfBoxReady()
    val sourceFile = File(sourceFilePath)
    require(sourceFile.exists()) { "Source PDF not found on disk." }

    PDDocument.load(sourceFile, MemoryUsageSetting.setupTempFileOnly()).use { doc ->
      val byPage = annotations.groupBy { it.pageIndex }
      for ((pageIndex, pageAnnotations) in byPage) {
        if (pageIndex !in 0 until doc.numberOfPages) continue
        val page: PDPage = doc.getPage(pageIndex)
        val box: PDRectangle = page.cropBox ?: page.mediaBox

        PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true).use {
          cs ->
          for (ann in pageAnnotations) {
            drawAnnotation(doc, page, cs, box, ann)
          }
        }
      }
      doc.save(outputStream)
    }
  }

  private fun drawAnnotation(
    doc: PDDocument,
    page: PDPage,
    cs: PDPageContentStream,
    box: PDRectangle,
    ann: PageAnnotationEntity,
  ) {
    val r = ((ann.colorArgb shr 16) and 0xFF).toInt()
    val g = ((ann.colorArgb shr 8) and 0xFF).toInt()
    val b = (ann.colorArgb and 0xFF).toInt()

    val gs =
      PDExtendedGraphicsState().apply {
        nonStrokingAlphaConstant = ann.opacity.coerceIn(0.08f, 1.0f)
        strokingAlphaConstant = ann.opacity.coerceIn(0.08f, 1.0f)
      }
    cs.saveGraphicsState()
    cs.setGraphicsStateParameters(gs)
    cs.setStrokingColor(r, g, b)
    cs.setNonStrokingColor(r, g, b)

    val type = runCatching { AnnotationType.valueOf(ann.type) }.getOrNull() ?: AnnotationType.INK
    val scaleFactor = (box.width / 420f).coerceIn(0.6f, 2.5f)
    cs.setLineWidth((ann.strokeWidth * scaleFactor).coerceAtLeast(0.8f))
    cs.setLineCapStyle(1)
    cs.setLineJoinStyle(1)

    when (type) {
      AnnotationType.INK,
      AnnotationType.HIGHLIGHTER,
      AnnotationType.UNDERLINE,
      AnnotationType.STRIKETHROUGH -> {
        val pts = PdfAnnotationCodec.decodePoints(ann.pointsJson)
        if (pts.size >= 2) {
          val firstX = box.lowerLeftX + pts.first().x * box.width
          val firstY = box.lowerLeftY + (1f - pts.first().y) * box.height
          cs.moveTo(firstX, firstY)
          for (i in 1 until pts.size) {
            val px = box.lowerLeftX + pts[i].x * box.width
            val py = box.lowerLeftY + (1f - pts[i].y) * box.height
            cs.lineTo(px, py)
          }
          cs.stroke()
        }
      }

      AnnotationType.SHAPE -> {
        val x1 = box.lowerLeftX + ann.xNorm * box.width
        val yTop = box.lowerLeftY + (1f - ann.yNorm) * box.height
        val w = ann.widthNorm * box.width
        val h = ann.heightNorm * box.height
        val x2 = x1 + w
        val yBottom = yTop - h
        val shape = runCatching { ShapeType.valueOf(ann.shapeType) }.getOrNull()
        when (shape) {
          ShapeType.RECTANGLE -> {
            cs.addRect(minOf(x1, x2), minOf(yTop, yBottom), kotlin.math.abs(w), kotlin.math.abs(h))
            cs.stroke()
          }
          ShapeType.OVAL -> {
            drawOval(cs, minOf(x1, x2), minOf(yTop, yBottom), kotlin.math.abs(w), kotlin.math.abs(h))
            cs.stroke()
          }
          ShapeType.LINE -> {
            cs.moveTo(x1, yTop)
            cs.lineTo(x2, yBottom)
            cs.stroke()
          }
          ShapeType.ARROW,
          null -> {
            cs.moveTo(x1, yTop)
            cs.lineTo(x2, yBottom)
            val angle = atan2((yBottom - yTop).toDouble(), (x2 - x1).toDouble())
            val headLen = 14.0 * scaleFactor
            cs.moveTo(x2, yBottom)
            cs.lineTo(
              (x2 - headLen * cos(angle - Math.PI / 6)).toFloat(),
              (yBottom - headLen * sin(angle - Math.PI / 6)).toFloat(),
            )
            cs.moveTo(x2, yBottom)
            cs.lineTo(
              (x2 - headLen * cos(angle + Math.PI / 6)).toFloat(),
              (yBottom - headLen * sin(angle + Math.PI / 6)).toFloat(),
            )
            cs.stroke()
          }
        }
      }

      AnnotationType.TEXT_COMMENT -> {
        val x = box.lowerLeftX + ann.xNorm * box.width
        val y = box.lowerLeftY + (1f - ann.yNorm) * box.height
        val safeText = sanitizePdfText(ann.textContent)
        if (safeText.isNotEmpty()) {
          cs.beginText()
          cs.setFont(PDType1Font.HELVETICA_BOLD, 11f * scaleFactor)
          cs.newLineAtOffset(x, y)
          cs.showText(safeText.take(120))
          cs.endText()
        }
      }

      AnnotationType.STICKY_NOTE -> {
        val x = box.lowerLeftX + ann.xNorm * box.width
        val y = box.lowerLeftY + (1f - ann.yNorm) * box.height
        val noteSize = 20f * scaleFactor
        cs.addRect(x, y - noteSize, noteSize, noteSize)
        cs.fill()

        // Also embed an editable PDF text annotation popup
        runCatching {
          val popup =
            PDAnnotationText().apply {
              rectangle = PDRectangle(x, y - noteSize, noteSize, noteSize)
              contents = ann.textContent
              titlePopup = "Smart PDF AI Note"
            }
          page.annotations.add(popup)
        }
      }
    }

    cs.restoreGraphicsState()
  }

  private fun drawOval(cs: PDPageContentStream, x: Float, y: Float, w: Float, h: Float) {
    val ox = 0.5522847f * (w / 2f)
    val oy = 0.5522847f * (h / 2f)
    val cx = x + w / 2f
    val cy = y + h / 2f
    val xEnd = x + w
    val yEnd = y + h
    cs.moveTo(x, cy)
    cs.curveTo(x, cy + oy, cx - ox, yEnd, cx, yEnd)
    cs.curveTo(cx + ox, yEnd, xEnd, cy + oy, xEnd, cy)
    cs.curveTo(xEnd, cy - oy, cx + ox, y, cx, y)
    cs.curveTo(cx - ox, y, x, cy - oy, x, cy)
  }

  private fun sanitizePdfText(text: String): String =
    text.replace(Regex("[\\r\\n]+"), " ").filter { it.code in 32..126 }
}
