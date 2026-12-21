package com.vn.hieuly.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import kotlin.math.abs
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.theme.HlyPalette
import com.vn.hieuly.core.theme.LocalGlassConfig
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.glass.liquidGlassSurface
import com.vn.hieuly.ui.glass.liquidInteractivePress
import com.vn.hieuly.ui.glass.rememberLiquidInteractiveHighlight

/**
 * Nền cực quang sống động chuẩn KKOPhim (multi-orb + dải ruy băng phát sáng + vòng ánh sáng)
 * hoặc hình nền tùy chỉnh để mọi bề mặt kính lỏng phía trên khúc xạ & tán sắc cực kỳ rõ nét.
 */
@Composable
fun LiquidGlassBackdropCanvas(
    palette: HlyPalette,
    scrollOffsetProvider: () -> Float,
    glassEnabled: Boolean,
    wallpaperBitmap: ImageBitmap? = null,
    wallpaperDimAlpha: Float = 0.28f,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(palette.bgTop, palette.bgBottom)))
    ) {
        if (wallpaperBitmap != null) {
            Image(
                bitmap = wallpaperBitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            val scrimBase = if (palette.isDark) Color.Black else Color.White
            val clampedAlpha = wallpaperDimAlpha.coerceIn(0f, 0.70f)
            if (clampedAlpha > 0.005f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(scrimBase.copy(alpha = clampedAlpha))
                )
            }
        } else if (glassEnabled) {
            val ribbon1 = remember { Path() }
            val ribbon2 = remember { Path() }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val scrollOffsetPx = scrollOffsetProvider()
                val w = size.width
                val h = size.height
                val p1 = (scrollOffsetPx * 0.22f) % (h * 0.50f)
                val p2 = (scrollOffsetPx * 0.14f) % (h * 0.45f)
                val orbAlpha = if (palette.isDark) 0.56f else 0.46f
                val orbSoft = if (palette.isDark) 0.42f else 0.34f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.orbPrimary.copy(alpha = orbAlpha), Color.Transparent),
                        center = Offset(w * 0.85f, h * 0.14f - p1 * 0.55f),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * 0.85f, h * 0.14f - p1 * 0.55f)
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.orbSecondary.copy(alpha = orbSoft), Color.Transparent),
                        center = Offset(w * 0.12f, h * 0.36f + p2 * 0.5f),
                        radius = w * 0.54f
                    ),
                    radius = w * 0.54f,
                    center = Offset(w * 0.12f, h * 0.36f + p2 * 0.5f)
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.orbTertiary.copy(alpha = orbSoft), Color.Transparent),
                        center = Offset(w * 0.82f, h * 0.70f - p2 * 0.55f),
                        radius = w * 0.58f
                    ),
                    radius = w * 0.58f,
                    center = Offset(w * 0.82f, h * 0.70f - p2 * 0.55f)
                )

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.accent.copy(alpha = orbAlpha * 0.8f), Color.Transparent),
                        center = Offset(w * 0.22f, h * 0.90f - p1 * 0.35f),
                        radius = w * 0.50f
                    ),
                    radius = w * 0.50f,
                    center = Offset(w * 0.22f, h * 0.90f - p1 * 0.35f)
                )

                ribbon1.reset()
                ribbon1.moveTo(-w * 0.15f, h * 0.24f - p1 * 0.25f)
                ribbon1.cubicTo(
                    w * 0.32f, h * 0.10f + p2 * 0.32f,
                    w * 0.68f, h * 0.48f - p2 * 0.22f,
                    w * 1.15f, h * 0.32f + p1 * 0.25f
                )
                drawPath(
                    path = ribbon1,
                    brush = Brush.horizontalGradient(
                        listOf(
                            palette.orbSecondary.copy(alpha = if (palette.isDark) 0.24f else 0.22f),
                            palette.orbPrimary.copy(alpha = if (palette.isDark) 0.28f else 0.24f),
                            palette.orbTertiary.copy(alpha = if (palette.isDark) 0.22f else 0.20f)
                        )
                    ),
                    style = Stroke(width = w * 0.08f)
                )

                ribbon2.reset()
                ribbon2.moveTo(-w * 0.10f, h * 0.68f + p2 * 0.2f)
                ribbon2.cubicTo(
                    w * 0.38f, h * 0.54f - p1 * 0.25f,
                    w * 0.65f, h * 0.86f + p1 * 0.2f,
                    w * 1.15f, h * 0.72f - p2 * 0.2f
                )
                drawPath(
                    path = ribbon2,
                    brush = Brush.horizontalGradient(
                        listOf(
                            palette.orbTertiary.copy(alpha = if (palette.isDark) 0.20f else 0.18f),
                            palette.accent.copy(alpha = if (palette.isDark) 0.24f else 0.20f),
                            palette.orbSecondary.copy(alpha = if (palette.isDark) 0.18f else 0.16f)
                        )
                    ),
                    style = Stroke(width = w * 0.06f)
                )

                drawCircle(
                    color = palette.orbPrimary.copy(alpha = if (palette.isDark) 0.14f else 0.13f),
                    radius = w * 0.24f,
                    center = Offset(w * 0.76f, h * 0.26f - p2 * 0.4f),
                    style = Stroke(width = 6.dp.toPx())
                )
                drawCircle(
                    color = palette.orbSecondary.copy(alpha = if (palette.isDark) 0.13f else 0.12f),
                    radius = w * 0.19f,
                    center = Offset(w * 0.22f, h * 0.58f + p1 * 0.35f),
                    style = Stroke(width = 5.dp.toPx())
                )

                // Soft pastel clouds blended lightly for HIEULY charm
                val cloudColor = if (palette.isDark) Color.White.copy(alpha = 0.04f) else Color.White.copy(alpha = 0.26f)
                drawCircle(cloudColor, w * 0.22f, Offset(w * 0.04f, h * 0.86f))
                drawCircle(cloudColor, w * 0.24f, Offset(w * 0.96f, h * 0.82f))
                drawCircle(cloudColor, w * 0.28f, Offset(w * 0.50f, h * 0.96f))
            }
        }
    }
}

/**
 * Tính độ mờ nền kính lỏng có sàn tương phản để chữ luôn rõ nét trên mọi hình nền (sáng/tối).
 */
private fun resolveReadableGlassAlpha(isDark: Boolean, rawOpacity: Float): Float {
    return if (isDark) {
        (0.42f + rawOpacity * 0.45f).coerceIn(0.42f, 0.72f)
    } else {
        (0.48f + rawOpacity * 0.45f).coerceIn(0.48f, 0.78f)
    }
}

/**
 * Thẻ Kính Lỏng AGSL chuẩn 120Hz của KKOPhim (khúc xạ tinh thể + tán sắc cầu vồng + nhún jelly).
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    @Suppress("UNUSED_PARAMETER") tintAlpha: Float = 0.34f,
    @Suppress("UNUSED_PARAMETER") useShader: Boolean = true,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalHlyPalette.current
    val glass = LocalGlassConfig.current
    val highlight = if (onClick != null) rememberLiquidInteractiveHighlight() else null
    val tintAlphaResolved = resolveReadableGlassAlpha(palette.isDark, glass.opacity)
    val tint = if (palette.isDark) {
        Color(0xFF0E1420).copy(alpha = if (glass.enabled) tintAlphaResolved else 0.94f)
    } else {
        Color.White.copy(alpha = if (glass.enabled) tintAlphaResolved else 0.96f)
    }

    val shape = RoundedCornerShape(cornerRadius)
    val pressMod = if (highlight != null) {
        Modifier.liquidInteractivePress(highlight, pressedScale = 1.024f, maxPullDp = 12.dp)
    } else {
        Modifier
    }
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier

    Column(
        modifier = modifier
            .then(pressMod)
            .shadow(
                elevation = if (palette.isDark) 12.dp else 8.dp,
                shape = shape,
                ambientColor = palette.accent.copy(alpha = 0.24f),
                spotColor = Color.Black.copy(alpha = 0.18f)
            )
            .liquidGlassSurface(
                backdrop = glass.cardBackdrop ?: glass.ambientBackdrop,
                enabled = glass.enabled,
                cornerRadius = cornerRadius,
                tintColor = tint,
                matteColor = palette.surface,
                matteBorderColor = palette.stroke,
                blurRadius = 0.dp,
                refractionHeight = (18f * glass.refraction).dp,
                refractionAmount = (28f * glass.refraction).dp,
                depthEffect = 0.34f,
                chromaticAberration = 1.65f * glass.dispersion,
                vibrancyBoost = 1.52f,
                contrastBoost = 1.12f,
                isDark = palette.isDark,
                highlightAlpha = 0.90f,
                lightAngleRad = highlight?.dynamicLightAngle ?: -0.785398f,
                interactiveHighlight = highlight,
                invalidationTrigger = { glass.staticTrigger() + (highlight?.invalidationTick ?: 0f) }
            )
            .then(clickMod),
        content = content
    )
}

/**
 * Nút tròn Kính Lỏng AGSL chuẩn KKOPhim (GlassIconPillButton).
 */
@Composable
fun GlassCircleIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 38.dp,
    content: @Composable () -> Unit,
) {
    val palette = LocalHlyPalette.current
    val glass = LocalGlassConfig.current
    val highlight = rememberLiquidInteractiveHighlight()
    val tintAlphaResolved = resolveReadableGlassAlpha(palette.isDark, glass.opacity)
    val tint = if (palette.isDark) {
        Color(0xFF141C2B).copy(alpha = if (glass.enabled) tintAlphaResolved else 0.92f)
    } else {
        Color.White.copy(alpha = if (glass.enabled) tintAlphaResolved else 0.95f)
    }

    Box(
        modifier = modifier
            .size(size)
            .liquidInteractivePress(highlight, pressedScale = 1.08f, maxPullDp = 10.dp, attachNonConsumingGesture = true)
            .liquidGlassSurface(
                backdrop = glass.cardBackdrop ?: glass.ambientBackdrop,
                enabled = glass.enabled,
                cornerRadius = size / 2,
                tintColor = tint,
                matteColor = palette.surfaceTonal,
                matteBorderColor = palette.stroke,
                blurRadius = 0.dp,
                refractionHeight = (11f * glass.refraction).dp,
                refractionAmount = (16f * glass.refraction).dp,
                depthEffect = 0.32f,
                chromaticAberration = 1.50f * glass.dispersion,
                vibrancyBoost = 1.48f,
                isDark = palette.isDark,
                highlightAlpha = 0.88f,
                lightAngleRad = highlight.dynamicLightAngle,
                interactiveHighlight = highlight,
                invalidationTrigger = { glass.staticTrigger() + highlight.invalidationTick }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/**
 * Thanh tiêu đề nổi lơ lửng kiểu Kính Lỏng chuẩn FloatingGlassTopBar của KKOPhim.
 */
@Composable
fun HieulyTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val palette = LocalHlyPalette.current
    val glass = LocalGlassConfig.current
    val highlight = rememberLiquidInteractiveHighlight()
    val tintAlphaResolved = resolveReadableGlassAlpha(palette.isDark, glass.opacity)
    val headerTint = if (palette.isDark) {
        Color(0xFF0E1420).copy(alpha = if (glass.enabled) tintAlphaResolved else 0.94f)
    } else {
        Color.White.copy(alpha = if (glass.enabled) tintAlphaResolved else 0.96f)
    }
    val shape = RoundedCornerShape(26.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .liquidInteractivePress(highlight, pressedScale = 1.025f, maxPullDp = 12.dp)
            .shadow(
                elevation = if (palette.isDark) 16.dp else 10.dp,
                shape = shape,
                ambientColor = palette.accent.copy(alpha = 0.24f),
                spotColor = Color.Black.copy(alpha = 0.25f)
            )
            .liquidGlassSurface(
                backdrop = glass.cardBackdrop ?: glass.ambientBackdrop,
                enabled = glass.enabled,
                cornerRadius = 26.dp,
                tintColor = headerTint,
                matteColor = palette.surface,
                matteBorderColor = palette.stroke,
                blurRadius = 0.dp,
                refractionHeight = (18f * glass.refraction).dp,
                refractionAmount = (26f * glass.refraction).dp,
                depthEffect = 0.32f,
                chromaticAberration = 1.55f * glass.dispersion,
                vibrancyBoost = 1.50f,
                contrastBoost = 1.10f,
                isDark = palette.isDark,
                highlightAlpha = 0.90f,
                lightAngleRad = highlight.dynamicLightAngle,
                interactiveHighlight = highlight,
                invalidationTrigger = { glass.staticTrigger() + highlight.invalidationTick }
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onBack != null) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.surfaceTonal.copy(alpha = if (glass.enabled) 0.78f else 1f),
                        border = BorderStroke(1.dp, palette.stroke),
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .clickable(onClick = onBack)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Quay lại",
                                tint = palette.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                }
                Text(
                    text = title,
                    color = palette.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
    }
}

/** Theo dõi cuộn của ScrollState để cập nhật parallax & khúc xạ kính lỏng tức thì (120Hz). */
@Composable
fun ObserveScrollForGlass(scrollState: ScrollState) {
    val glass = LocalGlassConfig.current
    LaunchedEffect(scrollState) {
        var lastReported = -100f
        snapshotFlow { scrollState.value.toFloat() }
            .collect { offset ->
                if (abs(offset - lastReported) >= 4f) {
                    lastReported = offset
                    glass.notifyScrollDelta(offset)
                }
            }
    }
}

@Composable
fun AvatarBadge(
    name: String,
    size: Dp = 44.dp,
    bgColor: Color = Color(0xFF7B6CCB),
    avatarUrl: String = "",
    localBitmap: ImageBitmap? = null,
) {
    val context = LocalContext.current
    val resolvedUrl = if (avatarUrl.isNotBlank()) context.appContainer.api.mediaUrl(avatarUrl) else ""
    if (localBitmap != null) {
        Image(
            bitmap = localBitmap,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
        )
    } else if (resolvedUrl.isNotBlank()) {
        AsyncImage(
            model = resolvedUrl,
            contentDescription = name,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
        )
    } else {
        val initial = name.trim().firstOrNull()?.uppercase() ?: "H"
        Box(
            modifier = Modifier
                .size(size)
                .background(
                    Brush.linearGradient(listOf(bgColor, bgColor.copy(alpha = 0.72f))),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initial,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = (size.value * 0.42f).sp
            )
        }
    }
}

/**
 * Thanh tiến trình liền mạch chuẩn HIEULY: khung ngoài bo tròn dạng pill, phần tiến độ bên trái
 * phủ kín từ cạnh trái sang phải, không bị 2 đầu bo tròn tiếp xúc nhau hay dấu chấm ở cuối.
 */
@Composable
fun HieulyProgressBar(
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
    trackColor: Color = color.copy(alpha = 0.16f),
) {
    val clamped = progress.coerceIn(0f, 1f)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(trackColor)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .fillMaxHeight()
                    .background(color)
            )
        }
    }
}
