package com.vn.hieuly.feature.extras

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.cos
import kotlin.math.sin

enum class TomRoom(val key: String, val labelVi: String, val emoji: String) {
    LIVING("living", "Khách", "🛋️"),
    KITCHEN("kitchen", "Ăn", "🍽️"),
    BATHROOM("bathroom", "Tắm", "🛁"),
    BEDROOM("bedroom", "Ngủ", "🛏️"),
    GAME("game", "Game", "🎮"),
}

enum class TomFur(
    val key: String,
    val labelVi: String,
    val price: Int,
    val light: Color,
    val primary: Color,
    val shade: Color,
    val belly: Color,
    val stripe: Color,
    val innerEar: Color,
) {
    TOM_GREY("tom_grey", "Tom Xám", 0, Color(0xFFAEB6C4), Color(0xFF818B9B), Color(0xFF4F5968), Color(0xFFF6F7F9), Color(0xFF47505E), Color(0xFFEFA3B2)),
    SNOW_WHITE("snow_white", "Trắng Tuyết", 40, Color(0xFFFFFFFF), Color(0xFFE8EEF5), Color(0xFFBAC6D4), Color(0xFFFFFFFF), Color(0xFFCFD9E4), Color(0xFFF8BDD0)),
    GINGER("ginger", "Cam Gừng", 60, Color(0xFFFDBB6E), Color(0xFFE98932), Color(0xFFB85C19), Color(0xFFFFF8EE), Color(0xFFA04810), Color(0xFFF5A3A6)),
    SIAMESE("siamese", "Mèo Xiêm", 80, Color(0xFFF6E9D8), Color(0xFFDCC3A8), Color(0xFF7B5B45), Color(0xFFFFFBF4), Color(0xFF5E4332), Color(0xFFE0A3AB)),
    MIDNIGHT("midnight", "Đen Huyền", 110, Color(0xFF475569), Color(0xFF283445), Color(0xFF131B26), Color(0xFF9AA5B4), Color(0xFF0B111A), Color(0xFFD68BA8)),
    PASTEL_PINK("pastel_pink", "Hồng Mây", 130, Color(0xFFFBCFE8), Color(0xFFF28EC0), Color(0xFFC4558E), Color(0xFFFFF5F8), Color(0xFFB0427A), Color(0xFFFBCAD8)),
    GOLDEN("golden", "Hoàng Kim", 200, Color(0xFFFDE68A), Color(0xFFEAB308), Color(0xFFA16207), Color(0xFFFFFCEB), Color(0xFF854D0E), Color(0xFFF8C690)),
    GALAXY("galaxy", "Tinh Tú", 260, Color(0xFFA78BFA), Color(0xFF6D28D9), Color(0xFF311B6B), Color(0xFFE9E7FF), Color(0xFF22134F), Color(0xFFE898C4));

    companion object {
        fun fromKey(key: String) = entries.firstOrNull { it.key == key } ?: TOM_GREY
    }
}

enum class TomEye(val key: String, val labelVi: String, val price: Int, val irisLight: Color, val irisDark: Color) {
    TOM_GREEN("tom_green", "Xanh Ngọc", 0, Color(0xFF6EE77B), Color(0xFF15803D)),
    AMBER("amber", "Hổ Phách", 30, Color(0xFFFCD34D), Color(0xFFB45309)),
    SKY_BLUE("sky_blue", "Xanh Dương", 45, Color(0xFF7DD3FC), Color(0xFF0369A1)),
    VIOLET("violet", "Tím Galaxy", 75, Color(0xFFD8B4FE), Color(0xFF6D28D9)),
    HEART_PINK("heart_pink", "Trái Tim", 120, Color(0xFFF9A8D4), Color(0xFFBE185D)),
    STAR_GOLD("star_gold", "Sao Vàng", 160, Color(0xFFFEF08A), Color(0xFFA16207));

    companion object {
        fun fromKey(key: String) = entries.firstOrNull { it.key == key } ?: TOM_GREEN
    }
}

enum class TomAccessory(val key: String, val labelVi: String, val emoji: String, val price: Int) {
    NONE("none", "Không đội", "✨", 0),
    RIBBON("ribbon", "Nơ Đỏ", "🎀", 0),
    FLOWER("flower", "Hoa Anh Đào", "🌸", 35),
    BIRTHDAY_HAT("birthday_hat", "Mũ Sinh Nhật", "🥳", 45),
    SUNGLASSES("sunglasses", "Kính Râm", "😎", 65),
    CHEF_HAT("chef_hat", "Mũ Đầu Bếp", "👨‍🍳", 75),
    GAMING_HEADSET("gaming_headset", "Tai Nghe", "🎧", 95),
    WIZARD_HAT("wizard_hat", "Phù Thủy", "🧙", 120),
    ASTRONAUT("astronaut", "Phi Hành Gia", "👩‍🚀", 170),
    CROWN("crown", "Vương Miện", "👑", 220),
}

enum class TomOutfit(val key: String, val labelVi: String, val emoji: String, val price: Int) {
    NONE("none", "Mặc định", "🐱", 0),
    STRIPED_SWEATER("striped_sweater", "Áo Kẻ Sọc", "👕", 55),
    PINK_HOODIE("pink_hoodie", "Hoodie Hồng", "🧥", 80),
    STAR_PAJAMA("star_pajama", "Pijama Sao", "🌙", 90),
    DOCTOR_COAT("doctor_coat", "Áo Bác Sĩ", "🩺", 120),
    ROYAL_SUIT("royal_suit", "Vest Quý Tộc", "🤵", 165),
    SUPERHERO("superhero", "Siêu Nhân", "🦸", 210),
}

enum class PetRoomTheme(val key: String, val labelVi: String, val emoji: String, val price: Int) {
    COZY("cozy", "Ấm Áp", "☕", 0),
    LAVENDER("lavender", "Mây Tím", "💜", 0),
    SAKURA("sakura", "Anh Đào", "🌸", 70),
    BEACH("beach", "Biển Hè", "🏖️", 110),
    GAMING("gaming", "Neon Gaming", "🎮", 150),
    STARRY("starry", "Vũ Trụ", "🌌", 190),
}

enum class TomFood(
    val key: String,
    val labelVi: String,
    val emoji: String,
    val price: Int,
    val hunger: Int,
    val xp: Int,
) {
    MILK("milk", "Sữa ấm", "🥛", 8, 16, 10),
    STRAWBERRY("strawberry", "Dâu tây", "🍓", 10, 14, 12),
    CHEESE("cheese", "Phô mai", "🧀", 14, 22, 15),
    BOBA("boba", "Trà sữa", "🧋", 18, 14, 20),
    SALMON("salmon", "Cá hồi", "🐟", 22, 32, 24),
    BURGER("burger", "Burger", "🍔", 28, 42, 30),
    SUSHI("sushi", "Sushi", "🍣", 36, 38, 40),
    CAKE("cake", "Bánh kem", "🎂", 50, 35, 65),
}

data class BirthdayMilestone(
    val key: String,
    val label: String,
    val desc: String,
    val kind: String,
    val target: Int,
    val rewardCoins: Int,
)

val TOM_BIRTHDAY_MILESTONES = listOf(
    BirthdayMilestone("age_1", "Sinh nhật 1 tuổi", "Lớn thành Mèo con", "age", 1, 80),
    BirthdayMilestone("age_2", "Sinh nhật 2 tuổi", "Lớn thành Thiếu niên", "age", 2, 120),
    BirthdayMilestone("age_3", "Sinh nhật 3 tuổi", "Năng động, tinh nghịch", "age", 3, 180),
    BirthdayMilestone("age_5", "Sinh nhật 5 tuổi", "Trưởng thành chững chạc", "age", 5, 300),
    BirthdayMilestone("streak_7", "7 ngày bên Tom", "Chuỗi chăm sóc 7 ngày", "streak", 7, 100),
    BirthdayMilestone("streak_30", "30 ngày bên Tom", "Chuỗi chăm sóc 30 ngày", "streak", 30, 250),
)

enum class TomMood {
    NORMAL,
    HAPPY,
    LAUGH,
    SLEEPING,
    HUNGRY,
    DIRTY,
    EATING,
    BATHING,
}

fun tomScaleForAge(age: Int): Float = when {
    age <= 0 -> 0.74f
    age == 1 -> 0.85f
    age <= 3 -> 0.95f
    age <= 6 -> 1.04f
    else -> 1.12f
}

fun DrawScope.drawTomRoom(
    room: TomRoom,
    themeKey: String,
    phase: Float,
    isNight: Boolean,
    showBubbles: Boolean = false,
) {
    val w = size.width
    val h = size.height

    val (wallTop, wallBot, floorLight, floorDark) = when {
        isNight -> listOf(Color(0xFF0C1222), Color(0xFF19203B), Color(0xFF232B45), Color(0xFF141A2E))
        themeKey == "sakura" -> listOf(Color(0xFFFDE7EF), Color(0xFFF8D0DF), Color(0xFFDAB09A), Color(0xFFB58972))
        themeKey == "beach" -> listOf(Color(0xFFBFE9FA), Color(0xFFE7F6FC), Color(0xFFEED3A2), Color(0xFFCFA870))
        themeKey == "gaming" -> listOf(Color(0xFF16132B), Color(0xFF281A45), Color(0xFF1F1D36), Color(0xFF121022))
        themeKey == "starry" -> listOf(Color(0xFF101936), Color(0xFF202B54), Color(0xFF192140), Color(0xFF0E142B))
        themeKey == "lavender" -> listOf(Color(0xFFECE6F8), Color(0xFFDBD0F2), Color(0xFFC8A586), Color(0xFF9F7A5B))
        else -> listOf(Color(0xFFF6EFE4), Color(0xFFE8DAC6), Color(0xFFC6976A), Color(0xFF9A6C44))
    }

    // 1. Wall with subtle vertical plaster gradient
    drawRect(
        brush = Brush.verticalGradient(listOf(wallTop, wallBot), 0f, h * 0.67f),
        size = Size(w, h * 0.68f)
    )

    // Wainscot wall molding shadow line
    if (room != TomRoom.BATHROOM) {
        val moldColor = if (isNight || themeKey == "gaming" || themeKey == "starry") Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.06f)
        drawRect(moldColor, Offset(0f, h * 0.56f), Size(w, 3f))
        drawRect(Color.White.copy(alpha = if (isNight) 0.05f else 0.35f), Offset(0f, h * 0.56f + 3f), Size(w, 2f))
    }

    // 2. Realistic wooden plank floor with depth perspective lines
    drawRect(
        brush = Brush.verticalGradient(listOf(floorLight, floorDark), h * 0.67f, h),
        topLeft = Offset(0f, h * 0.67f),
        size = Size(w, h * 0.33f)
    )
    if (room != TomRoom.BATHROOM) {
        val plankSeam = Color.Black.copy(alpha = if (isNight) 0.25f else 0.10f)
        val plankHighlight = Color.White.copy(alpha = if (isNight) 0.03f else 0.12f)
        listOf(0.73f, 0.80f, 0.88f, 0.96f).forEach { yF ->
            drawLine(plankSeam, Offset(0f, h * yF), Offset(w, h * yF), 1.6f)
            drawLine(plankHighlight, Offset(0f, h * yF + 2f), Offset(w, h * yF + 2f), 1.2f)
        }
        // Subtle angled perspective plank joints
        for (i in 0..5) {
            val topX = w * (0.12f + i * 0.15f)
            val botX = topX + (topX - w * 0.5f) * 0.38f
            drawLine(plankSeam.copy(alpha = 0.07f), Offset(topX, h * 0.67f), Offset(botX, h), 1.4f)
        }
    }

    // Baseboard trim with contact shadow
    drawRect(
        color = if (isNight || themeKey == "gaming" || themeKey == "starry") Color(0xFF28314D) else Color(0xFFFDFBF7),
        topLeft = Offset(0f, h * 0.635f),
        size = Size(w, h * 0.042f)
    )
    drawRect(
        color = Color.Black.copy(alpha = 0.14f),
        topLeft = Offset(0f, h * 0.675f),
        size = Size(w, 4f)
    )

    // 3. Room-specific detailed handcrafted props
    when (room) {
        TomRoom.LIVING, TomRoom.GAME -> {
            // Arched sunlit window with sky gradient & volumetric light shaft
            val winL = w * 0.31f
            val winW = w * 0.38f
            val winT = h * 0.07f
            val winH = h * 0.39f
            val winFrame = if (isNight) Color(0xFF334155) else Color(0xFFFFFFFF)
            drawRoundRect(winFrame, Offset(winL - 8f, winT - 8f), Size(winW + 16f, winH + 16f), CornerRadius(winW * 0.52f, winW * 0.52f))
            drawRoundRect(
                brush = Brush.verticalGradient(
                    if (isNight || themeKey == "starry") listOf(Color(0xFF0F172A), Color(0xFF312E81))
                    else listOf(Color(0xFF7DD3FC), Color(0xFFDCF2FE))
                ),
                topLeft = Offset(winL, winT),
                size = Size(winW, winH),
                cornerRadius = CornerRadius(winW * 0.5f, winW * 0.5f)
            )
            // Soft cloud / moon inside window
            if (isNight || themeKey == "starry") {
                drawCircle(Color(0xFFFEF9C3), w * 0.045f, Offset(winL + winW * 0.68f, winT + winH * 0.28f))
            } else {
                drawCircle(Color.White.copy(alpha = 0.78f), w * 0.055f, Offset(winL + winW * 0.32f, winT + winH * 0.42f))
                drawCircle(Color.White.copy(alpha = 0.78f), w * 0.042f, Offset(winL + winW * 0.45f, winT + winH * 0.44f))
            }
            // Window mullions
            drawLine(winFrame, Offset(w * 0.50f, winT), Offset(w * 0.50f, winT + winH), 6f)
            drawLine(winFrame, Offset(winL, winT + winH * 0.52f), Offset(winL + winW, winT + winH * 0.52f), 6f)
            // Sunlight shaft across floor
            if (!isNight && themeKey != "gaming" && themeKey != "starry") {
                val beam = Path().apply {
                    moveTo(winL, winT + winH)
                    lineTo(winL + winW, winT + winH)
                    lineTo(winL + winW * 1.38f, h)
                    lineTo(winL - winW * 0.28f, h)
                    close()
                }
                drawPath(beam, Brush.verticalGradient(listOf(Color(0xFFFFFBEB).copy(alpha = 0.24f), Color.Transparent), winT + winH, h))
            }

            // Framed botanical picture on left wall
            drawRoundRect(Color(0xFF8C6239), Offset(w * 0.06f, h * 0.16f), Size(w * 0.17f, h * 0.20f), CornerRadius(6f, 6f))
            drawRect(Color(0xFFFDFBF7), Offset(w * 0.075f, h * 0.18f), Size(w * 0.14f, h * 0.16f))
            drawOval(Color(0xFF65A30D).copy(alpha = 0.75f), Offset(w * 0.11f, h * 0.21f), Size(w * 0.055f, h * 0.09f))
            drawLine(Color(0xFF3F6212), Offset(w * 0.138f, h * 0.22f), Offset(w * 0.138f, h * 0.32f), 2f)

            // Potted plant on right
            val potPath = Path().apply {
                moveTo(w * 0.80f, h * 0.55f); lineTo(w * 0.92f, h * 0.55f)
                lineTo(w * 0.895f, h * 0.675f); lineTo(w * 0.825f, h * 0.675f); close()
            }
            drawPath(potPath, Brush.horizontalGradient(listOf(Color(0xFFCC7351), Color(0xFF9F4A2D)), w * 0.80f, w * 0.92f))
            drawOval(Color(0xFF15803D), Offset(w * 0.78f, h * 0.42f), Size(w * 0.09f, h * 0.14f))
            drawOval(Color(0xFF22C55E), Offset(w * 0.84f, h * 0.38f), Size(w * 0.09f, h * 0.16f))

            // Woven textured oval rug
            drawOval(Color.Black.copy(alpha = 0.12f), Offset(w * 0.13f, h * 0.735f), Size(w * 0.74f, h * 0.18f))
            drawOval(
                brush = Brush.radialGradient(
                    if (isNight) listOf(Color(0xFF4338CA).copy(alpha = 0.55f), Color(0xFF312E81).copy(alpha = 0.55f))
                    else listOf(Color(0xFFFAF6F0), Color(0xFFE5DBD0))
                ),
                topLeft = Offset(w * 0.14f, h * 0.72f),
                size = Size(w * 0.72f, h * 0.18f)
            )
            drawOval(
                color = if (isNight) Color.White.copy(alpha = 0.18f) else Color(0xFFCBBBA8),
                topLeft = Offset(w * 0.18f, h * 0.74f),
                size = Size(w * 0.64f, h * 0.14f),
                style = Stroke(width = 2.2f)
            )
        }

        TomRoom.KITCHEN -> {
            // Subway ceramic tile backsplash with realistic mortar lines
            val tileTop = h * 0.36f
            val tileH = h * 0.28f
            drawRect(Color.White.copy(alpha = if (isNight) 0.06f else 0.46f), Offset(0f, tileTop), Size(w, tileH))
            val mortar = Color.Black.copy(alpha = if (isNight) 0.18f else 0.07f)
            for (r in 0..4) {
                val ry = tileTop + r * (tileH / 4f)
                drawLine(mortar, Offset(0f, ry), Offset(w, ry), 1.5f)
                val shift = if (r % 2 == 0) 0f else w * 0.08f
                for (c in 0..6) {
                    val cx = c * w * 0.16f + shift
                    if (cx < w) drawLine(mortar, Offset(cx, ry), Offset(cx, ry + tileH / 4f), 1.5f)
                }
            }

            // Wooden floating shelf with glass jars
            drawRoundRect(Color(0xFF8C5832), Offset(w * 0.08f, h * 0.26f), Size(w * 0.32f, h * 0.03f), CornerRadius(6f, 6f))
            drawRoundRect(Color(0xFFE0F2FE).copy(alpha = 0.85f), Offset(w * 0.12f, h * 0.16f), Size(w * 0.07f, h * 0.10f), CornerRadius(8f, 8f))
            drawRoundRect(Color(0xFFFEF3C7).copy(alpha = 0.90f), Offset(w * 0.22f, h * 0.18f), Size(w * 0.08f, h * 0.08f), CornerRadius(8f, 8f))
            drawRoundRect(Color(0xFF92400E), Offset(w * 0.125f, h * 0.145f), Size(w * 0.06f, h * 0.02f), CornerRadius(3f, 3f))

            // Brass pendant lamp casting volumetric warm cone
            drawLine(Color(0xFF475569), Offset(w * 0.50f, 0f), Offset(w * 0.50f, h * 0.11f), 4f)
            val cone = Path().apply {
                moveTo(w * 0.41f, h * 0.16f); lineTo(w * 0.59f, h * 0.16f)
                lineTo(w * 0.88f, h * 0.78f); lineTo(w * 0.12f, h * 0.78f); close()
            }
            drawPath(cone, Brush.verticalGradient(listOf(Color(0xFFFEF08A).copy(alpha = 0.26f), Color.Transparent), h * 0.16f, h * 0.78f))
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFF59E0B), Color(0xFFB45309))), Offset(w * 0.40f, h * 0.10f), Size(w * 0.20f, h * 0.065f), CornerRadius(24f, 24f))

            // Solid oak dining table foreground with bevel highlight
            drawRoundRect(Color.Black.copy(alpha = 0.20f), Offset(w * 0.06f, h * 0.79f), Size(w * 0.88f, h * 0.20f), CornerRadius(20f, 20f))
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFD39463), Color(0xFF9E6236), Color(0xFF7C4A26))),
                topLeft = Offset(w * 0.06f, h * 0.76f),
                size = Size(w * 0.88f, h * 0.21f),
                cornerRadius = CornerRadius(20f, 20f)
            )
            drawLine(Color.White.copy(alpha = 0.28f), Offset(w * 0.10f, h * 0.775f), Offset(w * 0.90f, h * 0.775f), 2.5f, StrokeCap.Round)
            // Ceramic plate with rim shadow
            drawOval(Color.Black.copy(alpha = 0.16f), Offset(w * 0.33f, h * 0.825f), Size(w * 0.34f, h * 0.095f))
            drawOval(Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E8F0))), Offset(w * 0.33f, h * 0.81f), Size(w * 0.34f, h * 0.095f))
            drawOval(Color(0xFFCBD5E1), Offset(w * 0.38f, h * 0.825f), Size(w * 0.24f, h * 0.06f), style = Stroke(1.8f))
        }

        TomRoom.BATHROOM -> {
            // Glossy ceramic wall tiles with diagonal sheen
            val tileLine = Color(0xFF0284C7).copy(alpha = if (isNight) 0.14f else 0.15f)
            for (i in 1..6) drawLine(tileLine, Offset(w * i / 7f, 0f), Offset(w * i / 7f, h * 0.68f), 1.6f)
            for (j in 1..5) drawLine(tileLine, Offset(0f, h * j * 0.135f), Offset(w, h * j * 0.135f), 1.6f)
            // Oval framed vanity mirror with glossy reflection
            drawOval(Color(0xFF94A3B8), Offset(w * 0.345f, h * 0.09f), Size(w * 0.31f, h * 0.32f))
            drawOval(Brush.linearGradient(listOf(Color(0xFFE0F2FE), Color(0xFFBAE6FD), Color(0xFFF0F9FF))), Offset(w * 0.36f, h * 0.105f), Size(w * 0.28f, h * 0.29f))
            drawLine(Color.White.copy(alpha = 0.75f), Offset(w * 0.42f, h * 0.34f), Offset(w * 0.56f, h * 0.16f), 12f, StrokeCap.Round)

            // Chrome faucet & porcelain bathtub
            drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF94A3B8), Color.White, Color(0xFF64748B))), Offset(w * 0.81f, h * 0.56f), Size(w * 0.04f, h * 0.16f), CornerRadius(6f, 6f))
            drawRoundRect(Brush.verticalGradient(listOf(Color.White, Color(0xFF94A3B8))), Offset(w * 0.72f, h * 0.56f), Size(w * 0.13f, h * 0.032f), CornerRadius(8f, 8f))

            drawRoundRect(Color.Black.copy(alpha = 0.14f), Offset(w * 0.08f, h * 0.74f), Size(w * 0.84f, h * 0.22f), CornerRadius(38f, 38f))
            drawRoundRect(Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E8F0), Color(0xFFCBD5E1))), Offset(w * 0.08f, h * 0.71f), Size(w * 0.84f, h * 0.23f), CornerRadius(38f, 38f))
            drawRoundRect(Brush.horizontalGradient(listOf(Color(0xFF7DD3FC), Color(0xFF38BDF8), Color(0xFFBAE6FD))), Offset(w * 0.12f, h * 0.73f), Size(w * 0.76f, h * 0.055f), CornerRadius(20f, 20f))
        }

        TomRoom.BEDROOM -> {
            // Plush tufted headboard
            drawRoundRect(
                brush = Brush.verticalGradient(
                    if (isNight) listOf(Color(0xFF28314E), Color(0xFF1A2036))
                    else listOf(Color(0xFF8B7AA8), Color(0xFF6D5D8A))
                ),
                topLeft = Offset(w * 0.14f, h * 0.42f),
                size = Size(w * 0.72f, h * 0.28f),
                cornerRadius = CornerRadius(32f, 32f)
            )
            // Tuft buttons
            val btnCol = Color.Black.copy(alpha = 0.24f)
            listOf(0.28f, 0.43f, 0.57f, 0.72f).forEach { bx ->
                drawCircle(btnCol, 4.5f, Offset(w * bx, h * 0.52f))
                drawCircle(btnCol, 4.5f, Offset(w * bx, h * 0.61f))
            }
            // Layered pillows
            drawRoundRect(Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E8F0))), Offset(w * 0.18f, h * 0.59f), Size(w * 0.28f, h * 0.12f), CornerRadius(22f, 22f))
            drawRoundRect(Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E8F0))), Offset(w * 0.54f, h * 0.59f), Size(w * 0.28f, h * 0.12f), CornerRadius(22f, 22f))
            // Quilt blanket with fold shadow
            drawRoundRect(
                brush = Brush.verticalGradient(
                    if (isNight) listOf(Color(0xFF3730A3), Color(0xFF1E1B4B))
                    else listOf(Color(0xFFF3E8FF), Color(0xFFD8B4FE))
                ),
                topLeft = Offset(w * 0.10f, h * 0.68f),
                size = Size(w * 0.80f, h * 0.28f),
                cornerRadius = CornerRadius(26f, 26f)
            )
            drawLine(Color.White.copy(alpha = 0.35f), Offset(w * 0.14f, h * 0.70f), Offset(w * 0.86f, h * 0.70f), 3f, StrokeCap.Round)

            // Bedside lamp with warm radial ambient light
            drawLine(Color(0xFF64748B), Offset(w * 0.12f, h * 0.56f), Offset(w * 0.12f, h * 0.69f), 5f)
            if (!isNight) {
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFEF08A).copy(alpha = 0.55f), Color.Transparent), Offset(w * 0.12f, h * 0.52f), w * 0.22f), w * 0.22f, Offset(w * 0.12f, h * 0.52f))
                drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFF59E0B))), Offset(w * 0.06f, h * 0.48f), Size(w * 0.12f, h * 0.08f), CornerRadius(12f, 12f))
            } else {
                drawRoundRect(Color(0xFF334155), Offset(w * 0.06f, h * 0.48f), Size(w * 0.12f, h * 0.08f), CornerRadius(12f, 12f))
                // Twinkling night stars
                listOf(Offset(0.28f, 0.14f), Offset(0.48f, 0.10f), Offset(0.72f, 0.18f), Offset(0.84f, 0.28f)).forEachIndexed { idx, p ->
                    val tw = 0.4f + 0.6f * sin(phase * 6.283f + idx * 1.4f)
                    drawCircle(Color(0xFFFEF9C3).copy(alpha = tw), 2.5f + 2f * tw, Offset(w * p.x, h * p.y))
                }
            }
        }
    }

    // Floating soap bubbles (Bath mode)
    if (showBubbles) {
        listOf(
            Offset(0.22f, 0.34f) to 15f, Offset(0.36f, 0.22f) to 11f,
            Offset(0.68f, 0.30f) to 18f, Offset(0.78f, 0.48f) to 13f,
            Offset(0.28f, 0.54f) to 19f, Offset(0.58f, 0.18f) to 9f,
        ).forEachIndexed { idx, (pos, rad) ->
            val dy = sin(phase * 6.283f + idx * 0.9f) * 14f
            val dx = cos(phase * 6.283f + idx * 1.1f) * 6f
            val c = Offset(w * pos.x + dx, h * pos.y + dy)
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.18f), Color(0xFFBAE6FD).copy(alpha = 0.42f)), c, rad), rad, c)
            drawCircle(Color.White.copy(alpha = 0.85f), rad, c, style = Stroke(1.8f))
            drawCircle(Color.White, rad * 0.28f, Offset(c.x - rad * 0.32f, c.y - rad * 0.32f))
        }
    }
}

fun DrawScope.drawTalkingTom(
    fur: TomFur,
    eye: TomEye,
    accessoryKey: String,
    outfitKey: String,
    age: Int,
    mood: TomMood,
    phase: Float,
    bobOffset: Float = 0f,
    scaleMultiplier: Float = 1f,
    lookX: Float = 0f,
    lookY: Float = 0f,
    headTiltDeg: Float = 0f,
    squashX: Float = 1f,
    squashY: Float = 1f,
) {
    val ageScale = tomScaleForAge(age) * scaleMultiplier
    val isBaby = age == 0
    val r = size.minDimension * 0.245f * ageScale
    val cx = center.x
    val baseY = size.height * 0.85f
    val c = Offset(cx, baseY - r * 1.26f + bobOffset)
    val strokeW = (r * 0.048f).coerceAtLeast(1.6f)
    val ink = Color(0xFF1F2937)

    // Soft layered floor contact shadow (ambient occlusion)
    drawOval(Color.Black.copy(alpha = 0.10f), Offset(cx - r * 1.12f, baseY - r * 0.14f), Size(r * 2.24f, r * 0.36f))
    drawOval(Color.Black.copy(alpha = 0.22f), Offset(cx - r * 0.78f, baseY - r * 0.08f), Size(r * 1.56f, r * 0.22f))

    // Legend golden halo (age >= 7)
    if (age >= 7) {
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFDE047).copy(alpha = 0.34f), Color.Transparent), c, r * 2.1f),
            radius = r * 2.1f,
            center = c
        )
    }

    // Articulated organic head tilt & squash-stretch breathing
    val breathX = 1f + sin(phase * 6.283f) * 0.014f
    val breathY = 1f - sin(phase * 6.283f) * 0.016f
    val sx = squashX * breathX
    val sy = squashY * breathY

    translate(c.x, c.y) {
        // 1. Thick curved tail with shaded underside & tip stripe
        val tailSwing = sin(phase * 6.283f) * 0.14f
        rotate(tailSwing * 57f, pivot = Offset(r * 0.45f, r * 0.72f)) {
            val tail = Path().apply {
                moveTo(r * 0.38f, r * 0.72f)
                cubicTo(r * 1.28f, r * 0.72f, r * 1.24f, r * 0.06f, r * 0.88f, r * 0.02f)
            }
            drawPath(tail, fur.shade, style = Stroke(width = r * 0.24f, cap = StrokeCap.Round))
            drawPath(tail, fur.primary, style = Stroke(width = r * 0.16f, cap = StrokeCap.Round))
            drawPath(tail, fur.light.copy(alpha = 0.45f), style = Stroke(width = r * 0.06f, cap = StrokeCap.Round))
        }

        // 2. Torso with 3D directional lighting & paw pads (squashes/stretches naturally!)
        val bodyH = (if (isBaby) r * 0.88f else r * (1.03f + age.coerceAtMost(7) * 0.024f)) * sy
        val bodyW = (if (isBaby) r * 1.06f else r * 1.20f) * sx
        val bodyTop = r * 0.25f

        // Feet with pink paw beans shadow
        listOf(-r * 0.32f, r * 0.32f).forEach { fx ->
            drawOval(Brush.verticalGradient(listOf(fur.primary, fur.shade)), Offset(fx - r * 0.25f, bodyTop + bodyH - r * 0.24f), Size(r * 0.50f, r * 0.30f))
            drawOval(fur.belly, Offset(fx - r * 0.14f, bodyTop + bodyH - r * 0.14f), Size(r * 0.28f, r * 0.14f))
            drawCircle(fur.innerEar.copy(alpha = 0.55f), r * 0.045f, Offset(fx - r * 0.07f, bodyTop + bodyH - r * 0.08f))
            drawCircle(fur.innerEar.copy(alpha = 0.55f), r * 0.045f, Offset(fx, bodyTop + bodyH - r * 0.10f))
            drawCircle(fur.innerEar.copy(alpha = 0.55f), r * 0.045f, Offset(fx + r * 0.07f, bodyTop + bodyH - r * 0.08f))
        }

        drawOval(
            brush = Brush.radialGradient(listOf(fur.light, fur.primary, fur.shade), Offset(-r * 0.22f, bodyTop + r * 0.12f), r * 1.45f),
            topLeft = Offset(-bodyW * 0.5f, bodyTop),
            size = Size(bodyW, bodyH)
        )
        // Soft fluffy belly patch
        drawOval(
            brush = Brush.verticalGradient(listOf(fur.belly, fur.belly.copy(alpha = 0.85f))),
            topLeft = Offset(-bodyW * 0.33f, bodyTop + bodyH * 0.13f),
            size = Size(bodyW * 0.66f, bodyH * 0.68f)
        )

        // Arms with soft rounded paw shading
        val armWave = if (mood == TomMood.HAPPY || mood == TomMood.LAUGH) sin(phase * 12.56f) * 14f else 0f
        rotate(-15f + armWave, pivot = Offset(-bodyW * 0.42f, bodyTop + r * 0.20f)) {
            drawOval(Brush.horizontalGradient(listOf(fur.light, fur.shade)), Offset(-bodyW * 0.68f, bodyTop + r * 0.10f), Size(r * 0.34f, r * 0.64f))
        }
        rotate(15f - armWave, pivot = Offset(bodyW * 0.42f, bodyTop + r * 0.20f)) {
            drawOval(Brush.horizontalGradient(listOf(fur.primary, fur.shade)), Offset(bodyW * 0.34f, bodyTop + r * 0.10f), Size(r * 0.34f, r * 0.64f))
        }

        // 3. Outfit layer
        drawTomOutfit(outfitKey, bodyW, bodyH, bodyTop, r, strokeW)

        // Subtle chin ambient occlusion shadow on torso
        drawOval(Color.Black.copy(alpha = 0.14f), Offset(-r * 0.48f, r * 0.24f), Size(r * 0.96f, r * 0.26f))

        // 4–7. Articulated Head group (tilts independently when patted, curious, or playful!)
        val idleTilt = sin(phase * 3.14159f) * 1.8f
        rotate(headTiltDeg + idleTilt, pivot = Offset(0f, r * 0.16f)) {
        // 4. Sculpted ears with inner depth & rim light
        val earTwitch = sin(phase * 6.283f * 1.5f) * 0.045f
        val earHeight = if (isBaby) -r * 1.24f else -r * 1.50f
        rotate(earTwitch * 48f, pivot = Offset(-r * 0.50f, -r * 0.60f)) {
            drawDetailedCatEar(-r * 0.80f, -r * 0.46f, -r * 0.82f, earHeight, -r * 0.12f, -r * 0.82f, fur)
        }
        rotate(-earTwitch * 38f, pivot = Offset(r * 0.50f, -r * 0.60f)) {
            drawDetailedCatEar(r * 0.80f, -r * 0.46f, r * 0.82f, earHeight, r * 0.12f, -r * 0.82f, fur)
        }

        // 5. Realistic 3D-shaded Talking Tom head + cheek fur tufts
        val headW = if (isBaby) r * 1.90f else r * 1.74f
        val headH = if (isBaby) r * 1.56f else r * 1.46f
        val headTop = -r * 0.96f

        // Cheek tufts (handcrafted organic fur silhouette!)
        drawOval(fur.primary, Offset(-headW * 0.56f, -r * 0.18f), Size(r * 0.34f, r * 0.32f))
        drawOval(fur.shade, Offset(headW * 0.56f - r * 0.34f, -r * 0.18f), Size(r * 0.34f, r * 0.32f))

        drawOval(
            brush = Brush.radialGradient(listOf(fur.light, fur.primary, fur.shade), Offset(-r * 0.28f, -r * 0.58f), r * 1.5f),
            topLeft = Offset(-headW * 0.5f, headTop),
            size = Size(headW, headH)
        )

        // Subtle rim light crescent on upper-left brow
        drawArc(
            color = Color.White.copy(alpha = 0.24f),
            startAngle = 195f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = Offset(-headW * 0.46f, headTop + r * 0.04f),
            size = Size(headW * 0.92f, headH * 0.88f),
            style = Stroke(width = strokeW * 1.1f, cap = StrokeCap.Round)
        )

        // Layered tabby forehead markings
        drawLine(fur.stripe, Offset(-r * 0.22f, -r * 0.84f), Offset(-r * 0.14f, -r * 0.62f), strokeW * 1.4f, StrokeCap.Round)
        drawLine(fur.stripe, Offset(0f, -r * 0.89f), Offset(0f, -r * 0.58f), strokeW * 1.7f, StrokeCap.Round)
        drawLine(fur.stripe, Offset(r * 0.22f, -r * 0.84f), Offset(r * 0.14f, -r * 0.62f), strokeW * 1.4f, StrokeCap.Round)

        // Soft shaded muzzle pads (left & right puffy cheeks)
        drawOval(Brush.verticalGradient(listOf(fur.belly, Color(0xFFDDE1E7))), Offset(-r * 0.58f, -r * 0.10f), Size(r * 1.16f, r * 0.58f))
        drawOval(fur.belly, Offset(-r * 0.48f, -r * 0.05f), Size(r * 0.48f, r * 0.36f))
        drawOval(fur.belly, Offset(0f, -r * 0.05f), Size(r * 0.48f, r * 0.36f))

        // 6. Glass-marble realistic cat eyes!
        val blinking = phase > 0.93f && mood != TomMood.SLEEPING && mood != TomMood.LAUGH
        val eyeY = -r * 0.30f
        val eyeOffX = r * 0.34f
        if (mood == TomMood.SLEEPING || blinking) {
            drawLine(ink, Offset(-eyeOffX - r * 0.16f, eyeY), Offset(-eyeOffX + r * 0.16f, eyeY), strokeW * 1.4f, StrokeCap.Round)
            drawLine(ink, Offset(eyeOffX - r * 0.16f, eyeY), Offset(eyeOffX + r * 0.16f, eyeY), strokeW * 1.4f, StrokeCap.Round)
        } else if (mood == TomMood.LAUGH || mood == TomMood.HAPPY) {
            val lEye = Path().apply {
                moveTo(-eyeOffX - r * 0.16f, eyeY + r * 0.05f)
                quadraticTo(-eyeOffX, eyeY - r * 0.18f, -eyeOffX + r * 0.16f, eyeY + r * 0.05f)
            }
            val rEye = Path().apply {
                moveTo(eyeOffX - r * 0.16f, eyeY + r * 0.05f)
                quadraticTo(eyeOffX, eyeY - r * 0.18f, eyeOffX + r * 0.16f, eyeY + r * 0.05f)
            }
            drawPath(lEye, ink, style = Stroke(strokeW * 1.6f, cap = StrokeCap.Round))
            drawPath(rEye, ink, style = Stroke(strokeW * 1.6f, cap = StrokeCap.Round))
        } else {
            val eyeR = if (isBaby) r * 0.255f else r * 0.225f
            listOf(-eyeOffX, eyeOffX).forEach { ex ->
                // Sclera with top eyelid ambient shadow
                drawOval(Brush.verticalGradient(listOf(Color(0xFFD1D5DB), Color.White, Color.White)), Offset(ex - eyeR * 0.90f, eyeY - eyeR), Size(eyeR * 1.80f, eyeR * 2.02f))
                drawOval(ink.copy(alpha = 0.26f), Offset(ex - eyeR * 0.90f, eyeY - eyeR), Size(eyeR * 1.80f, eyeR * 2.02f), style = Stroke(strokeW * 0.65f))
                // Multi-stop glass iris with dark limbal ring + real finger eye-tracking!
                val lx = lookX.coerceIn(-1f, 1f) * eyeR * 0.24f
                val ly = lookY.coerceIn(-1f, 1f) * eyeR * 0.20f
                val irisC = Offset(ex + lx, eyeY + eyeR * 0.04f + ly)
                drawCircle(
                    brush = Brush.radialGradient(listOf(eye.irisLight, eye.irisDark), Offset(irisC.x + eyeR * 0.08f, irisC.y + eyeR * 0.14f), eyeR * 0.72f),
                    radius = eyeR * 0.68f,
                    center = irisC
                )
                // Fine iris fiber rings for lifelike depth
                drawCircle(eye.irisLight.copy(alpha = 0.28f), eyeR * 0.52f, irisC, style = Stroke(strokeW * 0.55f))
                drawCircle(ink.copy(alpha = 0.48f), eyeR * 0.68f, irisC, style = Stroke(strokeW * 0.55f))
                // Crisp vertical cat pupil tracking user touch
                drawOval(Color(0xFF0B0F19), Offset(irisC.x - eyeR * 0.22f, irisC.y - eyeR * 0.36f), Size(eyeR * 0.44f, eyeR * 0.74f))
                // Primary window specular highlight + secondary bounce glint
                drawOval(Color.White.copy(alpha = 0.96f), Offset(ex - eyeR * 0.34f, eyeY - eyeR * 0.42f), Size(eyeR * 0.30f, eyeR * 0.22f))
                drawCircle(Color.White.copy(alpha = 0.78f), eyeR * 0.09f, Offset(ex + eyeR * 0.18f, eyeY + eyeR * 0.24f))
            }
        }

        if (mood == TomMood.HUNGRY || mood == TomMood.DIRTY) {
            drawLine(ink, Offset(-r * 0.50f, -r * 0.54f), Offset(-r * 0.20f, -r * 0.62f), strokeW * 1.2f, StrokeCap.Round)
            drawLine(ink, Offset(r * 0.50f, -r * 0.54f), Offset(r * 0.20f, -r * 0.62f), strokeW * 1.2f, StrokeCap.Round)
        }

        // Tactile wet-look pink nose with specular highlight
        val nose = Path().apply {
            moveTo(-r * 0.13f, -r * 0.03f)
            quadraticTo(0f, -r * 0.08f, r * 0.13f, -r * 0.03f)
            quadraticTo(0f, r * 0.14f, -r * 0.13f, -r * 0.03f)
            close()
        }
        drawPath(nose, Brush.verticalGradient(listOf(Color(0xFFF9A8D4), Color(0xFFEC4899), Color(0xFFBE185D))))
        drawOval(Color.White.copy(alpha = 0.75f), Offset(-r * 0.07f, -r * 0.03f), Size(r * 0.09f, r * 0.045f))

        // Mouth expression
        val mouthPath = Path().apply {
            when (mood) {
                TomMood.EATING, TomMood.LAUGH -> addOval(Rect(-r * 0.14f, r * 0.13f, r * 0.14f, r * 0.36f))
                TomMood.HUNGRY, TomMood.DIRTY -> {
                    moveTo(-r * 0.16f, r * 0.30f)
                    quadraticTo(0f, r * 0.17f, r * 0.16f, r * 0.30f)
                }
                TomMood.SLEEPING -> {
                    moveTo(-r * 0.08f, r * 0.22f)
                    quadraticTo(0f, r * 0.26f, r * 0.08f, r * 0.22f)
                }
                else -> {
                    moveTo(-r * 0.22f, r * 0.17f)
                    quadraticTo(-r * 0.09f, r * 0.33f, 0f, r * 0.17f)
                    quadraticTo(r * 0.09f, r * 0.33f, r * 0.22f, r * 0.17f)
                }
            }
        }
        if (mood == TomMood.EATING || mood == TomMood.LAUGH) {
            drawPath(mouthPath, Color(0xFF9D174D))
            drawOval(Color(0xFFFB7185), Offset(-r * 0.08f, r * 0.25f), Size(r * 0.16f, r * 0.10f))
        } else {
            drawPath(mouthPath, ink, style = Stroke(strokeW, cap = StrokeCap.Round))
        }

        // Tapered curved natural whiskers
        val wLen = if (isBaby) r * 0.34f else r * 0.48f
        listOf(-1f, 1f).forEach { dir ->
            val sx = dir * r * 0.50f
            drawPath(Path().apply { moveTo(sx, r * 0.04f); quadraticTo(sx + dir * wLen * 0.5f, -r * 0.02f, sx + dir * wLen, r * 0.02f) }, ink.copy(alpha = 0.42f), style = Stroke(strokeW * 0.6f, cap = StrokeCap.Round))
            drawPath(Path().apply { moveTo(sx, r * 0.14f); quadraticTo(sx + dir * wLen * 0.55f, r * 0.13f, sx + dir * wLen * 1.04f, r * 0.20f) }, ink.copy(alpha = 0.42f), style = Stroke(strokeW * 0.6f, cap = StrokeCap.Round))
            drawPath(Path().apply { moveTo(sx, r * 0.22f); quadraticTo(sx + dir * wLen * 0.45f, r * 0.26f, sx + dir * wLen * 0.90f, r * 0.34f) }, ink.copy(alpha = 0.34f), style = Stroke(strokeW * 0.5f, cap = StrokeCap.Round))
        }

        // 7. Accessory layer
        drawTomAccessory(accessoryKey, r, strokeW)
        } // end articulated head group
    }
}

private fun DrawScope.drawDetailedCatEar(
    x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float,
    fur: TomFur
) {
    val outer = Path().apply { moveTo(x1, y1); lineTo(x2, y2); lineTo(x3, y3); close() }
    drawPath(outer, Brush.verticalGradient(listOf(fur.light, fur.primary, fur.shade), y2, y1))
    val cx = (x1 + x2 + x3) / 3f
    val cy = (y1 + y2 + y3) / 3f
    val inner = Path().apply {
        moveTo(cx + (x1 - cx) * 0.52f, cy + (y1 - cy) * 0.52f)
        lineTo(cx + (x2 - cx) * 0.52f, cy + (y2 - cy) * 0.52f)
        lineTo(cx + (x3 - cx) * 0.52f, cy + (y3 - cy) * 0.52f)
        close()
    }
    drawPath(inner, Brush.verticalGradient(listOf(fur.innerEar, fur.innerEar.copy(alpha = 0.65f)), y2, y1))
}

private fun DrawScope.drawTomOutfit(
    outfitKey: String,
    bodyW: Float,
    bodyH: Float,
    bodyTop: Float,
    r: Float,
    strokeW: Float,
) {
    when (outfitKey) {
        "striped_sweater" -> {
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1D4ED8))), Offset(-bodyW * 0.48f, bodyTop + r * 0.04f), Size(bodyW * 0.96f, bodyH * 0.66f), CornerRadius(r * 0.24f, r * 0.24f))
            drawRect(Color.White.copy(alpha = 0.90f), Offset(-bodyW * 0.47f, bodyTop + r * 0.22f), Size(bodyW * 0.94f, r * 0.11f))
            drawRect(Color.White.copy(alpha = 0.90f), Offset(-bodyW * 0.46f, bodyTop + r * 0.44f), Size(bodyW * 0.92f, r * 0.11f))
        }
        "pink_hoodie" -> {
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFFF472B6), Color(0xFFDB2777))), Offset(-bodyW * 0.50f, bodyTop + r * 0.02f), Size(bodyW, bodyH * 0.72f), CornerRadius(r * 0.26f, r * 0.26f))
            drawLine(Color.White, Offset(-r * 0.12f, bodyTop + r * 0.08f), Offset(-r * 0.12f, bodyTop + r * 0.36f), strokeW * 0.9f, StrokeCap.Round)
            drawLine(Color.White, Offset(r * 0.12f, bodyTop + r * 0.08f), Offset(r * 0.12f, bodyTop + r * 0.36f), strokeW * 0.9f, StrokeCap.Round)
        }
        "star_pajama" -> {
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF3730A3), Color(0xFF1E1B4B))), Offset(-bodyW * 0.48f, bodyTop + r * 0.04f), Size(bodyW * 0.96f, bodyH * 0.76f), CornerRadius(r * 0.24f, r * 0.24f))
            drawCircle(Color(0xFFFDE047), r * 0.07f, Offset(-r * 0.18f, bodyTop + r * 0.28f))
            drawCircle(Color(0xFFFDE047), r * 0.05f, Offset(r * 0.20f, bodyTop + r * 0.48f))
            drawCircle(Color(0xFFFDE047), r * 0.06f, Offset(-r * 0.05f, bodyTop + r * 0.56f))
        }
        "doctor_coat" -> {
            drawRoundRect(Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E8F0))), Offset(-bodyW * 0.49f, bodyTop + r * 0.02f), Size(bodyW * 0.98f, bodyH * 0.80f), CornerRadius(r * 0.22f, r * 0.22f))
            drawLine(Color(0xFFCBD5E1), Offset(0f, bodyTop + r * 0.06f), Offset(0f, bodyTop + bodyH * 0.80f), strokeW)
            drawCircle(Color(0xFF0EA5E9), r * 0.09f, Offset(r * 0.22f, bodyTop + r * 0.26f))
        }
        "royal_suit" -> {
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF0F172A))), Offset(-bodyW * 0.50f, bodyTop + r * 0.02f), Size(bodyW, bodyH * 0.78f), CornerRadius(r * 0.22f, r * 0.22f))
            val shirt = Path().apply {
                moveTo(-r * 0.16f, bodyTop + r * 0.02f); lineTo(r * 0.16f, bodyTop + r * 0.02f); lineTo(0f, bodyTop + r * 0.44f); close()
            }
            drawPath(shirt, Color.White)
            drawCircle(Color(0xFFEF4444), r * 0.07f, Offset(0f, bodyTop + r * 0.14f))
        }
        "superhero" -> {
            val cape = Path().apply {
                moveTo(-bodyW * 0.46f, bodyTop + r * 0.04f); lineTo(-bodyW * 0.74f, bodyTop + bodyH * 0.92f)
                lineTo(bodyW * 0.74f, bodyTop + bodyH * 0.92f); lineTo(bodyW * 0.46f, bodyTop + r * 0.04f); close()
            }
            drawPath(cape, Brush.verticalGradient(listOf(Color(0xFFEF4444), Color(0xFF991B1B))))
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF3B82F6), Color(0xFF1E3A8A))), Offset(-bodyW * 0.48f, bodyTop + r * 0.04f), Size(bodyW * 0.96f, bodyH * 0.72f), CornerRadius(r * 0.24f, r * 0.24f))
            drawCircle(Color(0xFFFACC15), r * 0.16f, Offset(0f, bodyTop + r * 0.34f))
        }
    }
}

private fun DrawScope.drawTomAccessory(accessoryKey: String, r: Float, strokeW: Float) {
    when (accessoryKey) {
        "ribbon" -> {
            val ry = -r * 0.92f
            drawOval(Brush.verticalGradient(listOf(Color(0xFFF87171), Color(0xFFDC2626))), Offset(-r * 0.42f, ry - r * 0.15f), Size(r * 0.38f, r * 0.30f))
            drawOval(Brush.verticalGradient(listOf(Color(0xFFF87171), Color(0xFFDC2626))), Offset(r * 0.04f, ry - r * 0.15f), Size(r * 0.38f, r * 0.30f))
            drawCircle(Color(0xFFFCA5A5), r * 0.12f, Offset(0f, ry))
        }
        "flower" -> {
            val fx = -r * 0.56f
            val fy = -r * 0.76f
            for (i in 0 until 5) {
                val a = Math.toRadians(i * 72.0)
                drawCircle(Color(0xFFF9A8D4), r * 0.15f, Offset(fx + (cos(a) * r * 0.17f).toFloat(), fy + (sin(a) * r * 0.17f).toFloat()))
            }
            drawCircle(Color(0xFFFACC15), r * 0.10f, Offset(fx, fy))
        }
        "birthday_hat" -> {
            val hat = Path().apply {
                moveTo(-r * 0.36f, -r * 0.86f); lineTo(0f, -r * 1.68f); lineTo(r * 0.36f, -r * 0.86f); close()
            }
            drawPath(hat, Brush.verticalGradient(listOf(Color(0xFFF472B6), Color(0xFFDB2777))))
            drawCircle(Color(0xFFFDE047), r * 0.12f, Offset(0f, -r * 1.72f))
            drawLine(Color(0xFF38BDF8), Offset(-r * 0.22f, -r * 1.12f), Offset(r * 0.22f, -r * 1.12f), strokeW * 1.2f)
        }
        "sunglasses" -> {
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF020617))), Offset(-r * 0.62f, -r * 0.44f), Size(r * 0.52f, r * 0.30f), CornerRadius(r * 0.08f, r * 0.08f))
            drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF334155), Color(0xFF020617))), Offset(r * 0.10f, -r * 0.44f), Size(r * 0.52f, r * 0.30f), CornerRadius(r * 0.08f, r * 0.08f))
            drawLine(Color(0xFF0F172A), Offset(-r * 0.10f, -r * 0.32f), Offset(r * 0.10f, -r * 0.32f), strokeW * 1.2f)
            drawLine(Color.White.copy(alpha = 0.60f), Offset(-r * 0.52f, -r * 0.36f), Offset(-r * 0.34f, -r * 0.22f), strokeW * 0.9f, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.45f), Offset(r * 0.20f, -r * 0.36f), Offset(r * 0.38f, -r * 0.22f), strokeW * 0.9f, StrokeCap.Round)
        }
        "chef_hat" -> {
            drawCircle(Color.White, r * 0.30f, Offset(-r * 0.26f, -r * 1.22f))
            drawCircle(Color.White, r * 0.34f, Offset(0f, -r * 1.32f))
            drawCircle(Color.White, r * 0.30f, Offset(r * 0.26f, -r * 1.22f))
            drawRoundRect(Brush.verticalGradient(listOf(Color.White, Color(0xFFE2E8F0))), Offset(-r * 0.44f, -r * 1.08f), Size(r * 0.88f, r * 0.26f), CornerRadius(r * 0.08f, r * 0.08f))
        }
        "gaming_headset" -> {
            drawArc(Color(0xFF06B6D4), 180f, 180f, false, Offset(-r * 0.90f, -r * 1.06f), Size(r * 1.80f, r * 1.30f), style = Stroke(r * 0.12f, cap = StrokeCap.Round))
            drawRoundRect(Color(0xFF0F172A), Offset(-r * 1.04f, -r * 0.50f), Size(r * 0.26f, r * 0.46f), CornerRadius(r * 0.10f, r * 0.10f))
            drawRoundRect(Color(0xFF0F172A), Offset(r * 0.78f, -r * 0.50f), Size(r * 0.26f, r * 0.46f), CornerRadius(r * 0.10f, r * 0.10f))
            drawCircle(Color(0xFFEC4899), r * 0.07f, Offset(-r * 0.91f, -r * 0.28f))
            drawCircle(Color(0xFFEC4899), r * 0.07f, Offset(r * 0.91f, -r * 0.28f))
        }
        "wizard_hat" -> {
            drawOval(Color(0xFF4C1D95), Offset(-r * 0.82f, -r * 0.96f), Size(r * 1.64f, r * 0.28f))
            val hat = Path().apply {
                moveTo(-r * 0.50f, -r * 0.84f); lineTo(r * 0.08f, -r * 1.78f); lineTo(r * 0.50f, -r * 0.84f); close()
            }
            drawPath(hat, Brush.verticalGradient(listOf(Color(0xFF8B5CF6), Color(0xFF4C1D95))))
            drawCircle(Color(0xFFFDE047), r * 0.10f, Offset(0f, -r * 1.24f))
        }
        "astronaut" -> {
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.06f), Color(0xFF7DD3FC).copy(alpha = 0.26f))), r * 1.08f, Offset(0f, -r * 0.24f))
            drawCircle(Color.White.copy(alpha = 0.85f), r * 1.08f, Offset(0f, -r * 0.24f), style = Stroke(strokeW * 1.5f))
        }
        "crown" -> {
            val crown = Path().apply {
                moveTo(-r * 0.44f, -r * 0.84f); lineTo(-r * 0.50f, -r * 1.38f)
                lineTo(-r * 0.20f, -r * 1.08f); lineTo(0f, -r * 1.50f)
                lineTo(r * 0.20f, -r * 1.08f); lineTo(r * 0.50f, -r * 1.38f)
                lineTo(r * 0.44f, -r * 0.84f); close()
            }
            drawPath(crown, Brush.verticalGradient(listOf(Color(0xFFFEF08A), Color(0xFFEAB308), Color(0xFFB45309))))
            drawPath(crown, Color(0xFF92400E), style = Stroke(strokeW * 0.7f))
            drawCircle(Color(0xFFF43F5E), r * 0.08f, Offset(0f, -r * 1.02f))
        }
    }
}
