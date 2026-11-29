package com.example.pdf

import com.example.data.local.NormalizedPoint
import com.example.data.local.PageAnnotationEntity
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

@JsonClass(generateAdapter = true)
data class ExportedAnnotationItem(
  val id: String,
  val pageIndex: Int,
  val type: String,
  val penSlotIndex: Int,
  val colorArgb: Long,
  val strokeWidth: Float,
  val opacity: Float,
  val penStyle: String,
  val shapeType: String,
  val points: List<NormalizedPoint>,
  val textContent: String,
  val xNorm: Float,
  val yNorm: Float,
  val widthNorm: Float,
  val heightNorm: Float,
)

@JsonClass(generateAdapter = true)
data class SmartPdfAnnotationBundle(
  val documentId: String,
  val documentTitle: String,
  val exportedAt: Long,
  val annotations: List<ExportedAnnotationItem>,
)

object PdfAnnotationCodec {
  private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
  private val pointListType =
    Types.newParameterizedType(List::class.java, NormalizedPoint::class.java)
  private val pointsAdapter = moshi.adapter<List<NormalizedPoint>>(pointListType)
  private val bundleAdapter = moshi.adapter(SmartPdfAnnotationBundle::class.java)

  fun encodePoints(points: List<NormalizedPoint>): String = pointsAdapter.toJson(points)

  fun decodePoints(json: String): List<NormalizedPoint> {
    if (json.isBlank() || json == "[]") return emptyList()
    return runCatching { pointsAdapter.fromJson(json) }.getOrNull().orEmpty()
  }

  fun encodeBundle(
    documentId: String,
    documentTitle: String,
    annotations: List<PageAnnotationEntity>,
  ): String {
    val bundle =
      SmartPdfAnnotationBundle(
        documentId = documentId,
        documentTitle = documentTitle,
        exportedAt = System.currentTimeMillis(),
        annotations =
          annotations.map { entity ->
            ExportedAnnotationItem(
              id = entity.id,
              pageIndex = entity.pageIndex,
              type = entity.type,
              penSlotIndex = entity.penSlotIndex,
              colorArgb = entity.colorArgb,
              strokeWidth = entity.strokeWidth,
              opacity = entity.opacity,
              penStyle = entity.penStyle,
              shapeType = entity.shapeType,
              points = decodePoints(entity.pointsJson),
              textContent = entity.textContent,
              xNorm = entity.xNorm,
              yNorm = entity.yNorm,
              widthNorm = entity.widthNorm,
              heightNorm = entity.heightNorm,
            )
          },
      )
    return bundleAdapter.toJson(bundle)
  }
}
