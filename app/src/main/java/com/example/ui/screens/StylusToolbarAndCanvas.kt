package com.example.ui.screens

import android.graphics.Bitmap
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.ArrowOutward
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.BorderColor
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FormatStrikethrough
import androidx.compose.material.icons.filled.FormatUnderlined
import androidx.compose.material.icons.filled.Gesture
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.PanTool
import androidx.compose.material.icons.filled.StickyNote2
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.AnnotationType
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
  )

private val highlighterPalette =
  listOf(
    0x80FDE047L,
    0x8067E8F9L,
    0x806EE7B7L,
    0x80FCA5A5L,
    0x80FDBA74L,
  )

@Composable
fun TwoRowStylusToolbar(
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
  onSelectTool: (ReaderTool) -> Unit,
  onSelectShapeType: (ShapeType) -> Unit,
  onUpdatePenPreset: (Int, PenPreset) -> Unit,
  onUpdateHighlighter: (Long, Float, Float) -> Unit,
  onTogglePalmRejection: () -> Unit,
  onToggleScrollLock: () -> Unit,
  onUndo: () -> Unit,
  onRedo: () -> Unit,
  onDeleteSelected: () -> Unit,
) {
  var editingPenSlot by remember { mutableStateOf<Int?>(null) }
  var editingHighlighter by remember { mutableStateOf(false) }
  var showShapePicker by remember { mutableStateOf(false) }

  Surface(
    tonalElevation = 4.dp,
    shadowElevation = 4.dp,
    color = MaterialTheme.colorScheme.surface,
    shape = RoundedCornerShape(16.dp),
    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
  ) {
    Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
      // ROW 1: Navigation, 4 Independent Pens, Highlighter, Eraser, Lasso
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        item {
          ToolIconButton(
            icon = Icons.Default.PanTool,
            contentDescription = "Pan & Navigate",
            selected = activeTool == ReaderTool.PAN_SELECT,
            testTag = "tool_pan",
            onClick = { onSelectTool(ReaderTool.PAN_SELECT) },
          )
        }
        items(penPresets, key = { it.slotIndex }) { preset ->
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
        item {
          ToolIconButton(
            icon = Icons.Default.BorderColor,
            contentDescription = "Highlighter",
            selected = activeTool == ReaderTool.HIGHLIGHTER,
            tintOverride = Color(highlighterColorArgb).copy(alpha = 1f),
            testTag = "tool_highlighter",
            onClick = {
              if (activeTool == ReaderTool.HIGHLIGHTER) editingHighlighter = true
              else onSelectTool(ReaderTool.HIGHLIGHTER)
            },
          )
        }
        item {
          ToolIconButton(
            icon = Icons.Default.AutoFixNormal,
            contentDescription = "Eraser",
            selected = activeTool == ReaderTool.ERASER,
            testTag = "tool_eraser",
            onClick = { onSelectTool(ReaderTool.ERASER) },
          )
        }
        item {
          ToolIconButton(
            icon = Icons.Default.Gesture,
            contentDescription = "Lasso Select & Move",
            selected = activeTool == ReaderTool.LASSO,
            testTag = "tool_lasso",
            onClick = { onSelectTool(ReaderTool.LASSO) },
          )
        }
      }

      // ROW 2: Shapes, Underline, Strike, Text Comment, Sticky Note, Undo/Redo, Palm & Scroll Lock
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        item {
          ToolIconButton(
            icon = Icons.Default.Category,
            contentDescription = "Shape (${activeShapeType.label})",
            selected = activeTool == ReaderTool.SHAPE,
            testTag = "tool_shape",
            onClick = {
              if (activeTool == ReaderTool.SHAPE) showShapePicker = true
              else onSelectTool(ReaderTool.SHAPE)
            },
          )
        }
        item {
          ToolIconButton(
            icon = Icons.Default.FormatUnderlined,
            contentDescription = "Underline",
            selected = activeTool == ReaderTool.UNDERLINE,
            testTag = "tool_underline",
            onClick = { onSelectTool(ReaderTool.UNDERLINE) },
          )
        }
        item {
          ToolIconButton(
            icon = Icons.Default.FormatStrikethrough,
            contentDescription = "Strike-through",
            selected = activeTool == ReaderTool.STRIKETHROUGH,
            testTag = "tool_strikethrough",
            onClick = { onSelectTool(ReaderTool.STRIKETHROUGH) },
          )
        }
        item {
          ToolIconButton(
            icon = Icons.Default.AddComment,
            contentDescription = "Text Comment",
            selected = activeTool == ReaderTool.TEXT_COMMENT,
            testTag = "tool_text_comment",
            onClick = { onSelectTool(ReaderTool.TEXT_COMMENT) },
          )
        }
        item {
          ToolIconButton(
            icon = Icons.Default.StickyNote2,
            contentDescription = "Sticky Note",
            selected = activeTool == ReaderTool.STICKY_NOTE,
            testTag = "tool_sticky_note",
            onClick = { onSelectTool(ReaderTool.STICKY_NOTE) },
          )
        }
        item {
          ToolIconButton(
            icon = Icons.AutoMirrored.Filled.Undo,
            contentDescription = "Undo",
            selected = false,
            enabled = canUndo,
            testTag = "tool_undo",
            onClick = onUndo,
          )
        }
        item {
          ToolIconButton(
            icon = Icons.AutoMirrored.Filled.Redo,
            contentDescription = "Redo",
            selected = false,
            enabled = canRedo,
            testTag = "tool_redo",
            onClick = onRedo,
          )
        }
        if (hasLassoSelection) {
          item {
            ToolIconButton(
              icon = Icons.Default.DeleteSweep,
              contentDescription = "Delete Selected Annotations",
              selected = true,
              tintOverride = MaterialTheme.colorScheme.error,
              testTag = "tool_delete_selected",
              onClick = onDeleteSelected,
            )
          }
        }
        item {
          ToolIconButton(
            icon = Icons.Default.Draw,
            contentDescription = if (stylusOnlyPalmRejection) "Stylus-Only Palm Rejection ON" else "Stylus + Touch Ink",
            selected = stylusOnlyPalmRejection,
            testTag = "tool_palm_rejection",
            onClick = onTogglePalmRejection,
          )
        }
        item {
          ToolIconButton(
            icon = if (scrollLockedForWriting) Icons.Default.Lock else Icons.Default.LockOpen,
            contentDescription = if (scrollLockedForWriting) "Page Scroll Locked While Writing" else "Page Scroll Unlocked",
            selected = scrollLockedForWriting,
            testTag = "tool_scroll_lock",
            onClick = onToggleScrollLock,
          )
        }
        if (activeTool in listOf(ReaderTool.PEN_1, ReaderTool.PEN_2, ReaderTool.PEN_3, ReaderTool.PEN_4)) {
          item {
            val slotIdx =
              when (activeTool) {
                ReaderTool.PEN_1 -> 0
                ReaderTool.PEN_2 -> 1
                ReaderTool.PEN_3 -> 2
                else -> 3
              }
            ToolIconButton(
              icon = Icons.Default.Tune,
              contentDescription = "Customize Active Pen",
              selected = false,
              testTag = "tool_customize_pen",
              onClick = { editingPenSlot = slotIdx },
            )
          }
        }
      }
    }
  }

  editingPenSlot?.let { slotIdx ->
    val preset = penPresets[slotIdx]
    IndependentPenConfigDialog(
      preset = preset,
      onDismiss = { editingPenSlot = null },
      onSave = { updated ->
        onUpdatePenPreset(slotIdx, updated)
        editingPenSlot = null
      },
    )
  }

  if (editingHighlighter) {
    HighlighterConfigDialog(
      colorArgb = highlighterColorArgb,
      thicknessDp = highlighterThicknessDp,
      opacity = highlighterOpacity,
      onDismiss = { editingHighlighter = false },
      onSave = { c, t, o ->
        onUpdateHighlighter(c, t, o)
        editingHighlighter = false
      },
    )
  }

  if (showShapePicker) {
    AlertDialog(
      onDismissRequest = { showShapePicker = false },
      title = { Text("Select Shape") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          ShapeType.entries.forEach { shape ->
            FilterChip(
              selected = activeShapeType == shape,
              onClick = {
                onSelectShapeType(shape)
                showShapePicker = false
              },
              label = { Text(shape.label) },
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }
      },
      confirmButton = { TextButton(onClick = { showShapePicker = false }) { Text("Close") } },
    )
  }
}

@Composable
private fun PenSlotButton(
  preset: PenPreset,
  selected: Boolean,
  testTag: String,
  onClick: () -> Unit,
) {
  val bg = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
  val border = if (selected) Color(preset.colorArgb) else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = bg,
    modifier =
      Modifier.size(48.dp)
        .border(if (selected) 2.dp else 1.dp, border, RoundedCornerShape(12.dp))
        .testTag(testTag)
        .clickable(onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(
        imageVector =
          when (preset.penStyle) {
            PenStyle.FOUNTAIN -> Icons.Default.Create
            PenStyle.BALLPOINT -> Icons.Default.Edit
            PenStyle.MARKER -> Icons.Default.Brush
            PenStyle.CALLIGRAPHY -> Icons.Default.ArrowOutward
          },
        contentDescription = "${preset.name} (${preset.penStyle.label})",
        tint = Color(preset.colorArgb),
        modifier = Modifier.size(22.dp),
      )
      Box(
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .padding(4.dp)
            .size(10.dp)
            .clip(CircleShape)
            .background(Color(preset.colorArgb))
      )
    }
  }
}

@Composable
private fun ToolIconButton(
  icon: ImageVector,
  contentDescription: String,
  selected: Boolean,
  enabled: Boolean = true,
  tintOverride: Color? = null,
  testTag: String,
  onClick: () -> Unit,
) {
  val bg =
    when {
      selected -> MaterialTheme.colorScheme.primaryContainer
      else -> Color.Transparent
    }
  val tint =
    when {
      !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f)
      tintOverride != null -> tintOverride
      selected -> MaterialTheme.colorScheme.primary
      else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = bg,
    modifier =
      Modifier.size(48.dp)
        .testTag(testTag)
        .clickable(enabled = enabled, onClick = onClick),
  ) {
    Box(contentAlignment = Alignment.Center) {
      Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(22.dp))
    }
  }
}

@Composable
private fun IndependentPenConfigDialog(
  preset: PenPreset,
  onDismiss: () -> Unit,
  onSave: (PenPreset) -> Unit,
) {
  var colorArgb by remember(preset.slotIndex) { mutableStateOf(preset.colorArgb) }
  var thickness by remember(preset.slotIndex) { mutableFloatStateOf(preset.thicknessDp) }
  var opacity by remember(preset.slotIndex) { mutableFloatStateOf(preset.opacity) }
  var style by remember(preset.slotIndex) { mutableStateOf(preset.penStyle) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Pen ${preset.slotIndex + 1} Settings (Independent)") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Color", style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          penColorPalette.forEach { argb ->
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .background(Color(argb))
                  .border(
                    width = if (colorArgb == argb) 3.dp else 1.dp,
                    color = if (colorArgb == argb) MaterialTheme.colorScheme.primary else Color.Gray,
                    shape = CircleShape,
                  )
                  .clickable { colorArgb = argb }
            )
          }
        }
        Text("Thickness: ${"%.1f".format(thickness)} dp")
        Slider(value = thickness, onValueChange = { thickness = it }, valueRange = 1f..14f)
        Text("Opacity: ${(opacity * 100).roundToInt()}%")
        Slider(value = opacity, onValueChange = { opacity = it }, valueRange = 0.2f..1.0f)
        Text("Pen Type", style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          items(PenStyle.entries) { st ->
            FilterChip(selected = style == st, onClick = { style = st }, label = { Text(st.label) })
          }
        }
      }
    },
    confirmButton = {
      Button(onClick = {
        onSave(
          preset.copy(
            colorArgb = colorArgb,
            thicknessDp = thickness,
            opacity = opacity,
            penStyle = style,
          )
        )
      }) {
        Text("Save Pen ${preset.slotIndex + 1}")
      }
    },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
}

@Composable
private fun HighlighterConfigDialog(
  colorArgb: Long,
  thicknessDp: Float,
  opacity: Float,
  onDismiss: () -> Unit,
  onSave: (Long, Float, Float) -> Unit,
) {
  var c by remember { mutableStateOf(colorArgb) }
  var t by remember { mutableFloatStateOf(thicknessDp) }
  var o by remember { mutableFloatStateOf(opacity) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("Highlighter Settings") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          highlighterPalette.forEach { argb ->
            Box(
              modifier =
                Modifier.size(34.dp)
                  .clip(CircleShape)
                  .background(Color(argb).copy(alpha = 0.85f))
                  .border(
                    width = if (c == argb) 3.dp else 1.dp,
                    color = if (c == argb) MaterialTheme.colorScheme.primary else Color.Gray,
                    shape = CircleShape,
                  )
                  .clickable { c = argb }
            )
          }
        }
        Text("Width: ${t.roundToInt()} dp")
        Slider(value = t, onValueChange = { t = it }, valueRange = 10f..40f)
        Text("Opacity: ${(o * 100).roundToInt()}%")
        Slider(value = o, onValueChange = { o = it }, valueRange = 0.15f..0.75f)
      }
    },
    confirmButton = { Button(onClick = { onSave(c, t, o) }) { Text("Save") } },
    dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
  )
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
        Text("Rendering page ${pageIndex + 1}...", color = Color.Gray)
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
          drawStrokePoints(
            points = livePoints,
            color = Color(0xFF0284C7),
            strokeWidthPx = 2.5.dp.toPx(),
            opacity = 0.9f,
            dashed = true,
          )
        } else {
          val (col, widthDp, op) = previewStyle(
            activeTool,
            penPresets,
            highlighterColorArgb,
            highlighterThicknessDp,
            highlighterOpacity,
          )
          drawStrokePoints(livePoints, Color(col), widthDp.dp.toPx(), op, dashed = false)
        }
      }

      // 3. Live shape preview
      val s = shapeStart
      val e = shapeEnd
      if (s != null && e != null) {
        drawShapeGeometry(
          shapeType = activeShapeType,
          x1 = s.x * size.width,
          y1 = s.y * size.height,
          x2 = e.x * size.width,
          y2 = e.y * size.height,
          color = Color(penPresets.first().colorArgb),
          strokeWidthPx = penPresets.first().thicknessDp.dp.toPx(),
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
                Icons.Default.StickyNote2,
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

private fun previewStyle(
  tool: ReaderTool,
  penPresets: List<PenPreset>,
  highlighterColorArgb: Long,
  highlighterThicknessDp: Float,
  highlighterOpacity: Float,
): Triple<Long, Float, Float> =
  when (tool) {
    ReaderTool.PEN_1 -> Triple(penPresets[0].colorArgb, penPresets[0].thicknessDp, penPresets[0].opacity)
    ReaderTool.PEN_2 -> Triple(penPresets[1].colorArgb, penPresets[1].thicknessDp, penPresets[1].opacity)
    ReaderTool.PEN_3 -> Triple(penPresets[2].colorArgb, penPresets[2].thicknessDp, penPresets[2].opacity)
    ReaderTool.PEN_4 -> Triple(penPresets[3].colorArgb, penPresets[3].thicknessDp, penPresets[3].opacity)
    ReaderTool.HIGHLIGHTER -> Triple(highlighterColorArgb, highlighterThicknessDp, highlighterOpacity)
    ReaderTool.UNDERLINE -> Triple(0xFF0284C7, 3f, 1f)
    ReaderTool.STRIKETHROUGH -> Triple(0xFFDC2626, 3f, 0.95f)
    else -> Triple(0xFF0F2942, 3f, 1f)
  }

private fun DrawScope.drawSavedAnnotation(ann: PageAnnotationEntity, isSelected: Boolean) {
  val color = Color(ann.colorArgb).copy(alpha = ann.opacity.coerceIn(0.08f, 1f))
  val type = runCatching { AnnotationType.valueOf(ann.type) }.getOrNull() ?: AnnotationType.INK
  val strokePx = ann.strokeWidth.dp.toPx()

  when (type) {
    AnnotationType.INK,
    AnnotationType.HIGHLIGHTER,
    AnnotationType.UNDERLINE,
    AnnotationType.STRIKETHROUGH -> {
      val pts = PdfAnnotationCodec.decodePoints(ann.pointsJson)
      drawStrokePoints(pts, color, strokePx, ann.opacity, dashed = isSelected)
    }
    AnnotationType.SHAPE -> {
      val shape = runCatching { ShapeType.valueOf(ann.shapeType) }.getOrDefault(ShapeType.RECTANGLE)
      drawShapeGeometry(
        shapeType = shape,
        x1 = ann.xNorm * size.width,
        y1 = ann.yNorm * size.height,
        x2 = (ann.xNorm + ann.widthNorm) * size.width,
        y2 = (ann.yNorm + ann.heightNorm) * size.height,
        color = color,
        strokeWidthPx = strokePx,
      )
    }
    AnnotationType.TEXT_COMMENT,
    AnnotationType.STICKY_NOTE -> Unit
  }
}

private fun DrawScope.drawStrokePoints(
  points: List<NormalizedPoint>,
  color: Color,
  strokeWidthPx: Float,
  opacity: Float,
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

  drawPath(
    path = path,
    color = color.copy(alpha = opacity.coerceIn(0.08f, 1f)),
    style =
      Stroke(
        width = strokeWidthPx,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
        pathEffect = if (dashed) PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) else null,
      ),
  )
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
