package com.vn.hieuly.ui.glass

import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastCoerceIn
import com.vn.hieuly.core.theme.HlyPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

class LiquidInteractiveHighlight(
    private val scope: CoroutineScope
) {
    private val pressAnim = Animatable(0f, 0.001f)
    private val posAnim = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)
    private val dragDeltaAnim = Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold)

    private val pressSpec = spring<Float>(dampingRatio = 0.45f, stiffness = 320f, visibilityThreshold = 0.001f)
    private val posSpec = spring<Offset>(dampingRatio = 0.44f, stiffness = 280f, visibilityThreshold = Offset.VisibilityThreshold)
    private val jellySnapSpec = spring<Offset>(dampingRatio = 0.36f, stiffness = 260f, visibilityThreshold = Offset.VisibilityThreshold)

    private val glowShader = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        RuntimeShader(LiquidGlassShaders.INTERACTIVE_GLOW_SHADER)
    } else {
        null
    }
    private val glowBrush = glowShader?.let { ShaderBrush(it) }

    val pressProgress: Float get() = pressAnim.value
    val dragOffset: Offset get() = dragDeltaAnim.value
    val invalidationTick: Float
        get() = pressAnim.value * 10f + dragDeltaAnim.value.x * 0.1f + dragDeltaAnim.value.y * 0.1f
    val dynamicLightAngle: Float
        get() {
            val d = dragDeltaAnim.value
            return if (hypot(d.x, d.y) > 4f) {
                atan2(-d.y, -d.x)
            } else {
                -0.785398f
            }
        }

    fun onDown(position: Offset) {
        scope.launch {
            launch { pressAnim.animateTo(1f, pressSpec) }
            launch { posAnim.snapTo(position) }
            launch { dragDeltaAnim.snapTo(Offset.Zero) }
        }
    }

    fun onMove(position: Offset, deltaFromStart: Offset) {
        scope.launch {
            launch { posAnim.snapTo(position) }
            launch { dragDeltaAnim.snapTo(deltaFromStart) }
        }
    }

    fun onRelease(startPos: Offset) {
        scope.launch {
            launch { pressAnim.animateTo(0f, pressSpec) }
            launch { posAnim.animateTo(startPos, posSpec) }
            launch { dragDeltaAnim.animateTo(Offset.Zero, jellySnapSpec) }
        }
    }

    val gestureModifier: Modifier = Modifier.pointerInput(scope) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            val start = down.position
            onDown(start)
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id }
                if (change == null || !change.pressed) {
                    onRelease(start)
                    break
                } else {
                    val delta = change.position - start
                    onMove(change.position, Offset(delta.x, (delta.y * 0.32f).coerceIn(-42f, 42f)))
                }
            }
        }
    }

    fun drawOverlay(drawScope: DrawScope) {
        val p = pressAnim.value
        if (p <= 0.005f) return
        with(drawScope) {
            if (glowShader != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                drawRect(Color.White.copy(alpha = 0.06f * p), blendMode = BlendMode.Plus)
                glowShader.setFloatUniform("size", size.width, size.height)
                glowShader.setColorUniform("color", Color.White.copy(alpha = 0.28f * p).toArgb())
                glowShader.setFloatUniform("radius", size.minDimension * 1.55f)
                glowShader.setFloatUniform(
                    "position",
                    posAnim.value.x.fastCoerceIn(0f, size.width),
                    posAnim.value.y.fastCoerceIn(0f, size.height)
                )
                drawRect(glowBrush!!, blendMode = BlendMode.Plus)
            } else {
                drawRect(Color.White.copy(alpha = 0.18f * p), blendMode = BlendMode.Plus)
            }
        }
    }
}

@Composable
fun rememberLiquidInteractiveHighlight(): LiquidInteractiveHighlight {
    val scope = rememberCoroutineScope()
    return remember(scope) { LiquidInteractiveHighlight(scope) }
}

fun Modifier.liquidInteractivePress(
    highlight: LiquidInteractiveHighlight,
    pressedScale: Float = 1.032f,
    maxPullDp: Dp = 14.dp,
    attachNonConsumingGesture: Boolean = true
): Modifier = composed {
    val density = LocalDensity.current
    val base = if (attachNonConsumingGesture) this.then(highlight.gestureModifier) else this
    base.graphicsLayer {
        val p = highlight.pressProgress
        val delta = highlight.dragOffset
        val maxPull = maxPullDp.toPx().coerceAtLeast(1f)

        val tx = maxPull * tanh(0.22f * delta.x / maxPull)
        val ty = maxPull * tanh(0.22f * delta.y / maxPull)
        translationX = tx
        translationY = ty

        val dist = hypot(delta.x, delta.y)
        val pullRatio = tanh(dist / (maxPull * 3.5f))
        val angle = atan2(delta.y, delta.x)
        val stretch = 0.085f * pullRatio
        val pinch = 0.032f * pullRatio

        val baseScale = 1f + (pressedScale - 1f) * p
        scaleX = baseScale + stretch * abs(cos(angle)) - pinch * abs(sin(angle))
        scaleY = baseScale + stretch * abs(sin(angle)) - pinch * abs(cos(angle))

        cameraDistance = 14f * density.density
        rotationY = (tx / maxPull) * 4.5f
        rotationX = -(ty / maxPull) * 4.5f
    }
}

@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    backdrop: LiquidBackdropState?,
    glassEnabled: Boolean,
    tintColor: Color,
    matteColor: Color,
    matteBorderColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    refractionScale: Float = 1.15f,
    dispersionScale: Float = 1.25f,
    content: @Composable RowScope.() -> Unit
) {
    val highlight = rememberLiquidInteractiveHighlight()
    val haptic = LocalHapticFeedback.current

    Row(
        modifier = modifier
            .liquidInteractivePress(
                highlight = highlight,
                pressedScale = 1.045f,
                maxPullDp = 16.dp,
                attachNonConsumingGesture = false
            )
            .pointerInput(onClick) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val start = down.position
                    var movedBeyondSlop = false
                    highlight.onDown(start)
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            highlight.onRelease(start)
                            if (!movedBeyondSlop) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onClick()
                            }
                            break
                        }
                        val delta = change.position - start
                        if (!movedBeyondSlop && hypot(delta.x, delta.y) > slop) {
                            movedBeyondSlop = true
                        }
                        if (movedBeyondSlop) {
                            if (abs(delta.x) >= abs(delta.y)) {
                                change.consume()
                            }
                            highlight.onMove(change.position, delta)
                        } else {
                            highlight.onMove(change.position, delta)
                        }
                    }
                }
            }
            .liquidGlassSurface(
                backdrop = backdrop,
                enabled = glassEnabled,
                cornerRadius = 16.dp,
                tintColor = tintColor,
                matteColor = matteColor,
                matteBorderColor = matteBorderColor,
                blurRadius = 2.dp,
                refractionHeight = (14f * refractionScale).dp,
                refractionAmount = (22f * refractionScale).dp,
                depthEffect = 0.28f,
                chromaticAberration = 1.2f * dispersionScale,
                vibrancyBoost = 1.40f,
                isDark = isDark,
                highlightAlpha = 0.72f,
                lightAngleRad = highlight.dynamicLightAngle,
                interactiveHighlight = highlight
            )
            .height(46.dp)
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
        content = content
    )
}

data class DockTabItem(
    val icon: ImageVector,
    val label: String
)

@Composable
fun LiquidGlassBottomDock(
    tabs: List<DockTabItem>,
    selectedIndex: Int,
    onSelectTab: (Int) -> Unit,
    backdrop: LiquidBackdropState?,
    palette: HlyPalette,
    glassEnabled: Boolean,
    refractionScale: Float = 1.15f,
    dispersionScale: Float = 1.25f,
    blurDp: Float = 6f,
    glassOpacity: Float = 0.22f,
    scrollTrigger: () -> Float = { 0f },
    modifier: Modifier = Modifier
) {
    val count = tabs.size.coerceAtLeast(1)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val positionAnim = remember { Animatable(selectedIndex.toFloat()) }
    val pressAnim = remember { Animatable(0f) }
    val velocityAnim = remember { Animatable(0f) }
    val dockPullXAnim = remember { Animatable(0f) }
    val dockPullYAnim = remember { Animatable(0f) }
    val pillLiftYAnim = remember { Animatable(0f) }

    LaunchedEffect(selectedIndex) {
        positionAnim.animateTo(
            selectedIndex.toFloat(),
            spring(dampingRatio = 0.56f, stiffness = 340f)
        )
    }

    val isPressed by remember { derivedStateOf { pressAnim.value > 0.08f } }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                clip = false
                val maxDockPullPx = 14.dp.toPx()
                val dockTx = maxDockPullPx * tanh(0.28f * dockPullXAnim.value / maxDockPullPx)
                val dockTy = (maxDockPullPx * 0.65f) * tanh(0.28f * dockPullYAnim.value / maxDockPullPx)
                translationX = dockTx
                translationY = dockTy
                val stretch = abs(dockTx) / maxDockPullPx * 0.028f
                scaleX = 1f + stretch
                scaleY = 1f - stretch * 0.45f
            },
        contentAlignment = Alignment.CenterStart
    ) {
        val padPx = with(density) { 5.dp.toPx() }
        val innerWidthPx = (constraints.maxWidth.toFloat() - padPx * 2f).coerceAtLeast(1f)
        val tabWidthPx = innerWidthPx / count
        val tabWidthDp = with(density) { tabWidthPx.toDp() }

        val dockShape = RoundedCornerShape(32.dp)
        val dockBg = if (palette.isDark) {
            Color(0xFF101622).copy(alpha = if (glassEnabled) glassOpacity.coerceIn(0f, 0.80f) else 0.94f)
        } else {
            Color(0xFFFAFAFD).copy(alpha = if (glassEnabled) glassOpacity.coerceIn(0f, 0.80f) else 0.96f)
        }
        val dockMatteBg = if (palette.isDark) {
            Color(0xFF141923).copy(alpha = 0.94f)
        } else {
            Color(0xFFFAFAFD).copy(alpha = 0.96f)
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .pointerInput(count, tabWidthPx, padPx) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val start = down.position
                        var dragging = false
                        var lastX = start.x
                        var totalPullX = 0f
                        var totalPullY = 0f

                        scope.launch {
                            pressAnim.animateTo(1f, spring(0.50f, 380f))
                        }

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                val target = if (!dragging) {
                                    ((start.x - padPx) / tabWidthPx).toInt().coerceIn(0, count - 1)
                                } else {
                                    positionAnim.value.roundToInt().coerceIn(0, count - 1)
                                }
                                onSelectTab(target)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    launch {
                                        positionAnim.animateTo(
                                            target.toFloat(),
                                            spring(dampingRatio = 0.48f, stiffness = 320f)
                                        )
                                    }
                                    launch { pressAnim.animateTo(0f, spring(0.55f, 320f)) }
                                    launch { velocityAnim.animateTo(0f, spring(0.55f, 280f)) }
                                    launch { dockPullXAnim.animateTo(0f, spring(0.45f, 260f)) }
                                    launch { dockPullYAnim.animateTo(0f, spring(0.45f, 260f)) }
                                    launch {
                                        pillLiftYAnim.animateTo(
                                            0f,
                                            spring(dampingRatio = 0.44f, stiffness = 280f)
                                        )
                                    }
                                }
                                break
                            }

                            val dx = change.position.x - lastX
                            val dy = change.position.y - start.y
                            lastX = change.position.x
                            val dist = hypot(change.position.x - start.x, dy)
                            if (!dragging && dist > slop) {
                                dragging = true
                            }
                            if (dragging) {
                                change.consume()
                                val rawIdx = ((change.position.x - padPx - tabWidthPx * 0.5f) / tabWidthPx)
                                val clamped = rawIdx.coerceIn(0f, (count - 1).toFloat())
                                val edgeOverflow = (rawIdx - clamped) * tabWidthPx
                                totalPullX = (totalPullX * 0.7f + dx * 0.55f + edgeOverflow * 0.5f).coerceIn(-140f, 140f)
                                totalPullY = dy.coerceIn(-80f, 80f)
                                scope.launch {
                                    positionAnim.snapTo(clamped)
                                    velocityAnim.snapTo((dx / 18f).fastCoerceIn(-1.4f, 1.4f))
                                    dockPullXAnim.snapTo(totalPullX)
                                    dockPullYAnim.snapTo(totalPullY)
                                    pillLiftYAnim.snapTo(dy.coerceIn(-160f, 80f))
                                }
                            }
                        }
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .shadow(
                        elevation = if (palette.isDark) 16.dp else 12.dp,
                        shape = dockShape,
                        ambientColor = palette.accent.copy(alpha = 0.28f),
                        spotColor = Color.Black.copy(alpha = 0.28f)
                    )
                    .liquidGlassSurface(
                        backdrop = backdrop,
                        enabled = glassEnabled,
                        cornerRadius = 32.dp,
                        tintColor = dockBg,
                        matteColor = dockMatteBg,
                        matteBorderColor = palette.stroke,
                        blurRadius = if (blurDp <= 0.1f) 0.dp else (blurDp * 0.70f).coerceIn(0f, 8.5f).dp,
                        refractionHeight = (15f * refractionScale).dp,
                        refractionAmount = (22f * refractionScale).dp,
                        depthEffect = 0.24f,
                        chromaticAberration = 1.15f * dispersionScale,
                        vibrancyBoost = 1.40f,
                        isDark = palette.isDark,
                        highlightAlpha = 0.68f,
                        invalidationTrigger = { scrollTrigger() + dockPullXAnim.value * 0.1f + dockPullYAnim.value * 0.1f }
                    )
            )

            val pillTint = if (glassEnabled) {
                if (isPressed) {
                    palette.accent.copy(alpha = 0.05f)
                } else {
                    palette.accent.copy(alpha = if (palette.isDark) 0.18f else 0.11f)
                }
            } else {
                palette.accentSoft
            }

            Box(
                modifier = Modifier
                    .offset {
                        val maxEdgeSpillPx = 10.dp.toPx()
                        val edgePullX = maxEdgeSpillPx * tanh(0.30f * dockPullXAnim.value / maxEdgeSpillPx)
                        val maxUpPx = 24.dp.toPx()
                        val maxDownPx = 8.dp.toPx()
                        val rawLift = pillLiftYAnim.value
                        val dragY = if (rawLift < 0f) {
                            maxUpPx * tanh(0.45f * rawLift / maxUpPx)
                        } else {
                            maxDownPx * tanh(0.45f * rawLift / maxDownPx)
                        }
                        val pressLiftY = -4.dp.toPx() * pressAnim.value
                        IntOffset(
                            x = (padPx + positionAnim.value * tabWidthPx + edgePullX).roundToInt(),
                            y = (pressLiftY + dragY).roundToInt()
                        )
                    }
                    .width(tabWidthDp)
                    .height(56.dp)
                    .graphicsLayer {
                        clip = false
                        val p = pressAnim.value
                        val v = velocityAnim.value
                        val pillScale = 1f + 0.34f * p
                        scaleX = pillScale / (1f - (v * 0.16f).fastCoerceIn(-0.24f, 0.24f))
                        scaleY = pillScale * (1f - (v * 0.10f).fastCoerceIn(-0.15f, 0.15f))
                    }
                    .shadow(
                        elevation = if (isPressed) 14.dp else 0.dp,
                        shape = RoundedCornerShape(28.dp),
                        ambientColor = palette.accent.copy(alpha = 0.30f),
                        spotColor = Color.Black.copy(alpha = 0.26f)
                    )
                    .liquidGlassSurface(
                        backdrop = backdrop,
                        enabled = glassEnabled,
                        cornerRadius = 28.dp,
                        tintColor = pillTint,
                        matteColor = pillTint,
                        matteBorderColor = palette.accent.copy(alpha = if (glassEnabled) 0.55f else 0.25f),
                        blurRadius = if (isPressed) 0.dp else 1.5.dp,
                        refractionHeight = (16f * refractionScale).dp,
                        refractionAmount = ((if (isPressed) 32f else 20f) * refractionScale).dp,
                        depthEffect = 0.38f,
                        chromaticAberration = (if (isPressed) 1.8f else 1.1f) * dispersionScale,
                        vibrancyBoost = 1.50f,
                        isDark = palette.isDark,
                        highlightAlpha = 0.88f,
                        invalidationTrigger = {
                            scrollTrigger() +
                                positionAnim.value * 100f +
                                pressAnim.value * 10f +
                                pillLiftYAnim.value * 0.5f +
                                dockPullXAnim.value * 0.1f
                        }
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEachIndexed { index, item ->
                    val isSelected = index == selectedIndex
                    val fgColor = if (isSelected) palette.accent else palette.textPrimary.copy(alpha = 0.80f)
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = item.label,
                            tint = fgColor,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.label,
                            color = fgColor,
                            fontSize = 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LiquidGlassSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    palette: HlyPalette,
    glassEnabled: Boolean,
    backdrop: LiquidBackdropState? = null
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current

    val fractionAnim = remember { Animatable(if (checked) 1f else 0f) }
    val pressAnim = remember { Animatable(0f) }
    val velocityAnim = remember { Animatable(0f) }

    LaunchedEffect(checked) {
        fractionAnim.animateTo(
            if (checked) 1f else 0f,
            spring(dampingRatio = 0.56f, stiffness = 360f)
        )
    }

    val trackW = 58.dp
    val trackH = 34.dp
    val thumbW = 30.dp
    val thumbH = 26.dp
    val travelPx = with(density) { (trackW - thumbW - 8.dp).toPx() }.coerceAtLeast(1f)
    val press = pressAnim.value
    val vel = velocityAnim.value
    val baseScale = 1f + 0.36f * press
    val scaleX = baseScale / (1f - (vel * 0.16f).fastCoerceIn(-0.20f, 0.20f))
    val scaleY = baseScale * (1f - (vel * 0.08f).fastCoerceIn(-0.12f, 0.12f))

    val trackColor = if (fractionAnim.value > 0.5f) {
        palette.accent
    } else {
        if (palette.isDark) Color.White.copy(alpha = 0.22f) else Color(0xFF94A3B8).copy(alpha = 0.42f)
    }

    Box(
        modifier = Modifier
            .size(trackW, trackH)
            .pointerInput(checked, travelPx) {
                val slop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val start = down.position
                    var dragging = false
                    var lastX = start.x
                    val startFrac = fractionAnim.value

                    scope.launch { pressAnim.animateTo(1f, spring(0.50f, 440f)) }

                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id }
                        if (change == null || !change.pressed) {
                            val nextChecked = if (!dragging) !checked else fractionAnim.value >= 0.5f
                            if (nextChecked != checked) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onCheckedChange(nextChecked)
                            }
                            scope.launch {
                                launch {
                                    fractionAnim.animateTo(
                                        if (nextChecked) 1f else 0f,
                                        spring(dampingRatio = 0.52f, stiffness = 360f)
                                    )
                                }
                                launch { pressAnim.animateTo(0f, spring(0.55f, 340f)) }
                                launch { velocityAnim.animateTo(0f, spring(0.60f, 300f)) }
                            }
                            break
                        }

                        val dx = change.position.x - lastX
                        lastX = change.position.x
                        if (!dragging && abs(change.position.x - start.x) > slop) {
                            dragging = true
                        }
                        if (dragging) {
                            change.consume()
                            val newFrac = (startFrac + (change.position.x - start.x) / travelPx).coerceIn(0f, 1f)
                            scope.launch {
                                fractionAnim.snapTo(newFrac)
                                velocityAnim.snapTo((dx / 12f).fastCoerceIn(-1.2f, 1.2f))
                            }
                        }
                    }
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape)
                .background(trackColor)
        )

        val thumbBg = if (glassEnabled && press > 0.1f) {
            Color.White.copy(alpha = 0.14f)
        } else {
            Color.White
        }

        Surface(
            shape = CircleShape,
            color = thumbBg,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.92f)),
            shadowElevation = if (press > 0.1f) 8.dp else 2.dp,
            modifier = Modifier
                .offset { IntOffset((4.dp.toPx() + fractionAnim.value * travelPx).roundToInt(), 0) }
                .size(thumbW, thumbH)
                .graphicsLayer {
                    clip = false
                    this.scaleX = scaleX
                    this.scaleY = scaleY
                }
                .then(
                    if (glassEnabled && backdrop != null && press > 0.1f) {
                        Modifier.liquidGlassSurface(
                            backdrop = backdrop,
                            enabled = true,
                            cornerRadius = 13.dp,
                            tintColor = Color.White.copy(alpha = 0.12f),
                            blurRadius = 0.dp,
                            refractionHeight = 8.dp,
                            refractionAmount = 12.dp,
                            depthEffect = 0.35f,
                            chromaticAberration = 1.6f,
                            isDark = palette.isDark,
                            highlightAlpha = 0.85f,
                            invalidationTrigger = { fractionAnim.value * 100f + pressAnim.value * 10f }
                        )
                    } else Modifier
                )
        ) {}
    }
}

@Composable
fun LiquidGlassSlider(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    backdrop: LiquidBackdropState?,
    palette: HlyPalette,
    glassEnabled: Boolean,
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val initialFrac = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    val fracAnim = remember { Animatable(initialFrac) }
    val pressAnim = remember { Animatable(0f) }
    val velocityAnim = remember { Animatable(0f) }

    LaunchedEffect(value) {
        if (pressAnim.value < 0.05f) {
            fracAnim.animateTo(
                ((value - valueRange.start) / span).coerceIn(0f, 1f),
                spring(dampingRatio = 0.72f, stiffness = 420f)
            )
        }
    }

    val press = pressAnim.value
    val vel = velocityAnim.value
    val baseScale = 1f + 0.32f * press
    val scaleX = baseScale / (1f - (vel * 0.14f).fastCoerceIn(-0.18f, 0.18f))
    val scaleY = baseScale * (1f - (vel * 0.08f).fastCoerceIn(-0.12f, 0.12f))

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(38.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        val thumbW = 42.dp
        val thumbH = 26.dp
        val thumbWPx = with(density) { thumbW.toPx() }
        val totalWPx = constraints.maxWidth.toFloat().coerceAtLeast(thumbWPx + 1f)
        val travelPx = (totalWPx - thumbWPx).coerceAtLeast(1f)

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(if (palette.isDark) Color.White.copy(alpha = 0.16f) else Color(0xFF94A3B8).copy(alpha = 0.30f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fracAnim.value.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.horizontalGradient(
                            listOf(palette.accent.copy(alpha = 0.75f), palette.accent)
                        )
                    )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(valueRange, totalWPx, thumbWPx) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val start = down.position
                        var lastX = start.x
                        var dragged = false

                        val tapFrac = ((start.x - thumbWPx * 0.5f) / travelPx).coerceIn(0f, 1f)
                        scope.launch {
                            launch { pressAnim.animateTo(1f, spring(0.50f, 420f)) }
                            launch { fracAnim.animateTo(tapFrac, spring(0.70f, 480f)) }
                        }
                        onValueChange(valueRange.start + tapFrac * span)

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id }
                            if (change == null || !change.pressed) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                scope.launch {
                                    launch { pressAnim.animateTo(0f, spring(0.55f, 340f)) }
                                    launch { velocityAnim.animateTo(0f, spring(0.60f, 300f)) }
                                }
                                break
                            }
                            val dx = change.position.x - lastX
                            lastX = change.position.x
                            if (!dragged && abs(change.position.x - start.x) > slop) {
                                dragged = true
                            }
                            if (dragged) {
                                change.consume()
                                val f = ((change.position.x - thumbWPx * 0.5f) / travelPx).coerceIn(0f, 1f)
                                scope.launch {
                                    fracAnim.snapTo(f)
                                    velocityAnim.snapTo((dx / 14f).fastCoerceIn(-1.2f, 1.2f))
                                }
                                onValueChange(valueRange.start + f * span)
                            }
                        }
                    }
                },
            contentAlignment = Alignment.CenterStart
        ) {
            val thumbTint = if (glassEnabled && press > 0.08f) {
                Color.White.copy(alpha = 0.14f)
            } else {
                Color.White
            }

            Box(
                modifier = Modifier
                    .offset { IntOffset((fracAnim.value * travelPx).roundToInt(), 0) }
                    .size(thumbW, thumbH)
                    .graphicsLayer {
                        this.scaleX = scaleX
                        this.scaleY = scaleY
                    }
                    .shadow(
                        elevation = if (press > 0.1f) 8.dp else 3.dp,
                        shape = CircleShape
                    )
                    .liquidGlassSurface(
                        backdrop = backdrop,
                        enabled = glassEnabled && press > 0.06f,
                        cornerRadius = 13.dp,
                        tintColor = thumbTint,
                        matteColor = Color.White,
                        matteBorderColor = palette.stroke,
                        blurRadius = 0.dp,
                        refractionHeight = 9.dp,
                        refractionAmount = 15.dp,
                        depthEffect = 0.35f,
                        chromaticAberration = 1.6f,
                        vibrancyBoost = 1.45f,
                        isDark = palette.isDark,
                        highlightAlpha = 0.85f,
                        invalidationTrigger = { fracAnim.value * 100f + pressAnim.value * 10f }
                    )
            )
        }
    }
}

@Composable
fun LiquidGlassPlaygroundCard(
    palette: HlyPalette,
    glassEnabled: Boolean,
    refractionScale: Float,
    dispersionScale: Float,
    blurDp: Float,
    caption: String
) {
    val playgroundBackdrop = rememberLiquidBackdropState()
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val offsetAnim = remember { Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold) }
    val pressAnim = remember { Animatable(0f) }
    val velocityAnim = remember { Animatable(Offset.Zero, Offset.VectorConverter, Offset.VisibilityThreshold) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(RoundedCornerShape(22.dp))
            .border(1.dp, palette.stroke, RoundedCornerShape(22.dp))
    ) {
        val boxW = constraints.maxWidth.toFloat()
        val boxH = constraints.maxHeight.toFloat()
        val lensW = 128.dp
        val lensH = 74.dp
        val lensWPx = with(density) { lensW.toPx() }
        val lensHPx = with(density) { lensH.toPx() }
        val maxPullX = ((boxW - lensWPx) * 0.48f).coerceAtLeast(24f)
        val maxPullY = ((boxH - lensHPx) * 0.45f).coerceAtLeast(16f)

        Box(
            modifier = Modifier
                .fillMaxSize()
                .recordLiquidBackdrop(playgroundBackdrop)
                .background(
                    Brush.linearGradient(
                        listOf(
                            palette.orbPrimary.copy(alpha = 0.72f),
                            palette.orbSecondary.copy(alpha = 0.65f),
                            palette.orbTertiary.copy(alpha = 0.72f)
                        )
                    )
                )
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val stripeCount = 8
                val stripeW = size.width / stripeCount
                for (i in 0 until stripeCount) {
                    val col = when (i % 4) {
                        0 -> Color.White.copy(alpha = 0.24f)
                        1 -> palette.accent.copy(alpha = 0.45f)
                        2 -> palette.orbSecondary.copy(alpha = 0.40f)
                        else -> Color.Black.copy(alpha = 0.16f)
                    }
                    drawRect(
                        color = col,
                        topLeft = Offset(i * stripeW, 0f),
                        size = androidx.compose.ui.geometry.Size(stripeW * 0.48f, size.height)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "ColorOS 17 • iOS 26",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "AGSL Liquid Lens",
                        color = Color.White.copy(alpha = 0.90f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Text(
                    text = "hly • LIQUID GLASS",
                    color = Color.White,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.2.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Text(
                    text = caption,
                    color = Color.White.copy(alpha = 0.92f),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        val cur = offsetAnim.value
        val vel = velocityAnim.value
        val p = pressAnim.value
        val angle = atan2(vel.y, vel.x)
        val velMag = hypot(vel.x, vel.y).coerceAtMost(1.2f)
        val scale = 1f + 0.12f * p
        val sx = scale + 0.18f * velMag * abs(cos(angle)) - 0.06f * velMag * abs(sin(angle))
        val sy = scale + 0.18f * velMag * abs(sin(angle)) - 0.06f * velMag * abs(cos(angle))
        val lightAngle = if (hypot(cur.x, cur.y) > 4f) atan2(-cur.y, -cur.x) else -0.785398f

        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .offset { IntOffset(cur.x.roundToInt(), cur.y.roundToInt()) }
                .size(lensW, lensH)
                .graphicsLayer {
                    scaleX = sx
                    scaleY = sy
                    cameraDistance = 12f * density.density
                    rotationY = (cur.x / maxPullX) * 10f
                    rotationX = -(cur.y / maxPullY) * 10f
                }
                .pointerInput(maxPullX, maxPullY) {
                    detectDragGestures(
                        onDragStart = {
                            scope.launch { pressAnim.animateTo(1f, spring(0.45f, 360f)) }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val next = Offset(
                                (offsetAnim.value.x + dragAmount.x).coerceIn(-maxPullX, maxPullX),
                                (offsetAnim.value.y + dragAmount.y).coerceIn(-maxPullY, maxPullY)
                            )
                            scope.launch {
                                offsetAnim.snapTo(next)
                                velocityAnim.snapTo(Offset(dragAmount.x / 18f, dragAmount.y / 18f))
                            }
                        },
                        onDragEnd = {
                            scope.launch {
                                launch {
                                    offsetAnim.animateTo(
                                        Offset.Zero,
                                        spring(dampingRatio = 0.38f, stiffness = 240f)
                                    )
                                }
                                launch { pressAnim.animateTo(0f, spring(0.50f, 300f)) }
                                launch { velocityAnim.animateTo(Offset.Zero, spring(0.50f, 280f)) }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                launch { offsetAnim.animateTo(Offset.Zero, spring(0.42f, 260f)) }
                                launch { pressAnim.animateTo(0f, spring(0.50f, 300f)) }
                                launch { velocityAnim.animateTo(Offset.Zero, spring(0.50f, 280f)) }
                            }
                        }
                    )
                }
                .liquidGlassSurface(
                    backdrop = playgroundBackdrop,
                    enabled = glassEnabled,
                    cornerRadius = 37.dp,
                    tintColor = Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.14f),
                    matteColor = palette.surface.copy(alpha = 0.88f),
                    matteBorderColor = Color.White.copy(alpha = 0.7f),
                    blurRadius = (blurDp * 0.25f).dp,
                    refractionHeight = (20f * refractionScale).dp,
                    refractionAmount = (28f * refractionScale).dp,
                    depthEffect = 0.38f,
                    chromaticAberration = 1.65f * dispersionScale,
                    vibrancyBoost = 1.52f,
                    contrastBoost = 1.12f,
                    isDark = palette.isDark,
                    highlightAlpha = 0.88f,
                    lightAngleRad = lightAngle,
                    innerShadowAlpha = 0.24f,
                    invalidationTrigger = { offsetAnim.value.x + offsetAnim.value.y * 1000f + pressAnim.value * 100f }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Kéo thử",
                color = Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

