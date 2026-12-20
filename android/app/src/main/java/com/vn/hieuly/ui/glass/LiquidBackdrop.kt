package com.vn.hieuly.ui.glass

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.min

@Stable
class LiquidBackdropState internal constructor(
    val graphicsLayer: GraphicsLayer
) {
    var rootCoordinates: LayoutCoordinates? by mutableStateOf(null, neverEqualPolicy())
        internal set
}

@Composable
fun rememberLiquidBackdropState(): LiquidBackdropState {
    val layer = rememberGraphicsLayer()
    return remember(layer) { LiquidBackdropState(layer) }
}

fun Modifier.recordLiquidBackdrop(
    state: LiquidBackdropState,
    invalidationTrigger: () -> Float = { 0f },
    blurredCopy: LiquidBackdropState? = null,
    blurRadius: Dp = 0.dp
): Modifier = composed {
    var cachedBlurEffect by remember { mutableStateOf<RenderEffect?>(null) }
    var lastBlurPx by remember { mutableStateOf(-1f) }
    var lastRecordedTick by remember { mutableStateOf(Float.NaN) }
    var lastRecordedW by remember { mutableStateOf(-1f) }
    var lastRecordedH by remember { mutableStateOf(-1f) }
    var lastRecordedBlur by remember { mutableStateOf(-1f) }

    this
        .onGloballyPositioned { coords ->
            if (coords.isAttached) {
                state.rootCoordinates = coords
                if (blurredCopy != null) {
                    blurredCopy.rootCoordinates = coords
                }
            }
        }
        .drawWithContent {
            val tick = invalidationTrigger()
            state.graphicsLayer.record {
                this@drawWithContent.drawContent()
            }
            drawLayer(state.graphicsLayer)

            if (blurredCopy != null) {
                val bPx = blurRadius.toPx().coerceAtLeast(0f)
                val sizeChanged = abs(size.width - lastRecordedW) > 0.5f || abs(size.height - lastRecordedH) > 0.5f
                val blurChanged = abs(bPx - lastRecordedBlur) > 0.25f
                val tickChanged = tick != lastRecordedTick
                if (sizeChanged || blurChanged || tickChanged) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && bPx > 0.5f) {
                        if (cachedBlurEffect == null || abs(bPx - lastBlurPx) > 0.25f) {
                            cachedBlurEffect = RenderEffect.createBlurEffect(
                                bPx,
                                bPx,
                                Shader.TileMode.CLAMP
                            )
                            lastBlurPx = bPx
                        }
                        blurredCopy.graphicsLayer.renderEffect = cachedBlurEffect!!.asComposeRenderEffect()
                    } else {
                        blurredCopy.graphicsLayer.renderEffect = null
                    }
                    blurredCopy.graphicsLayer.record {
                        drawLayer(state.graphicsLayer)
                    }
                    lastRecordedTick = tick
                    lastRecordedW = size.width
                    lastRecordedH = size.height
                    lastRecordedBlur = bPx
                }
            }
        }
}

fun Modifier.liquidGlassSurface(
    backdrop: LiquidBackdropState?,
    enabled: Boolean,
    cornerRadius: Dp,
    tintColor: Color,
    matteColor: Color = tintColor,
    matteBorderColor: Color = Color.White.copy(alpha = 0.16f),
    blurRadius: Dp = 6.dp,
    refractionHeight: Dp = 18.dp,
    refractionAmount: Dp = 24.dp,
    depthEffect: Float = 0.24f,
    chromaticAberration: Float = 1.25f,
    vibrancyBoost: Float = 1.38f,
    contrastBoost: Float = 1.08f,
    isDark: Boolean = true,
    highlightAlpha: Float = 0.65f,
    lightAngleRad: Float = -0.785398f,
    innerShadowAlpha: Float = 0.20f,
    interactiveHighlight: LiquidInteractiveHighlight? = null,
    invalidationTrigger: () -> Float = { 0f }
): Modifier = composed {
    if (!enabled || backdrop == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        val shape = RoundedCornerShape(cornerRadius)
        return@composed this
            .clip(shape)
            .background(matteColor)
            .border(BorderStroke(1.dp, matteBorderColor), shape)
    }

    val lensLayer = rememberGraphicsLayer()
    val crystalShader = remember {
        RuntimeShader(LiquidGlassShaders.CRYSTAL_LIQUID_GLASS_SHADER)
    }
    val highlightShader = remember {
        RuntimeShader(LiquidGlassShaders.SPECULAR_HIGHLIGHT_SHADER)
    }
    val highlightBrush = remember(highlightShader) {
        ShaderBrush(highlightShader)
    }
    var selfCoordinates by remember { mutableStateOf<LayoutCoordinates?>(null, neverEqualPolicy()) }

    val cachedPath = remember { Path() }
    var lastPathW by remember { mutableStateOf(-1f) }
    var lastPathH by remember { mutableStateOf(-1f) }
    var lastPathCorner by remember { mutableStateOf(-1f) }
    var cachedBlurEffect by remember { mutableStateOf<RenderEffect?>(null) }
    var lastBlurPx by remember { mutableStateOf(-1f) }

    val shape = RoundedCornerShape(cornerRadius)

    this
        .onGloballyPositioned { coords ->
            if (coords.isAttached) {
                selfCoordinates = coords
            }
        }
        .clip(shape)
        .drawWithContent {
            @Suppress("UNUSED_VARIABLE")
            val tick = invalidationTrigger()

            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) {
                drawContent()
                return@drawWithContent
            }

            val rootCoords = backdrop.rootCoordinates
            val coords = selfCoordinates
            val cornerPx = min(cornerRadius.toPx(), min(w, h) * 0.5f)
            val blurPx = blurRadius.toPx().coerceAtLeast(0f)
            val refHeightPx = min(refractionHeight.toPx(), min(w, h) * 0.48f)
            val refAmountPx = refractionAmount.toPx()

            if (rootCoords != null && rootCoords.isAttached && coords != null && coords.isAttached) {
                val offset = try {
                    rootCoords.localPositionOf(coords, Offset.Zero)
                } catch (_: Throwable) {
                    Offset.Zero
                }

                crystalShader.setFloatUniform("size", w, h)
                crystalShader.setFloatUniform("cornerRadii", cornerPx, cornerPx, cornerPx, cornerPx)
                crystalShader.setFloatUniform("refractionHeight", refHeightPx.coerceAtLeast(1f))
                crystalShader.setFloatUniform("refractionAmount", -refAmountPx)
                crystalShader.setFloatUniform("depthEffect", depthEffect)
                crystalShader.setFloatUniform("chromaticAberration", chromaticAberration.coerceAtLeast(0f))
                crystalShader.setFloatUniform("saturation", vibrancyBoost)
                crystalShader.setFloatUniform("contrast", contrastBoost)
                crystalShader.setColorUniform("tint", tintColor.toArgb())
                crystalShader.setFloatUniform("lightAngle", lightAngleRad)
                crystalShader.setFloatUniform("innerShadowAlpha", innerShadowAlpha)

                val lensEffect = RenderEffect.createRuntimeShaderEffect(crystalShader, "content")
                val finalEffect = if (blurPx > 0.5f) {
                    if (cachedBlurEffect == null || abs(blurPx - lastBlurPx) > 0.25f) {
                        cachedBlurEffect = RenderEffect.createBlurEffect(
                            blurPx,
                            blurPx,
                            Shader.TileMode.CLAMP
                        )
                        lastBlurPx = blurPx
                    }
                    RenderEffect.createChainEffect(lensEffect, cachedBlurEffect!!)
                } else {
                    lensEffect
                }
                lensLayer.renderEffect = finalEffect.asComposeRenderEffect()

                lensLayer.record(
                    size = IntSize(
                        w.toInt().coerceAtLeast(1),
                        h.toInt().coerceAtLeast(1)
                    )
                ) {
                    translate(-offset.x, -offset.y) {
                        drawLayer(backdrop.graphicsLayer)
                    }
                }
                drawLayer(lensLayer)
            } else {
                drawRect(tintColor)
            }

            drawRect(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.08f else 0.24f),
                        Color.Transparent,
                        Color.Black.copy(alpha = if (isDark) 0.06f else 0.01f)
                    )
                )
            )

            interactiveHighlight?.drawOverlay(this)

            val rimColor = if (isDark) {
                Color.White.copy(alpha = highlightAlpha)
            } else {
                Color.White.copy(alpha = (highlightAlpha + 0.28f).coerceAtMost(0.98f))
            }
            highlightShader.setFloatUniform("size", w, h)
            highlightShader.setFloatUniform("cornerRadii", cornerPx, cornerPx, cornerPx, cornerPx)
            highlightShader.setColorUniform("color", rimColor.toArgb())
            highlightShader.setFloatUniform("angle", lightAngleRad)
            highlightShader.setFloatUniform("falloff", 1.3f)

            if (w != lastPathW || h != lastPathH || cornerPx != lastPathCorner) {
                cachedPath.reset()
                cachedPath.addRoundRect(
                    RoundRect(
                        left = 0f,
                        top = 0f,
                        right = w,
                        bottom = h,
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                )
                lastPathW = w
                lastPathH = h
                lastPathCorner = cornerPx
            }
            drawPath(
                path = cachedPath,
                brush = highlightBrush,
                style = Stroke(width = 1.45.dp.toPx()),
                blendMode = if (isDark) BlendMode.Plus else BlendMode.SrcOver
            )

            drawContent()
        }
}

fun Modifier.frostedGlassSurface(
    enabled: Boolean,
    cornerRadius: Dp,
    tintColor: Color,
    matteColor: Color = tintColor,
    matteBorderColor: Color = Color.White.copy(alpha = 0.16f),
    isDark: Boolean = true,
    highlightAlpha: Float = 0.58f,
    interactiveHighlight: LiquidInteractiveHighlight? = null
): Modifier = composed {
    val shape = RoundedCornerShape(cornerRadius)
    if (!enabled) {
        return@composed this
            .clip(shape)
            .background(matteColor)
            .border(BorderStroke(1.dp, matteBorderColor), shape)
    }

    val cachedPath = remember { Path() }
    var lastW by remember { mutableStateOf(-1f) }
    var lastH by remember { mutableStateOf(-1f) }
    var lastCorner by remember { mutableStateOf(-1f) }

    this
        .clip(shape)
        .drawWithContent {
            val w = size.width
            val h = size.height
            if (w <= 1f || h <= 1f) {
                drawContent()
                return@drawWithContent
            }

            val cornerPx = min(cornerRadius.toPx(), min(w, h) * 0.5f)
            val topTint = tintColor.copy(alpha = (tintColor.alpha + if (isDark) 0.06f else 0.08f).coerceAtMost(0.95f))
            val bottomTint = tintColor.copy(alpha = (tintColor.alpha - 0.04f).coerceAtLeast(0.18f))

            drawRect(
                Brush.verticalGradient(
                    colors = listOf(topTint, tintColor, bottomTint)
                )
            )

            drawRect(
                Brush.linearGradient(
                    colors = listOf(
                        Color.White.copy(alpha = if (isDark) 0.14f else 0.30f),
                        Color.Transparent,
                        Color.Black.copy(alpha = if (isDark) 0.08f else 0.02f)
                    )
                )
            )

            interactiveHighlight?.drawOverlay(this)

            if (w != lastW || h != lastH || cornerPx != lastCorner) {
                cachedPath.reset()
                cachedPath.addRoundRect(
                    RoundRect(
                        left = 0f,
                        top = 0f,
                        right = w,
                        bottom = h,
                        cornerRadius = CornerRadius(cornerPx, cornerPx)
                    )
                )
                lastW = w
                lastH = h
                lastCorner = cornerPx
            }

            val rimPeak = if (isDark) highlightAlpha * 0.72f else (highlightAlpha + 0.24f).coerceAtMost(0.95f)
            val rimBrush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = rimPeak),
                    Color.White.copy(alpha = rimPeak * 0.20f),
                    Color.White.copy(alpha = rimPeak * 0.42f)
                ),
                start = Offset.Zero,
                end = Offset(w, h)
            )
            drawPath(
                path = cachedPath,
                brush = rimBrush,
                style = Stroke(width = 1.35.dp.toPx()),
                blendMode = if (isDark) BlendMode.Plus else BlendMode.SrcOver
            )

            drawContent()
        }
}

