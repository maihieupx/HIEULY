package com.vn.hieuly.feature.screennote

import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckBoxOutlineBlank
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.LiquidGlassCard
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

internal enum class AppleNoteTool(val labelVi: String, val isInking: Boolean) {
    PEN("Bút mực", true),
    FOUNTAIN("Bút máy", true),
    HIGHLIGHTER("Dạ quang", true),
    PENCIL("Bút chì", true),
    WATERCOLOR("Màu nước", true),
    ERASER("Tẩy", false),
    LASSO("Chọn vùng", false),
    SHAPE("Hình khối", false),
    STICKER("Nhãn dán", false),
}

internal enum class EraserMode(val labelVi: String) {
    OBJECT("Tẩy nguyên nét"),
    PIXEL("Tẩy từng điểm"),
}

internal enum class PaperPattern(val key: String, val labelVi: String) {
    BLANK("blank", "Trơn"),
    LINED("lined", "Kẻ ngang"),
    GRID("grid", "Ô vuông"),
}

internal enum class NoteShapeKind(val labelVi: String) {
    LINE("Đường thẳng"),
    ARROW("Mũi tên"),
    RECT("Hình vuông"),
    CIRCLE("Hình tròn"),
    HEART("Trái tim"),
    STAR("Ngôi sao"),
}

internal enum class ApplePopoverKind {
    TOOL_DETAIL,
    ERASER_DETAIL,
    COLOR_PICKER,
    PLUS_MENU,
}

internal val APPLE_NOTE_PALETTE: List<Color> = listOf(
    // Reds & Pinks (Red default first)
    Color(0xFFFF3B30), Color(0xFFDC143C), Color(0xFF991B1B), Color(0xFFFF6961),
    Color(0xFFFF2D55), Color(0xFFEC4899), Color(0xFFFF85A2), Color(0xFFFFB6C1),
    // Oranges & Yellows
    Color(0xFFFF5722), Color(0xFFFF9500), Color(0xFFFB923C), Color(0xFFFBBF24),
    Color(0xFFFFCC00), Color(0xFFFDE047),
    // Greens & Teals
    Color(0xFFA3E635), Color(0xFF34C759), Color(0xFF84A98C), Color(0xFF059669),
    Color(0xFF14B8A6), Color(0xFF30B0C7),
    // Blues & Indigos
    Color(0xFF5AC8FA), Color(0xFF38BDF8), Color(0xFF007AFF), Color(0xFF1D4ED8),
    Color(0xFF1E3A8A), Color(0xFF5856D6),
    // Purples
    Color(0xFF7B6CCB), Color(0xFFAF52DE), Color(0xFFC084FC), Color(0xFF6B21A8),
    // Earth & Neutrals
    Color(0xFFC2714F), Color(0xFFA2845E), Color(0xFF1C1C1E), Color(0xFF636366),
    Color(0xFFAEAEB2), Color(0xFFFFFFFF),
)

internal val APPLE_PAPER_COLORS: List<Pair<String, Color>> = listOf(
    "white" to Color.White,
    "cream" to Color(0xFFFFF9EC),
    "pink" to Color(0xFFFFEFF6),
    "lavender" to Color(0xFFF5F0FF),
    "mint" to Color(0xFFECFDF5),
    "midnight" to Color(0xFF18122B),
)

internal val APPLE_STICKER_PRESETS: List<String> = listOf(
    "❤️", "💕", "😘", "🥺", "✨", "🔥", "🌸", "🍀", "⭐",
    "🌙", "🎀", "🧸", "🍓", "🫶", "💌", "😊", "🦋", "🌷",
)

/**
 * Custom Canvas-drawn upright Apple PencilKit physical tool illustration that slides up
 * smoothly with spring bounce when selected, and tints its tip/band with the active ink color!
 */
@Composable
internal fun AppleToolNibButton(
    tool: AppleNoteTool,
    inkColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val liftDp by animateDpAsState(
        targetValue = if (selected) (-9).dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 380f),
        label = "toolLift"
    )
    val scale by animateFloatAsState(
        targetValue = if (selected) 1.09f else 0.96f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 420f),
        label = "toolScale"
    )
    val isDark = LocalHlyPalette.current.isDark
    val bodyLight = if (isDark) Color(0xFFE5E7EB) else Color(0xFFF8FAFC)
    val bodyShade = if (isDark) Color(0xFF9CA3AF) else Color(0xFFCBD5E1)
    val bandColor = if (tool.isInking) inkColor else Color(0xFF94A3B8)

    Box(
        modifier = Modifier
            .width(36.dp)
            .height(50.dp)
            .offset(y = liftDp)
            .scale(scale)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width * 0.5f
            val w = size.width
            val h = size.height
            val barrelW = w * 0.44f
            val barrelLeft = cx - barrelW / 2f
            val barrelRight = cx + barrelW / 2f

            when (tool) {
                AppleNoteTool.PEN -> {
                    // Sleek Apple Monoline/Pen tapered cone + colored tip + metallic collar
                    val tipY = h * 0.12f
                    val shoulderY = h * 0.44f
                    val cone = Path().apply {
                        moveTo(cx, tipY)
                        lineTo(barrelRight, shoulderY)
                        lineTo(barrelLeft, shoulderY)
                        close()
                    }
                    drawPath(cone, Brush.horizontalGradient(listOf(bodyLight, bodyShade), barrelLeft, barrelRight))
                    // Ink nib tip
                    val nib = Path().apply {
                        moveTo(cx, tipY)
                        lineTo(cx + barrelW * 0.16f, tipY + h * 0.11f)
                        lineTo(cx - barrelW * 0.16f, tipY + h * 0.11f)
                        close()
                    }
                    drawPath(nib, bandColor)
                    // Barrel + color band
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(bodyLight, bodyShade), barrelLeft, barrelRight),
                        topLeft = Offset(barrelLeft, shoulderY),
                        size = Size(barrelW, h - shoulderY)
                    )
                    drawRect(
                        color = bandColor,
                        topLeft = Offset(barrelLeft, shoulderY + h * 0.08f),
                        size = Size(barrelW, h * 0.11f)
                    )
                }

                AppleNoteTool.FOUNTAIN -> {
                    // Classic gold/steel calligraphy fountain pen nib with slit & breather hole
                    val tipY = h * 0.08f
                    val nibBaseY = h * 0.46f
                    val nibPath = Path().apply {
                        moveTo(cx, tipY)
                        lineTo(cx + barrelW * 0.42f, h * 0.30f)
                        lineTo(cx + barrelW * 0.28f, nibBaseY)
                        lineTo(cx - barrelW * 0.28f, nibBaseY)
                        lineTo(cx - barrelW * 0.42f, h * 0.30f)
                        close()
                    }
                    drawPath(
                        nibPath,
                        Brush.horizontalGradient(
                            listOf(Color(0xFFFDE68A), Color(0xFFD97706)),
                            cx - barrelW * 0.42f,
                            cx + barrelW * 0.42f
                        )
                    )
                    drawLine(Color(0xFF451A03), Offset(cx, tipY + 2f), Offset(cx, h * 0.30f), strokeWidth = 1.6f)
                    drawCircle(Color(0xFF451A03), radius = 2.2f, center = Offset(cx, h * 0.31f))
                    // Dark sleek barrel + colored ring
                    drawRoundRect(
                        color = Color(0xFF27272A),
                        topLeft = Offset(barrelLeft, nibBaseY),
                        size = Size(barrelW, h - nibBaseY + 6f),
                        cornerRadius = CornerRadius(4f, 4f)
                    )
                    drawRect(
                        color = bandColor,
                        topLeft = Offset(barrelLeft, nibBaseY + h * 0.06f),
                        size = Size(barrelW, h * 0.10f)
                    )
                }

                AppleNoteTool.HIGHLIGHTER -> {
                    // Iconic angled chisel-tip wide Apple Highlighter
                    val chiselTopL = h * 0.18f
                    val chiselTopR = h * 0.10f
                    val collarY = h * 0.34f
                    val chisel = Path().apply {
                        moveTo(cx - barrelW * 0.34f, chiselTopL)
                        lineTo(cx + barrelW * 0.34f, chiselTopR)
                        lineTo(cx + barrelW * 0.34f, collarY)
                        lineTo(cx - barrelW * 0.34f, collarY)
                        close()
                    }
                    drawPath(chisel, bandColor.copy(alpha = 0.88f))
                    val wideW = barrelW * 1.26f
                    val wideL = cx - wideW / 2f
                    val neck = Path().apply {
                        moveTo(cx - barrelW * 0.38f, collarY)
                        lineTo(cx + barrelW * 0.38f, collarY)
                        lineTo(wideL + wideW, h * 0.48f)
                        lineTo(wideL, h * 0.48f)
                        close()
                    }
                    drawPath(neck, Brush.horizontalGradient(listOf(bodyLight, bodyShade), wideL, wideL + wideW))
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(bodyLight, bodyShade), wideL, wideL + wideW),
                        topLeft = Offset(wideL, h * 0.48f),
                        size = Size(wideW, h * 0.52f)
                    )
                    drawRect(
                        color = bandColor.copy(alpha = 0.78f),
                        topLeft = Offset(wideL, h * 0.54f),
                        size = Size(wideW, h * 0.14f)
                    )
                }

                AppleNoteTool.PENCIL -> {
                    // Authentic wooden conical graphite pencil
                    val tipY = h * 0.11f
                    val woodBaseY = h * 0.42f
                    val wood = Path().apply {
                        moveTo(cx, tipY)
                        lineTo(barrelRight, woodBaseY)
                        lineTo(barrelLeft, woodBaseY)
                        close()
                    }
                    drawPath(wood, Brush.horizontalGradient(listOf(Color(0xFFF3D5B5), Color(0xFFD4A373)), barrelLeft, barrelRight))
                    val lead = Path().apply {
                        moveTo(cx, tipY)
                        lineTo(cx + barrelW * 0.18f, tipY + h * 0.11f)
                        lineTo(cx - barrelW * 0.18f, tipY + h * 0.11f)
                        close()
                    }
                    drawPath(lead, bandColor)
                    // Faceted pencil body
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(bodyLight, bodyShade), barrelLeft, barrelRight),
                        topLeft = Offset(barrelLeft, woodBaseY),
                        size = Size(barrelW, h - woodBaseY)
                    )
                    drawLine(bodyShade, Offset(cx - barrelW * 0.16f, woodBaseY), Offset(cx - barrelW * 0.16f, h), 1.3f)
                    drawLine(bodyShade, Offset(cx + barrelW * 0.16f, woodBaseY), Offset(cx + barrelW * 0.16f, h), 1.3f)
                    drawRect(bandColor, Offset(barrelLeft, woodBaseY + h * 0.08f), Size(barrelW, h * 0.10f))
                }

                AppleNoteTool.WATERCOLOR -> {
                    // Pointed watercolor brush bristles + silver ferrule + wooden/color handle
                    val tipY = h * 0.08f
                    val ferruleTop = h * 0.38f
                    val ferruleBot = h * 0.54f
                    val bristles = Path().apply {
                        moveTo(cx, tipY)
                        quadraticTo(cx + barrelW * 0.58f, h * 0.25f, cx + barrelW * 0.36f, ferruleTop)
                        lineTo(cx - barrelW * 0.36f, ferruleTop)
                        quadraticTo(cx - barrelW * 0.58f, h * 0.25f, cx, tipY)
                        close()
                    }
                    drawPath(bristles, Brush.verticalGradient(listOf(bandColor, bandColor.copy(alpha = 0.55f)), tipY, ferruleTop))
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFFE2E8F0), Color(0xFF94A3B8)), barrelLeft, barrelRight),
                        topLeft = Offset(barrelLeft, ferruleTop),
                        size = Size(barrelW, ferruleBot - ferruleTop)
                    )
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(bodyLight, bodyShade), barrelLeft, barrelRight),
                        topLeft = Offset(barrelLeft, ferruleBot),
                        size = Size(barrelW, h - ferruleBot)
                    )
                    drawRect(bandColor.copy(alpha = 0.85f), Offset(barrelLeft, ferruleBot + h * 0.06f), Size(barrelW, h * 0.09f))
                }

                AppleNoteTool.ERASER -> {
                    // Iconic pink-top + white-sleeve angled Apple Eraser block
                    val eW = barrelW * 1.18f
                    val eL = cx - eW / 2f
                    val topY = h * 0.16f
                    val splitY = h * 0.44f
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(Color(0xFFFBCFE8), Color(0xFFF472B6)), eL, eL + eW),
                        topLeft = Offset(eL, topY),
                        size = Size(eW, splitY - topY + 6f),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    drawRect(
                        brush = Brush.horizontalGradient(listOf(bodyLight, bodyShade), eL, eL + eW),
                        topLeft = Offset(eL, splitY),
                        size = Size(eW, h - splitY)
                    )
                    drawLine(Color(0xFFEC4899).copy(alpha = 0.35f), Offset(eL, splitY), Offset(eL + eW, splitY), 2f)
                }

                AppleNoteTool.LASSO -> {
                    // Iconic Apple PencilKit striped grey-and-white Lasso selection tool
                    val tipY = h * 0.12f
                    val shoulderY = h * 0.42f
                    val cone = Path().apply {
                        moveTo(cx, tipY)
                        lineTo(barrelRight, shoulderY)
                        lineTo(barrelLeft, shoulderY)
                        close()
                    }
                    drawPath(cone, Brush.horizontalGradient(listOf(Color(0xFFF1F5F9), Color(0xFFCBD5E1)), barrelLeft, barrelRight))
                    // Dashed grey lasso tip stripes
                    drawLine(Color(0xFF475569), Offset(cx - 2.5f, tipY + 6f), Offset(cx + 2.5f, tipY + 6f), 2.5f)
                    drawRect(
                        color = Color(0xFFF8FAFC),
                        topLeft = Offset(barrelLeft, shoulderY),
                        size = Size(barrelW, h - shoulderY)
                    )
                    // Diagonal barber-pole stripes like Apple's Lasso
                    var sy = shoulderY + 4f
                    while (sy < h) {
                        drawLine(
                            color = Color(0xFF64748B),
                            start = Offset(barrelLeft, sy),
                            end = Offset(barrelRight, sy + 6f),
                            strokeWidth = 3f
                        )
                        sy += 11f
                    }
                }

                else -> Unit
            }
        }
    }
}

/** Iconic silver tick-marked Apple Ruler toggle button in the toolbar. */
@Composable
internal fun AppleRulerToolButton(
    active: Boolean,
    onClick: () -> Unit,
) {
    val liftDp by animateDpAsState(
        targetValue = if (active) (-7).dp else 2.dp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 380f),
        label = "rulerLift"
    )
    Box(
        modifier = Modifier
            .width(34.dp)
            .height(48.dp)
            .offset(y = liftDp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val rw = size.width * 0.56f
            val rl = (size.width - rw) / 2f
            val topY = size.height * 0.14f
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    if (active) listOf(Color(0xFFE0F2FE), Color(0xFF38BDF8))
                    else listOf(Color(0xFFF1F5F9), Color(0xFFCBD5E1)),
                    rl,
                    rl + rw
                ),
                topLeft = Offset(rl, topY),
                size = Size(rw, size.height - topY + 6f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            var ty = topY + 7f
            var tickIdx = 0
            while (ty < size.height - 2f) {
                val len = if (tickIdx % 2 == 0) rw * 0.44f else rw * 0.28f
                drawLine(
                    color = if (active) Color(0xFF0369A1) else Color(0xFF475569),
                    start = Offset(rl, ty),
                    end = Offset(rl + len, ty),
                    strokeWidth = 1.6f
                )
                ty += 6.5f
                tickIdx++
            }
        }
    }
}

/**
 * Bouncy Liquid Glass Detail Popover right above the Apple Notes toolbar!
 * Pops open with tactile iOS spring physics + real AGSL LiquidGlassCard refraction.
 */
@Composable
internal fun AppleBouncyToolPopover(
    visiblePopover: ApplePopoverKind?,
    activeTool: AppleNoteTool,
    activeColor: Color,
    brushSize: Float,
    brushOpacity: Float,
    eraserMode: EraserMode,
    bgStyle: String,
    paperPattern: PaperPattern,
    selectedSticker: String,
    selectedShape: NoteShapeKind,
    onBrushSizeChange: (Float) -> Unit,
    onBrushOpacityChange: (Float) -> Unit,
    onEraserModeChange: (EraserMode) -> Unit,
    onClearCanvas: () -> Unit,
    onColorSelected: (Color) -> Unit,
    onPaperColorSelected: (String, Color) -> Unit,
    onPaperPatternSelected: (PaperPattern) -> Unit,
    onStickerPicked: (String) -> Unit,
    onShapePicked: (NoteShapeKind) -> Unit,
) {
    val palette = LocalHlyPalette.current

    AnimatedVisibility(
        visible = visiblePopover != null,
        enter = scaleIn(
            initialScale = 0.84f,
            transformOrigin = TransformOrigin(0.5f, 1f),
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 380f)
        ) + slideInVertically(
            initialOffsetY = { it / 3 },
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = 380f)
        ) + fadeIn(),
        exit = scaleOut(
            targetScale = 0.88f,
            transformOrigin = TransformOrigin(0.5f, 1f),
            animationSpec = spring(stiffness = Spring.StiffnessMedium)
        ) + slideOutVertically(targetOffsetY = { it / 4 }) + fadeOut()
    ) {
        if (visiblePopover != null) {
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 4.dp),
                cornerRadius = 24.dp
            ) {
                AnimatedContent(
                    targetState = visiblePopover,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "applePopoverSwap"
                ) { kind ->
                    when (kind) {
                        ApplePopoverKind.TOOL_DETAIL -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = activeTool.labelVi,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = palette.textPrimary
                                    )
                                    Text(
                                        text = "${brushSize.toInt()} px • ${(brushOpacity * 100).toInt()}%",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.textSecondary
                                    )
                                }

                                // Live interactive Apple-style preview dot + wavy preview stroke!
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.42f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val previewCol = activeColor
                                        .let { if (it == Color.White && !palette.isDark) Color(0xFF3E3550) else it }
                                        .copy(alpha = resolveEffectiveOpacity(activeTool, brushOpacity))
                                    Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
                                        val cy = size.height / 2f
                                        val dotR = (brushSize * 0.50f).coerceIn(2.5f, 15f)
                                        drawCircle(previewCol, radius = dotR, center = Offset(dotR + 4f, cy))
                                        val wave = Path().apply {
                                            val sx = dotR * 2f + 22f
                                            val ex = size.width - 6f
                                            val mid = (sx + ex) / 2f
                                            moveTo(sx, cy)
                                            quadraticTo((sx + mid) / 2f, cy - 12f, mid, cy)
                                            quadraticTo((mid + ex) / 2f, cy + 12f, ex, cy)
                                        }
                                        val cap = if (activeTool == AppleNoteTool.HIGHLIGHTER) StrokeCap.Square else StrokeCap.Round
                                        drawPath(
                                            wave,
                                            previewCol,
                                            style = Stroke(width = (brushSize * 0.72f).coerceIn(3f, 24f), cap = cap, join = StrokeJoin.Round)
                                        )
                                    }
                                }

                                // Thickness Slider
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Cỡ nét", fontSize = 11.5.sp, color = palette.textSecondary, modifier = Modifier.width(52.dp))
                                    Slider(
                                        value = brushSize,
                                        onValueChange = onBrushSizeChange,
                                        valueRange = 2f..36f,
                                        modifier = Modifier.weight(1f),
                                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                                    )
                                }

                                // Opacity Slider (authentic Apple PencilKit!)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Độ đậm", fontSize = 11.5.sp, color = palette.textSecondary, modifier = Modifier.width(52.dp))
                                    Slider(
                                        value = brushOpacity,
                                        onValueChange = onBrushOpacityChange,
                                        valueRange = 0.15f..1f,
                                        modifier = Modifier.weight(1f),
                                        colors = SliderDefaults.colors(thumbColor = palette.accent, activeTrackColor = palette.accent)
                                    )
                                }
                            }
                        }

                        ApplePopoverKind.ERASER_DETAIL -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Tẩy", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = palette.textPrimary)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    EraserMode.entries.forEach { mode ->
                                        val active = eraserMode == mode
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(
                                                    if (active) palette.accent
                                                    else Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.45f)
                                                )
                                                .clickable { onEraserModeChange(mode) }
                                                .padding(vertical = 9.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = mode.labelVi,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (active) Color.White else palette.textPrimary
                                            )
                                        }
                                    }
                                }
                                if (eraserMode == EraserMode.PIXEL) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("Cỡ tẩy", fontSize = 11.5.sp, color = palette.textSecondary, modifier = Modifier.width(52.dp))
                                        Slider(
                                            value = brushSize,
                                            onValueChange = onBrushSizeChange,
                                            valueRange = 6f..40f,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(palette.danger.copy(alpha = 0.14f))
                                        .clickable(onClick = onClearCanvas)
                                        .padding(vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = palette.danger, modifier = Modifier.size(17.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Xóa toàn bộ trang", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.danger)
                                }
                            }
                        }

                        ApplePopoverKind.COLOR_PICKER -> {
                            AppleColorPickerPopoverContent(
                                activeColor = activeColor,
                                onColorSelected = onColorSelected
                            )
                        }

                        ApplePopoverKind.PLUS_MENU -> {
                            ApplePlusMenuPopoverContent(
                                bgStyle = bgStyle,
                                paperPattern = paperPattern,
                                selectedSticker = selectedSticker,
                                selectedShape = selectedShape,
                                activeTool = activeTool,
                                onPaperColorSelected = onPaperColorSelected,
                                onPaperPatternSelected = onPaperPatternSelected,
                                onStickerPicked = onStickerPicked,
                                onShapePicked = onShapePicked,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppleColorPickerPopoverContent(
    activeColor: Color,
    onColorSelected: (Color) -> Unit,
) {
    val palette = LocalHlyPalette.current
    var tab by remember { mutableIntStateOf(0) } // 0 = Lưới (Grid), 1 = Quang phổ (Spectrum)
    val initialHsv = remember(activeColor) {
        val hsv = FloatArray(3)
        AndroidColor.colorToHSV(activeColor.toArgb(), hsv)
        hsv
    }
    var hue by remember { mutableFloatStateOf(initialHsv[0]) }
    var sat by remember { mutableFloatStateOf(initialHsv[1]) }
    var value by remember { mutableFloatStateOf(initialHsv[2].coerceAtLeast(0.2f)) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.42f))
                .padding(3.dp)
        ) {
            listOf("Lưới màu", "Quang phổ").forEachIndexed { idx, label ->
                val sel = tab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) palette.accent else Color.Transparent)
                        .clickable { tab = idx }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else palette.textPrimary)
                }
            }
        }

        if (tab == 0) {
            // Horizontal scrollable 2-row Apple grid (36 rich curated colors)
            val topRow = remember { APPLE_NOTE_PALETTE.take(18) }
            val botRow = remember { APPLE_NOTE_PALETTE.drop(18) }
            val scroll = rememberScrollState()
            Column(
                modifier = Modifier.horizontalScroll(scroll),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                listOf(topRow, botRow).forEach { rowColors ->
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        rowColors.forEach { c ->
                            val selected = activeColor == c
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) palette.accent else Color.Gray.copy(alpha = 0.35f),
                                        shape = CircleShape
                                    )
                                    .clickable { onColorSelected(c) }
                            )
                        }
                    }
                }
            }
        } else {
            // Interactive 2D Spectrum Hue x Saturation Pad + Brightness Slider (just like iOS Color Picker!)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .pointerInput(value) {
                        detectTapGestures { pos ->
                            hue = ((pos.x / size.width).coerceIn(0f, 1f)) * 360f
                            sat = 1f - (pos.y / size.height).coerceIn(0f, 1f)
                            onColorSelected(Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))))
                        }
                    }
                    .pointerInput(value) {
                        detectDragGestures { change, _ ->
                            change.consume()
                            hue = ((change.position.x / size.width).coerceIn(0f, 1f)) * 360f
                            sat = 1f - (change.position.y / size.height).coerceIn(0f, 1f)
                            onColorSelected(Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))))
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRect(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Red, Color.Yellow, Color.Green,
                                Color.Cyan, Color.Blue, Color.Magenta, Color.Red
                            )
                        )
                    )
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.White)))
                    if (value < 1f) {
                        drawRect(Color.Black.copy(alpha = 1f - value))
                    }
                    val cx = (hue / 360f) * size.width
                    val cy = (1f - sat) * size.height
                    drawCircle(Color.White, radius = 11.dp.toPx(), center = Offset(cx, cy), style = Stroke(3.dp.toPx()))
                    drawCircle(activeColor, radius = 8.dp.toPx(), center = Offset(cx, cy))
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Độ sáng", fontSize = 11.5.sp, color = palette.textSecondary, modifier = Modifier.width(54.dp))
                Slider(
                    value = value,
                    onValueChange = {
                        value = it
                        onColorSelected(Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))))
                    },
                    valueRange = 0.08f..1f,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun ApplePlusMenuPopoverContent(
    bgStyle: String,
    paperPattern: PaperPattern,
    selectedSticker: String,
    selectedShape: NoteShapeKind,
    activeTool: AppleNoteTool,
    onPaperColorSelected: (String, Color) -> Unit,
    onPaperPatternSelected: (PaperPattern) -> Unit,
    onStickerPicked: (String) -> Unit,
    onShapePicked: (NoteShapeKind) -> Unit,
) {
    val palette = LocalHlyPalette.current
    var plusTab by remember { mutableIntStateOf(0) } // 0 = Hình khối, 1 = Nhãn dán, 2 = Giấy nền

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.42f))
                .padding(3.dp)
        ) {
            listOf("Hình khối", "Nhãn dán", "Giấy nền").forEachIndexed { idx, label ->
                val sel = plusTab == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (sel) palette.accent else Color.Transparent)
                        .clickable { plusTab = idx }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else palette.textPrimary)
                }
            }
        }

        when (plusTab) {
            0 -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    listOf(
                        NoteShapeKind.LINE to Icons.Rounded.HorizontalRule,
                        NoteShapeKind.ARROW to Icons.AutoMirrored.Rounded.ArrowForward,
                        NoteShapeKind.RECT to Icons.Rounded.CheckBoxOutlineBlank,
                        NoteShapeKind.CIRCLE to Icons.Rounded.Circle,
                        NoteShapeKind.HEART to Icons.Rounded.Favorite,
                        NoteShapeKind.STAR to Icons.Rounded.Star,
                    ).forEach { (shapeKind, icon) ->
                        val active = activeTool == AppleNoteTool.SHAPE && selectedShape == shapeKind
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (active) palette.accent.copy(alpha = 0.22f) else Color.Transparent)
                                .clickable { onShapePicked(shapeKind) }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Icon(icon, contentDescription = shapeKind.labelVi, tint = if (active) palette.accent else palette.textPrimary, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.height(2.dp))
                            Text(shapeKind.labelVi.split(" ").last(), fontSize = 9.5.sp, color = palette.textSecondary)
                        }
                    }
                }
            }

            1 -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    APPLE_STICKER_PRESETS.forEach { emoji ->
                        val active = activeTool == AppleNoteTool.STICKER && selectedSticker == emoji
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(if (active) palette.accent.copy(alpha = 0.22f) else Color.Transparent)
                                .clickable { onStickerPicked(emoji) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(emoji, fontSize = 21.sp)
                        }
                    }
                }
            }

            2 -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Màu:", fontSize = 11.5.sp, color = palette.textSecondary)
                        APPLE_PAPER_COLORS.forEach { (key, col) ->
                            val selected = bgStyle == key
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(col)
                                    .border(
                                        if (selected) 2.5.dp else 1.dp,
                                        if (selected) palette.accent else Color.Gray.copy(alpha = 0.35f),
                                        RoundedCornerShape(8.dp)
                                    )
                                    .clickable { onPaperColorSelected(key, col) }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PaperPattern.entries.forEach { pat ->
                            val selected = paperPattern == pat
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        if (selected) palette.accent
                                        else Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.45f)
                                    )
                                    .clickable { onPaperPatternSelected(pat) }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(pat.labelVi, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = if (selected) Color.White else palette.textPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Iconic Apple Notes `+` button at the right end of the toolbar. */
@Composable
internal fun ApplePlusToolButton(
    active: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalHlyPalette.current
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(if (active) palette.accent else Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.60f))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Rounded.Add,
            contentDescription = "Thêm hình khối, nhãn dán, giấy nền",
            tint = if (active) Color.White else palette.textPrimary,
            modifier = Modifier.size(20.dp)
        )
    }
}

internal fun resolveEffectiveOpacity(tool: AppleNoteTool, userOpacity: Float): Float = when (tool) {
    AppleNoteTool.HIGHLIGHTER -> (userOpacity * 0.38f).coerceIn(0.14f, 0.55f)
    AppleNoteTool.WATERCOLOR -> (userOpacity * 0.52f).coerceIn(0.18f, 0.72f)
    AppleNoteTool.PENCIL -> (userOpacity * 0.74f).coerceIn(0.25f, 0.90f)
    else -> userOpacity.coerceIn(0.15f, 1f)
}

internal fun resolveEffectiveWidth(tool: AppleNoteTool, brushSize: Float): Float = when (tool) {
    AppleNoteTool.HIGHLIGHTER -> (brushSize * 2.1f).coerceIn(14f, 52f)
    AppleNoteTool.WATERCOLOR -> (brushSize * 1.65f).coerceIn(10f, 44f)
    AppleNoteTool.PENCIL -> (brushSize * 0.85f).coerceIn(2f, 24f)
    AppleNoteTool.ERASER -> (brushSize * 2.0f).coerceIn(14f, 56f)
    else -> brushSize
}

/** Builds clean geometric points for Apple Markup shapes (Line, Arrow, Rect, Circle, Heart, Star). */
internal fun generateShapePoints(kind: NoteShapeKind, start: Offset, end: Offset): List<Offset> {
    val dx = end.x - start.x
    val dy = end.y - start.y
    if (dx * dx + dy * dy < 9f) return listOf(start, end)
    val left = min(start.x, end.x)
    val top = min(start.y, end.y)
    val w = kotlin.math.abs(dx)
    val h = kotlin.math.abs(dy)
    val cx = left + w / 2f
    val cy = top + h / 2f

    return when (kind) {
        NoteShapeKind.LINE -> listOf(start, end)
        NoteShapeKind.ARROW -> {
            val angle = kotlin.math.atan2(dy.toDouble(), dx.toDouble())
            val headLen = min(kotlin.math.hypot(dx.toDouble(), dy.toDouble()) * 0.30, 42.0).toFloat()
            val a1 = angle - Math.toRadians(28.0)
            val a2 = angle + Math.toRadians(28.0)
            val p1 = Offset(end.x - headLen * cos(a1).toFloat(), end.y - headLen * sin(a1).toFloat())
            val p2 = Offset(end.x - headLen * cos(a2).toFloat(), end.y - headLen * sin(a2).toFloat())
            listOf(start, end, p1, end, p2)
        }
        NoteShapeKind.RECT -> listOf(
            Offset(left, top),
            Offset(left + w, top),
            Offset(left + w, top + h),
            Offset(left, top + h),
            Offset(left, top),
        )
        NoteShapeKind.CIRCLE -> {
            val rx = w / 2f
            val ry = h / 2f
            (0..40).map { i ->
                val th = (i / 40.0) * 2.0 * PI
                Offset(cx + rx * cos(th).toFloat(), cy + ry * sin(th).toFloat())
            }
        }
        NoteShapeKind.HEART -> {
            val sx = w / 34f
            val sy = h / 32f
            (0..48).map { i ->
                val t = (i / 48.0) * 2.0 * PI
                val hx = 16.0 * sin(t) * sin(t) * sin(t)
                val hy = -(13.0 * cos(t) - 5.0 * cos(2 * t) - 2.0 * cos(3 * t) - cos(4 * t))
                Offset(cx + hx.toFloat() * sx, cy + hy.toFloat() * sy)
            }
        }
        NoteShapeKind.STAR -> {
            val outerR = min(w, h) / 2f
            val innerR = outerR * 0.42f
            (0..10).map { i ->
                val r = if (i % 2 == 0) outerR else innerR
                val a = -PI / 2.0 + i * (PI / 5.0)
                Offset(cx + r * cos(a).toFloat(), cy + r * sin(a).toFloat())
            }
        }
    }
}

/** Projects a touch point cleanly onto the interactive Apple Ruler straight edge when close. */
internal fun projectPointOntoRuler(point: Offset, rulerCenter: Offset, angleDeg: Float): Offset {
    val rad = Math.toRadians(angleDeg.toDouble())
    val ux = cos(rad).toFloat()
    val uy = sin(rad).toFloat()
    val vx = point.x - rulerCenter.x
    val vy = point.y - rulerCenter.y
    val t = vx * ux + vy * uy
    return Offset(rulerCenter.x + ux * t, rulerCenter.y + uy * t)
}

internal fun distanceToRulerLine(point: Offset, rulerCenter: Offset, angleDeg: Float): Float {
    val proj = projectPointOntoRuler(point, rulerCenter, angleDeg)
    return kotlin.math.hypot((point.x - proj.x).toDouble(), (point.y - proj.y).toDouble()).toFloat()
}

/** Draws crisp Apple Notes paper rules (Lined or Grid) on Compose Canvas. */
internal fun DrawScope.drawPaperPatternCompose(pattern: PaperPattern, isMidnight: Boolean) {
    if (pattern == PaperPattern.BLANK) return
    val lineColor = if (isMidnight) Color.White.copy(alpha = 0.11f) else Color(0xFF94A3B8).copy(alpha = 0.24f)
    val step = 28.dp.toPx()
    var y = step
    while (y < size.height) {
        drawLine(lineColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
        y += step
    }
    if (pattern == PaperPattern.GRID) {
        var x = step
        while (x < size.width) {
            drawLine(lineColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
            x += step
        }
    }
}

/** Draws matching Apple Notes paper rules into the exported Android Bitmap PNG. */
internal fun drawPaperPatternAndroid(canvas: android.graphics.Canvas, pattern: PaperPattern, isMidnight: Boolean, w: Int, h: Int) {
    if (pattern == PaperPattern.BLANK) return
    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isMidnight) AndroidColor.argb(30, 255, 255, 255) else AndroidColor.argb(56, 148, 163, 184)
        strokeWidth = 2f
    }
    val step = 54f
    var y = step
    while (y < h) {
        canvas.drawLine(0f, y, w.toFloat(), y, p)
        y += step
    }
    if (pattern == PaperPattern.GRID) {
        var x = step
        while (x < w) {
            canvas.drawLine(x, 0f, x, h.toFloat(), p)
            x += step
        }
    }
}

/** Point-in-polygon hit test for Apple Notes Lasso Selection tool! */
internal fun isPointInPolygon(pt: Offset, polygon: List<Offset>): Boolean {
    if (polygon.size < 3) return false
    var inside = false
    var j = polygon.lastIndex
    for (i in polygon.indices) {
        val pi = polygon[i]
        val pj = polygon[j]
        val intersect = ((pi.y > pt.y) != (pj.y > pt.y)) &&
            (pt.x < (pj.x - pi.x) * (pt.y - pi.y) / ((pj.y - pi.y).takeIf { kotlin.math.abs(it) > 0.0001f } ?: 0.0001f) + pi.x)
        if (intersect) inside = !inside
        j = i
    }
    return inside
}

/** Segment distance hit test for Apple PencilKit Object Eraser (erases entire stroke on contact!). */
internal fun strokeHitByPoint(points: List<Offset>, target: Offset, thresholdPx: Float): Boolean {
    val threshSq = thresholdPx * thresholdPx
    for (pt in points) {
        val dx = pt.x - target.x
        val dy = pt.y - target.y
        if (dx * dx + dy * dy <= threshSq) return true
    }
    return false
}
