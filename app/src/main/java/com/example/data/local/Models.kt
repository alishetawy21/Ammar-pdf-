package com.example.data.local

import com.squareup.moshi.JsonClass

enum class MedicalSpecialty(val displayNameEn: String, val displayNameAr: String) {
  NONE("General", "عام"),
  ICU("ICU / Critical Care", "العناية المركزة"),
  CARDIOLOGY("Cardiology", "أمراض القلب"),
  EMERGENCY("Emergency Medicine", "طب الطوارئ"),
  INTERNAL_MEDICINE("Internal Medicine", "الطب الباطني"),
  SURGERY("Surgery", "الجراحة"),
  PEDIATRICS("Pediatrics", "طب الأطفال"),
  NEUROLOGY("Neurology", "طب الأعصاب"),
  OTHER("Other Specialty", "تخصص آخر"),
}

enum class NoteOriginType(val labelEn: String, val labelAr: String) {
  USER_NOTE("Personal Study Note", "ملاحظة دراسية شخصية"),
  EXTRACTED_SOURCE("Extracted Source Excerpt", "مقتطف من المصدر"),
  AI_EXPLANATION("AI Explanation (Unverified)", "شرح الذكاء الاصطناعي (غير موثق سريرياً)"),
}

enum class AnnotationType {
  INK,
  HIGHLIGHTER,
  UNDERLINE,
  STRIKETHROUGH,
  SHAPE,
  TEXT_COMMENT,
  STICKY_NOTE,
}

enum class PenStyle(val label: String) {
  FOUNTAIN("Fountain"),
  BALLPOINT("Ballpoint"),
  MARKER("Marker"),
  CALLIGRAPHY("Calligraphy"),
}

enum class ShapeType(val label: String) {
  RECTANGLE("Rectangle"),
  OVAL("Oval"),
  ARROW("Arrow"),
  LINE("Line"),
}

enum class FitMode(val label: String) {
  FIT_WIDTH("Fit Width"),
  FIT_HEIGHT("Fit Height"),
  FIT_PAGE("Fit Page"),
  FIT_SCREEN("Fit Screen"),
  CUSTOM("Custom"),
}

enum class ScrollOrientation(val label: String) {
  VERTICAL("Vertical"),
  HORIZONTAL("Horizontal"),
}

enum class AppThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

enum class AppLanguage(val code: String) {
  EN("en"),
  AR("ar"),
}

enum class ReaderTool {
  PAN_SELECT,
  PEN_1,
  PEN_2,
  PEN_3,
  PEN_4,
  HIGHLIGHTER,
  ERASER,
  LASSO,
  SHAPE,
  UNDERLINE,
  STRIKETHROUGH,
  TEXT_COMMENT,
  STICKY_NOTE,
}

@JsonClass(generateAdapter = true)
data class NormalizedPoint(val x: Float, val y: Float, val pressure: Float = 1.0f)

@JsonClass(generateAdapter = true)
data class PenPreset(
  val slotIndex: Int,
  val name: String,
  val colorArgb: Long,
  val thicknessDp: Float,
  val opacity: Float,
  val penStyle: PenStyle,
)

@JsonClass(generateAdapter = true)
data class AuthorizedUser(
  val id: String,
  val displayName: String,
  val canAnnotate: Boolean,
  val pinHash: String,
  val pinSalt: String,
  val createdAt: Long,
)

/** Study flashcard derived offline or via Gemini study mode. */
data class MedicalFlashcard(
  val id: String,
  val question: String,
  val answer: String,
  val specialty: MedicalSpecialty,
  val isAiGenerated: Boolean,
)
