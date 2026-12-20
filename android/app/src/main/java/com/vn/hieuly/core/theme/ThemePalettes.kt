package com.vn.hieuly.core.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color

data class HlyPalette(
    val id: String,
    val nameVi: String,
    val bgTop: Color,
    val bgBottom: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceTonal: Color,
    val stroke: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val accentSoft: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val ok: Color,
    val okBg: Color,
    val warn: Color,
    val warnBg: Color,
    val danger: Color,
    val dangerBg: Color,
    val isDark: Boolean
)

data class ThemeDefinition(
    val id: String,
    val nameVi: String,
    val light: HlyPalette,
    val dark: HlyPalette
)

object ThemePalettes {
    val allThemes: List<ThemeDefinition> = listOf(
        theme(
            id = "lavender_cloud",
            nameVi = "Mây Tím HIEULY",
            lightBgTop = Color(0xFFF3EEFF),
            lightBgBottom = Color(0xFFE7DEFD),
            lightAccent = Color(0xFF7B6CCB),
            lightAccentSoft = Color(0xFFE4DDFC),
            lightOrb1 = Color(0xFFD8B4FE),
            lightOrb2 = Color(0xFFF9A8D4),
            lightOrb3 = Color(0xFFA5B4FC),
            darkBgTop = Color(0xFF1A1230),
            darkBgBottom = Color(0xFF0E0B1A),
            darkAccent = Color(0xFFB3A2FF),
            darkAccentSoft = Color(0xFF2D2152),
            darkOrb1 = Color(0xFF7C3AED),
            darkOrb2 = Color(0xFFEC4899),
            darkOrb3 = Color(0xFF6366F1)
        ),
        theme(
            id = "aurora",
            nameVi = "Cực Quang",
            lightBgTop = Color(0xFFE8FAF2),
            lightBgBottom = Color(0xFFF2F7FA),
            lightAccent = Color(0xFF0E9F6E),
            lightAccentSoft = Color(0xFFD1F5E6),
            lightOrb1 = Color(0xFF10B981),
            lightOrb2 = Color(0xFF06B6D4),
            lightOrb3 = Color(0xFF8B5CF6),
            darkBgTop = Color(0xFF071B16),
            darkBgBottom = Color(0xFF090C13),
            darkAccent = Color(0xFF34D399),
            darkAccentSoft = Color(0xFF143B2E),
            darkOrb1 = Color(0xFF10B981),
            darkOrb2 = Color(0xFF06B6D4),
            darkOrb3 = Color(0xFF7C3AED)
        ),
        theme(
            id = "oneplus_red",
            nameVi = "OnePlus Đỏ",
            lightBgTop = Color(0xFFFFEFF1),
            lightBgBottom = Color(0xFFF3F5FA),
            lightAccent = Color(0xFFEB0028),
            lightAccentSoft = Color(0xFFFFE1E6),
            lightOrb1 = Color(0xFFFF4D6D),
            lightOrb2 = Color(0xFFFF9E7D),
            lightOrb3 = Color(0xFF6B8BFF),
            darkBgTop = Color(0xFF14080C),
            darkBgBottom = Color(0xFF090B10),
            darkAccent = Color(0xFFFF3B57),
            darkAccentSoft = Color(0xFF3E1520),
            darkOrb1 = Color(0xFFFF244D),
            darkOrb2 = Color(0xFFFF6E48),
            darkOrb3 = Color(0xFF4B6BFF)
        ),
        theme(
            id = "coloros_blue",
            nameVi = "ColorOS Xanh",
            lightBgTop = Color(0xFFEAF3FF),
            lightBgBottom = Color(0xFFF3F7FD),
            lightAccent = Color(0xFF0A66FF),
            lightAccentSoft = Color(0xFFDDEAFF),
            lightOrb1 = Color(0xFF2D8CFF),
            lightOrb2 = Color(0xFF00D2FF),
            lightOrb3 = Color(0xFF7B61FF),
            darkBgTop = Color(0xFF071124),
            darkBgBottom = Color(0xFF080C14),
            darkAccent = Color(0xFF4C95FF),
            darkAccentSoft = Color(0xFF162B4D),
            darkOrb1 = Color(0xFF1A75FF),
            darkOrb2 = Color(0xFF00C2FF),
            darkOrb3 = Color(0xFF6A4DFF)
        ),
        theme(
            id = "pure_black",
            nameVi = "Đen Tuyền",
            lightBgTop = Color(0xFFF3F4F6),
            lightBgBottom = Color(0xFFE5E7EB),
            lightAccent = Color(0xFF18181B),
            lightAccentSoft = Color(0xFFE4E4E7),
            lightOrb1 = Color(0xFF71717A),
            lightOrb2 = Color(0xFFA1A1AA),
            lightOrb3 = Color(0xFF52525B),
            darkBgTop = Color(0xFF000000),
            darkBgBottom = Color(0xFF08090C),
            darkAccent = Color(0xFFF4F4F5),
            darkAccentSoft = Color(0xFF27272A),
            darkOrb1 = Color(0xFF52525B),
            darkOrb2 = Color(0xFF71717A),
            darkOrb3 = Color(0xFFA1A1AA)
        ),
        theme(
            id = "pure_white",
            nameVi = "Trắng Sáng",
            lightBgTop = Color(0xFFFFFFFF),
            lightBgBottom = Color(0xFFF4F6F9),
            lightAccent = Color(0xFF27272A),
            lightAccentSoft = Color(0xFFE4E4E7),
            lightOrb1 = Color(0xFFCBD5E1),
            lightOrb2 = Color(0xFFE2E8F0),
            lightOrb3 = Color(0xFF94A3B8),
            darkBgTop = Color(0xFF121316),
            darkBgBottom = Color(0xFF090A0D),
            darkAccent = Color(0xFFE4E4E7),
            darkAccentSoft = Color(0xFF27272A),
            darkOrb1 = Color(0xFF94A3B8),
            darkOrb2 = Color(0xFFCBD5E1),
            darkOrb3 = Color(0xFF64748B)
        ),
        theme(
            id = "guardian_teal",
            nameVi = "Ngọc Bảo Vệ",
            lightBgTop = Color(0xFFE6FAF6),
            lightBgBottom = Color(0xFFF2F9F8),
            lightAccent = Color(0xFF00897B),
            lightAccentSoft = Color(0xFFD2F3ED),
            lightOrb1 = Color(0xFF14B8A6),
            lightOrb2 = Color(0xFF38BDF8),
            lightOrb3 = Color(0xFF34D399),
            darkBgTop = Color(0xFF061917),
            darkBgBottom = Color(0xFF080E12),
            darkAccent = Color(0xFF2DD4BF),
            darkAccentSoft = Color(0xFF133632),
            darkOrb1 = Color(0xFF0D9488),
            darkOrb2 = Color(0xFF0EA5E9),
            darkOrb3 = Color(0xFF10B981)
        ),
        theme(
            id = "classic",
            nameVi = "Cổ Điển",
            lightBgTop = Color(0xFFEDF2FA),
            lightBgBottom = Color(0xFFF5F7FB),
            lightAccent = Color(0xFF246BFD),
            lightAccentSoft = Color(0xFFE0EAFF),
            lightOrb1 = Color(0xFF4F87FF),
            lightOrb2 = Color(0xFF818CF8),
            lightOrb3 = Color(0xFF38BDF8),
            darkBgTop = Color(0xFF0C1018),
            darkBgBottom = Color(0xFF080A0F),
            darkAccent = Color(0xFF6BA0FF),
            darkAccentSoft = Color(0xFF1E2B45),
            darkOrb1 = Color(0xFF2F6BFF),
            darkOrb2 = Color(0xFF6366F1),
            darkOrb3 = Color(0xFF0EA5E9)
        ),
        theme(
            id = "indigo_dusk",
            nameVi = "Chàm Hoàng Hôn",
            lightBgTop = Color(0xFFEFECFF),
            lightBgBottom = Color(0xFFF6F5FB),
            lightAccent = Color(0xFF5B4BDB),
            lightAccentSoft = Color(0xFFE6E0FF),
            lightOrb1 = Color(0xFF7C6BFF),
            lightOrb2 = Color(0xFFEC4899),
            lightOrb3 = Color(0xFF38BDF8),
            darkBgTop = Color(0xFF110D24),
            darkBgBottom = Color(0xFF090A12),
            darkAccent = Color(0xFF9387FF),
            darkAccentSoft = Color(0xFF26204A),
            darkOrb1 = Color(0xFF6D5DFC),
            darkOrb2 = Color(0xFFD946EF),
            darkOrb3 = Color(0xFF3B82F6)
        ),
        theme(
            id = "google_classic",
            nameVi = "Google Chuẩn",
            lightBgTop = Color(0xFFECF4FF),
            lightBgBottom = Color(0xFFF5F8FD),
            lightAccent = Color(0xFF1A73E8),
            lightAccentSoft = Color(0xFFDCEBFE),
            lightOrb1 = Color(0xFF4285F4),
            lightOrb2 = Color(0xFFEA4335),
            lightOrb3 = Color(0xFF34A853),
            darkBgTop = Color(0xFF0B1422),
            darkBgBottom = Color(0xFF090C12),
            darkAccent = Color(0xFF669DF6),
            darkAccentSoft = Color(0xFF1C2E47),
            darkOrb1 = Color(0xFF3B82F6),
            darkOrb2 = Color(0xFFEF4444),
            darkOrb3 = Color(0xFF10B981)
        ),
        theme(
            id = "sakura",
            nameVi = "Hoa Anh Đào",
            lightBgTop = Color(0xFFFFECF4),
            lightBgBottom = Color(0xFFFAF4F8),
            lightAccent = Color(0xFFD83B79),
            lightAccentSoft = Color(0xFFFFDCEB),
            lightOrb1 = Color(0xFFFF5C9E),
            lightOrb2 = Color(0xFFA855F7),
            lightOrb3 = Color(0xFFFB7185),
            darkBgTop = Color(0xFF1E0B15),
            darkBgBottom = Color(0xFF0C0910),
            darkAccent = Color(0xFFFF74A8),
            darkAccentSoft = Color(0xFF401A2C),
            darkOrb1 = Color(0xFFEC4899),
            darkOrb2 = Color(0xFF9333EA),
            darkOrb3 = Color(0xFFF43F5E)
        ),
        theme(
            id = "sunset_amber",
            nameVi = "Hổ Phách",
            lightBgTop = Color(0xFFFFF2E3),
            lightBgBottom = Color(0xFFFAF6F2),
            lightAccent = Color(0xFFD96B08),
            lightAccentSoft = Color(0xFFFFE5CA),
            lightOrb1 = Color(0xFFF59E0B),
            lightOrb2 = Color(0xFFEF4444),
            lightOrb3 = Color(0xFFEC4899),
            darkBgTop = Color(0xFF1C1108),
            darkBgBottom = Color(0xFF0D0C0A),
            darkAccent = Color(0xFFFFA33E),
            darkAccentSoft = Color(0xFF3E2712),
            darkOrb1 = Color(0xFFF59E0B),
            darkOrb2 = Color(0xFFEA580C),
            darkOrb3 = Color(0xFFE11D48)
        )
    )

    fun resolve(themeId: String, dark: Boolean): HlyPalette {
        val def = allThemes.firstOrNull { it.id == themeId } ?: allThemes.first()
        return if (dark) def.dark else def.light
    }

    @Composable
    fun animated(target: HlyPalette): HlyPalette {
        val spec = tween<Color>(durationMillis = 360)
        val bgTop by animateColorAsState(target.bgTop, spec, label = "bgTop")
        val bgBottom by animateColorAsState(target.bgBottom, spec, label = "bgBottom")
        val surface by animateColorAsState(target.surface, spec, label = "surface")
        val surfaceElevated by animateColorAsState(target.surfaceElevated, spec, label = "surfaceElev")
        val surfaceTonal by animateColorAsState(target.surfaceTonal, spec, label = "surfaceTonal")
        val stroke by animateColorAsState(target.stroke, spec, label = "stroke")
        val textPrimary by animateColorAsState(target.textPrimary, spec, label = "textPrimary")
        val textSecondary by animateColorAsState(target.textSecondary, spec, label = "textSecondary")
        val accent by animateColorAsState(target.accent, spec, label = "accent")
        val accentSoft by animateColorAsState(target.accentSoft, spec, label = "accentSoft")
        val orbPrimary by animateColorAsState(target.orbPrimary, spec, label = "orb1")
        val orbSecondary by animateColorAsState(target.orbSecondary, spec, label = "orb2")
        val orbTertiary by animateColorAsState(target.orbTertiary, spec, label = "orb3")
        return target.copy(
            bgTop = bgTop,
            bgBottom = bgBottom,
            surface = surface,
            surfaceElevated = surfaceElevated,
            surfaceTonal = surfaceTonal,
            stroke = stroke,
            textPrimary = textPrimary,
            textSecondary = textSecondary,
            accent = accent,
            accentSoft = accentSoft,
            orbPrimary = orbPrimary,
            orbSecondary = orbSecondary,
            orbTertiary = orbTertiary
        )
    }

    private fun theme(
        id: String,
        nameVi: String,
        lightBgTop: Color,
        lightBgBottom: Color,
        lightAccent: Color,
        lightAccentSoft: Color,
        lightOrb1: Color,
        lightOrb2: Color,
        lightOrb3: Color,
        darkBgTop: Color,
        darkBgBottom: Color,
        darkAccent: Color,
        darkAccentSoft: Color,
        darkOrb1: Color,
        darkOrb2: Color,
        darkOrb3: Color
    ) = ThemeDefinition(
        id = id,
        nameVi = nameVi,
        light = HlyPalette(
            id = id,
            nameVi = nameVi,
            bgTop = lightBgTop,
            bgBottom = lightBgBottom,
            surface = Color(0xFFFFFFFF),
            surfaceElevated = Color(0x9EFFFFFF),
            surfaceTonal = Color(0xFFEFF2F7),
            stroke = Color(0x180E1726),
            textPrimary = Color(0xFF0F172A),
            textSecondary = Color(0xFF475569),
            accent = lightAccent,
            onAccent = Color(0xFFFFFFFF),
            accentSoft = lightAccentSoft,
            orbPrimary = lightOrb1,
            orbSecondary = lightOrb2,
            orbTertiary = lightOrb3,
            ok = Color(0xFF0E9F6E),
            okBg = Color(0xFFE3F9F0),
            warn = Color(0xFFD97706),
            warnBg = Color(0xFFFFF2DB),
            danger = Color(0xFFDC2626),
            dangerBg = Color(0xFFFEE4E2),
            isDark = false
        ),
        dark = HlyPalette(
            id = id,
            nameVi = nameVi,
            bgTop = darkBgTop,
            bgBottom = darkBgBottom,
            surface = Color(0xFF171A21),
            surfaceElevated = Color(0x661C222D),
            surfaceTonal = Color(0xFF212630),
            stroke = Color(0x24FFFFFF),
            textPrimary = Color(0xFFF8FAFC),
            textSecondary = Color(0xFFAAB4C7),
            accent = darkAccent,
            onAccent = Color(0xFF0A0D12),
            accentSoft = darkAccentSoft,
            orbPrimary = darkOrb1,
            orbSecondary = darkOrb2,
            orbTertiary = darkOrb3,
            ok = Color(0xFF34D399),
            okBg = Color(0xFF113327),
            warn = Color(0xFFFBBF24),
            warnBg = Color(0xFF38280D),
            danger = Color(0xFFF87171),
            dangerBg = Color(0xFF3B1518),
            isDark = true
        )
    )
}

