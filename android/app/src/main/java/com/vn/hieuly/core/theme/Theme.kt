package com.vn.hieuly.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.vn.hieuly.ui.glass.LiquidBackdropState

@Immutable
data class GlassConfig(
    val enabled: Boolean = true,
    val blurDp: Float = 3f,
    val opacity: Float = 0.24f,
    val refraction: Float = 1.30f,
    val dispersion: Float = 1.25f,
    val ambientBackdrop: LiquidBackdropState? = null,
    val cardBackdrop: LiquidBackdropState? = null,
    val backdrop: LiquidBackdropState? = null,
    val scrollTrigger: () -> Float = { 0f },
    val staticTrigger: () -> Float = { 0f },
    val notifyScrollDelta: (Float) -> Unit = {},
)

val LocalHlyPalette = staticCompositionLocalOf { ThemePalettes.resolve("lavender_cloud", false) }
val LocalGlassConfig = staticCompositionLocalOf { GlassConfig() }

@Composable
fun HieulyTheme(
    palette: HlyPalette,
    glassConfig: GlassConfig,
    content: @Composable () -> Unit,
) {
    val anim = ThemePalettes.animated(palette)
    val scheme = if (anim.isDark) {
        darkColorScheme(
            primary = anim.accent,
            onPrimary = Color.White,
            primaryContainer = anim.accentSoft,
            onPrimaryContainer = Color(0xFFF8FAFC),
            secondary = anim.orbSecondary,
            onSecondary = Color.White,
            secondaryContainer = anim.surfaceTonal,
            onSecondaryContainer = Color(0xFFF8FAFC),
            background = anim.bgBottom,
            onBackground = Color(0xFFF8FAFC),
            surface = anim.surface,
            onSurface = Color(0xFFF8FAFC),
            surfaceVariant = anim.surfaceTonal,
            onSurfaceVariant = Color(0xFFCBD5E1),
            outline = Color.White.copy(alpha = 0.28f),
            outlineVariant = Color.White.copy(alpha = 0.16f),
            error = anim.danger,
        )
    } else {
        lightColorScheme(
            primary = anim.accent,
            onPrimary = anim.onAccent,
            primaryContainer = anim.accentSoft,
            onPrimaryContainer = anim.textPrimary,
            secondary = anim.orbSecondary,
            onSecondary = anim.onAccent,
            secondaryContainer = anim.surfaceTonal,
            onSecondaryContainer = anim.textPrimary,
            background = anim.bgBottom,
            onBackground = anim.textPrimary,
            surface = anim.surface,
            onSurface = anim.textPrimary,
            surfaceVariant = anim.surfaceTonal,
            onSurfaceVariant = anim.textSecondary,
            outline = anim.stroke,
            outlineVariant = anim.stroke,
            error = anim.danger,
        )
    }

    CompositionLocalProvider(
        LocalHlyPalette provides anim,
        LocalGlassConfig provides glassConfig,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = Typography(),
            content = content,
        )
    }
}
