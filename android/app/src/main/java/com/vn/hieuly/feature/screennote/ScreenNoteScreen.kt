package com.vn.hieuly.feature.screennote

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.util.Base64
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixNormal
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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

private enum class NoteTool { PEN, HIGHLIGHTER, ERASER, STICKER }

private data class NoteStroke(
    val points: List<Offset>,
    val color: Color,
    val width: Float,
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
    var drawTick by remember { mutableIntStateOf(0) }
    var activeColor by remember { mutableStateOf(Color(0xFFFF3B30)) } // Default red ink
    var brushSize by remember { mutableFloatStateOf(12f) }
    var activeTool by remember { mutableStateOf(NoteTool.PEN) }
    var selectedSticker by remember { mutableStateOf("❤️") }
    var bgColor by remember { mutableStateOf(Color.White) }
    var bgStyle by remember { mutableStateOf("white") }

    val currentColor by rememberUpdatedState(activeColor)
    val currentBrushSize by rememberUpdatedState(brushSize)
    val currentTool by rememberUpdatedState(activeTool)
    val currentSticker by rememberUpdatedState(selectedSticker)
    val currentBgColor by rememberUpdatedState(bgColor)

    var caption by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }
    var showHistory by remember { mutableStateOf(false) }
    var inspectedNote by remember { mutableStateOf<ScreenNote?>(null) }
    var deletingNoteId by remember { mutableStateOf<String?>(null) }
    var deleteNoteError by remember { mutableStateOf<String?>(null) }
    var activeToolPanel by remember { mutableStateOf<String?>(null) } // null | "tools" | "color" | "brush" | "bg" | "sticker"
    var historyItems by remember { mutableStateOf(container.cachedScreenNotes ?: emptyList()) }
    var historyLoading by remember { mutableStateOf(container.cachedScreenNotes == null) }
    var historyFilter by remember { mutableStateOf("all") } // "all" | "partner" | "mine"
    val thumbnailCache = remember { mutableStateMapOf<String, ImageBitmap>() }
    val stickerPaint = remember { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER } }
    val activeStrokePath = remember { Path() }

    val partnerNick = couple.partnerCoupleNickname(user.id)

    fun refreshHistory() {
        scope.launch {
            if (historyItems.isEmpty()) historyLoading = true
            container.api.getScreenNotes().onSuccess { list ->
                // Strictly newest -> oldest from top to bottom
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

    // Rich curated Apple Notes + aesthetic ink palette (36 colors, scrollable horizontal strip)
    val inkColors = listOf(
        // Reds & Pinks (Red default first)
        Color(0xFFFF3B30), // System Red (Default)
        Color(0xFFDC143C), // Crimson
        Color(0xFF991B1B), // Wine Red
        Color(0xFFFF6961), // Coral
        Color(0xFFFF2D55), // Magenta Pink
        Color(0xFFEC4899), // Hot Pink
        Color(0xFFFF85A2), // Sakura
        Color(0xFFFFB6C1), // Baby Pink
        // Oranges & Yellows
        Color(0xFFFF5722), // Vermilion
        Color(0xFFFF9500), // Tangerine
        Color(0xFFFB923C), // Peach Orange
        Color(0xFFFBBF24), // Honey Amber
        Color(0xFFFFCC00), // Sun Yellow
        Color(0xFFFDE047), // Lemon
        // Greens & Teals
        Color(0xFFA3E635), // Lime
        Color(0xFF34C759), // Apple Green
        Color(0xFF84A98C), // Matcha Sage
        Color(0xFF059669), // Emerald
        Color(0xFF14B8A6), // Mint Teal
        Color(0xFF30B0C7), // Aqua Teal
        // Blues & Indigos
        Color(0xFF5AC8FA), // Sky Blue
        Color(0xFF38BDF8), // Ice Blue
        Color(0xFF007AFF), // System Blue
        Color(0xFF1D4ED8), // Royal Blue
        Color(0xFF1E3A8A), // Navy
        Color(0xFF5856D6), // Indigo
        // Purples
        Color(0xFF7B6CCB), // Soft Lavender
        Color(0xFFAF52DE), // Purple
        Color(0xFFC084FC), // Lilac
        Color(0xFF6B21A8), // Deep Plum
        // Earth & Neutrals
        Color(0xFFC2714F), // Terracotta
        Color(0xFFA2845E), // Espresso Brown
        Color(0xFF1C1C1E), // Apple Black
        Color(0xFF636366), // Graphite
        Color(0xFFAEAEB2), // Silver Gray
        Color(0xFFFFFFFF), // White
    )
    val bgPresets = listOf(
        "white" to Color.White,
        "cream" to Color(0xFFFFF8EC),
        "pink" to Color(0xFFFFEFF6),
        "lavender" to Color(0xFFF5F0FF),
        "mint" to Color(0xFFECFDF5),
        "midnight" to Color(0xFF18122B),
    )

    val stickerPresets = listOf("❤️", "💕", "😘", "🥺", "✨", "🔥", "🌸", "🍀", "⭐", "🌙", "🎀", "🧸", "🍓", "🫶", "💌", "😊")

    // Helper: reset canvas back to a crisp blank white page after sending
    fun resetToBlankPage() {
        strokes.clear()
        redoStack.clear()
        activePoints.clear()
        caption = ""
        bgStyle = "white"
        bgColor = Color.White
        activeTool = NoteTool.PEN
        activeToolPanel = null
        drawTick++
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 100.dp)
    ) {
        HieulyTopBar(
            title = "Note",
            onBack = onBack,
            actions = {
                GlassCircleIconButton(onClick = { showHistory = true }) {
                    Icon(Icons.Default.History, contentDescription = "Lịch sử Note", tint = palette.textPrimary, modifier = Modifier.size(20.dp))
                }
            }
        )

        // Canvas area — zero touch-slop, instant dot/sticker on tap, smooth quadratic Bezier curves at 120 FPS
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(bgColor)
                .border(1.5.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(28.dp))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()

                        if (currentTool == NoteTool.STICKER) {
                            strokes.add(
                                NoteStroke(
                                    points = listOf(down.position),
                                    color = currentColor,
                                    width = (currentBrushSize * 3.2f).coerceIn(36f, 96f),
                                    sticker = currentSticker,
                                )
                            )
                            redoStack.clear()
                            drawTick++
                            return@awaitEachGesture
                        }

                        activePoints.clear()
                        activePoints.add(down.position)
                        drawTick++

                        val pointerId = down.id
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            change.historical.forEach { hist ->
                                val last = activePoints.lastOrNull()
                                if (last == null || (hist.position - last).getDistanceSquared() >= 1f) {
                                    activePoints.add(hist.position)
                                }
                            }
                            val last = activePoints.lastOrNull()
                            if (last == null || (change.position - last).getDistanceSquared() >= 1f) {
                                activePoints.add(change.position)
                            }
                            change.consume()
                            drawTick++
                        }

                        if (activePoints.isNotEmpty()) {
                            val strokeColor = when (currentTool) {
                                NoteTool.ERASER -> currentBgColor
                                NoteTool.HIGHLIGHTER -> currentColor.copy(alpha = 0.36f)
                                else -> currentColor
                            }
                            val strokeW = when (currentTool) {
                                NoteTool.ERASER -> (currentBrushSize * 2.2f).coerceAtLeast(22f)
                                NoteTool.HIGHLIGHTER -> (currentBrushSize * 2.4f).coerceAtLeast(24f)
                                else -> currentBrushSize
                            }
                            strokes.add(
                                NoteStroke(
                                    points = activePoints.toList(),
                                    color = strokeColor,
                                    width = strokeW,
                                    isEraser = currentTool == NoteTool.ERASER,
                                )
                            )
                            redoStack.clear()
                            activePoints.clear()
                            drawTick++
                        }
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                // Read drawTick so Canvas invalidates immediately on every touch sample with 0 list copies
                val tick = drawTick
                @Suppress("UNUSED_EXPRESSION")
                tick

                strokes.forEach { s ->
                    if (s.sticker != null && s.points.isNotEmpty()) {
                        val pt = s.points[0]
                        stickerPaint.textSize = s.width
                        val fm = stickerPaint.fontMetrics
                        val cy = pt.y - (fm.ascent + fm.descent) / 2f
                        drawContext.canvas.nativeCanvas.drawText(s.sticker, pt.x, cy, stickerPaint)
                    } else {
                        val drawCol = if (s.isEraser) bgColor else s.color
                        if (s.points.size == 1) {
                            drawCircle(color = drawCol, radius = s.width / 2f, center = s.points[0])
                        } else if (s.cachedPath != null) {
                            drawPath(s.cachedPath, drawCol, style = Stroke(s.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                }
                if (activePoints.isNotEmpty()) {
                    val liveColor = when (currentTool) {
                        NoteTool.ERASER -> bgColor
                        NoteTool.HIGHLIGHTER -> currentColor.copy(alpha = 0.36f)
                        else -> currentColor
                    }
                    val liveW = when (currentTool) {
                        NoteTool.ERASER -> (currentBrushSize * 2.2f).coerceAtLeast(22f)
                        NoteTool.HIGHLIGHTER -> (currentBrushSize * 2.4f).coerceAtLeast(24f)
                        else -> currentBrushSize
                    }
                    if (activePoints.size == 1) {
                        drawCircle(color = liveColor, radius = liveW / 2f, center = activePoints[0])
                    } else {
                        buildSmoothPathInto(activePoints, activeStrokePath)
                        drawPath(activeStrokePath, liveColor, style = Stroke(liveW, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
            }
            if (strokes.isEmpty() && activePoints.isEmpty() && drawTick >= 0) {
                Text(
                    text = "Vẽ Note dễ thương để hiện realtime trên màn hình khóa $partnerNick ❤️",
                    color = if (bgStyle == "midnight") Color.White.copy(alpha = 0.6f) else Color(0xFF7C7394),
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                )
            }
        }

        // Apple Notes-style compact Liquid Glass Toolbox
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            cornerRadius = 26.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Expandable Horizontal Color Palette (Apple Notes style)
                AnimatedVisibility(
                    visible = activeToolPanel == "color",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.45f), RoundedCornerShape(18.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        inkColors.forEach { c ->
                            val selected = activeColor == c
                            Box(
                                modifier = Modifier
                                    .size(if (selected) 34.dp else 28.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) palette.accent else Color.Gray.copy(alpha = 0.35f),
                                        shape = CircleShape
                                    )
                                    .clickable { activeColor = c }
                            )
                        }
                    }
                }

                // Expandable Brush Thickness Picker: single live preview dot on top + slider below
                AnimatedVisibility(
                    visible = activeToolPanel == "brush",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.45f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier.height(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(brushSize.coerceIn(3f, 32f).dp)
                                    .background(
                                        activeColor.let { if (it == Color.White && !palette.isDark) Color(0xFF3E3550) else it },
                                        CircleShape
                                    )
                            )
                        }
                        Slider(
                            value = brushSize,
                            onValueChange = { brushSize = it },
                            valueRange = 3f..34f,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Expandable Horizontal Paper Background Picker
                AnimatedVisibility(
                    visible = activeToolPanel == "bg",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.45f), RoundedCornerShape(18.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Nền:", fontSize = 12.sp, color = palette.textSecondary, fontWeight = FontWeight.Medium)
                        bgPresets.forEach { (key, col) ->
                            val selected = bgStyle == key
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(col)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) palette.accent else Color.Gray.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(9.dp)
                                    )
                                    .clickable { bgStyle = key; bgColor = col }
                            )
                        }
                    }
                }

                // Expandable Emoji Sticker Strip
                AnimatedVisibility(
                    visible = activeToolPanel == "sticker",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.45f), RoundedCornerShape(18.dp))
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        stickerPresets.forEach { emoji ->
                            val selected = activeTool == NoteTool.STICKER && selectedSticker == emoji
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) palette.accent.copy(alpha = 0.22f) else Color.Transparent)
                                    .clickable {
                                        selectedSticker = emoji
                                        activeTool = NoteTool.STICKER
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(emoji, fontSize = 20.sp)
                            }
                        }
                    }
                }

                // Expandable Tool Mode Picker (Pen / Highlighter / Eraser)
                AnimatedVisibility(
                    visible = activeToolPanel == "tools",
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.45f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            Triple(NoteTool.PEN, "Bút", Icons.Default.Edit),
                            Triple(NoteTool.HIGHLIGHTER, "Dạ quang", Icons.Default.Brush),
                            Triple(NoteTool.ERASER, "Tẩy", Icons.Default.AutoFixNormal),
                        ).forEach { (tool, label, icon) ->
                            val active = activeTool == tool
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) palette.accent else Color.Transparent)
                                    .clickable { activeTool = tool }
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(icon, contentDescription = label, tint = if (active) Color.White else palette.textPrimary, modifier = Modifier.size(16.dp))
                                Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = if (active) Color.White else palette.textPrimary)
                            }
                        }
                    }
                }

                // Main single-row Apple Notes-style Toolbar (Undo, Redo, Clear All, Tool Mode, Sticker, Paper Bg, Brush Size, Color Wheel)
                val rainbowBrush = remember {
                    Brush.sweepGradient(
                        listOf(
                            Color(0xFFFF3B30),
                            Color(0xFFFF9500),
                            Color(0xFFFFCC00),
                            Color(0xFF34C759),
                            Color(0xFF007AFF),
                            Color(0xFFAF52DE),
                            Color(0xFFFF2D55),
                            Color(0xFFFF3B30),
                        )
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Undo
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.50f))
                            .clickable(enabled = strokes.isNotEmpty()) {
                                if (strokes.isNotEmpty()) {
                                    redoStack.add(strokes.removeAt(strokes.lastIndex))
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Hoàn tác",
                            tint = if (strokes.isNotEmpty()) palette.textPrimary else palette.textSecondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // Redo
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.50f))
                            .clickable(enabled = redoStack.isNotEmpty()) {
                                if (redoStack.isNotEmpty()) {
                                    strokes.add(redoStack.removeAt(redoStack.lastIndex))
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Redo,
                            contentDescription = "Làm lại",
                            tint = if (redoStack.isNotEmpty()) palette.textPrimary else palette.textSecondary.copy(alpha = 0.4f),
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // Clear All
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.50f))
                            .clickable(enabled = strokes.isNotEmpty()) {
                                strokes.clear()
                                redoStack.clear()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.DeleteSweep,
                            contentDescription = "Xóa toàn bộ chữ",
                            tint = if (strokes.isNotEmpty()) palette.danger else palette.danger.copy(alpha = 0.35f),
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    // Tool Mode button (Pen / Highlighter / Eraser)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (activeToolPanel == "tools" || activeTool == NoteTool.HIGHLIGHTER || activeTool == NoteTool.ERASER)
                                    palette.accent.copy(alpha = 0.18f)
                                else Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.50f)
                            )
                            .clickable { activeToolPanel = if (activeToolPanel == "tools") null else "tools" },
                        contentAlignment = Alignment.Center
                    ) {
                        val toolIcon = when (activeTool) {
                            NoteTool.HIGHLIGHTER -> Icons.Default.Brush
                            NoteTool.ERASER -> Icons.Default.AutoFixNormal
                            else -> Icons.Default.Edit
                        }
                        Icon(toolIcon, contentDescription = "Chọn bút", tint = palette.textPrimary, modifier = Modifier.size(18.dp))
                    }

                    // Sticker button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (activeToolPanel == "sticker" || activeTool == NoteTool.STICKER)
                                    palette.accent.copy(alpha = 0.18f)
                                else Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.50f)
                            )
                            .clickable {
                                activeToolPanel = if (activeToolPanel == "sticker") null else "sticker"
                                activeTool = NoteTool.STICKER
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Mood, contentDescription = "Nhãn dán", tint = palette.textPrimary, modifier = Modifier.size(19.dp))
                    }

                    // Paper Background Selector button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (activeToolPanel == "bg") palette.accent.copy(alpha = 0.18f)
                                else Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.50f)
                            )
                            .clickable { activeToolPanel = if (activeToolPanel == "bg") null else "bg" },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(19.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(bgColor)
                                .border(1.5.dp, Color.Gray.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
                        )
                    }

                    // Brush Thickness Selector button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (activeToolPanel == "brush") palette.accent.copy(alpha = 0.18f)
                                else Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.50f)
                            )
                            .clickable { activeToolPanel = if (activeToolPanel == "brush") null else "brush" },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size((brushSize * 0.68f).coerceIn(6f, 20f).dp)
                                .background(
                                    activeColor.let { if (it == Color.White && !palette.isDark) Color(0xFF3E3550) else it },
                                    CircleShape
                                )
                        )
                    }

                    // Iconic Apple Notes Color Wheel Button
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (activeToolPanel == "color") palette.accent.copy(alpha = 0.18f)
                                else Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.50f)
                            )
                            .clickable {
                                activeToolPanel = if (activeToolPanel == "color") null else "color"
                                if (activeTool == NoteTool.ERASER || activeTool == NoteTool.STICKER) {
                                    activeTool = NoteTool.PEN
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .border(width = 2.8.dp, brush = rainbowBrush, shape = CircleShape)
                                .padding(5.dp)
                                .clip(CircleShape)
                                .background(activeColor)
                        )
                    }
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(100) },
                    placeholder = { Text("Ghi chú") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        scope.launch {
                            sending = true
                            statusMsg = null
                            val strokesSnapshot = strokes.toList()
                            val bgColorSnapshot = bgColor
                            val bgStyleSnapshot = bgStyle
                            val captionSnapshot = caption
                            val b64 = withContext(Dispatchers.Default) {
                                renderNoteBitmapBase64(strokesSnapshot, bgColorSnapshot, 960, 540)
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
                    enabled = !sending && (strokes.isNotEmpty() || caption.isNotBlank()),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (sending) "Đang gửi..." else "Gửi Note tới $partnerNick", fontWeight = FontWeight.Bold)
                }
                if (statusMsg != null) {
                    Text(statusMsg!!, fontSize = 12.sp, color = palette.accent, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
    }

    if (showHistory) {
        val fmt = remember { SimpleDateFormat("HH:mm • dd/MM/yyyy", Locale.getDefault()) }
        val filtered = remember(historyItems, historyFilter, user.id) {
            when (historyFilter) {
                "partner" -> historyItems.filter { it.authorId != user.id }
                "mine" -> historyItems.filter { it.authorId == user.id }
                else -> historyItems
            }
        }
        AlertDialog(
            onDismissRequest = { showHistory = false },
            title = {
                Text("Lịch sử Note", fontWeight = FontWeight.Bold, fontSize = 17.sp)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) Color.White else palette.textPrimary,
                                    fontSize = 11.5.sp,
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
                                modifier = Modifier.fillMaxWidth().height(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Đang tải lịch sử...", fontSize = 13.sp, color = palette.textSecondary)
                            }
                        }
                        filtered.isEmpty() -> {
                            Box(
                                modifier = Modifier.fillMaxWidth().height(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Chưa có lời nhắc nào ở mục này.", fontSize = 13.sp, color = palette.textSecondary)
                            }
                        }
                        else -> {
                            LazyColumn(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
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
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                if (isPartner) palette.accent.copy(alpha = 0.10f)
                                                else Color.Gray.copy(alpha = 0.08f)
                                            )
                                            .clickable {
                                                deleteNoteError = null
                                                inspectedNote = note
                                            }
                                            .padding(8.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = 96.dp, height = 56.dp)
                                                .clip(RoundedCornerShape(10.dp))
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
                                                Text("🎨", fontSize = 16.sp)
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = senderLabel,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (isPartner) palette.accent else palette.textPrimary
                                                )
                                                Text(
                                                    text = fmt.format(Date(note.createdAt)),
                                                    fontSize = 10.sp,
                                                    color = palette.textSecondary
                                                )
                                            }
                                            Text(
                                                text = note.caption.ifBlank { "(Chỉ có nét vẽ)" },
                                                fontSize = 12.sp,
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
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistory = false }) {
                    Text("Đóng", fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    // Full Note Detail Dialog (inspect partner's or own Note, and delete own Note!)
    inspectedNote?.let { note ->
        val fmt = remember { SimpleDateFormat("HH:mm • dd/MM/yyyy", Locale.getDefault()) }
        val isMine = note.authorId == user.id
        val senderLabel = if (isMine) "Bạn" else partnerNick
        val thumb = thumbnailCache[note.id]
        val isDeleting = deletingNoteId == note.id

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

        AlertDialog(
            onDismissRequest = { if (!isDeleting) inspectedNote = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isMine) "Note của bạn" else "Note từ $senderLabel",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = fmt.format(Date(note.createdAt)),
                        fontSize = 11.sp,
                        color = palette.textSecondary
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(Color.White)
                            .border(1.dp, Color.Gray.copy(alpha = 0.22f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (thumb != null) {
                            Image(
                                bitmap = thumb,
                                contentDescription = "Chi tiết Note từ $senderLabel",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize().padding(4.dp)
                            )
                        } else {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Text(
                        text = note.caption.ifBlank { "(Chỉ có nét vẽ)" },
                        fontSize = 14.sp,
                        color = palette.textPrimary
                    )
                    if (deleteNoteError != null) {
                        Text(deleteNoteError!!, fontSize = 12.sp, color = palette.danger)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = !isDeleting,
                    onClick = { inspectedNote = null }
                ) {
                    Text("Đóng", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = if (isMine) {
                {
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
                            Icon(Icons.Default.Delete, contentDescription = null, tint = palette.danger, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Xóa Note", color = palette.danger, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            } else null
        )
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

private fun renderNoteBitmapBase64(strokes: List<NoteStroke>, bgColor: Color, w: Int, h: Int): String {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    c.drawColor(bgColor.toArgb())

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
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = strokeColor
                        style = Paint.Style.STROKE
                        strokeWidth = strokeW
                        strokeCap = Paint.Cap.ROUND
                        strokeJoin = Paint.Join.ROUND
                    }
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
                    c.drawPath(path, p)
                }
            }
        }
    }
    val out = ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}
