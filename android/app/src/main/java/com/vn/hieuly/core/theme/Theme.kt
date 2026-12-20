package com.vn.hieuly.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.vn.hieuly.ui.glass.LiquidBackdropState

@Immutable
data class GlassConfig(
    val enabled: Boolean = true,
    val blurDp: Float = 3f,
    val opacity: Float = 0.07f,
    val refraction: Float = 1.30f,
    val dispersion: Float = 1.25f,
    val ambientBackdrop: LiquidBackdropState? = null,
    val cardBackdrop: LiquidBackdropState? = null,
    val backdrop: LiquidBackdropState? = null,
    val scrollTrigger: () -> Float = { 0f },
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
