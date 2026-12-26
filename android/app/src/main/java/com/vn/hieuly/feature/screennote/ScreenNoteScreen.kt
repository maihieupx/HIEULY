package com.vn.hieuly.feature.screennote

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.ScreenNote
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private data class NoteStroke(
    val id: Long = System.nanoTime(),
    val points: List<Offset>,
    val color: Color,
    val width: Float,
    val tool: AppleNoteTool = AppleNoteTool.PEN,
    val isEraser: Boolean = false,
    val sticker: String? = null,
    val cachedPath: Path? = if (sticker == null && points.size > 1) buildSmoothPath(points) else null,
)

@Composable
fun ScreenNoteScreen(
    user: UserProfile,
    couple: CoupleInfo,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()

    val strokes = remember { mutableStateListOf<NoteStroke>() }
    val redoStack = remember { mutableStateListOf<NoteStroke>() }
    val activePoints = remember { ArrayList<Offset>() }
    val lassoPolygon = remember { ArrayList<Offset>() }
    val selectedStrokeIds = remember { mutableStateListOf<Long>() }
    var drawTick by remember { mutableIntStateOf(0) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    // Apple Notes PencilKit tool state (Default Red ink #FF3B30!)
    var activeTool by remember { mutableStateOf(AppleNoteTool.PEN) }
    var activeColor by remember { mutableStateOf(Color(0xFFFF3B30)) }
    var brushSize by remember { mutableFloatStateOf(10f) }
    var brushOpacity by remember { mutableFloatStateOf(1f) }
    var eraserMode by remember { mutableStateOf(EraserMode.OBJECT) }
    var selectedSticker by remember { mutableStateOf("❤️") }
    var selectedShape by remember { mutableStateOf(NoteShapeKind.HEART) }
    var bgColor by remember { mutableStateOf(Color.White) }
    var bgStyle by remember { mutableStateOf("white") }
    var paperPattern by remember { mutableStateOf(PaperPattern.BLANK) }
    var openPopover by remember { mutableStateOf<ApplePopoverKind?>(null) }

    // Interactive Apple Ruler state
    var rulerEnabled by remember { mutableStateOf(false) }
    var rulerCenter by remember { mutableStateOf(Offset(450f, 450f)) }
    var rulerInitialized by remember { mutableStateOf(false) }
    var rulerAngleDeg by remember { mutableFloatStateOf(0f) }

    // 2-finger pinch-to-zoom & pan state for the drawing paper (0.65x .. 3.5x)
    var canvasZoom by remember { mutableFloatStateOf(1f) }
    var canvasPan by remember { mutableStateOf(Offset.Zero) }

    val currentColor by rememberUpdatedState(activeColor)
    val currentBrushSize by rememberUpdatedState(brushSize)
    val currentOpacity by rememberUpdatedState(brushOpacity)
    val currentTool by rememberUpdatedState(activeTool)
    val currentEraserMode by rememberUpdatedState(eraserMode)
    val currentSticker by rememberUpdatedState(selectedSticker)
    val currentShape by rememberUpdatedState(selectedShape)
    val currentBgColor by rememberUpdatedState(bgColor)
    val currentRulerEnabled by rememberUpdatedState(rulerEnabled)
    val currentRulerCenter by rememberUpdatedState(rulerCenter)
    val currentRulerAngle by rememberUpdatedState(rulerAngleDeg)
    val currentCanvasZoom by rememberUpdatedState(canvasZoom)
    val currentCanvasPan by rememberUpdatedState(canvasPan)
    val currentCanvasSize by rememberUpdatedState(canvasSize)

    fun screenToPaper(screenPos: Offset): Offset {
        val cx = currentCanvasSize.width * 0.5f
        val cy = currentCanvasSize.height * 0.5f
        return Offset(
            (screenPos.x - cx - currentCanvasPan.x) / currentCanvasZoom + cx,
            (screenPos.y - cy - currentCanvasPan.y) / currentCanvasZoom + cy,
        )
    }

    var caption by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    var inspectedNote by remember { mutableStateOf<ScreenNote?>(null) }
    var deletingNoteId by remember { mutableStateOf<String?>(null) }
    var deleteNoteError by remember { mutableStateOf<String?>(null) }
    var historyItems by remember { mutableStateOf(container.cachedScreenNotes ?: emptyList()) }
    var historyLoading by remember { mutableStateOf(container.cachedScreenNotes == null) }
    var historyFilter by remember { mutableStateOf("all") } // "all" | "partner" | "mine"
    val thumbnailCache = remember { mutableStateMapOf<String, ImageBitmap>() }
    val stickerPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER } }
    val activeStrokePath = remember { Path() }
    val lassoPath = remember { Path() }
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f) }
    val pencilDashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 3f), 0f) }

    val partnerNick = couple.partnerCoupleNickname(user.id)

    fun refreshHistory(forceSpinner: Boolean = false) {
        scope.launch {
            if (forceSpinner || historyItems.isEmpty()) historyLoading = true
            container.api.getScreenNotes().onSuccess { list ->
                val sorted = list.sortedByDescending { it.createdAt }
                historyItems = sorted
                container.cachedScreenNotes = sorted
            }
            historyLoading = false
        }
    }

    LaunchedEffect(showHistory) {
        if (showHistory) refreshHistory()
    }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "screen_note_updated" || env.type == "screen_note_deleted") {
                refreshHistory()
            }
        }
    }

    fun resetToBlankPage() {
        strokes.clear()
        redoStack.clear()
        activePoints.clear()
        lassoPolygon.clear()
        selectedStrokeIds.clear()
        caption = ""
        bgStyle = "white"
        bgColor = Color.White
        paperPattern = PaperPattern.BLANK
        activeTool = AppleNoteTool.PEN
        rulerEnabled = false
        canvasZoom = 1f
        canvasPan = Offset.Zero
        openPopover = null
        drawTick++
    }

    fun computeSelectionBounds(): Pair<Offset, Offset>? {
        val pts = strokes.filter { it.id in selectedStrokeIds }.flatMap { it.points }
        if (pts.isEmpty()) return null
        val pad = 18f
        val minX = pts.minOf { it.x } - pad
        val minY = pts.minOf { it.y } - pad
        val maxX = pts.maxOf { it.x } + pad
        val maxY = pts.maxOf { it.y } + pad
        return Offset(minX, minY) to Offset(maxX, maxY)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(bottom = 86.dp)
    ) {
        // Apple Notes-style Top Bar: Undo, Redo, History
        HieulyTopBar(
            title = "Note",
            onBack = onBack,
            actions = {
                GlassCircleIconButton(
                    onClick = {
                        if (strokes.isNotEmpty()) {
                            val removed = strokes.removeAt(strokes.lastIndex)
                            redoStack.add(removed)
                            selectedStrokeIds.remove(removed.id)
                            drawTick++
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Undo,
                        contentDescription = "Hoàn tác",
                        tint = if (strokes.isNotEmpty()) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                GlassCircleIconButton(
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            strokes.add(redoStack.removeAt(redoStack.lastIndex))
                            drawTick++
                        }
                    }
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Redo,
                        contentDescription = "Làm lại",
                        tint = if (redoStack.isNotEmpty()) palette.textPrimary else palette.textSecondary.copy(alpha = 0.35f),
                        modifier = Modifier.size(19.dp)
                    )
                }
                GlassCircleIconButton(onClick = { showHistory = true }) {
                    Icon(Icons.Default.History, contentDescription = "Lịch sử Note", tint = palette.textPrimary, modifier = Modifier.size(19.dp))
                }
            }
        )

        // Main Drawing Canvas + Floating Ruler + Lasso Action Pill + Floating Bouncy Liquid Glass Popover
        val paperDeskBackdrop = if (palette.isDark) Color(0xFF151926) else Color(0xFFE3E7F2)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 14.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(paperDeskBackdrop)
                .border(1.5.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(28.dp))
                .onSizeChanged { sz ->
                    canvasSize = sz
                    if (!rulerInitialized && sz.width > 0 && sz.height > 0) {
                        rulerCenter = Offset(sz.width * 0.5f, sz.height * 0.5f)
                        rulerInitialized = true
                    }
                }
        ) {
            // Interactive Drawing Surface (0px touch-slop, 2-finger pinch zoom/pan, 120 FPS cached Path, Ruler snap, Object/Pixel Eraser, Lasso, Shapes, Stickers!)
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            down.consume()
                            if (openPopover != null) openPopover = null

                            suspend fun androidx.compose.ui.input.pointer.AwaitPointerEventScope.runTwoFingerPinchLoop(
                                initialEvent: androidx.compose.ui.input.pointer.PointerEvent,
                            ) {
                                activePoints.clear()
                                lassoPolygon.clear()
                                drawTick++

                                fun applyTransform(ev: androidx.compose.ui.input.pointer.PointerEvent) {
                                    val zoomDelta = ev.calculateZoom()
                                    val panDelta = ev.calculatePan()
                                    val centroid = ev.calculateCentroid(useCurrent = true)
                                    val oldZoom = canvasZoom
                                    val newZoom = (oldZoom * zoomDelta).coerceIn(0.55f, 4.0f)
                                    val cx = currentCanvasSize.width * 0.5f
                                    val cy = currentCanvasSize.height * 0.5f
                                    val ratio = if (oldZoom > 0.001f) newZoom / oldZoom else 1f
                                    val focusX = if (centroid != Offset.Unspecified) centroid.x else cx
                                    val focusY = if (centroid != Offset.Unspecified) centroid.y else cy
                                    // Zoom around the exact 2-finger centroid + apply 2-finger pan
                                    val maxPanX = (currentCanvasSize.width * 0.65f * newZoom).coerceAtLeast(180f)
                                    val maxPanY = (currentCanvasSize.height * 0.65f * newZoom).coerceAtLeast(180f)
                                    val nextPanX = ((canvasPan.x + cx - focusX) * ratio + focusX - cx + panDelta.x).coerceIn(-maxPanX, maxPanX)
                                    val nextPanY = ((canvasPan.y + cy - focusY) * ratio + focusY - cy + panDelta.y).coerceIn(-maxPanY, maxPanY)
                                    canvasZoom = newZoom
                                    canvasPan = Offset(nextPanX, nextPanY)
                                    ev.changes.forEach { it.consume() }
                                    drawTick++
                                }

                                applyTransform(initialEvent)
                                while (true) {
                                    val ev = awaitPointerEvent()
                                    val pressedCount = ev.changes.count { it.pressed }
                                    if (pressedCount == 0) break
                                    if (pressedCount >= 2) {
                                        applyTransform(ev)
                                    } else {
                                        ev.changes.forEach { it.consume() }
                                    }
                                }
                            }

                            val tool = currentTool
                            val downPaper = screenToPaper(down.position)

                            // 1. Sticker stamp (supports 2-finger pinch without accidental stamp)
                            if (tool == AppleNoteTool.STICKER) {
                                val pointerId = down.id
                                var lastPos = downPaper
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.changes.count { it.pressed } >= 2) {
                                        runTwoFingerPinchLoop(event)
                                        return@awaitEachGesture
                                    }
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    lastPos = screenToPaper(change.position)
                                    change.consume()
                                    if (!change.pressed) break
                                }
                                strokes.add(
                                    NoteStroke(
                                        points = listOf(lastPos),
                                        color = currentColor,
                                        width = (currentBrushSize * 3.4f).coerceIn(38f, 96f),
                                        tool = AppleNoteTool.STICKER,
                                        sticker = currentSticker,
                                    )
                                )
                                redoStack.clear()
                                drawTick++
                                return@awaitEachGesture
                            }

                            // 2. Lasso Selection: drag existing selection OR draw new dashed loop
                            if (tool == AppleNoteTool.LASSO) {
                                val selBounds = computeSelectionBounds()
                                val insideSelection = selBounds != null &&
                                    downPaper.x in selBounds.first.x..selBounds.second.x &&
                                    downPaper.y in selBounds.first.y..selBounds.second.y

                                val pointerId = down.id
                                if (insideSelection) {
                                    var prevPos = downPaper
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        if (event.changes.count { it.pressed } >= 2) {
                                            runTwoFingerPinchLoop(event)
                                            return@awaitEachGesture
                                        }
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }
                                        val paperPos = screenToPaper(change.position)
                                        val delta = paperPos - prevPos
                                        if (delta.getDistanceSquared() >= 1f) {
                                            prevPos = paperPos
                                            for (i in strokes.indices) {
                                                val s = strokes[i]
                                                if (s.id in selectedStrokeIds) {
                                                    val movedPts = s.points.map { it + delta }
                                                    strokes[i] = s.copy(
                                                        points = movedPts,
                                                        cachedPath = if (s.sticker == null && movedPts.size > 1) buildSmoothPath(movedPts) else null
                                                    )
                                                }
                                            }
                                            drawTick++
                                        }
                                        change.consume()
                                    }
                                    return@awaitEachGesture
                                } else {
                                    selectedStrokeIds.clear()
                                    lassoPolygon.clear()
                                    lassoPolygon.add(downPaper)
                                    drawTick++
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        if (event.changes.count { it.pressed } >= 2) {
                                            runTwoFingerPinchLoop(event)
                                            return@awaitEachGesture
                                        }
                                        val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                        if (!change.pressed) {
                                            change.consume()
                                            break
                                        }
                                        val paperPos = screenToPaper(change.position)
                                        val last = lassoPolygon.lastOrNull()
                                        if (last == null || (paperPos - last).getDistanceSquared() >= 16f) {
                                            lassoPolygon.add(paperPos)
                                            drawTick++
                                        }
                                        change.consume()
                                    }
                                    if (lassoPolygon.size >= 3) {
                                        val poly = lassoPolygon.toList()
                                        strokes.forEach { s ->
                                            if (s.points.any { isPointInPolygon(it, poly) }) {
                                                selectedStrokeIds.add(s.id)
                                            }
                                        }
                                    }
                                    lassoPolygon.clear()
                                    drawTick++
                                    return@awaitEachGesture
                                }
                            }

                            // 3. Object Eraser: wipe entire strokes on touch!
                            if (tool == AppleNoteTool.ERASER && currentEraserMode == EraserMode.OBJECT) {
                                val pointerId = down.id
                                val eraseRadius = ((currentBrushSize * 1.6f).coerceIn(22f, 52f)) / currentCanvasZoom
                                fun eraseAt(pos: Offset) {
                                    val hitIdx = strokes.indexOfLast { s -> strokeHitByPoint(s.points, pos, eraseRadius) }
                                    if (hitIdx >= 0) {
                                        val removed = strokes.removeAt(hitIdx)
                                        redoStack.add(removed)
                                        selectedStrokeIds.remove(removed.id)
                                        drawTick++
                                    }
                                }
                                eraseAt(downPaper)
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.changes.count { it.pressed } >= 2) {
                                        runTwoFingerPinchLoop(event)
                                        return@awaitEachGesture
                                    }
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    change.historical.forEach { eraseAt(screenToPaper(it.position)) }
                                    eraseAt(screenToPaper(change.position))
                                    change.consume()
                                }
                                return@awaitEachGesture
                            }

                            // 4. Geometric Shape drawing (Apple Markup `+` Shapes)
                            if (tool == AppleNoteTool.SHAPE) {
                                val startPos = downPaper
                                val pointerId = down.id
                                activePoints.clear()
                                activePoints.add(startPos)
                                drawTick++
                                while (true) {
                                    val event = awaitPointerEvent()
                                    if (event.changes.count { it.pressed } >= 2) {
                                        runTwoFingerPinchLoop(event)
                                        return@awaitEachGesture
                                    }
                                    val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                    if (!change.pressed) {
                                        change.consume()
                                        break
                                    }
                                    activePoints.clear()
                                    activePoints.addAll(generateShapePoints(currentShape, startPos, screenToPaper(change.position)))
                                    change.consume()
                                    drawTick++
                                }
                                if (activePoints.size >= 2) {
                                    strokes.add(
                                        NoteStroke(
                                            points = activePoints.toList(),
                                            color = currentColor.copy(alpha = currentOpacity),
                                            width = currentBrushSize,
                                            tool = AppleNoteTool.PEN,
                                        )
                                    )
                                    redoStack.clear()
                                }
                                activePoints.clear()
                                drawTick++
                                return@awaitEachGesture
                            }

                            // 5. Standard Inking Tools (Pen, Fountain, Highlighter, Pencil, Watercolor, Pixel Eraser) + Ruler snap + 2-finger pinch!
                            val snapToRuler = currentRulerEnabled &&
                                tool.isInking &&
                                distanceToRulerLine(downPaper, currentRulerCenter, currentRulerAngle) <= (72f / currentCanvasZoom)

                            fun resolvePoint(rawScreen: Offset): Offset {
                                val p = screenToPaper(rawScreen)
                                return if (snapToRuler) projectPointOntoRuler(p, currentRulerCenter, currentRulerAngle) else p
                            }

                            activePoints.clear()
                            activePoints.add(resolvePoint(down.position))
                            drawTick++

                            val pointerId = down.id
                            while (true) {
                                val event = awaitPointerEvent()
                                if (event.changes.count { it.pressed } >= 2) {
                                    runTwoFingerPinchLoop(event)
                                    return@awaitEachGesture
                                }
                                val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                                if (!change.pressed) {
                                    change.consume()
                                    break
                                }
                                change.historical.forEach { hist ->
                                    val pt = resolvePoint(hist.position)
                                    val last = activePoints.lastOrNull()
                                    if (last == null || (pt - last).getDistanceSquared() >= 1f) {
                                        activePoints.add(pt)
                                    }
                                }
                                val pt = resolvePoint(change.position)
                                val last = activePoints.lastOrNull()
                                if (last == null || (pt - last).getDistanceSquared() >= 1f) {
                                    activePoints.add(pt)
                                }
                                change.consume()
                                drawTick++
                            }

                            if (activePoints.isNotEmpty()) {
                                val isPixEraser = tool == AppleNoteTool.ERASER
                                val finalColor = if (isPixEraser) {
                                    currentBgColor
                                } else {
                                    currentColor.copy(alpha = resolveEffectiveOpacity(tool, currentOpacity))
                                }
                                val finalWidth = resolveEffectiveWidth(tool, currentBrushSize)
                                strokes.add(
                                    NoteStroke(
                                        points = activePoints.toList(),
                                        color = finalColor,
                                        width = finalWidth,
                                        tool = tool,
                                        isEraser = isPixEraser,
                                    )
                                )
                                redoStack.clear()
                                activePoints.clear()
                                drawTick++
                            }
                        }
                    }
            ) {
                val tick = drawTick
                @Suppress("UNUSED_EXPRESSION")
                tick

                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val isTransformed = kotlin.math.abs(canvasZoom - 1f) > 0.01f || canvasPan.getDistanceSquared() > 4f
                // Render entire paper sheet inside crisp vector zoom & pan transform (shrinks & zooms visibly!)
                withTransform({
                    translate(left = cx + canvasPan.x, top = cy + canvasPan.y)
                    scale(scaleX = canvasZoom, scaleY = canvasZoom, pivot = Offset.Zero)
                    translate(left = -cx, top = -cy)
                }) {
                    val sheetRadius = if (isTransformed) CornerRadius(24.dp.toPx(), 24.dp.toPx()) else CornerRadius.Zero
                    drawRoundRect(
                        color = bgColor,
                        topLeft = Offset.Zero,
                        size = size,
                        cornerRadius = sheetRadius,
                    )
                    clipRect(left = 0f, top = 0f, right = size.width, bottom = size.height) {
                        // Paper pattern (Blank / Lined / Grid)
                        drawPaperPatternCompose(paperPattern, isMidnight = bgStyle == "midnight")

                        // Completed strokes (cached Path — 0 allocations per frame!)
                        strokes.forEach { s ->
                            if (s.sticker != null && s.points.isNotEmpty()) {
                                val pt = s.points[0]
                                stickerPaint.textSize = s.width
                                val fm = stickerPaint.fontMetrics
                                val cyText = pt.y - (fm.ascent + fm.descent) / 2f
                                drawContext.canvas.nativeCanvas.drawText(s.sticker, pt.x, cyText, stickerPaint)
                            } else {
                                val drawCol = if (s.isEraser) bgColor else s.color
                                drawAppleStroke(
                                    points = s.points,
                                    cachedPath = s.cachedPath,
                                    color = drawCol,
                                    width = s.width,
                                    tool = s.tool,
                                    pencilDash = pencilDashEffect,
                                )
                            }
                        }

                        // Active stroke in progress
                        if (activePoints.isNotEmpty()) {
                            val isPixEraser = currentTool == AppleNoteTool.ERASER
                            val liveColor = if (isPixEraser) {
                                bgColor
                            } else {
                                currentColor.copy(alpha = resolveEffectiveOpacity(currentTool, currentOpacity))
                            }
                            val liveW = resolveEffectiveWidth(currentTool, currentBrushSize)
                            if (activePoints.size == 1) {
                                drawCircle(liveColor, radius = liveW / 2f, center = activePoints[0])
                            } else {
                                buildSmoothPathInto(activePoints, activeStrokePath)
                                drawAppleStroke(
                                    points = activePoints,
                                    cachedPath = activeStrokePath,
                                    color = liveColor,
                                    width = liveW,
                                    tool = currentTool,
                                    pencilDash = pencilDashEffect,
                                )
                            }
                        }

                        // Active Lasso polygon dashed line
                        if (lassoPolygon.size >= 2) {
                            lassoPath.reset()
                            lassoPath.moveTo(lassoPolygon[0].x, lassoPolygon[0].y)
                            for (i in 1 until lassoPolygon.size) {
                                lassoPath.lineTo(lassoPolygon[i].x, lassoPolygon[i].y)
                            }
                            drawPath(
                                lassoPath,
                                color = Color(0xFF007AFF),
                                style = Stroke(width = 2.5.dp.toPx() / canvasZoom, pathEffect = dashEffect, cap = StrokeCap.Round)
                            )
                        }

                        // Lasso Selection Bounding Box
                        val selBounds = computeSelectionBounds()
                        if (selBounds != null) {
                            val (tl, br) = selBounds
                            drawRect(
                                color = Color(0xFF007AFF).copy(alpha = 0.08f),
                                topLeft = tl,
                                size = Size(br.x - tl.x, br.y - tl.y)
                            )
                            drawRect(
                                color = Color(0xFF007AFF),
                                topLeft = tl,
                                size = Size(br.x - tl.x, br.y - tl.y),
                                style = Stroke(width = 2.dp.toPx() / canvasZoom, pathEffect = dashEffect)
                            )
                        }

                        // Interactive Apple Ruler Visual Overlay
                        if (rulerEnabled) {
                            val rulerLen = maxOf(size.width, size.height) * 1.4f
                            val rulerThick = 46.dp.toPx()
                            rotate(degrees = rulerAngleDeg, pivot = rulerCenter) {
                                val topLeft = Offset(rulerCenter.x - rulerLen / 2f, rulerCenter.y - rulerThick / 2f)
                                drawRect(
                                    color = Color(0xCCEEF2FF),
                                    topLeft = topLeft,
                                    size = Size(rulerLen, rulerThick)
                                )
                                drawLine(
                                    color = Color(0xFF007AFF),
                                    start = Offset(topLeft.x, topLeft.y),
                                    end = Offset(topLeft.x + rulerLen, topLeft.y),
                                    strokeWidth = 2.dp.toPx()
                                )
                                drawLine(
                                    color = Color(0xFF94A3B8),
                                    start = Offset(topLeft.x, topLeft.y + rulerThick),
                                    end = Offset(topLeft.x + rulerLen, topLeft.y + rulerThick),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                                var tx = topLeft.x
                                var idx = 0
                                while (tx < topLeft.x + rulerLen) {
                                    val tickH = if (idx % 5 == 0) 14.dp.toPx() else 7.dp.toPx()
                                    drawLine(
                                        color = Color(0xFF475569),
                                        start = Offset(tx, topLeft.y),
                                        end = Offset(tx, topLeft.y + tickH),
                                        strokeWidth = 1.dp.toPx()
                                    )
                                    tx += 10.dp.toPx()
                                    idx++
                                }
                            }
                        }
                    }
                    if (isTransformed) {
                        drawRoundRect(
                            color = Color(0xFF94A3B8).copy(alpha = 0.55f),
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = sheetRadius,
                            style = Stroke(width = 1.5.dp.toPx() / canvasZoom)
                        )
                    }
                }
            }

            // Live Zoom Badge (1-tap to reset back to 100%) whenever paper is zoomed/panned!
            if (kotlin.math.abs(canvasZoom - 1f) > 0.03f || canvasPan.getDistanceSquared() > 16f) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xB81E1B4B))
                        .clickable {
                            canvasZoom = 1f
                            canvasPan = Offset.Zero
                            drawTick++
                        }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "${(canvasZoom * 100).toInt()}% • Đặt lại",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            // Empty canvas prompt
            if (strokes.isEmpty() && activePoints.isEmpty() && drawTick >= 0) {
                Text(
                    text = "Vẽ Note dễ thương gửi tới $partnerNick ❤️",
                    color = if (bgStyle == "midnight") Color.White.copy(alpha = 0.55f) else Color(0xFF7C7394),
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                )
            }

            // Interactive Ruler Drag & Angle Liquid Glass Control Pill (top-center when Ruler is ON)
            if (rulerEnabled) {
                LiquidGlassCard(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 10.dp)
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                val invZoom = 1f / currentCanvasZoom.coerceAtLeast(0.5f)
                                rulerCenter = Offset(
                                    (rulerCenter.x + dragAmount.x * invZoom).coerceIn(40f, (canvasSize.width - 40f).coerceAtLeast(80f)),
                                    (rulerCenter.y + dragAmount.y * invZoom).coerceIn(40f, (canvasSize.height - 40f).coerceAtLeast(80f))
                                )
                            }
                        },
                    cornerRadius = 18.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Thước ${rulerAngleDeg.toInt()}°",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.accent
                        )
                        listOf("-15°" to -15f, "0°" to 0f, "45°" to 45f, "90°" to 90f, "+15°" to 15f).forEach { (lbl, valDeg) ->
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.accent.copy(alpha = 0.14f))
                                    .clickable {
                                        rulerAngleDeg = when (lbl) {
                                            "-15°", "+15°" -> ((rulerAngleDeg + valDeg + 360f) % 360f)
                                            else -> valDeg
                                        }
                                    }
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(lbl, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
                            }
                        }
                    }
                }
            }

            // Lasso Selection Floating Liquid Glass Action Bar (Duplicate / Recolor / Delete!)
            if (selectedStrokeIds.isNotEmpty()) {
                LiquidGlassCard(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = if (rulerEnabled) 56.dp else 10.dp),
                    cornerRadius = 18.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Đã chọn ${selectedStrokeIds.size}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    val copies = strokes.filter { it.id in selectedStrokeIds }.map { s ->
                                        val shifted = s.points.map { it + Offset(26f, 26f) }
                                        s.copy(
                                            id = System.nanoTime(),
                                            points = shifted,
                                            cachedPath = if (s.sticker == null && shifted.size > 1) buildSmoothPath(shifted) else null
                                        )
                                    }
                                    strokes.addAll(copies)
                                    selectedStrokeIds.clear()
                                    selectedStrokeIds.addAll(copies.map { it.id })
                                    drawTick++
                                }
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Nhân đôi", tint = palette.textPrimary, modifier = Modifier.size(14.dp))
                            Text("Nhân đôi", fontSize = 11.sp, color = palette.textPrimary)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    for (i in strokes.indices) {
                                        val s = strokes[i]
                                        if (s.id in selectedStrokeIds && !s.isEraser && s.sticker == null) {
                                            strokes[i] = s.copy(color = activeColor.copy(alpha = resolveEffectiveOpacity(s.tool, brushOpacity)))
                                        }
                                    }
                                    drawTick++
                                }
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Default.Palette, contentDescription = "Đổi màu", tint = activeColor, modifier = Modifier.size(14.dp))
                            Text("Đổi màu", fontSize = 11.sp, color = palette.textPrimary)
                        }
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    strokes.removeAll { it.id in selectedStrokeIds }
                                    selectedStrokeIds.clear()
                                    drawTick++
                                }
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = "Xóa chọn", tint = palette.danger, modifier = Modifier.size(14.dp))
                            Text("Xóa", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = palette.danger)
                        }
                    }
                }
            }

            // Bouncy Liquid Glass Tool Detail Popover floating seamlessly over the bottom of the canvas!
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
            ) {
                AppleBouncyToolPopover(
                    visiblePopover = openPopover,
                    activeTool = activeTool,
                    activeColor = activeColor,
                    brushSize = brushSize,
                    brushOpacity = brushOpacity,
                    eraserMode = eraserMode,
                    bgStyle = bgStyle,
                    paperPattern = paperPattern,
                    selectedSticker = selectedSticker,
                    selectedShape = selectedShape,
                    onBrushSizeChange = { brushSize = it },
                    onBrushOpacityChange = { brushOpacity = it },
                    onEraserModeChange = { eraserMode = it },
                    onClearCanvas = {
                        strokes.clear()
                        redoStack.clear()
                        selectedStrokeIds.clear()
                        openPopover = null
                        drawTick++
                    },
                    onColorSelected = { col ->
                        activeColor = col
                        if (activeTool == AppleNoteTool.ERASER || activeTool == AppleNoteTool.LASSO || activeTool == AppleNoteTool.STICKER) {
                            activeTool = AppleNoteTool.PEN
                        }
                    },
                    onPaperColorSelected = { key, col ->
                        bgStyle = key
                        bgColor = col
                    },
                    onPaperPatternSelected = { pat -> paperPattern = pat },
                    onStickerPicked = { emoji ->
                        selectedSticker = emoji
                        activeTool = AppleNoteTool.STICKER
                        openPopover = null
                    },
                    onShapePicked = { shape ->
                        selectedShape = shape
                        activeTool = AppleNoteTool.SHAPE
                        openPopover = null
                    },
                )
            }
        }

        // Apple Notes PencilKit Bottom Liquid Glass Dock (Scrollable Tools + Compact Caption & Send)
        val rainbowBrush = remember {
            Brush.sweepGradient(
                listOf(
                    Color(0xFFFF3B30), Color(0xFFFF9500), Color(0xFFFFCC00),
                    Color(0xFF34C759), Color(0xFF007AFF), Color(0xFFAF52DE),
                    Color(0xFFFF2D55), Color(0xFFFF3B30),
                )
            )
        }
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            cornerRadius = 26.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Row 1: Authentic Apple Notes PencilKit Tool Tray (Pen, Fountain, Highlighter, Pencil, Watercolor, Eraser, Lasso, Ruler | Color Wheel + Add)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        listOf(
                            AppleNoteTool.PEN,
                            AppleNoteTool.FOUNTAIN,
                            AppleNoteTool.HIGHLIGHTER,
                            AppleNoteTool.PENCIL,
                            AppleNoteTool.WATERCOLOR,
                            AppleNoteTool.ERASER,
                            AppleNoteTool.LASSO,
                        ).forEach { tool ->
                            val isSelected = activeTool == tool
                            AppleToolNibButton(
                                tool = tool,
                                inkColor = activeColor,
                                selected = isSelected,
                                onClick = {
                                    selectedStrokeIds.clear()
                                    if (isSelected) {
                                        // Tap ALREADY-SELECTED tool -> spring-bounce open its Liquid Glass detail popover (authentic iOS!)
                                        openPopover = when (tool) {
                                            AppleNoteTool.ERASER -> if (openPopover == ApplePopoverKind.ERASER_DETAIL) null else ApplePopoverKind.ERASER_DETAIL
                                            AppleNoteTool.LASSO -> null
                                            else -> if (openPopover == ApplePopoverKind.TOOL_DETAIL) null else ApplePopoverKind.TOOL_DETAIL
                                        }
                                    } else {
                                        activeTool = tool
                                        openPopover = null
                                    }
                                }
                            )
                        }

                        // Apple Ruler toggle tool
                        AppleRulerToolButton(
                            active = rulerEnabled,
                            onClick = {
                                rulerEnabled = !rulerEnabled
                                openPopover = null
                            }
                        )
                    }

                    // Thin vertical glass divider before Color Wheel & '+' Add button
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(30.dp)
                            .background(Color.Gray.copy(alpha = 0.28f))
                    )

                    // Iconic Apple Rainbow Color Wheel
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (openPopover == ApplePopoverKind.COLOR_PICKER) palette.accent.copy(alpha = 0.18f)
                                else Color.Transparent
                            )
                            .clickable {
                                openPopover = if (openPopover == ApplePopoverKind.COLOR_PICKER) null else ApplePopoverKind.COLOR_PICKER
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .border(width = 3.dp, brush = rainbowBrush, shape = CircleShape)
                                .padding(5.dp)
                                .clip(CircleShape)
                                .background(activeColor)
                        )
                    }

                    // Iconic Apple Markup '+' Button (Shapes, Stickers, Paper Background & Grid)
                    ApplePlusToolButton(
                        active = openPopover == ApplePopoverKind.PLUS_MENU || activeTool == AppleNoteTool.SHAPE || activeTool == AppleNoteTool.STICKER,
                        onClick = {
                            openPopover = if (openPopover == ApplePopoverKind.PLUS_MENU) null else ApplePopoverKind.PLUS_MENU
                        }
                    )
                }

                // Row 2: Compact Caption ("Ghi chú") + Circular Send Button (maximizes drawing space!)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it.take(100) },
                        placeholder = { Text("Ghi chú", fontSize = 13.5.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.weight(1f)
                    )
                    val canSend = !sending && (strokes.isNotEmpty() || caption.isNotBlank())
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(CircleShape)
                            .background(if (canSend) palette.accent else palette.accent.copy(alpha = 0.35f))
                            .clickable(enabled = canSend) {
                                scope.launch {
                                    sending = true
                                    statusMsg = null
                                    openPopover = null
                                    val strokesSnapshot = strokes.toList()
                                    val bgColorSnapshot = bgColor
                                    val bgStyleSnapshot = bgStyle
                                    val patternSnapshot = paperPattern
                                    val captionSnapshot = caption
                                    val b64 = withContext(Dispatchers.Default) {
                                        renderNoteBitmapBase64(strokesSnapshot, bgColorSnapshot, patternSnapshot, bgStyleSnapshot == "midnight", 960, 540)
                                    }
                                    container.api.sendScreenNote(b64, captionSnapshot, bgStyleSnapshot)
                                        .onSuccess { sentNote ->
                                            resetToBlankPage()
                                            val updated = (listOf(sentNote) + (container.cachedScreenNotes ?: emptyList()))
                                                .distinctBy { it.id }
                                                .sortedByDescending { it.createdAt }
                                            container.cachedScreenNotes = updated
                                            historyItems = updated
                                            statusMsg = "Đã gửi Note realtime tới $partnerNick! ❤️"
                                        }
                                        .onFailure { statusMsg = it.message }
                                    sending = false
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (sending) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Gửi Note tới $partnerNick",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                if (statusMsg != null) {
                    Text(statusMsg!!, fontSize = 11.5.sp, color = palette.accent, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
    }

    // Wide Liquid Glass History Dialog with Refresh ("Reset") button
    if (showHistory) {
        val fmt = remember { SimpleDateFormat("HH:mm • dd/MM/yyyy", Locale.getDefault()) }
        val filtered = remember(historyItems, historyFilter, user.id) {
            when (historyFilter) {
                "partner" -> historyItems.filter { it.authorId != user.id }
                "mine" -> historyItems.filter { it.authorId == user.id }
                else -> historyItems
            }
        }
        Dialog(
            onDismissRequest = { showHistory = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth(0.95f)
                    .padding(vertical = 16.dp),
                cornerRadius = 28.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Lịch sử Note", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = palette.textPrimary)
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.accent.copy(alpha = 0.15f))
                                .clickable(enabled = !historyLoading) {
                                    refreshHistory(forceSpinner = true)
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (historyLoading) {
                                CircularProgressIndicator(
                                    color = palette.accent,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(15.dp)
                                )
                            } else {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Cập nhật lịch sử Note mới nhất",
                                    tint = palette.accent,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Text(
                                text = "Làm mới",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accent
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            "all" to "Tất cả",
                            "partner" to "Của $partnerNick",
                            "mine" to "Của mình"
                        ).forEach { (key, label) ->
                            val active = historyFilter == key
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) palette.accent else palette.accent.copy(alpha = 0.12f))
                                    .clickable { historyFilter = key }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) Color.White else palette.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    when {
                        historyLoading && historyItems.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(150.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = palette.accent, strokeWidth = 2.5.dp, modifier = Modifier.size(28.dp))
                            }
                        }
                        filtered.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(150.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Chưa có Note nào ở mục này.", fontSize = 13.5.sp, color = palette.textSecondary)
                            }
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(filtered, key = { it.id }) { note ->
                                    val isPartner = note.authorId != user.id
                                    val senderLabel = if (isPartner) partnerNick else "Bạn"
                                    val thumb = thumbnailCache[note.id]
                                    LaunchedEffect(note.id, note.imageKey) {
                                        if (thumbnailCache[note.id] == null && note.imageKey.isNotBlank()) {
                                            container.api.downloadBytes(container.api.mediaUrl(note.imageKey))
                                                .onSuccess { bytes ->
                                                    val decoded = withContext(Dispatchers.Default) {
                                                        runCatching {
                                                            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                                                        }.getOrNull()
                                                    }
                                                    decoded?.let { thumbnailCache[note.id] = it }
                                                }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(
                                                if (isPartner) palette.accent.copy(alpha = 0.11f)
                                                else Color.Gray.copy(alpha = 0.09f)
                                            )
                                            .clickable {
                                                deleteNoteError = null
                                                inspectedNote = note
                                            }
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 112.dp, height = 64.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .background(Color.White),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (thumb != null) {
                                                Image(
                                                    bitmap = thumb,
                                                    contentDescription = "Nét vẽ từ $senderLabel",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier.fillMaxSize().padding(2.dp)
                                                )
                                            } else {
                                                Text("🎨", fontSize = 18.sp)
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = senderLabel,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isPartner) palette.accent else palette.textPrimary
                                                )
                                                Text(
                                                    text = fmt.format(Date(note.createdAt)),
                                                    fontSize = 10.5.sp,
                                                    color = palette.textSecondary
                                                )
                                            }
                                            Text(
                                                text = note.caption.ifBlank { "(Chỉ có nét vẽ)" },
                                                fontSize = 12.5.sp,
                                                color = palette.textPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showHistory = false }) {
                            Text("Đóng", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }

    // Wide Edge-to-Edge Note Detail Dialog with Centroid Pinch-to-Zoom & Pan + Delete own Note!
    inspectedNote?.let { note ->
        val fmt = remember { SimpleDateFormat("HH:mm • dd/MM/yyyy", Locale.getDefault()) }
        val isMine = note.authorId == user.id
        val senderLabel = if (isMine) "Bạn" else partnerNick
        val thumb = thumbnailCache[note.id]
        val isDeleting = deletingNoteId == note.id
        var detailZoom by remember(note.id) { mutableFloatStateOf(1f) }
        var detailPan by remember(note.id) { mutableStateOf(Offset.Zero) }
        val detailBackdrop = if (palette.isDark) Color(0xFF141824) else Color(0xFFE7EBF5)

        LaunchedEffect(note.id, note.imageKey) {
            if (thumbnailCache[note.id] == null && note.imageKey.isNotBlank()) {
                container.api.downloadBytes(container.api.mediaUrl(note.imageKey))
                    .onSuccess { bytes ->
                        val decoded = withContext(Dispatchers.Default) {
                            runCatching {
                                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                            }.getOrNull()
                        }
                        decoded?.let { thumbnailCache[note.id] = it }
                    }
            }
        }

        Dialog(
            onDismissRequest = { if (!isDeleting) inspectedNote = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth(0.97f)
                    .padding(vertical = 10.dp),
                cornerRadius = 28.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header: Sender + Timestamp
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isMine) "Note của bạn" else "Note từ $senderLabel",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.5.sp,
                            color = palette.textPrimary
                        )
                        Text(
                            text = fmt.format(Date(note.createdAt)),
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                    }

                    // Wide, Tall Pinch-to-Zoom & Pan Viewport (0.6x .. 5.0x around fingers!)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(360.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .background(detailBackdrop)
                            .border(1.dp, Color.Gray.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                            .pointerInput(note.id) {
                                detectTransformGestures { centroid, pan, zoom, _ ->
                                    val oldZoom = detailZoom
                                    val nextZoom = (oldZoom * zoom).coerceIn(0.6f, 5.0f)
                                    val cx = size.width * 0.5f
                                    val cy = size.height * 0.5f
                                    val ratio = if (oldZoom > 0.001f) nextZoom / oldZoom else 1f
                                    val maxPanX = (size.width * 0.6f * nextZoom).coerceAtLeast(160f)
                                    val maxPanY = (size.height * 0.6f * nextZoom).coerceAtLeast(160f)
                                    detailZoom = nextZoom
                                    detailPan = Offset(
                                        ((detailPan.x + cx - centroid.x) * ratio + centroid.x - cx + pan.x).coerceIn(-maxPanX, maxPanX),
                                        ((detailPan.y + cy - centroid.y) * ratio + centroid.y - cy + pan.y).coerceIn(-maxPanY, maxPanY)
                                    )
                                }
                            }
                            .pointerInput(note.id) {
                                detectTapGestures(
                                    onDoubleTap = {
                                        if (kotlin.math.abs(detailZoom - 1f) > 0.08f || detailPan.getDistanceSquared() > 16f) {
                                            detailZoom = 1f
                                            detailPan = Offset.Zero
                                        } else {
                                            detailZoom = 2.4f
                                        }
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (thumb != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = detailZoom
                                        scaleY = detailZoom
                                        translationX = detailPan.x
                                        translationY = detailPan.y
                                    }
                                    .padding(6.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    bitmap = thumb,
                                    contentDescription = "Chi tiết Note từ $senderLabel",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize().padding(4.dp)
                                )
                            }
                        } else {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        if (kotlin.math.abs(detailZoom - 1f) > 0.04f || detailPan.getDistanceSquared() > 25f) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xB81E1B4B))
                                    .clickable {
                                        detailZoom = 1f
                                        detailPan = Offset.Zero
                                    }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = "${(detailZoom * 100).toInt()}% • Đặt lại",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Full Caption Box
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.45f))
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = note.caption.ifBlank { "(Chỉ có nét vẽ)" },
                                fontSize = 14.sp,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "Chụm 2 ngón hoặc chạm đúp vào ảnh để phóng to / thu nhỏ",
                                fontSize = 11.sp,
                                color = palette.textSecondary
                            )
                        }
                    }

                    if (deleteNoteError != null) {
                        Text(deleteNoteError!!, fontSize = 12.sp, color = palette.danger)
                    }

                    // Bottom Action Row: Delete (if own Note) + Close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isMine) Arrangement.SpaceBetween else Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isMine) {
                            TextButton(
                                enabled = !isDeleting,
                                onClick = {
                                    scope.launch {
                                        deletingNoteId = note.id
                                        deleteNoteError = null
                                        container.api.deleteScreenNote(note.id)
                                            .onSuccess {
                                                val remaining = historyItems.filterNot { it.id == note.id }
                                                historyItems = remaining
                                                container.cachedScreenNotes = remaining
                                                thumbnailCache.remove(note.id)
                                                inspectedNote = null
                                                statusMsg = "Đã xóa Note!"
                                            }
                                            .onFailure {
                                                deleteNoteError = it.message ?: "Không xóa được Note"
                                            }
                                        deletingNoteId = null
                                    }
                                }
                            ) {
                                if (isDeleting) {
                                    CircularProgressIndicator(color = palette.danger, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                } else {
                                    Icon(Icons.Default.Delete, contentDescription = null, tint = palette.danger, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Xóa Note", color = palette.danger, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        TextButton(
                            enabled = !isDeleting,
                            onClick = { inspectedNote = null }
                        ) {
                            Text("Đóng", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawAppleStroke(
    points: List<Offset>,
    cachedPath: Path?,
    color: Color,
    width: Float,
    tool: AppleNoteTool,
    pencilDash: PathEffect,
) {
    if (points.isEmpty()) return
    if (points.size == 1) {
        drawCircle(color = color, radius = width / 2f, center = points[0])
        return
    }
    val p = cachedPath ?: return
    when (tool) {
        AppleNoteTool.HIGHLIGHTER -> {
            drawPath(p, color, style = Stroke(width, cap = StrokeCap.Square, join = StrokeJoin.Bevel))
        }
        AppleNoteTool.WATERCOLOR -> {
            // Soft outer wet halo + rich core layer
            drawPath(p, color.copy(alpha = color.alpha * 0.35f), style = Stroke(width * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(p, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        AppleNoteTool.PENCIL -> {
            // Textured graphite core + soft grainy stipple overlay
            drawPath(p, color.copy(alpha = color.alpha * 0.65f), style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(p, color, style = Stroke(width * 0.62f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = pencilDash))
        }
        AppleNoteTool.FOUNTAIN -> {
            // Expressive calligraphic ink with crisp slightly wider body
            drawPath(p, color, style = Stroke(width * 1.15f, cap = StrokeCap.Butt, join = StrokeJoin.Round))
            drawPath(p, color, style = Stroke(width * 0.65f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        else -> {
            drawPath(p, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

private fun buildSmoothPath(points: List<Offset>): Path = Path().also {
    buildSmoothPathInto(points, it)
}

private fun buildSmoothPathInto(points: List<Offset>, out: Path) {
    out.reset()
    if (points.size < 2) return
    out.moveTo(points[0].x, points[0].y)
    if (points.size == 2) {
        out.lineTo(points[1].x, points[1].y)
        return
    }
    for (i in 1 until points.size - 1) {
        val p = points[i]
        val next = points[i + 1]
        out.quadraticTo(p.x, p.y, (p.x + next.x) * 0.5f, (p.y + next.y) * 0.5f)
    }
    val last = points.last()
    out.lineTo(last.x, last.y)
}

private fun renderNoteBitmapBase64(
    strokes: List<NoteStroke>,
    bgColor: Color,
    pattern: PaperPattern,
    isMidnight: Boolean,
    w: Int,
    h: Int,
): String {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    c.drawColor(bgColor.toArgb())
    drawPaperPatternAndroid(c, pattern, isMidnight, w, h)

    val allPts = strokes.flatMap { it.points }
    if (allPts.isNotEmpty()) {
        val minX = allPts.minOf { it.x }
        val maxX = allPts.maxOf { it.x }
        val minY = allPts.minOf { it.y }
        val maxY = allPts.maxOf { it.y }
        val contentW = (maxX - minX).coerceAtLeast(1f)
        val contentH = (maxY - minY).coerceAtLeast(1f)
        val padX = 92f
        val padY = 68f
        val scale = minOf((w - padX * 2f) / contentW, (h - padY * 2f) / contentH, 1.55f)
        val offsetX = (w - contentW * scale) / 2f - minX * scale
        val offsetY = (h - contentH * scale) / 2f - minY * scale

        strokes.forEach { s ->
            if (s.sticker != null && s.points.isNotEmpty()) {
                val pt = s.points[0]
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    textSize = (s.width * scale).coerceAtLeast(32f)
                    textAlign = Paint.Align.CENTER
                }
                val fm = paint.fontMetrics
                val cy = offsetY + pt.y * scale - (fm.ascent + fm.descent) / 2f
                c.drawText(s.sticker, offsetX + pt.x * scale, cy, paint)
            } else {
                val strokeColor = if (s.isEraser) bgColor.toArgb() else s.color.toArgb()
                val strokeW = (s.width * scale).coerceAtLeast(6f)
                if (s.points.size == 1) {
                    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = strokeColor
                        style = Paint.Style.FILL
                    }
                    val pt = s.points[0]
                    c.drawCircle(offsetX + pt.x * scale, offsetY + pt.y * scale, strokeW / 2f, dotPaint)
                } else if (s.points.size > 1) {
                    val path = AndroidPath()
                    path.moveTo(offsetX + s.points[0].x * scale, offsetY + s.points[0].y * scale)
                    if (s.points.size == 2) {
                        path.lineTo(offsetX + s.points[1].x * scale, offsetY + s.points[1].y * scale)
                    } else {
                        for (i in 1 until s.points.size - 1) {
                            val pt = s.points[i]
                            val next = s.points[i + 1]
                            path.quadTo(
                                offsetX + pt.x * scale,
                                offsetY + pt.y * scale,
                                offsetX + (pt.x + next.x) * 0.5f * scale,
                                offsetY + (pt.y + next.y) * 0.5f * scale,
                            )
                        }
                        val last = s.points.last()
                        path.lineTo(offsetX + last.x * scale, offsetY + last.y * scale)
                    }

                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = strokeColor
                        style = Paint.Style.STROKE
                        strokeWidth = strokeW
                        strokeCap = if (s.tool == AppleNoteTool.HIGHLIGHTER) Paint.Cap.SQUARE else Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
                    if (s.tool == AppleNoteTool.WATERCOLOR) {
                        val halo = Paint(p).apply {
                            strokeWidth = strokeW * 1.45f
                            alpha = (p.alpha * 0.35f).toInt()
                        }
                        c.drawPath(path, halo)
                    }
                    c.drawPath(path, p)
                }
            }
        }
    }
    val out = ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}
