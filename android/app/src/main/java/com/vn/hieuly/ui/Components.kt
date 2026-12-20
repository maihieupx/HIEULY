package com.vn.hieuly.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.core.theme.HlyPalette
import com.vn.hieuly.core.theme.LocalGlassConfig
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.glass.frostedGlassSurface
import com.vn.hieuly.ui.glass.liquidGlassSurface
import com.vn.hieuly.ui.glass.liquidInteractivePress
import com.vn.hieuly.ui.glass.rememberLiquidInteractiveHighlight

/**
 * Nền mây tím pastel / cực quang / hình nền tùy chỉnh để thanh công cụ kính lỏng nổi phía trên khúc xạ trực tiếp.
 */
@Composable
fun LiquidGlassBackdropCanvas(
    palette: HlyPalette,
    scrollOffsetProvider: () -> Float,
    glassEnabled: Boolean,
    wallpaperBitmap: ImageBitmap? = null,
    wallpaperDimAlpha: Float = 0.20f,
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
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val p = (scrollOffsetProvider() * 0.12f) % (h * 0.35f)
                val orbAlpha = if (palette.isDark) 0.45f else if (glassEnabled) 0.42f else 0.28f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.orbPrimary.copy(alpha = orbAlpha), Color.Transparent),
                        center = Offset(w * 0.85f, h * 0.14f - p * 0.4f),
                        radius = w * 0.60f
                    ),
                    radius = w * 0.60f,
                    center = Offset(w * 0.85f, h * 0.14f - p * 0.4f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.orbSecondary.copy(alpha = orbAlpha * 0.85f), Color.Transparent),
                        center = Offset(w * 0.12f, h * 0.55f + p * 0.3f),
                        radius = w * 0.62f
                    ),
                    radius = w * 0.62f,
                    center = Offset(w * 0.12f, h * 0.55f + p * 0.3f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(palette.orbTertiary.copy(alpha = orbAlpha * 0.75f), Color.Transparent),
                        center = Offset(w * 0.72f, h * 0.88f),
                        radius = w * 0.68f
                    ),
                    radius = w * 0.68f,
                    center = Offset(w * 0.72f, h * 0.88f)
                )

                // Soft dreamy clouds matching the HIEULY Mood Jar & Wishlist screenshots
                val cloudColor = if (palette.isDark) {
                    Color.White.copy(alpha = 0.06f)
                } else {
                    Color.White.copy(alpha = 0.62f)
                }
                val cloudCircles = listOf(
                    Triple(w * 0.05f, h * 0.78f, w * 0.24f),
                    Triple(w * 0.24f, h * 0.84f, w * 0.20f),
                    Triple(w * 0.94f, h * 0.72f, w * 0.25f),
                    Triple(w * 0.76f, h * 0.82f, w * 0.22f),
                    Triple(w * 0.50f, h * 0.94f, w * 0.34f),
                    Triple(w * 0.10f, h * 0.96f, w * 0.28f),
                    Triple(w * 0.90f, h * 0.96f, w * 0.28f),
                    Triple(w * 0.02f, h * 0.38f, w * 0.15f),
                    Triple(w * 0.98f, h * 0.34f, w * 0.16f),
                )
                cloudCircles.forEach { (cx, cy, r) ->
                    drawCircle(color = cloudColor, radius = r, center = Offset(cx, cy))
                }

                // Subtle 4-point sparkles
                val sparkleColor = if (palette.isDark) Color(0xFFFFF7D6).copy(alpha = 0.35f) else Color.White.copy(alpha = 0.85f)
                val sparkles = listOf(
                    Triple(w * 0.88f, h * 0.18f, 12.dp.toPx()),
                    Triple(w * 0.16f, h * 0.27f, 9.dp.toPx()),
                    Triple(w * 0.22f, h * 0.68f, 14.dp.toPx()),
                    Triple(w * 0.82f, h * 0.58f, 10.dp.toPx()),
                    Triple(w * 0.72f, h * 0.90f, 13.dp.toPx()),
                )
                sparkles.forEach { (sx, sy, sr) ->
                    val path = Path().apply {
                        moveTo(sx, sy - sr)
                        quadraticTo(sx + sr * 0.18f, sy - sr * 0.18f, sx + sr, sy)
                        quadraticTo(sx + sr * 0.18f, sy + sr * 0.18f, sx, sy + sr)
                        quadraticTo(sx - sr * 0.18f, sy + sr * 0.18f, sx - sr, sy)
                        quadraticTo(sx - sr * 0.18f, sy - sr * 0.18f, sx, sy - sr)
                        close()
                    }
                    drawPath(path, color = sparkleColor)
                }
            }
        }
    }
}

@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    tintAlpha: Float = 0.55f,
    useShader: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = LocalHlyPalette.current
    val glass = LocalGlassConfig.current
    val tint = if (palette.isDark) {
        palette.surface.copy(alpha = (tintAlpha + 0.08f).coerceAtMost(0.88f))
    } else {
        Color.White.copy(alpha = tintAlpha.coerceIn(0.45f, 0.92f))
    }
    val highlight = if (onClick != null) rememberLiquidInteractiveHighlight() else null

    val surfaceModifier = if (useShader && glass.enabled) {
        Modifier.liquidGlassSurface(
            backdrop = glass.ambientBackdrop ?: glass.backdrop,
            enabled = true,
            cornerRadius = cornerRadius,
            tintColor = tint.copy(alpha = 0.42f),
            matteColor = tint,
            matteBorderColor = palette.stroke,
            blurRadius = glass.blurDp.dp,
            refractionHeight = 16.dp,
            refractionAmount = (18f * glass.refraction).dp,
            chromaticAberration = glass.dispersion,
            isDark = palette.isDark,
            interactiveHighlight = highlight,
            invalidationTrigger = glass.scrollTrigger
        )
    } else {
        Modifier.frostedGlassSurface(
            enabled = glass.enabled,
            cornerRadius = cornerRadius,
            tintColor = tint,
            matteColor = palette.surface,
            matteBorderColor = palette.stroke,
            isDark = palette.isDark,
            highlightAlpha = if (palette.isDark) 0.42f else 0.85f,
            interactiveHighlight = highlight
        )
    }

    val pressMod = if (highlight != null && onClick != null) {
        Modifier
            .liquidInteractivePress(highlight, pressedScale = 1.02f, maxPullDp = 10.dp)
            .clickable(onClick = onClick)
    } else if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .then(pressMod)
            .then(surfaceModifier),
        content = content
    )
}

@Composable
fun GlassCircleIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    content: @Composable () -> Unit,
) {
    val palette = LocalHlyPalette.current
    val glass = LocalGlassConfig.current
    val highlight = rememberLiquidInteractiveHighlight()
    val tint = if (palette.isDark) palette.surface.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.82f)

    Box(
        modifier = modifier
            .size(size)
            .liquidInteractivePress(highlight, pressedScale = 1.08f, maxPullDp = 8.dp)
            .liquidGlassSurface(
                backdrop = glass.ambientBackdrop ?: glass.backdrop,
                enabled = glass.enabled,
                cornerRadius = size / 2,
                tintColor = tint,
                matteColor = tint,
                matteBorderColor = palette.stroke,
                blurRadius = glass.blurDp.dp,
                refractionHeight = 10.dp,
                refractionAmount = (12f * glass.refraction).dp,
                chromaticAberration = glass.dispersion * 0.7f,
                isDark = palette.isDark,
                interactiveHighlight = highlight,
                invalidationTrigger = glass.scrollTrigger
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun HieulyTopBar(
    title: String,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val palette = LocalHlyPalette.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.CenterStart) {
            if (onBack != null) {
                GlassCircleIconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Quay lại",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        Text(
            text = title,
            color = palette.textPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            actions()
            if (onBack != null) {
                // Keep symmetry if no actions passed via empty check not needed
            }
        }
    }
}

@Composable
fun AvatarBadge(
    name: String,
    size: Dp = 44.dp,
    bgColor: Color = Color(0xFF7B6CCB),
) {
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
