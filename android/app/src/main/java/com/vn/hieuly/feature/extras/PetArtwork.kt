package com.vn.hieuly.feature.extras

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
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
}

enum class TomFur(
    val key: String,
    val labelVi: String,
    val price: Int,
    val primary: Color,
    val shade: Color,
    val belly: Color,
    val stripe: Color,
    val innerEar: Color,
) {
    TOM_GREY("tom_grey", "Tom Xám", 0, Color(0xFF8C96A5), Color(0xFF646E7E), Color(0xFFF3F4F6), Color(0xFF525C6A), Color(0xFFF4A9B8)),
    SNOW_WHITE("snow_white", "Trắng Tuyết", 40, Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFFFFFFFF), Color(0xFFE2E8F0), Color(0xFFFBCFE8)),
    GINGER("ginger", "Cam Gừng", 60, Color(0xFFF59E42), Color(0xFFD9772B), Color(0xFFFFF7ED), Color(0xFFB45309), Color(0xFFFDA4AF)),
    SIAMESE("siamese", "Mèo Xiêm", 80, Color(0xFFEEDCC8), Color(0xFF8B6952), Color(0xFFFFFAF0), Color(0xFF6B4F3B), Color(0xFFE6A5AE)),
    MIDNIGHT("midnight", "Đen Huyền", 110, Color(0xFF334155), Color(0xFF1E293B), Color(0xFF94A3B8), Color(0xFF0F172A), Color(0xFFF472B6)),
    PASTEL_PINK("pastel_pink", "Hồng Mây", 130, Color(0xFFF9A8D4), Color(0xFFEC4899), Color(0xFFFFF1F2), Color(0xFFDB2777), Color(0xFFFECDD3)),
    GOLDEN("golden", "Hoàng Kim", 200, Color(0xFFFCD34D), Color(0xFFD97706), Color(0xFFFFFBEB), Color(0xFFB45309), Color(0xFFFDE68A)),
    GALAXY("galaxy", "Tinh Tú", 260, Color(0xFF7C3AED), Color(0xFF4C1D95), Color(0xFFE0E7FF), Color(0xFF312E81), Color(0xFFF472B6));

    companion object {
        fun fromKey(key: String) = entries.firstOrNull { it.key == key } ?: TOM_GREY
    }
}

enum class TomEye(val key: String, val labelVi: String, val price: Int, val iris: Color, val highlight: Color = Color.White) {
    TOM_GREEN("tom_green", "Xanh Ngọc", 0, Color(0xFF22C55E)),
    AMBER("amber", "Hổ Phách", 30, Color(0xFFF59E0B)),
    SKY_BLUE("sky_blue", "Xanh Dương", 45, Color(0xFF38BDF8)),
    VIOLET("violet", "Tím Galaxy", 75, Color(0xFFA855F7)),
    HEART_PINK("heart_pink", "Trái Tim", 120, Color(0xFFEC4899)),
    STAR_GOLD("star_gold", "Sao Vàng", 160, Color(0xFFEAB308));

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
    val kind: String, // "age" | "streak"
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
    age <= 0 -> 0.72f
    age == 1 -> 0.84f
    age <= 3 -> 0.94f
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

    val (wallTop, wallMid, floorCol) = when {
        isNight -> Triple(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF312E81))
        themeKey == "sakura" -> Triple(Color(0xFFFFE4F0), Color(0xFFFFF1F7), Color(0xFFFBCFE8))
        themeKey == "beach" -> Triple(Color(0xFF7DD3FC), Color(0xFFBAE6FD), Color(0xFFFDE68A))
        themeKey == "gaming" -> Triple(Color(0xFF1E1B4B), Color(0xFF3B0764), Color(0xFF312E81))
        themeKey == "starry" -> Triple(Color(0xFF172554), Color(0xFF312E81), Color(0xFF1E1B4B))
        themeKey == "lavender" -> Triple(Color(0xFFEDE9FE), Color(0xFFF5F3FF), Color(0xFFD8B4FE))
        else -> Triple(Color(0xFFFEF3C7), Color(0xFFFFFBEB), Color(0xFFD6A87E))
    }

    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(0f to wallTop, 0.66f to wallMid, 0.68f to floorCol, 1f to floorCol)
        )
    )

    // Baseboard trim
    drawRect(
        color = Color.White.copy(alpha = if (isNight || themeKey == "gaming" || themeKey == "starry") 0.14f else 0.55f),
        topLeft = Offset(0f, h * 0.66f),
        size = Size(w, h * 0.025f)
    )

    // Ambient theme particles
    when {
        isNight || themeKey == "starry" -> {
            drawCircle(Color(0xFFFEF9C3).copy(alpha = 0.2f), w * 0.11f, Offset(w * 0.80f, h * 0.20f))
            drawCircle(Color(0xFFFEF9C3), w * 0.065f, Offset(w * 0.80f, h * 0.20f))
            listOf(
                Offset(0.14f, 0.14f), Offset(0.30f, 0.09f), Offset(0.55f, 0.18f),
                Offset(0.22f, 0.34f), Offset(0.68f, 0.30f), Offset(0.89f, 0.36f)
            ).forEachIndexed { idx, p ->
                val twinkle = 0.45f + 0.55f * sin(phase * 6.283f + idx * 1.1f)
                drawCircle(Color.White.copy(alpha = twinkle), 2.5f + 2f * twinkle, Offset(w * p.x, h * p.y))
            }
        }
        themeKey == "gaming" -> {
            // Neon RGB wall strip
            drawRect(
                brush = Brush.horizontalGradient(listOf(Color(0xFFEC4899), Color(0xFF8B5CF6), Color(0xFF06B6D4))),
                topLeft = Offset(w * 0.08f, h * 0.12f),
                size = Size(w * 0.84f, 6f)
            )
            drawCircle(Color(0xFF06B6D4).copy(alpha = 0.22f), w * 0.22f, Offset(w * 0.15f, h * 0.42f))
            drawCircle(Color(0xFFEC4899).copy(alpha = 0.22f), w * 0.22f, Offset(w * 0.85f, h * 0.42f))
        }
        themeKey == "sakura" -> {
            listOf(Offset(0.14f, 0.18f), Offset(0.34f, 0.28f), Offset(0.76f, 0.20f), Offset(0.88f, 0.35f)).forEachIndexed { i, p ->
                val drift = sin(phase * 6.283f + i) * 10f
                drawOval(Color(0xFFF472B6).copy(alpha = 0.55f), Offset(w * p.x + drift, h * p.y), Size(14f, 8f))
            }
        }
    }

    // Room-specific furniture props (My Talking Tom style!)
    val softProp = if (isNight) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.58f)
    when (room) {
        TomRoom.LIVING -> {
            // Arch window in background
            drawRoundRect(
                softProp,
                Offset(w * 0.30f, h * 0.08f),
                Size(w * 0.40f, h * 0.38f),
                CornerRadius(w * 0.20f, w * 0.20f)
            )
            drawLine(wallMid.copy(alpha = 0.7f), Offset(w * 0.50f, h * 0.08f), Offset(w * 0.50f, h * 0.46f), 4f)
            drawLine(wallMid.copy(alpha = 0.7f), Offset(w * 0.30f, h * 0.27f), Offset(w * 0.70f, h * 0.27f), 4f)
            // Soft oval rug
            drawOval(
                color = if (isNight) Color(0xFF6366F1).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.52f),
                topLeft = Offset(w * 0.12f, h * 0.72f),
                size = Size(w * 0.76f, h * 0.20f)
            )
            // Sofa silhouette on left
            drawRoundRect(
                color = if (isNight) Color(0xFF334155) else Color(0xFFA78BFA).copy(alpha = 0.55f),
                topLeft = Offset(w * 0.04f, h * 0.56f),
                size = Size(w * 0.25f, h * 0.16f),
                cornerRadius = CornerRadius(18f, 18f)
            )
        }
        TomRoom.KITCHEN -> {
            // Subtle kitchen backsplash tiles
            val tileColor = Color.White.copy(alpha = if (isNight) 0.06f else 0.30f)
            for (i in 1..4) {
                drawLine(tileColor, Offset(w * i * 0.2f, h * 0.42f), Offset(w * i * 0.2f, h * 0.66f), 2f)
            }
            drawLine(tileColor, Offset(0f, h * 0.54f), Offset(w, h * 0.54f), 2f)
            // Hanging pendant lamp
            drawLine(Color(0xFF64748B), Offset(w * 0.50f, 0f), Offset(w * 0.50f, h * 0.13f), 4f)
            drawOval(Color(0xFFFDE047).copy(alpha = 0.28f), Offset(w * 0.35f, h * 0.12f), Size(w * 0.30f, h * 0.12f))
            drawRoundRect(Color(0xFFF59E0B), Offset(w * 0.42f, h * 0.11f), Size(w * 0.16f, h * 0.06f), CornerRadius(16f, 16f))
            // Wooden dining table foreground
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color(0xFFD99A6C), Color(0xFFB47043))),
                topLeft = Offset(w * 0.08f, h * 0.77f),
                size = Size(w * 0.84f, h * 0.20f),
                cornerRadius = CornerRadius(24f, 24f)
            )
            // Ceramic plate on table
            drawOval(Color.White.copy(alpha = 0.90f), Offset(w * 0.34f, h * 0.81f), Size(w * 0.32f, h * 0.10f))
        }
        TomRoom.BATHROOM -> {
            // Glossy bathroom tiles
            val tileColor = Color(0xFF38BDF8).copy(alpha = if (isNight) 0.14f else 0.22f)
            for (i in 1..5) {
                drawLine(tileColor, Offset(w * i / 6f, 0f), Offset(w * i / 6f, h * 0.66f), 2f)
            }
            for (j in 1..4) {
                drawLine(tileColor, Offset(0f, h * j * 0.16f), Offset(w, h * j * 0.16f), 2f)
            }
            // Round bathroom mirror
            drawCircle(Color.White.copy(alpha = 0.55f), w * 0.14f, Offset(w * 0.50f, h * 0.24f))
            drawCircle(Color(0xFFBAE6FD).copy(alpha = 0.65f), w * 0.11f, Offset(w * 0.50f, h * 0.24f))
            // Porcelain bathtub rim
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(Color.White, Color(0xFFE0F2FE))),
                topLeft = Offset(w * 0.10f, h * 0.72f),
                size = Size(w * 0.80f, h * 0.22f),
                cornerRadius = CornerRadius(36f, 36f)
            )
            drawRoundRect(
                color = Color(0xFF7DD3FC).copy(alpha = 0.5f),
                topLeft = Offset(w * 0.14f, h * 0.74f),
                size = Size(w * 0.72f, h * 0.06f),
                cornerRadius = CornerRadius(20f, 20f)
            )
        }
        TomRoom.BEDROOM -> {
            // Cozy headboard
            drawRoundRect(
                color = if (isNight) Color(0xFF334155) else Color(0xFF9F7AEA).copy(alpha = 0.55f),
                topLeft = Offset(w * 0.14f, h * 0.44f),
                size = Size(w * 0.72f, h * 0.28f),
                cornerRadius = CornerRadius(32f, 32f)
            )
            // Soft mattress/blanket
            drawRoundRect(
                brush = Brush.verticalGradient(
                    if (isNight) listOf(Color(0xFF4338CA), Color(0xFF312E81))
                    else listOf(Color(0xFFFCE7F3), Color(0xFFE9D5FF))
                ),
                topLeft = Offset(w * 0.10f, h * 0.68f),
                size = Size(w * 0.80f, h * 0.28f),
                cornerRadius = CornerRadius(26f, 26f)
            )
            // Bedside lamp (left)
            drawLine(Color(0xFF64748B), Offset(w * 0.13f, h * 0.56f), Offset(w * 0.13f, h * 0.68f), 5f)
            if (!isNight) {
                drawCircle(Color(0xFFFDE047).copy(alpha = 0.35f), w * 0.10f, Offset(w * 0.13f, h * 0.52f))
                drawRoundRect(Color(0xFFFDE047), Offset(w * 0.07f, h * 0.48f), Size(w * 0.12f, h * 0.09f), CornerRadius(12f, 12f))
            } else {
                drawRoundRect(Color(0xFF475569), Offset(w * 0.07f, h * 0.48f), Size(w * 0.12f, h * 0.09f), CornerRadius(12f, 12f))
            }
        }
    }

    // Animated soap bubbles overlay in Bathroom
    if (showBubbles) {
        listOf(
            Offset(0.24f, 0.36f) to 14f, Offset(0.36f, 0.24f) to 10f,
            Offset(0.68f, 0.32f) to 16f, Offset(0.76f, 0.48f) to 12f,
            Offset(0.28f, 0.56f) to 18f, Offset(0.58f, 0.20f) to 9f,
        ).forEachIndexed { idx, (pos, rad) ->
            val driftY = sin(phase * 6.283f + idx * 0.9f) * 14f
            val driftX = cos(phase * 6.283f + idx * 1.1f) * 6f
            val c = Offset(w * pos.x + driftX, h * pos.y + driftY)
            drawCircle(Color.White.copy(alpha = 0.45f), rad, c)
            drawCircle(Color.White.copy(alpha = 0.85f), rad, c, style = Stroke(2f))
            drawCircle(Color.White, rad * 0.25f, Offset(c.x - rad * 0.32f, c.y - rad * 0.32f))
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
) {
    val ageScale = tomScaleForAge(age) * scaleMultiplier
    val isBaby = age == 0
    val r = size.minDimension * 0.24f * ageScale
    val cx = center.x
    // Anchor Tom near bottom-center so growth looks upward from the floor!
    val baseY = size.height * 0.84f
    val c = Offset(cx, baseY - r * 1.25f + bobOffset)
    val strokeW = (r * 0.05f).coerceAtLeast(1.8f)
    val ink = Color(0xFF1F2937)

    // Floor contact shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.16f),
        topLeft = Offset(cx - r * 0.95f, baseY - r * 0.10f),
        size = Size(r * 1.90f, r * 0.30f)
    )

    // Legend golden aura (age >= 7)
    if (age >= 7) {
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color(0xFFFDE047).copy(alpha = 0.30f), Color.Transparent),
                center = c,
                radius = r * 2.1f
            ),
            radius = r * 2.1f,
            center = c
        )
    }

    translate(c.x, c.y) {
        // 1. Swaying tail behind body
        val tailSwing = sin(phase * 6.283f) * 0.14f
        rotate(tailSwing * 57f, pivot = Offset(r * 0.45f, r * 0.72f)) {
            val tail = Path().apply {
                moveTo(r * 0.40f, r * 0.72f)
                cubicTo(r * 1.25f, r * 0.70f, r * 1.20f, r * 0.08f, r * 0.88f, r * 0.04f)
            }
            drawPath(tail, fur.shade, style = Stroke(width = r * 0.22f, cap = StrokeCap.Round))
            drawPath(tail, fur.primary, style = Stroke(width = r * 0.14f, cap = StrokeCap.Round))
        }

        // 2. Torso & paws (taller as Tom ages!)
        val bodyH = if (isBaby) r * 0.88f else r * (1.02f + (age.coerceAtMost(7) * 0.025f))
        val bodyW = if (isBaby) r * 1.05f else r * 1.18f
        val bodyTop = r * 0.26f

        // Feet
        drawOval(fur.primary, Offset(-r * 0.56f, bodyTop + bodyH - r * 0.22f), Size(r * 0.48f, r * 0.28f))
        drawOval(fur.primary, Offset(r * 0.08f, bodyTop + bodyH - r * 0.22f), Size(r * 0.48f, r * 0.28f))
        drawOval(fur.belly, Offset(-r * 0.48f, bodyTop + bodyH - r * 0.14f), Size(r * 0.30f, r * 0.14f))
        drawOval(fur.belly, Offset(r * 0.18f, bodyTop + bodyH - r * 0.14f), Size(r * 0.30f, r * 0.14f))

        // Main torso
        drawOval(
            brush = Brush.radialGradient(listOf(fur.primary, fur.shade), Offset(-r * 0.15f, bodyTop), r * 1.3f),
            topLeft = Offset(-bodyW * 0.5f, bodyTop),
            size = Size(bodyW, bodyH)
        )
        // Soft belly patch
        drawOval(
            color = fur.belly,
            topLeft = Offset(-bodyW * 0.32f, bodyTop + bodyH * 0.14f),
            size = Size(bodyW * 0.64f, bodyH * 0.68f)
        )

        // Arms / paws
        val armWave = if (mood == TomMood.HAPPY || mood == TomMood.LAUGH) sin(phase * 12.56f) * 14f else 0f
        rotate(-14f + armWave, pivot = Offset(-bodyW * 0.42f, bodyTop + r * 0.20f)) {
            drawOval(fur.primary, Offset(-bodyW * 0.68f, bodyTop + r * 0.12f), Size(r * 0.34f, r * 0.62f))
        }
        rotate(14f - armWave, pivot = Offset(bodyW * 0.42f, bodyTop + r * 0.20f)) {
            drawOval(fur.primary, Offset(bodyW * 0.34f, bodyTop + r * 0.12f), Size(r * 0.34f, r * 0.62f))
        }

        // 3. Outfit layer on torso
        drawTomOutfit(outfitKey, bodyW, bodyH, bodyTop, r, strokeW)

        // 4. Ears (slightly twitching!)
        val earTwitch = sin(phase * 6.283f * 1.5f) * 0.04f
        val earHeight = if (isBaby) -r * 1.24f else -r * 1.48f
        rotate(earTwitch * 50f, pivot = Offset(-r * 0.50f, -r * 0.60f)) {
            drawCatEar(-r * 0.78f, -r * 0.48f, -r * 0.80f, earHeight, -r * 0.14f, -r * 0.82f, fur.primary, fur.innerEar, strokeW)
        }
        rotate(-earTwitch * 40f, pivot = Offset(r * 0.50f, -r * 0.60f)) {
            drawCatEar(r * 0.78f, -r * 0.48f, r * 0.80f, earHeight, r * 0.14f, -r * 0.82f, fur.primary, fur.innerEar, strokeW)
        }

        // 5. Iconic Talking Tom rounded head (proportionally larger for babies!)
        val headW = if (isBaby) r * 1.88f else r * 1.72f
        val headH = if (isBaby) r * 1.56f else r * 1.46f
        val headTop = -r * 0.96f
        drawOval(
            brush = Brush.radialGradient(listOf(fur.primary, fur.shade), Offset(-r * 0.20f, -r * 0.45f), r * 1.4f),
            topLeft = Offset(-headW * 0.5f, headTop),
            size = Size(headW, headH)
        )

        // Forehead tabby stripes (classic Tom!)
        drawLine(fur.stripe, Offset(-r * 0.20f, -r * 0.86f), Offset(-r * 0.14f, -r * 0.66f), strokeW * 1.3f, StrokeCap.Round)
        drawLine(fur.stripe, Offset(0f, -r * 0.90f), Offset(0f, -r * 0.64f), strokeW * 1.5f, StrokeCap.Round)
        drawLine(fur.stripe, Offset(r * 0.20f, -r * 0.86f), Offset(r * 0.14f, -r * 0.66f), strokeW * 1.3f, StrokeCap.Round)

        // Signature white muzzle / snout cheeks
        drawOval(
            color = fur.belly,
            topLeft = Offset(-r * 0.56f, -r * 0.10f),
            size = Size(r * 1.12f, r * 0.58f)
        )

        // 6. Expressive eyes (with natural periodic blink!)
        val blinking = phase > 0.92f && mood != TomMood.SLEEPING && mood != TomMood.LAUGH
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
            drawPath(lEye, ink, style = Stroke(strokeW * 1.5f, cap = StrokeCap.Round))
            drawPath(rEye, ink, style = Stroke(strokeW * 1.5f, cap = StrokeCap.Round))
        } else {
            val eyeR = if (isBaby) r * 0.25f else r * 0.22f
            listOf(-eyeOffX, eyeOffX).forEach { ex ->
                // White sclera
                drawOval(Color.White, Offset(ex - eyeR * 0.88f, eyeY - eyeR), Size(eyeR * 1.76f, eyeR * 2.0f))
                drawOval(ink.copy(alpha = 0.22f), Offset(ex - eyeR * 0.88f, eyeY - eyeR), Size(eyeR * 1.76f, eyeR * 2.0f), style = Stroke(strokeW * 0.6f))
                // Big Tom iris
                drawCircle(eye.iris, radius = eyeR * 0.66f, center = Offset(ex, eyeY + eyeR * 0.04f))
                // Pupil
                drawCircle(Color(0xFF111827), radius = eyeR * 0.36f, center = Offset(ex, eyeY + eyeR * 0.04f))
                // Sparkle catchlights
                drawCircle(Color.White, radius = eyeR * 0.19f, center = Offset(ex - eyeR * 0.22f, eyeY - eyeR * 0.24f))
                drawCircle(Color.White.copy(alpha = 0.85f), radius = eyeR * 0.10f, center = Offset(ex + eyeR * 0.18f, eyeY + eyeR * 0.24f))
            }
        }

        // Expressive eyebrows if hungry/dirty
        if (mood == TomMood.HUNGRY || mood == TomMood.DIRTY) {
            drawLine(ink, Offset(-r * 0.50f, -r * 0.52f), Offset(-r * 0.20f, -r * 0.60f), strokeW * 1.1f, StrokeCap.Round)
            drawLine(ink, Offset(r * 0.50f, -r * 0.52f), Offset(r * 0.20f, -r * 0.60f), strokeW * 1.1f, StrokeCap.Round)
        }

        // Rosy cheeks
        drawOval(Color(0xFFFF8BA7).copy(alpha = 0.42f), Offset(-r * 0.68f, -r * 0.04f), Size(r * 0.24f, r * 0.14f))
        drawOval(Color(0xFFFF8BA7).copy(alpha = 0.42f), Offset(r * 0.44f, -r * 0.04f), Size(r * 0.24f, r * 0.14f))

        // Pink heart/triangle nose
        val nose = Path().apply {
            moveTo(-r * 0.12f, -r * 0.02f)
            lineTo(r * 0.12f, -r * 0.02f)
            lineTo(0f, r * 0.11f)
            close()
        }
        drawPath(nose, Color(0xFFF472B6))

        // Mouth expression
        val mouthPath = Path().apply {
            when (mood) {
                TomMood.EATING, TomMood.LAUGH -> {
                    addOval(androidx.compose.ui.geometry.Rect(-r * 0.14f, r * 0.14f, r * 0.14f, r * 0.36f))
                }
                TomMood.HUNGRY, TomMood.DIRTY -> {
                    moveTo(-r * 0.16f, r * 0.32f)
                    quadraticTo(0f, r * 0.18f, r * 0.16f, r * 0.32f)
                }
                TomMood.SLEEPING -> {
                    moveTo(-r * 0.08f, r * 0.22f)
                    quadraticTo(0f, r * 0.26f, r * 0.08f, r * 0.22f)
                }
                else -> {
                    moveTo(-r * 0.20f, r * 0.18f)
                    quadraticTo(-r * 0.09f, r * 0.32f, 0f, r * 0.18f)
                    quadraticTo(r * 0.09f, r * 0.32f, r * 0.20f, r * 0.18f)
                }
            }
        }
        if (mood == TomMood.EATING || mood == TomMood.LAUGH) {
            drawPath(mouthPath, Color(0xFFBE185D))
        } else {
            drawPath(mouthPath, ink, style = Stroke(strokeW, cap = StrokeCap.Round))
        }

        // Whiskers (longer as Tom grows!)
        val wLen = if (isBaby) r * 0.32f else r * 0.44f
        drawLine(ink.copy(alpha = 0.50f), Offset(-r * 0.56f, r * 0.06f), Offset(-r * 0.56f - wLen, 0f), strokeW * 0.7f, StrokeCap.Round)
        drawLine(ink.copy(alpha = 0.50f), Offset(-r * 0.56f, r * 0.18f), Offset(-r * 0.56f - wLen, r * 0.24f), strokeW * 0.7f, StrokeCap.Round)
        drawLine(ink.copy(alpha = 0.50f), Offset(r * 0.56f, r * 0.06f), Offset(r * 0.56f + wLen, 0f), strokeW * 0.7f, StrokeCap.Round)
        drawLine(ink.copy(alpha = 0.50f), Offset(r * 0.56f, r * 0.18f), Offset(r * 0.56f + wLen, r * 0.24f), strokeW * 0.7f, StrokeCap.Round)

        // 7. Accessory layer on head
        drawTomAccessory(accessoryKey, r, strokeW)
    }
}

private fun DrawScope.drawCatEar(
    x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float,
    outerColor: Color, innerColor: Color, strokeW: Float
) {
    val outer = Path().apply { moveTo(x1, y1); lineTo(x2, y2); lineTo(x3, y3); close() }
    drawPath(outer, outerColor)
    val cx = (x1 + x2 + x3) / 3f
    val cy = (y1 + y2 + y3) / 3f
    val inner = Path().apply {
        moveTo(cx + (x1 - cx) * 0.52f, cy + (y1 - cy) * 0.52f)
        lineTo(cx + (x2 - cx) * 0.52f, cy + (y2 - cy) * 0.52f)
        lineTo(cx + (x3 - cx) * 0.52f, cy + (y3 - cy) * 0.52f)
        close()
    }
    drawPath(inner, innerColor)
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
            drawRoundRect(Color(0xFF3B82F6), Offset(-bodyW * 0.48f, bodyTop + r * 0.04f), Size(bodyW * 0.96f, bodyH * 0.66f), CornerRadius(r * 0.24f, r * 0.24f))
            drawRect(Color.White.copy(alpha = 0.85f), Offset(-bodyW * 0.47f, bodyTop + r * 0.22f), Size(bodyW * 0.94f, r * 0.11f))
            drawRect(Color.White.copy(alpha = 0.85f), Offset(-bodyW * 0.46f, bodyTop + r * 0.44f), Size(bodyW * 0.92f, r * 0.11f))
        }
        "pink_hoodie" -> {
            drawRoundRect(Color(0xFFEC4899), Offset(-bodyW * 0.50f, bodyTop + r * 0.02f), Size(bodyW, bodyH * 0.72f), CornerRadius(r * 0.26f, r * 0.26f))
            drawLine(Color.White, Offset(-r * 0.12f, bodyTop + r * 0.08f), Offset(-r * 0.12f, bodyTop + r * 0.36f), strokeW * 0.9f, StrokeCap.Round)
            drawLine(Color.White, Offset(r * 0.12f, bodyTop + r * 0.08f), Offset(r * 0.12f, bodyTop + r * 0.36f), strokeW * 0.9f, StrokeCap.Round)
        }
        "star_pajama" -> {
            drawRoundRect(Color(0xFF312E81), Offset(-bodyW * 0.48f, bodyTop + r * 0.04f), Size(bodyW * 0.96f, bodyH * 0.76f), CornerRadius(r * 0.24f, r * 0.24f))
            drawCircle(Color(0xFFFDE047), r * 0.07f, Offset(-r * 0.18f, bodyTop + r * 0.28f))
            drawCircle(Color(0xFFFDE047), r * 0.05f, Offset(r * 0.20f, bodyTop + r * 0.48f))
            drawCircle(Color(0xFFFDE047), r * 0.06f, Offset(-r * 0.05f, bodyTop + r * 0.56f))
        }
        "doctor_coat" -> {
            drawRoundRect(Color.White, Offset(-bodyW * 0.49f, bodyTop + r * 0.02f), Size(bodyW * 0.98f, bodyH * 0.80f), CornerRadius(r * 0.22f, r * 0.22f))
            drawLine(Color(0xFFCBD5E1), Offset(0f, bodyTop + r * 0.06f), Offset(0f, bodyTop + bodyH * 0.80f), strokeW)
            drawCircle(Color(0xFF0EA5E9), r * 0.09f, Offset(r * 0.22f, bodyTop + r * 0.26f))
        }
        "royal_suit" -> {
            drawRoundRect(Color(0xFF1E293B), Offset(-bodyW * 0.50f, bodyTop + r * 0.02f), Size(bodyW, bodyH * 0.78f), CornerRadius(r * 0.22f, r * 0.22f))
            val shirt = Path().apply {
                moveTo(-r * 0.16f, bodyTop + r * 0.02f)
                lineTo(r * 0.16f, bodyTop + r * 0.02f)
                lineTo(0f, bodyTop + r * 0.44f)
                close()
            }
            drawPath(shirt, Color.White)
            drawCircle(Color(0xFFEF4444), r * 0.07f, Offset(0f, bodyTop + r * 0.14f))
        }
        "superhero" -> {
            // Flowing cape behind shoulders
            val cape = Path().apply {
                moveTo(-bodyW * 0.46f, bodyTop + r * 0.04f)
                lineTo(-bodyW * 0.72f, bodyTop + bodyH * 0.92f)
                lineTo(bodyW * 0.72f, bodyTop + bodyH * 0.92f)
                lineTo(bodyW * 0.46f, bodyTop + r * 0.04f)
                close()
            }
            drawPath(cape, Color(0xFFDC2626))
            drawRoundRect(Color(0xFF2563EB), Offset(-bodyW * 0.48f, bodyTop + r * 0.04f), Size(bodyW * 0.96f, bodyH * 0.72f), CornerRadius(r * 0.24f, r * 0.24f))
            drawCircle(Color(0xFFFACC15), r * 0.16f, Offset(0f, bodyTop + r * 0.34f))
        }
    }
}

private fun DrawScope.drawTomAccessory(accessoryKey: String, r: Float, strokeW: Float) {
    when (accessoryKey) {
        "ribbon" -> {
            val ry = -r * 0.92f
            drawOval(Color(0xFFEF4444), Offset(-r * 0.42f, ry - r * 0.15f), Size(r * 0.38f, r * 0.30f))
            drawOval(Color(0xFFEF4444), Offset(r * 0.04f, ry - r * 0.15f), Size(r * 0.38f, r * 0.30f))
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
                moveTo(-r * 0.36f, -r * 0.86f)
                lineTo(0f, -r * 1.68f)
                lineTo(r * 0.36f, -r * 0.86f)
                close()
            }
            drawPath(hat, Color(0xFFEC4899))
            drawCircle(Color(0xFFFDE047), r * 0.12f, Offset(0f, -r * 1.72f))
            drawLine(Color(0xFF38BDF8), Offset(-r * 0.22f, -r * 1.12f), Offset(r * 0.22f, -r * 1.12f), strokeW * 1.1f)
        }
        "sunglasses" -> {
            drawRoundRect(Color(0xFF0F172A), Offset(-r * 0.62f, -r * 0.44f), Size(r * 0.52f, r * 0.30f), CornerRadius(r * 0.08f, r * 0.08f))
            drawRoundRect(Color(0xFF0F172A), Offset(r * 0.10f, -r * 0.44f), Size(r * 0.52f, r * 0.30f), CornerRadius(r * 0.08f, r * 0.08f))
            drawLine(Color(0xFF0F172A), Offset(-r * 0.10f, -r * 0.32f), Offset(r * 0.10f, -r * 0.32f), strokeW * 1.2f)
            drawLine(Color.White.copy(alpha = 0.55f), Offset(-r * 0.52f, -r * 0.36f), Offset(-r * 0.34f, -r * 0.22f), strokeW * 0.8f, StrokeCap.Round)
        }
        "chef_hat" -> {
            drawCircle(Color.White, r * 0.30f, Offset(-r * 0.26f, -r * 1.22f))
            drawCircle(Color.White, r * 0.34f, Offset(0f, -r * 1.32f))
            drawCircle(Color.White, r * 0.30f, Offset(r * 0.26f, -r * 1.22f))
            drawRoundRect(Color(0xFFF1F5F9), Offset(-r * 0.44f, -r * 1.08f), Size(r * 0.88f, r * 0.26f), CornerRadius(r * 0.08f, r * 0.08f))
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
                moveTo(-r * 0.50f, -r * 0.84f)
                lineTo(r * 0.08f, -r * 1.78f)
                lineTo(r * 0.50f, -r * 0.84f)
                close()
            }
            drawPath(hat, Color(0xFF6D28D9))
            drawCircle(Color(0xFFFDE047), r * 0.10f, Offset(0f, -r * 1.24f))
        }
        "astronaut" -> {
            drawCircle(
                color = Color(0xFFBAE6FD).copy(alpha = 0.22f),
                radius = r * 1.08f,
                center = Offset(0f, -r * 0.24f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.80f),
                radius = r * 1.08f,
                center = Offset(0f, -r * 0.24f),
                style = Stroke(strokeW * 1.5f)
            )
        }
        "crown" -> {
            val crown = Path().apply {
                moveTo(-r * 0.44f, -r * 0.84f)
                lineTo(-r * 0.50f, -r * 1.38f)
                lineTo(-r * 0.20f, -r * 1.08f)
                lineTo(0f, -r * 1.50f)
                lineTo(r * 0.20f, -r * 1.08f)
                lineTo(r * 0.50f, -r * 1.38f)
                lineTo(r * 0.44f, -r * 0.84f)
                close()
            }
            drawPath(crown, Color(0xFFFACC15))
            drawPath(crown, Color(0xFFD97706), style = Stroke(strokeW * 0.8f))
            drawCircle(Color(0xFFF43F5E), r * 0.08f, Offset(0f, -r * 1.02f))
        }
    }
}
