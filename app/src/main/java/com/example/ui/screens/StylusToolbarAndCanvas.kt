package com.example.ui.screens

import android.graphics.Bitmap
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.StickyNote2
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WidthFull
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AnnotationType
import com.example.data.local.FitMode
import com.example.data.local.NormalizedPoint
import com.example.data.local.PageAnnotationEntity
import com.example.data.local.PenPreset
import com.example.data.local.PenStyle
import com.example.data.local.ReaderTool
import com.example.data.local.ShapeType
import com.example.pdf.PdfAnnotationCodec
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val penColorPalette =
  listOf(
    0xFF0F2942L,
    0xFFDC2626L,
    0xFF0284C7L,
    0xFF059669L,
    0xFFD97706L,
    0xFF7C3AEDL,
    0xFF0F172AL,
    0xFFBE185DL,
    0xFF4338CAL,
  )

private val highlighterPalette =
  listOf(
    0x80FDE047L,
    0x8067E8F9L,
    0x806EE7B7L,
    0x80FCA5A5L,
    0x80FDBA74L,
    0x80DDD6FEL,
  )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SingleRowStylusToolbar(
  activeTool: ReaderTool,
  activeShapeType: ShapeType,
  penPresets: List<PenPreset>,
  highlighterColorArgb: Long,
  highlighterThicknessDp: Float,
  highlighterOpacity: Float,
  stylusOnlyPalmRejection: Boolean,
  scrollLockedForWriting: Boolean,
  canUndo: Boolean,
  canRedo: Boolean,
  hasLassoSelection: Boolean,
  isArabic: Boolean = false,
  fitMode: FitMode = FitMode.FIT_WIDTH,
  isFullScreen: Boolean = false,
  modifier: Modifier = Modifier,
  onHome: (() -> Unit)? = null,
  onSelectTool: (ReaderTool) -> Unit,
  onSelectShapeType: (ShapeType) -> Unit,
  onUpdatePenPreset: (Int, PenPreset) -> Unit,
  onUpdateHighlighter: (Long, Float, Float) -> Unit,
  onTogglePalmRejection: () -> Unit,
  onToggleScrollLock: () -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onDeleteSelected: () -> Unit,
  onZoomOut: (() -> Unit)? = null,
  onZoomIn: (() -> Unit)? = null,
  onFitWidth: (() -> Unit)? = null,
  onFitScreen: (() -> Unit)? = null,
  onToggleFullScreen: (() -> Unit)? = null,
) {
  var editingPenSlot by remember { mutableStateOf<Int?>(null) }
  var editingHighlighter by remember { mutableStateOf(false) }
  var showShapePicker by remember { mutableStateOf(false) }

  val activePenSlot =
    when (activeTool) {
      ReaderTool.PEN_1 -> 0
      ReaderTool.PEN_2 -> 1
      ReaderTool.PEN_3 -> 2
      ReaderTool.PEN_4 -> 3
      else -> null
    }

  Surface(
    tonalElevation = 2.dp,
    shadowElevation = if (isFullScreen) 6.dp else 2.dp,
    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isFullScreen) 0.97f else 1f),
    shape = if (isFullScreen) RoundedCornerShape(16.dp) else RoundedCornerShape(0.dp),
    modifier = modifier.fillMaxWidth().testTag("stylus_single_row_toolbar"),
  ) {
    Column(modifier = Modifier.fillMaxWidth()) {
      LazyRow(
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.testTag("stylus_toolbar_list"),
      ) {
        if (onHome != null) {
          item(key = "home") {
            ToolIconButton(
              icon = Icons.Default.Home,
              label = if (isArabic) "الرئيسية" else "Home",
              contentDescription = if (isArabic) "الرئيسية" else "Home",
              selected = false,
              tintOverride = Color(0xFF2563EB),
              testTag = "tool_home",
              onClick = onHome,
            )
          }
        }

        // Group 1: Pan / Select
        item(key = "pan") {
          ToolIconButton(
            icon = Icons.Default.PanTool,
            label = if (isArabic) "تصفح" else "Select",
            contentDescription = if (isArabic) "تحريك وتصفح" else "Select & Pan",
            selected = activeTool == ReaderTool.PAN_SELECT,
            testTag = "tool_pan",
            onClick = { onSelectTool(ReaderTool.PAN_SELECT) },
          )
        }

        item(key = "div_1") { ToolbarDivider() }

        // Group 2: 4 Independent Pens + Pen Customization
        items(penPresets, key = { "pen_${it.slotIndex}" }) { preset ->
          val tool =
            when (preset.slotIndex) {
              0 -> ReaderTool.PEN_1
              1 -> ReaderTool.PEN_2
              2 -> ReaderTool.PEN_3
              else -> ReaderTool.PEN_4
            }
          val isSelected = activeTool == tool
          PenSlotButton(
            preset = preset,
            selected = isSelected,
            isArabic = isArabic,
            testTag = "tool_pen_${preset.slotIndex + 1}",
            onClick = {
              if (isSelected) {
                editingPenSlot = preset.slotIndex
              } else {
                onSelectTool(tool)
              }
            },
          )
        }

        item(key = "customize_pen") {
          ToolIconButton(
            icon = Icons.Default.Tune,
            label = if (isArabic) "تخصيص" else "Style",
            contentDescription = if (isArabic) "تخصيص القلم" else "Customize Pen",
            selected = false,
            testTag = "tool_customize_pen",
            onClick = {
              if (activeTool == ReaderTool.HIGHLIGHTER) {
                editingHighlighter = true
              } else {
                editingPenSlot = activePenSlot ?: 0
              }
            },
          )
        }

        item(key = "div_2") { ToolbarDivider() }

        // Group 3: Highlighter, Eraser, Underline, Strikethrough, Shapes
        item(key = "highlighter") {
          ToolIconButton(
            icon = Icons.Default.BorderColor,
            label = if (isArabic) "تظليل" else "Highlighter",
            contentDescription = if (isArabic) "قلم التظليل" else "Highlighter",
            selected = activeTool == ReaderTool.HIGHLIGHTER,
            tintOverride = Color(highlighterColorArgb).copy(alpha = 1f),
            testTag = "tool_highlighter",
            onClick = {
              if (activeTool == ReaderTool.HIGHLIGHTER) editingHighlighter = true
              else onSelectTool(ReaderTool.HIGHLIGHTER)
            },
          )
        }
        item(key = "eraser") {
          ToolIconButton(
            icon = Icons.Default.AutoFixNormal,
            label = if (isArabic) "ممحاة" else "Eraser",
            contentDescription = if (isArabic) "ممحاة" else "Eraser",
            selected = activeTool == ReaderTool.ERASER,
            testTag = "tool_eraser",
            onClick = { onSelectTool(ReaderTool.ERASER) },
          )
        }
        item(key = "underline") {
          ToolIconButton(
            icon = Icons.Default.FormatUnderlined,
            label = if (isArabic) "تسطير" else "Underline",
            contentDescription = if (isArabic) "تسطير" else "Underline",
            selected = activeTool == ReaderTool.UNDERLINE,
            testTag = "tool_underline",
            onClick = { onSelectTool(ReaderTool.UNDERLINE) },
          )
        }
        item(key = "strikethrough") {
          ToolIconButton(
            icon = Icons.Default.FormatStrikethrough,
            label = if (isArabic) "شطب" else "Strike",
            contentDescription = if (isArabic) "يتوسطه خط" else "Strikethrough",
            selected = activeTool == ReaderTool.STRIKETHROUGH,
            testTag = "tool_strikethrough",
            onClick = { onSelectTool(ReaderTool.STRIKETHROUGH) },
          )
        }
        item(key = "shape") {
          ToolIconButton(
            icon = Icons.Default.Category,
            label = if (isArabic) "أشكال" else "Shapes",
            contentDescription =
              if (isArabic) "أشكال (${activeShapeType.label})" else "Shapes (${activeShapeType.label})",
            selected = activeTool == ReaderTool.SHAPE,
            testTag = "tool_shape",
            onClick = {
              if (activeTool == ReaderTool.SHAPE) showShapePicker = true
              else onSelectTool(ReaderTool.SHAPE)
            },
          )
        }
        item(key = "lasso") {
          ToolIconButton(
            icon = Icons.Default.Gesture,
            label = if (isArabic) "تحديد" else "Lasso",
            contentDescription = if (isArabic) "تحديد بالحبل" else "Lasso Select & Move",
            selected = activeTool == ReaderTool.LASSO,
            testTag = "tool_lasso",
            onClick = { onSelectTool(ReaderTool.LASSO) },
          )
        }

        item(key = "div_3") { ToolbarDivider() }

        // Group 4: Sticky Notes, Text, Quick Shapes (Arrow, Rectangle, Circle), Delete Selection
        item(key = "sticky_note") {
          ToolIconButton(
            icon = Icons.AutoMirrored.Filled.StickyNote2,
            label = if (isArabic) "ملاحظة" else "Notes",
            contentDescription = if (isArabic) "ملاحظة لاصقة" else "Sticky Notes",
            selected = activeTool == ReaderTool.STICKY_NOTE,
            tintOverride = Color(0xFFD97706),
            testTag = "tool_sticky_note",
            onClick = { onSelectTool(ReaderTool.STICKY_NOTE) },
          )
        }
        item(key = "text_comment") {
          ToolIconButton(
            icon = Icons.Default.AddComment,
            label = if (isArabic) "نص" else "Text",
            contentDescription = if (isArabic) "تعليق نصي" else "Text Comment",
            selected = activeTool == ReaderTool.TEXT_COMMENT,
            testTag = "tool_text_comment",
            onClick = { onSelectTool(ReaderTool.TEXT_COMMENT) },
          )
        }
        item(key = "shape_arrow") {
          ToolIconButton(
            icon = Icons.Default.ArrowOutward,
            label = if (isArabic) "سهم" else "Arrow",
            contentDescription = if (isArabic) "رسم سهم" else "Arrow",
            selected = activeTool == ReaderTool.SHAPE && activeShapeType == ShapeType.ARROW,
            testTag = "tool_shape_arrow",
            onClick = { onSelectShapeType(ShapeType.ARROW) },
          )
        }
        item(key = "shape_rect") {
          ToolIconButton(
            icon = Icons.Default.CheckBoxOutlineBlank,
            label = if (isArabic) "مستطيل" else "Rect",
            contentDescription = if (isArabic) "مستطيل" else "Rectangle",
            selected = activeTool == ReaderTool.SHAPE && activeShapeType == ShapeType.RECTANGLE,
            testTag = "tool_shape_rect",
            onClick = { onSelectShapeType(ShapeType.RECTANGLE) },
          )
        }
        item(key = "shape_circle") {
          ToolIconButton(
            icon = Icons.Default.RadioButtonUnchecked,
            label = if (isArabic) "دائرة" else "Circle",
            contentDescription = if (isArabic) "دائرة" else "Circle",
            selected = activeTool == ReaderTool.SHAPE && activeShapeType == ShapeType.OVAL,
            testTag = "tool_shape_circle",
            onClick = { onSelectShapeType(ShapeType.OVAL) },
          )
        }
        if (hasLassoSelection) {
          item(key = "delete_selected") {
            ToolIconButton(
              icon = Icons.Default.DeleteSweep,
              label = if (isArabic) "حذف" else "Delete",
              contentDescription = if (isArabic) "حذف المحدد" else "Delete Selected Annotations",
              selected = true,
              tintOverride = MaterialTheme.colorScheme.error,
              testTag = "tool_delete_selected",
              onClick = onDeleteSelected,
            )
          }
        }

        item(key = "div_4") { ToolbarDivider() }

        // Group 5: Undo / Redo
        item(key = "undo") {
          ToolIconButton(
            icon = Icons.AutoMirrored.Filled.Undo,
            label = if (isArabic) "تراجع" else "Undo",
            contentDescription = if (isArabic) "تراجع" else "Undo",
            selected = false,
            enabled = canUndo,
            testTag = "tool_undo",
            onClick = onUndo,
          )
        }
        item(key = "redo") {
          ToolIconButton(
            icon = Icons.AutoMirrored.Filled.Redo,
            label = if (isArabic) "إعادة" else "Redo",
            contentDescription = if (isArabic) "إعادة" else "Redo",
            selected = false,
            enabled = canRedo,
            testTag = "tool_redo",
            onClick = onRedo,
          )
        }

        if (onZoomOut != null || onZoomIn != null || onFitWidth != null || onFitScreen != null) {
          item(key = "div_view") { ToolbarDivider() }
        }
        if (onZoomOut != null) {
          item(key = "zoom_out") {
            ToolIconButton(
              icon = Icons.Default.ZoomOut,
              label = if (isArabic) "تصغير" else "Zoom -",
              contentDescription = if (isArabic) "تصغير" else "Zoom Out",
              selected = false,
              testTag = "reader_zoom_out_btn",
              onClick = onZoomOut,
            )
          }
        }
        if (onZoomIn != null) {
          item(key = "zoom_in") {
            ToolIconButton(
              icon = Icons.Default.ZoomIn,
              label = if (isArabic) "تكبير" else "Zoom +",
              contentDescription = if (isArabic) "تكبير" else "Zoom In",
              selected = false,
              testTag = "reader_zoom_in_btn",
              onClick = onZoomIn,
            )
          }
        }
        if (onFitWidth != null) {
          item(key = "fit_width") {
            ToolIconButton(
              icon = Icons.Default.WidthFull,
              label = if (isArabic) "ملء العرض" else "Fit Width",
              contentDescription = if (isArabic) "ملء العرض" else "Fit Width",
              selected = fitMode == FitMode.FIT_WIDTH,
              testTag = "reader_fit_width_btn",
              onClick = onFitWidth,
            )
          }
        }
        if (onFitScreen != null) {
          item(key = "fit_screen") {
            ToolIconButton(
              icon = Icons.Default.FitScreen,
              label = if (isArabic) "ملء الصفحة" else "Fit Page",
              contentDescription = if (isArabic) "ملء الصفحة" else "Fit Page",
              selected = fitMode == FitMode.FIT_SCREEN,
              testTag = "reader_fit_screen_btn",
              onClick = onFitScreen,
            )
          }
        }

        item(key = "div_5") { ToolbarDivider() }

        // Group 6: Palm Rejection, Scroll Lock & Fullscreen
        item(key = "palm_rejection") {
          ToolIconButton(
            icon = Icons.Default.Draw,
            label = if (isArabic) "راحة اليد" else "Palm",
            contentDescription =
              if (stylusOnlyPalmRejection) {
                if (isArabic) "رفض راحة اليد مفعّل (قلم فقط)" else "Stylus-Only Palm Rejection ON"
              } else {
                if (isArabic) "الكتابة بالقلم واللمس" else "Stylus + Touch Ink"
              },
            selected = stylusOnlyPalmRejection,
            testTag = "tool_palm_rejection",
            onClick = onTogglePalmRejection,
          )
        }
        item(key = "scroll_lock") {
          ToolIconButton(
            icon = if (scrollLockedForWriting) Icons.Default.Lock else Icons.Default.LockOpen,
            label = if (isArabic) "قفل" else "Lock",
            contentDescription =
              if (scrollLockedForWriting) {
                if (isArabic) "قفل التمرير أثناء الكتابة" else "Page Scroll Locked While Writing"
              } else {
                if (isArabic) "التمرير مفتوح" else "Page Scroll Unlocked"
              },
            selected = scrollLockedForWriting,
            testTag = "tool_scroll_lock",
            onClick = onToggleScrollLock,
          )
        }
        if (onToggleFullScreen != null && !isFullScreen) {
          item(key = "fullscreen") {
            ToolIconButton(
              icon = Icons.Default.Fullscreen,
              label = if (isArabic) "ملء" else "Full",
              contentDescription = if (isArabic) "ملء الشاشة" else "Fullscreen",
              selected = false,
              testTag = "reader_fullscreen_btn",
              onClick = onToggleFullScreen,
            )
          }
        }
      }
      if (!isFullScreen) {
        Box(
          modifier =
            Modifier.fillMaxWidth()
              .height(1.dp)
              .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        )
      }
    }
  }

  editingPenSlot?.let { slotIdx ->
    val preset = penPresets.getOrNull(slotIdx) ?: penPresets.first()
    PenCustomizationBottomSheet(
      preset = preset,
      isArabic = isArabic,
      onDismiss = { editingPenSlot = null },
      onSave = { updated ->
        onUpdatePenPreset(slotIdx, updated)
        editingPenSlot = null
      },
    )
  }

  if (editingHighlighter) {
    HighlighterCustomizationBottomSheet(
      colorArgb = highlighterColorArgb,
      thicknessDp = highlighterThicknessDp,
      opacity = highlighterOpacity,
      isArabic = isArabic,
      onDismiss = { editingHighlighter = false },
      onSave = { c, t, o ->
        onUpdateHighlighter(c, t, o)
        editingHighlighter = false
      },
    )
  }

  if (showShapePicker) {
    ShapePickerBottomSheet(
      activeShapeType = activeShapeType,
      isArabic = isArabic,
      onDismiss = { showShapePicker = false },
      onSelect = { shape ->
        onSelectShapeType(shape)
        showShapePicker = false
      },
    )
  }
}

@Composable
private fun ToolbarDivider() {
  VerticalDivider(
    modifier = Modifier.height(30.dp).padding(horizontal = 2.dp),
    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.32f),
  )
}

@Composable
private fun PenSlotButton(
  preset: PenPreset,
  selected: Boolean,
  isArabic: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  val bg by
    animateColorAsState(
      targetValue = if (selected) Color(preset.colorArgb).copy(alpha = 0.14f) else Color.Transparent,
      label = "penBg",
    )
  val borderColor =
    if (selected) Color(preset.colorArgb)
    else Color.Transparent

  Surface(
    shape = RoundedCornerShape(10.dp),
    color = bg,
    modifier =
      Modifier.widthIn(min = 52.dp)
        .height(48.dp)
        .minimumInteractiveComponentSize()
        .then(
          if (selected) Modifier.border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
          else Modifier
        )
        .testTag(testTag)
        .clickable(role = Role.Button, onClick = onClick)
        .semantics { contentDescription = "${preset.name} (${preset.penStyle.label})" },
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = iconForPenStyle(preset.penStyle),
          contentDescription = null,
          tint = Color(preset.colorArgb).copy(alpha = preset.opacity.coerceIn(0.45f, 1f)),
          modifier = Modifier.size(18.dp),
        )
        Icon(
          imageVector = Icons.Default.ArrowDropDown,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.size(12.dp),
        )
      }
      Text(
        text = if (isArabic) "قلم ${preset.slotIndex + 1}" else "Pen ${preset.slotIndex + 1}",
        fontSize = 10.sp,
        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
        color = if (selected) Color(preset.colorArgb) else MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Clip,
      )
    }
  }
}

@Composable
private fun ToolIconButton(
  icon: ImageVector,
  label: String = "",
  contentDescription: String,
  selected: Boolean,
  enabled: Boolean = true,
  tintOverride: Color? = null,
  testTag: String,
  onClick: () -> Unit,
) {
  val bg by
    animateColorAsState(
      targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
      label = "toolBg",
    )
  val tint =
    when {
      !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.30f)
      tintOverride != null -> tintOverride
      selected -> MaterialTheme.colorScheme.primary
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  Surface(
    shape = RoundedCornerShape(10.dp),
    color = bg,
    modifier =
      Modifier.widthIn(min = 48.dp)
        .height(48.dp)
        .minimumInteractiveComponentSize()
        .testTag(testTag)
        .clickable(enabled = enabled, role = Role.Button, onClick = onClick),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
    ) {
      Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(19.dp))
      if (label.isNotEmpty()) {
        Text(
          text = label,
          fontSize = 10.sp,
          fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
          color =
            when {
              !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
              selected -> MaterialTheme.colorScheme.primary
              else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
          maxLines = 1,
          overflow = TextOverflow.Clip,
        )
      }
    }
  }
}

private fun iconForPenStyle(style: PenStyle): ImageVector =
  when (style) {
    PenStyle.FOUNTAIN -> Icons.Default.Create
    PenStyle.BALLPOINT -> Icons.Default.Edit
    PenStyle.MARKER -> Icons.Default.Brush
    PenStyle.CALLIGRAPHY -> Icons.Default.ArrowOutward
  }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PenCustomizationBottomSheet(
  preset: PenPreset,
  isArabic: Boolean,
  onDismiss: () -> Unit,
  onSave: (PenPreset) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var colorArgb by remember(preset.slotIndex, preset) { mutableStateOf(preset.colorArgb) }
  var thickness by remember(preset.slotIndex, preset) { mutableFloatStateOf(preset.thicknessDp) }
  var opacity by remember(preset.slotIndex, preset) { mutableFloatStateOf(preset.opacity) }
  var style by remember(preset.slotIndex, preset) { mutableStateOf(preset.penStyle) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 580.dp)
          .align(Alignment.CenterHorizontally)
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp)
          .testTag("pen_customization_sheet"),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Header
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text =
              if (isArabic) "تخصيص القلم ${preset.slotIndex + 1}"
              else "Customize Pen ${preset.slotIndex + 1}",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text =
              if (isArabic) "إعدادات مستقلة لكل قلم"
              else "Independent preset — does not affect other pens",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Surface(
          shape = CircleShape,
          color = Color(colorArgb).copy(alpha = opacity),
          modifier = Modifier.size(28.dp).border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape),
        ) {}
      }

      // Live Stroke Preview Canvas
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        tonalElevation = 1.dp,
        modifier =
          Modifier.fillMaxWidth()
            .height(78.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
      ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
          // Subtle ruled baseline
          drawLine(
            color = Color(0xFFCBD5E1),
            start = Offset(0f, size.height * 0.72f),
            end = Offset(size.width, size.height * 0.72f),
            strokeWidth = 1.dp.toPx(),
          )
          val samplePoints =
            listOf(
              NormalizedPoint(0.05f, 0.62f, 0.7f),
              NormalizedPoint(0.22f, 0.28f, 0.9f),
              NormalizedPoint(0.42f, 0.68f, 1.0f),
              NormalizedPoint(0.64f, 0.26f, 0.95f),
              NormalizedPoint(0.84f, 0.58f, 0.85f),
              NormalizedPoint(0.95f, 0.42f, 0.75f),
            )
          drawPenStyleStroke(
            points = samplePoints,
            color = Color(colorArgb),
            strokeWidthPx = thickness.dp.toPx(),
            opacity = opacity,
            penStyle = style,
            dashed = false,
          )
        }
      }

      // Color Selection
      Text(if (isArabic) "اللون" else "Ink Color", style = MaterialTheme.typography.labelLarge)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(penColorPalette, key = { it }) { argb ->
          val isChosen = colorArgb == argb
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(44.dp)
                .clip(CircleShape)
                .background(Color(argb))
                .border(
                  width = if (isChosen) 3.dp else 1.dp,
                  color = if (isChosen) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.6f),
                  shape = CircleShape,
                )
                .clickable { colorArgb = argb },
          ) {
            if (isChosen) {
              Icon(Icons.Default.Check, contentDescription = "Selected color", tint = Color.White, modifier = Modifier.size(18.dp))
            }
          }
        }
      }

      // Thickness
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(if (isArabic) "السماكة" else "Stroke Thickness", style = MaterialTheme.typography.labelLarge)
        Text("${"%.1f".format(thickness)} dp", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
      }
      Slider(
        value = thickness,
        onValueChange = { thickness = it },
        valueRange = 1f..14f,
        modifier = Modifier.testTag("pen_thickness_slider"),
      )

      // Opacity
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(if (isArabic) "الشفافية" else "Opacity", style = MaterialTheme.typography.labelLarge)
        Text("${(opacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
      }
      Slider(
        value = opacity,
        onValueChange = { opacity = it },
        valueRange = 0.2f..1.0f,
        modifier = Modifier.testTag("pen_opacity_slider"),
      )

      // Stroke Style
      Text(if (isArabic) "نمط القلم" else "Stroke Style", style = MaterialTheme.typography.labelLarge)
      LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(PenStyle.entries) { st ->
          FilterChip(
            selected = style == st,
            onClick = { style = st },
            leadingIcon = { Icon(iconForPenStyle(st), contentDescription = null, modifier = Modifier.size(16.dp)) },
            label = { Text(st.label) },
          )
        }
      }

      // Apply / Cancel Actions
      Row(
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        OutlinedButton(
          onClick = onDismiss,
          modifier = Modifier.weight(1f).testTag("pen_config_cancel_btn"),
        ) {
          Text(if (isArabic) "إلغاء" else "Cancel")
        }
        Button(
          onClick = {
            onSave(
              preset.copy(
                colorArgb = colorArgb,
                thicknessDp = thickness,
                opacity = opacity,
                penStyle = style,
              )
            )
          },
          modifier = Modifier.weight(1.3f).testTag("pen_config_save_btn"),
        ) {
          Text(if (isArabic) "حفظ القلم ${preset.slotIndex + 1}" else "Apply Pen ${preset.slotIndex + 1}")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HighlighterCustomizationBottomSheet(
  colorArgb: Long,
  thicknessDp: Float,
  opacity: Float,
  isArabic: Boolean,
  onDismiss: () -> Unit,
  onSave: (Long, Float, Float) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var c by remember(colorArgb) { mutableStateOf(colorArgb) }
  var t by remember(thicknessDp) { mutableFloatStateOf(thicknessDp) }
  var o by remember(opacity) { mutableFloatStateOf(opacity) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 560.dp)
          .align(Alignment.CenterHorizontally)
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Text(
        text = if (isArabic) "إعدادات التظليل" else "Highlighter Settings",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        modifier =
          Modifier.fillMaxWidth()
            .height(64.dp)
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
      ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
          drawLine(
            color = Color(c).copy(alpha = o.coerceIn(0.15f, 0.75f)),
            start = Offset(0f, size.height / 2f),
            end = Offset(size.width, size.height / 2f),
            strokeWidth = t.dp.toPx(),
            cap = StrokeCap.Square,
          )
        }
      }
      LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(highlighterPalette, key = { it }) { argb ->
          val selected = c == argb
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(44.dp)
                .clip(CircleShape)
                .background(Color(argb).copy(alpha = 0.85f))
                .border(
                  width = if (selected) 3.dp else 1.dp,
                  color = if (selected) MaterialTheme.colorScheme.primary else Color.Gray,
                  shape = CircleShape,
                )
                .clickable { c = argb },
          ) {
            if (selected) {
              Icon(Icons.Default.Check, contentDescription = "Selected highlighter color", tint = Color.Black, modifier = Modifier.size(18.dp))
            }
          }
        }
      }
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(if (isArabic) "العرض" else "Width", style = MaterialTheme.typography.labelLarge)
        Text("${t.roundToInt()} dp", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
      }
      Slider(value = t, onValueChange = { t = it }, valueRange = 10f..40f)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(if (isArabic) "الشفافية" else "Opacity", style = MaterialTheme.typography.labelLarge)
        Text("${(o * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
      }
      Slider(value = o, onValueChange = { o = it }, valueRange = 0.15f..0.75f)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
          Text(if (isArabic) "إلغاء" else "Cancel")
        }
        Button(onClick = { onSave(c, t, o) }, modifier = Modifier.weight(1.3f)) {
          Text(if (isArabic) "تطبيق" else "Apply")
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ShapePickerBottomSheet(
  activeShapeType: ShapeType,
  isArabic: Boolean,
  onDismiss: () -> Unit,
  onSelect: (ShapeType) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .widthIn(max = 520.dp)
          .align(Alignment.CenterHorizontally)
          .padding(horizontal = 20.dp)
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Text(
        text = if (isArabic) "اختر الشكل الهندسي" else "Select Annotation Shape",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        ShapeType.entries.forEach { shape ->
          FilterChip(
            selected = activeShapeType == shape,
            onClick = { onSelect(shape) },
            label = { Text(shape.label) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
fun PdfAnnotatedPageCanvas(
  pageIndex: Int,
  bitmap: Bitmap?,
  annotations: List<PageAnnotationEntity>,
  selectedAnnotationIds: Set<String>,
  activeTool: ReaderTool,
  activeShapeType: ShapeType,
  penPresets: List<PenPreset>,
  highlighterColorArgb: Long,
  highlighterThicknessDp: Float,
  highlighterOpacity: Float,
  stylusOnlyPalmRejection: Boolean,
  isArabic: Boolean = false,
  modifier: Modifier = Modifier,
  onStrokeComplete: (List<NormalizedPoint>) -> Unit,
  onShapeComplete: (NormalizedPoint, NormalizedPoint, ShapeType) -> Unit,
  onEraseAt: (NormalizedPoint) -> Unit,
  onLassoComplete: (List<NormalizedPoint>) -> Unit,
  onMoveSelected: (Float, Float) -> Unit,
  onRequestAddTextNote: (Float, Float, Boolean) -> Unit,
) {
  val aspect =
    if (bitmap != null && bitmap.height > 0) bitmap.width.toFloat() / bitmap.height.toFloat()
    else 0.707f

  val livePoints = remember { mutableStateListOf<NormalizedPoint>() }
  var shapeStart by remember { mutableStateOf<NormalizedPoint?>(null) }
  var shapeEnd by remember { mutableStateOf<NormalizedPoint?>(null) }
  var dragAccumX by remember { mutableFloatStateOf(0f) }
  var dragAccumY by remember { mutableFloatStateOf(0f) }

  // Force LTR coordinate space inside PDF canvas so normalized annotations and offsets never invert in Arabic RTL UI
  CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
    BoxWithConstraints(
      modifier = modifier.aspectRatio(aspect).background(Color.White).clip(RoundedCornerShape(4.dp))
    ) {
      if (bitmap != null && !bitmap.isRecycled) {
        Image(
          bitmap = bitmap.asImageBitmap(),
          contentDescription = "PDF Page ${pageIndex + 1}",
          contentScale = ContentScale.FillBounds,
          modifier = Modifier.fillMaxSize(),
        )
      } else {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
          Text(
            text = if (isArabic) "جارٍ عرض الصفحة ${pageIndex + 1}..." else "Rendering page ${pageIndex + 1}...",
            color = Color.Gray,
          )
        }
      }

      val canvasModifier =
        if (activeTool == ReaderTool.PAN_SELECT) {
          Modifier.fillMaxSize()
        } else {
          Modifier.fillMaxSize().pointerInput(
            activeTool,
            activeShapeType,
            stylusOnlyPalmRejection,
            selectedAnnotationIds,
          ) {
            awaitEachGesture {
              val down = awaitFirstDown(requireUnconsumed = false)
              if (stylusOnlyPalmRejection && down.type != PointerType.Stylus) {
                return@awaitEachGesture
              }
              val w = size.width.toFloat().coerceAtLeast(1f)
              val h = size.height.toFloat().coerceAtLeast(1f)
              fun toNorm(pos: Offset, pressure: Float = 1f) =
                NormalizedPoint((pos.x / w).coerceIn(0f, 1f), (pos.y / h).coerceIn(0f, 1f), pressure)

              val startPt = toNorm(down.position, down.pressure)

              when (activeTool) {
                ReaderTool.TEXT_COMMENT -> {
                  down.consume()
                  onRequestAddTextNote(startPt.x, startPt.y, false)
                  return@awaitEachGesture
                }
                ReaderTool.STICKY_NOTE -> {
                  down.consume()
                  onRequestAddTextNote(startPt.x, startPt.y, true)
                  return@awaitEachGesture
                }
                ReaderTool.ERASER -> {
                  down.consume()
                  onEraseAt(startPt)
                }
                ReaderTool.SHAPE -> {
                  down.consume()
                  shapeStart = startPt
                  shapeEnd = startPt
                }
                ReaderTool.LASSO -> {
                  down.consume()
                  if (selectedAnnotationIds.isNotEmpty()) {
                    dragAccumX = 0f
                    dragAccumY = 0f
                  } else {
                    livePoints.clear()
                    livePoints.add(startPt)
                  }
                }
                else -> {
                  down.consume()
                  livePoints.clear()
                  livePoints.add(startPt)
                }
              }

              var lastPos = down.position
              while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                  change.consume()
                  break
                }
                change.consume()
                val curPt = toNorm(change.position, change.pressure)
                when (activeTool) {
                  ReaderTool.ERASER -> onEraseAt(curPt)
                  ReaderTool.SHAPE -> shapeEnd = curPt
                  ReaderTool.LASSO -> {
                    if (selectedAnnotationIds.isNotEmpty()) {
                      dragAccumX += (change.position.x - lastPos.x) / w
                      dragAccumY += (change.position.y - lastPos.y) / h
                    } else {
                      livePoints.add(curPt)
                    }
                  }
                  else -> livePoints.add(curPt)
                }
                lastPos = change.position
              }

              when (activeTool) {
                ReaderTool.SHAPE -> {
                  val s = shapeStart
                  val e = shapeEnd
                  if (s != null && e != null) onShapeComplete(s, e, activeShapeType)
                  shapeStart = null
                  shapeEnd = null
                }
                ReaderTool.LASSO -> {
                  if (selectedAnnotationIds.isNotEmpty()) {
                    if (abs(dragAccumX) > 0.005f || abs(dragAccumY) > 0.005f) {
                      onMoveSelected(dragAccumX, dragAccumY)
                    }
                    dragAccumX = 0f
                    dragAccumY = 0f
                  } else {
                    if (livePoints.size >= 3) onLassoComplete(livePoints.toList())
                    livePoints.clear()
                  }
                }
                ReaderTool.ERASER -> Unit
                else -> {
                  if (livePoints.size >= 2) onStrokeComplete(livePoints.toList())
                  livePoints.clear()
                }
              }
            }
          }
        }

      Canvas(modifier = canvasModifier) {
        // 1. Saved annotations for this page
        annotations.forEach { ann ->
          val isSelected = ann.id in selectedAnnotationIds
          drawSavedAnnotation(ann, isSelected)
        }

        // 2. Live stroke preview
        if (livePoints.size >= 2) {
          if (activeTool == ReaderTool.LASSO) {
            drawPenStyleStroke(
              points = livePoints,
              color = Color(0xFF0284C7),
              strokeWidthPx = 2.5.dp.toPx(),
              opacity = 0.9f,
              penStyle = PenStyle.BALLPOINT,
              dashed = true,
            )
          } else {
            val preview =
              previewStyle(
                activeTool,
                penPresets,
                highlighterColorArgb,
                highlighterThicknessDp,
                highlighterOpacity,
              )
            drawPenStyleStroke(
              points = livePoints,
              color = Color(preview.colorArgb),
              strokeWidthPx = preview.thicknessDp.dp.toPx(),
              opacity = preview.opacity,
              penStyle = preview.penStyle,
              dashed = false,
            )
          }
        }

        // 3. Live shape preview
        val s = shapeStart
        val e = shapeEnd
        if (s != null && e != null) {
          val shapePen = activePenOrFirst(activeTool, penPresets)
          drawShapeGeometry(
            shapeType = activeShapeType,
            x1 = s.x * size.width,
            y1 = s.y * size.height,
            x2 = e.x * size.width,
            y2 = e.y * size.height,
            color = Color(shapePen.colorArgb).copy(alpha = shapePen.opacity),
            strokeWidthPx = shapePen.thicknessDp.dp.toPx(),
          )
        }
      }

      // Render crisp interactive Sticky Notes & Text Comments overlay
      annotations
        .filter {
          it.type == AnnotationType.STICKY_NOTE.name || it.type == AnnotationType.TEXT_COMMENT.name
        }
        .forEach { noteAnn ->
          val isSticky = noteAnn.type == AnnotationType.STICKY_NOTE.name
          val xPx = (noteAnn.xNorm * constraints.maxWidth).roundToInt()
          val yPx = (noteAnn.yNorm * constraints.maxHeight).roundToInt()
          Surface(
            shape = RoundedCornerShape(if (isSticky) 8.dp else 4.dp),
            color = if (isSticky) Color(0xFFFEF3C7) else Color(0xFFE0F2FE).copy(alpha = 0.94f),
            shadowElevation = if (isSticky) 3.dp else 0.dp,
            modifier =
              Modifier.offset { IntOffset(xPx, yPx) }
                .border(
                  1.dp,
                  if (noteAnn.id in selectedAnnotationIds) Color(0xFF0284C7)
                  else if (isSticky) Color(0xFFF59E0B)
                  else Color(0xFF0284C7).copy(alpha = 0.5f),
                  RoundedCornerShape(if (isSticky) 8.dp else 4.dp),
                )
                .padding(horizontal = 6.dp, vertical = 4.dp),
          ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
              if (isSticky) {
                Icon(
                  Icons.AutoMirrored.Filled.StickyNote2,
                  contentDescription = "Sticky note",
                  tint = Color(0xFFD97706),
                  modifier = Modifier.size(14.dp),
                )
              }
              Text(
                text = noteAnn.textContent,
                color = Color(0xFF0F172A),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
              )
            }
          }
        }
    }
  }
}

private data class PreviewStyleSpec(
  val colorArgb: Long,
  val thicknessDp: Float,
  val opacity: Float,
  val penStyle: PenStyle,
)

private fun activePenOrFirst(tool: ReaderTool, penPresets: List<PenPreset>): PenPreset {
  val idx =
    when (tool) {
      ReaderTool.PEN_1 -> 0
      ReaderTool.PEN_2 -> 1
      ReaderTool.PEN_3 -> 2
      ReaderTool.PEN_4 -> 3
      else -> 0
    }
  return penPresets.getOrElse(idx) { penPresets.first() }
}

private fun previewStyle(
  tool: ReaderTool,
  penPresets: List<PenPreset>,
  highlighterColorArgb: Long,
  highlighterThicknessDp: Float,
  highlighterOpacity: Float,
): PreviewStyleSpec =
  when (tool) {
    ReaderTool.PEN_1,
    ReaderTool.PEN_2,
    ReaderTool.PEN_3,
    ReaderTool.PEN_4 -> {
      val p = activePenOrFirst(tool, penPresets)
      PreviewStyleSpec(p.colorArgb, p.thicknessDp, p.opacity, p.penStyle)
    }
    ReaderTool.HIGHLIGHTER ->
      PreviewStyleSpec(highlighterColorArgb, highlighterThicknessDp, highlighterOpacity, PenStyle.MARKER)
    ReaderTool.UNDERLINE -> PreviewStyleSpec(0xFF0284C7, 3f, 1f, PenStyle.BALLPOINT)
    ReaderTool.STRIKETHROUGH -> PreviewStyleSpec(0xFFDC2626, 3f, 0.95f, PenStyle.BALLPOINT)
    else -> PreviewStyleSpec(0xFF0F2942, 3f, 1f, PenStyle.BALLPOINT)
  }

private fun DrawScope.drawSavedAnnotation(ann: PageAnnotationEntity, isSelected: Boolean) {
  val color = Color(ann.colorArgb)
  val type = runCatching { AnnotationType.valueOf(ann.type) }.getOrNull() ?: AnnotationType.INK
  val strokePx = ann.strokeWidth.dp.toPx()
  val penStyle =
    when (type) {
      AnnotationType.HIGHLIGHTER -> PenStyle.MARKER
      else -> runCatching { PenStyle.valueOf(ann.penStyle) }.getOrDefault(PenStyle.BALLPOINT)
    }

  when (type) {
    AnnotationType.INK,
    AnnotationType.HIGHLIGHTER,
    AnnotationType.UNDERLINE,
    AnnotationType.STRIKETHROUGH -> {
      val pts = PdfAnnotationCodec.decodePoints(ann.pointsJson)
      drawPenStyleStroke(pts, color, strokePx, ann.opacity, penStyle, dashed = isSelected)
    }
    AnnotationType.SHAPE -> {
      val shape = runCatching { ShapeType.valueOf(ann.shapeType) }.getOrDefault(ShapeType.RECTANGLE)
      drawShapeGeometry(
        shapeType = shape,
        x1 = ann.xNorm * size.width,
        y1 = ann.yNorm * size.height,
        x2 = (ann.xNorm + ann.widthNorm) * size.width,
        y2 = (ann.yNorm + ann.heightNorm) * size.height,
        color = color.copy(alpha = ann.opacity.coerceIn(0.08f, 1f)),
        strokeWidthPx = strokePx,
      )
    }
    AnnotationType.TEXT_COMMENT,
    AnnotationType.STICKY_NOTE -> Unit
  }
}

private fun DrawScope.drawPenStyleStroke(
  points: List<NormalizedPoint>,
  color: Color,
  strokeWidthPx: Float,
  opacity: Float,
  penStyle: PenStyle,
  dashed: Boolean,
) {
  if (points.size < 2) return
  val path = Path()
  path.moveTo(points.first().x * size.width, points.first().y * size.height)
  for (i in 1 until points.size) {
    val prev = points[i - 1]
    val cur = points[i]
    val mx = ((prev.x + cur.x) / 2f) * size.width
    val my = ((prev.y + cur.y) / 2f) * size.height
    path.quadraticTo(prev.x * size.width, prev.y * size.height, mx, my)
  }
  val last = points.last()
  path.lineTo(last.x * size.width, last.y * size.height)

  val cap =
    when (penStyle) {
      PenStyle.MARKER -> StrokeCap.Square
      PenStyle.CALLIGRAPHY -> StrokeCap.Butt
      PenStyle.FOUNTAIN,
      PenStyle.BALLPOINT -> StrokeCap.Round
    }
  val join =
    when (penStyle) {
      PenStyle.MARKER -> StrokeJoin.Bevel
      else -> StrokeJoin.Round
    }
  val effectiveAlpha = opacity.coerceIn(0.08f, 1f)
  val effect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) else null

  drawPath(
    path = path,
    color = color.copy(alpha = effectiveAlpha),
    style =
      Stroke(
        width = strokeWidthPx,
        cap = cap,
        join = join,
        pathEffect = effect,
      ),
  )

  if (penStyle == PenStyle.CALLIGRAPHY && !dashed) {
    val nibOffset = (strokeWidthPx * 0.28f).coerceAtLeast(1.2f)
    val ribbonPath = Path()
    ribbonPath.moveTo(points.first().x * size.width + nibOffset, points.first().y * size.height - nibOffset)
    for (i in 1 until points.size) {
      val prev = points[i - 1]
      val cur = points[i]
      val mx = ((prev.x + cur.x) / 2f) * size.width + nibOffset
      val my = ((prev.y + cur.y) / 2f) * size.height - nibOffset
      ribbonPath.quadraticTo(prev.x * size.width + nibOffset, prev.y * size.height - nibOffset, mx, my)
    }
    ribbonPath.lineTo(last.x * size.width + nibOffset, last.y * size.height - nibOffset)
    drawPath(
      path = ribbonPath,
      color = color.copy(alpha = (effectiveAlpha * 0.55f).coerceIn(0.05f, 1f)),
      style = Stroke(width = strokeWidthPx * 0.6f, cap = StrokeCap.Butt, join = StrokeJoin.Round),
    )
  }
}

private fun DrawScope.drawShapeGeometry(
  shapeType: ShapeType,
  x1: Float,
  y1: Float,
  x2: Float,
  y2: Float,
  color: Color,
  strokeWidthPx: Float,
) {
  val left = minOf(x1, x2)
  val top = minOf(y1, y2)
  val w = abs(x2 - x1)
  val h = abs(y2 - y1)
  when (shapeType) {
    ShapeType.RECTANGLE ->
      drawRect(color = color, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(strokeWidthPx))
    ShapeType.OVAL ->
      drawOval(color = color, topLeft = Offset(left, top), size = Size(w, h), style = Stroke(strokeWidthPx))
    ShapeType.LINE ->
      drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
    ShapeType.ARROW -> {
      drawLine(color = color, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
      val angle = atan2((y2 - y1).toDouble(), (x2 - x1).toDouble())
      val headLen = 18.dp.toPx().toDouble()
      val ax1 = (x2 - headLen * cos(angle - Math.PI / 6)).toFloat()
      val ay1 = (y2 - headLen * sin(angle - Math.PI / 6)).toFloat()
      val ax2 = (x2 - headLen * cos(angle + Math.PI / 6)).toFloat()
      val ay2 = (y2 - headLen * sin(angle + Math.PI / 6)).toFloat()
      drawLine(color = color, start = Offset(x2, y2), end = Offset(ax1, ay1), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
      drawLine(color = color, start = Offset(x2, y2), end = Offset(ax2, ay2), strokeWidth = strokeWidthPx, cap = StrokeCap.Round)
    }
  }
}
