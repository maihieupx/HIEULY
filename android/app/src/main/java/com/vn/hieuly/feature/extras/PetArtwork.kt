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
import androidx.compose.ui.graphics.drawscope.translate
import kotlin.math.sin

enum class PetSpecies(val key: String, val labelVi: String, val subtitleVi: String) {
    MOCHI_CAT("mochi_cat", "Mèo Mochi", "Mềm mịn, hay làm nũng"),
    SHIBA_PUP("shiba_pup", "Cún Shiba", "Trung thành, vui nhộn"),
    BUNNY_CLOUD("bunny_cloud", "Thỏ Mây", "Tai dài, thích ôm ấp"),
    RED_PANDA("red_panda", "Gấu trúc đỏ", "Đuôi xù, siêu hiếm"),
    CAPYBARA("capybara", "Capybara", "Bình tĩnh, đội quýt vàng"),
    BABY_PENGUIN("baby_penguin", "Chim cánh cụt", "Lạch bạch đáng yêu"),
    DUCKLING("duckling", "Vịt vàng", "Nhí nhảnh, kêu quạc quạc"),
    SAKURA_PLANT("sakura_plant", "Cây Hoa Anh Đào", "Nở hoa theo tình yêu");

    companion object {
        fun fromKey(key: String): PetSpecies = when (key.lowercase()) {
            "cat", "mochi_cat" -> MOCHI_CAT
            "dog", "shiba_pup" -> SHIBA_PUP
            "bunny_cloud" -> BUNNY_CLOUD
            "red_panda" -> RED_PANDA
            "capybara" -> CAPYBARA
            "baby_penguin" -> BABY_PENGUIN
            "chick", "duckling" -> DUCKLING
            "plant", "sakura_plant" -> SAKURA_PLANT
            else -> MOCHI_CAT
        }
    }
}

enum class PetAccessory(val key: String, val labelVi: String, val emoji: String, val price: Int) {
    NONE("none", "Không đeo", "✨", 0),
    RIBBON("ribbon", "Nơ hồng", "🎀", 0),
    CROWN("crown", "Vương miện", "👑", 30),
    SUNGLASSES("sunglasses", "Kính râm", "😎", 30),
    WIZARD_HAT("wizard_hat", "Mũ phù thủy", "🧙", 30),
    FLOWER("flower", "Hoa cài tai", "🌸", 30),
    SCARF("scarf", "Khăn len", "🧣", 30),
}

enum class PetRoomTheme(val key: String, val labelVi: String, val emoji: String, val price: Int) {
    LAVENDER("lavender", "Phòng mây tím", "💜", 0),
    SAKURA("sakura", "Vườn anh đào", "🌸", 0),
    STARRY("starry", "Đêm ngàn sao", "🌌", 30),
    BEACH("beach", "Biển nắng vàng", "🏖️", 30),
    COZY("cozy", "Quán trà ấm", "☕", 30),
}

fun DrawScope.drawPetRoomBackground(themeKey: String, phase: Float) {
    val w = size.width
    val h = size.height
    val (topCol, midCol, floorCol) = when (themeKey) {
        "sakura" -> Triple(Color(0xFFFFE4F0), Color(0xFFFFF1F7), Color(0xFFFBCFE8))
        "starry" -> Triple(Color(0xFF1E1B4B), Color(0xFF312E81), Color(0xFF4338CA))
        "beach" -> Triple(Color(0xFF7DD3FC), Color(0xFFBAE6FD), Color(0xFFFDE68A))
        "cozy" -> Triple(Color(0xFFFEF3C7), Color(0xFFFDE68A), Color(0xFFD6A87E))
        else -> Triple(Color(0xFFEDE9FE), Color(0xFFF5F3FF), Color(0xFFDDD6FE))
    }

    // Sky / wall gradient
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = arrayOf(
                0f to topCol,
                0.70f to midCol,
                0.72f to floorCol,
                1f to floorCol
            )
        )
    )

    // Soft glowing floor mat / rug
    drawOval(
        color = if (themeKey == "starry") Color(0xFF6366F1).copy(alpha = 0.32f) else Color.White.copy(alpha = 0.50f),
        topLeft = Offset(w * 0.14f, h * 0.69f),
        size = Size(w * 0.72f, h * 0.22f)
    )

    when (themeKey) {
        "starry" -> {
            val moonColor = Color(0xFFFEF9C3)
            drawCircle(moonColor.copy(alpha = 0.18f), radius = w * 0.13f, center = Offset(w * 0.80f, h * 0.20f))
            drawCircle(moonColor, radius = w * 0.08f, center = Offset(w * 0.80f, h * 0.20f))
            listOf(
                Offset(0.15f, 0.18f), Offset(0.32f, 0.12f), Offset(0.55f, 0.22f),
                Offset(0.22f, 0.38f), Offset(0.68f, 0.34f), Offset(0.88f, 0.42f),
                Offset(0.45f, 0.10f)
            ).forEachIndexed { idx, p ->
                val twinkle = 0.5f + 0.5f * sin(phase * 6.283f + idx * 1.1f)
                drawCircle(
                    Color.White.copy(alpha = 0.45f + 0.5f * twinkle),
                    radius = (2.5f + 2f * twinkle),
                    center = Offset(w * p.x, h * p.y)
                )
            }
        }
        "sakura" -> {
            listOf(
                Offset(0.14f, 0.18f), Offset(0.30f, 0.30f), Offset(0.78f, 0.22f),
                Offset(0.88f, 0.38f), Offset(0.52f, 0.14f)
            ).forEachIndexed { idx, p ->
                val drift = sin(phase * 6.283f + idx) * 8f
                drawOval(
                    Color(0xFFF472B6).copy(alpha = 0.52f),
                    topLeft = Offset(w * p.x + drift, h * p.y + (idx % 2) * 6f),
                    size = Size(14f, 9f)
                )
            }
        }
        "beach" -> {
            drawCircle(Color(0xFFFDE047), radius = w * 0.10f, center = Offset(w * 0.82f, h * 0.18f))
            drawCircle(Color.White.copy(alpha = 0.82f), radius = w * 0.08f, center = Offset(w * 0.18f, h * 0.22f))
            drawCircle(Color.White.copy(alpha = 0.82f), radius = w * 0.06f, center = Offset(w * 0.25f, h * 0.22f))
            drawRect(Color(0xFF38BDF8).copy(alpha = 0.45f), topLeft = Offset(0f, h * 0.60f), size = Size(w, h * 0.12f))
        }
        "cozy" -> {
            // Soft arch window
            drawRoundRect(
                Color.White.copy(alpha = 0.55f),
                topLeft = Offset(w * 0.30f, h * 0.10f),
                size = Size(w * 0.40f, h * 0.42f),
                cornerRadius = CornerRadius(w * 0.20f, w * 0.20f)
            )
            drawLine(Color(0xFFD97706).copy(alpha = 0.35f), Offset(w * 0.50f, h * 0.10f), Offset(w * 0.50f, h * 0.52f), 3f)
            drawLine(Color(0xFFD97706).copy(alpha = 0.35f), Offset(w * 0.30f, h * 0.32f), Offset(w * 0.70f, h * 0.32f), 3f)
        }
        else -> {
            // Fluffy lavender clouds
            val cloud = Color.White.copy(alpha = 0.65f)
            drawCircle(cloud, radius = w * 0.09f, center = Offset(w * 0.18f, h * 0.24f))
            drawCircle(cloud, radius = w * 0.07f, center = Offset(w * 0.26f, h * 0.22f))
            drawCircle(cloud, radius = w * 0.08f, center = Offset(w * 0.82f, h * 0.28f))
            drawCircle(cloud, radius = w * 0.06f, center = Offset(w * 0.75f, h * 0.29f))
        }
    }
}

fun DrawScope.drawKawaiiPet(
    species: PetSpecies,
    accessoryKey: String,
    level: Int,
    happy: Boolean = true,
    bobOffset: Float = 0f,
    scaleFactor: Float = 1f,
) {
    val c = Offset(center.x, center.y + bobOffset)
    val r = size.minDimension * 0.29f * scaleFactor

    // Contact shadow on rug
    drawOval(
        color = Color.Black.copy(alpha = 0.14f),
        topLeft = Offset(center.x - r * 0.85f, center.y + r * 0.92f),
        size = Size(r * 1.70f, r * 0.34f)
    )

    // Soft aura glow for level >= 3
    if (level >= 3) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFFDE047).copy(alpha = 0.32f), Color.Transparent),
                center = c,
                radius = r * 1.75f
            ),
            radius = r * 1.75f,
            center = c
        )
    }

    val ink = Color(0xFF3B2F4A)
    val strokeW = (r * 0.055f).coerceAtLeast(2f)

    translate(c.x, c.y) {
        when (species) {
            PetSpecies.SAKURA_PLANT -> {
                // Terracotta pot
                val potPath = Path().apply {
                    moveTo(-r * 0.62f, r * 0.20f)
                    lineTo(r * 0.62f, r * 0.20f)
                    lineTo(r * 0.48f, r * 0.92f)
                    lineTo(-r * 0.48f, r * 0.92f)
                    close()
                }
                drawPath(potPath, Color(0xFFD97757))
                drawRoundRect(
                    Color(0xFFEA8F70),
                    topLeft = Offset(-r * 0.72f, r * 0.08f),
                    size = Size(r * 1.44f, r * 0.24f),
                    cornerRadius = CornerRadius(r * 0.10f, r * 0.10f)
                )
                // Stem & lush leaves
                drawLine(Color(0xFF15803D), Offset(0f, r * 0.10f), Offset(0f, -r * 0.58f), strokeWidth = r * 0.16f, cap = StrokeCap.Round)
                drawOval(Color(0xFF4ADE80), Offset(-r * 0.76f, -r * 0.52f), Size(r * 0.78f, r * 0.46f))
                drawOval(Color(0xFF22C55E), Offset(-r * 0.02f, -r * 0.60f), Size(r * 0.78f, r * 0.46f))
                // Sakura blossom crown
                val petalCol = Color(0xFFF9A8D4)
                for (i in 0 until 5) {
                    val ang = Math.toRadians(i * 72.0 - 90.0)
                    val px = (kotlin.math.cos(ang) * r * 0.36f).toFloat()
                    val py = (-r * 0.68f + kotlin.math.sin(ang) * r * 0.32f).toFloat()
                    drawCircle(petalCol, radius = r * 0.26f, center = Offset(px, py))
                }
                drawCircle(Color(0xFFFDE047), radius = r * 0.16f, center = Offset(0f, -r * 0.68f))
                // Cute pot face
                drawCuteFace(ink, r * 0.8f, happy, offsetY = r * 0.54f, strokeW = strokeW)
            }

            PetSpecies.MOCHI_CAT -> {
                // Curled tail
                val tail = Path().apply {
                    moveTo(r * 0.62f, r * 0.55f)
                    cubicTo(r * 1.38f, r * 0.45f, r * 1.30f, -r * 0.15f, r * 0.92f, -r * 0.05f)
                }
                drawPath(tail, Color(0xFFFBCFE8), style = Stroke(width = r * 0.24f, cap = StrokeCap.Round))
                // Pointed ears
                drawTriangleEar(-r * 0.78f, -r * 0.22f, -r * 0.88f, -r * 1.02f, -r * 0.16f, -r * 0.68f, Color(0xFFFFE4F0), Color(0xFFF472B6))
                drawTriangleEar(r * 0.78f, -r * 0.22f, r * 0.88f, -r * 1.02f, r * 0.16f, -r * 0.68f, Color(0xFFFFE4F0), Color(0xFFF472B6))
                // Plump body
                drawOval(
                    brush = Brush.radialGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFCE7F3), Color(0xFFFBCFE8)), Offset(-r * 0.2f, -r * 0.2f), r * 1.5f),
                    topLeft = Offset(-r * 1.02f, -r * 0.78f),
                    size = Size(r * 2.04f, r * 1.72f)
                )
                // Forehead stripes
                drawLine(Color(0xFFF472B6).copy(alpha = 0.55f), Offset(-r * 0.18f, -r * 0.66f), Offset(-r * 0.12f, -r * 0.48f), strokeW, StrokeCap.Round)
                drawLine(Color(0xFFF472B6).copy(alpha = 0.55f), Offset(0f, -r * 0.70f), Offset(0f, -r * 0.48f), strokeW, StrokeCap.Round)
                drawLine(Color(0xFFF472B6).copy(alpha = 0.55f), Offset(r * 0.18f, -r * 0.66f), Offset(r * 0.12f, -r * 0.48f), strokeW, StrokeCap.Round)
                drawCuteFace(ink, r, happy, strokeW = strokeW)
                // Whiskers
                drawLine(ink.copy(alpha = 0.45f), Offset(-r * 0.66f, r * 0.08f), Offset(-r * 1.04f, r * 0.02f), strokeW * 0.7f, StrokeCap.Round)
                drawLine(ink.copy(alpha = 0.45f), Offset(-r * 0.66f, r * 0.20f), Offset(-r * 1.02f, r * 0.26f), strokeW * 0.7f, StrokeCap.Round)
                drawLine(ink.copy(alpha = 0.45f), Offset(r * 0.66f, r * 0.08f), Offset(r * 1.04f, r * 0.02f), strokeW * 0.7f, StrokeCap.Round)
                drawLine(ink.copy(alpha = 0.45f), Offset(r * 0.66f, r * 0.20f), Offset(r * 1.02f, r * 0.26f), strokeW * 0.7f, StrokeCap.Round)
            }

            PetSpecies.SHIBA_PUP -> {
                // Curly shiba tail
                drawCircle(Color(0xFFF59E0B), radius = r * 0.30f, center = Offset(r * 0.90f, r * 0.35f))
                drawCircle(Color(0xFFFEF3C7), radius = r * 0.16f, center = Offset(r * 0.94f, r * 0.32f))
                // Ears
                drawTriangleEar(-r * 0.78f, -r * 0.26f, -r * 0.92f, -r * 0.96f, -r * 0.18f, -r * 0.66f, Color(0xFFD97706), Color(0xFFFEF3C7))
                drawTriangleEar(r * 0.78f, -r * 0.26f, r * 0.92f, -r * 0.96f, r * 0.18f, -r * 0.66f, Color(0xFFD97706), Color(0xFFFEF3C7))
                // Head/body
                drawOval(Color(0xFFF59E0B), topLeft = Offset(-r * 1.02f, -r * 0.76f), size = Size(r * 2.04f, r * 1.70f))
                // Cream cheeks & snout mask
                drawOval(Color(0xFFFFFBEB), topLeft = Offset(-r * 0.76f, -r * 0.05f), size = Size(r * 1.52f, r * 0.94f))
                // Signature white Shiba eyebrows
                drawOval(Color(0xFFFFFBEB), topLeft = Offset(-r * 0.46f, -r * 0.42f), size = Size(r * 0.26f, r * 0.14f))
                drawOval(Color(0xFFFFFBEB), topLeft = Offset(r * 0.20f, -r * 0.42f), size = Size(r * 0.26f, r * 0.14f))
                drawCuteFace(ink, r, happy, dogNose = true, strokeW = strokeW)
            }

            PetSpecies.BUNNY_CLOUD -> {
                // Tall floppy bunny ears
                drawOval(Color(0xFFFFFFFF), Offset(-r * 0.64f, -r * 1.52f), Size(r * 0.48f, r * 1.08f))
                drawOval(Color(0xFFFBCFE8), Offset(-r * 0.52f, -r * 1.38f), Size(r * 0.24f, r * 0.80f))
                drawOval(Color(0xFFFFFFFF), Offset(r * 0.16f, -r * 1.52f), Size(r * 0.48f, r * 1.08f))
                drawOval(Color(0xFFFBCFE8), Offset(r * 0.28f, -r * 1.38f), Size(r * 0.24f, r * 0.80f))
                // Fluffy body
                drawOval(
                    brush = Brush.radialGradient(listOf(Color.White, Color(0xFFF3E8FF)), Offset(0f, -r * 0.2f), r * 1.5f),
                    topLeft = Offset(-r * 1.0f, -r * 0.72f),
                    size = Size(r * 2.0f, r * 1.66f)
                )
                drawCuteFace(ink, r, happy, strokeW = strokeW)
            }

            PetSpecies.RED_PANDA -> {
                // Striped fluffy tail
                drawOval(Color(0xFFEA580C), Offset(r * 0.50f, r * 0.10f), Size(r * 0.90f, r * 0.46f))
                drawRect(Color(0xFF7C2D12), Offset(r * 0.82f, r * 0.12f), Size(r * 0.16f, r * 0.42f))
                drawRect(Color(0xFF7C2D12), Offset(r * 1.12f, r * 0.16f), Size(r * 0.14f, r * 0.34f))
                // Fluffy ears
                drawCircle(Color(0xFFC2410C), radius = r * 0.32f, center = Offset(-r * 0.68f, -r * 0.68f))
                drawCircle(Color.White, radius = r * 0.18f, center = Offset(-r * 0.68f, -r * 0.68f))
                drawCircle(Color(0xFFC2410C), radius = r * 0.32f, center = Offset(r * 0.68f, -r * 0.68f))
                drawCircle(Color.White, radius = r * 0.18f, center = Offset(r * 0.68f, -r * 0.68f))
                // Body
                drawOval(Color(0xFFEA580C), Offset(-r * 1.0f, -r * 0.76f), Size(r * 2.0f, r * 1.68f))
                // Dark mask around bottom
                drawOval(Color(0xFF7C2D12), Offset(-r * 0.84f, r * 0.12f), Size(r * 1.68f, r * 0.74f))
                // Cute white cheek patches
                drawOval(Color.White, Offset(-r * 0.70f, -r * 0.04f), Size(r * 0.50f, r * 0.34f))
                drawOval(Color.White, Offset(r * 0.20f, -r * 0.04f), Size(r * 0.50f, r * 0.34f))
                drawOval(Color.White, Offset(-r * 0.42f, -r * 0.44f), Size(r * 0.24f, r * 0.14f))
                drawOval(Color.White, Offset(r * 0.18f, -r * 0.44f), Size(r * 0.24f, r * 0.14f))
                drawCuteFace(ink, r, happy, dogNose = true, strokeW = strokeW)
            }

            PetSpecies.CAPYBARA -> {
                // Rounded ears
                drawCircle(Color(0xFF92400E), radius = r * 0.24f, center = Offset(-r * 0.68f, -r * 0.62f))
                drawCircle(Color(0xFF92400E), radius = r * 0.24f, center = Offset(r * 0.68f, -r * 0.62f))
                // Potato body
                drawOval(Color(0xFFB45309), Offset(-r * 1.04f, -r * 0.74f), Size(r * 2.08f, r * 1.68f))
                drawOval(Color(0xFFD97706).copy(alpha = 0.7f), Offset(-r * 0.84f, -r * 0.54f), Size(r * 1.68f, r * 1.24f))
                // Snout block
                drawRoundRect(
                    Color(0xFF78350F),
                    topLeft = Offset(-r * 0.34f, -r * 0.04f),
                    size = Size(r * 0.68f, r * 0.42f),
                    cornerRadius = CornerRadius(r * 0.18f, r * 0.18f)
                )
                // Signature calm sleepy eyes
                drawLine(ink, Offset(-r * 0.48f, -r * 0.16f), Offset(-r * 0.22f, -r * 0.16f), strokeW * 1.2f, StrokeCap.Round)
                drawLine(ink, Offset(r * 0.22f, -r * 0.16f), Offset(r * 0.48f, -r * 0.16f), strokeW * 1.2f, StrokeCap.Round)
                drawCircle(Color(0xFFFF8BA7).copy(alpha = 0.45f), r * 0.14f, Offset(-r * 0.60f, r * 0.16f))
                drawCircle(Color(0xFFFF8BA7).copy(alpha = 0.45f), r * 0.14f, Offset(r * 0.60f, r * 0.16f))
                // Cute Yuzu mandarin sitting on top!
                drawCircle(Color(0xFFF59E0B), radius = r * 0.26f, center = Offset(0f, -r * 0.90f))
                drawCircle(Color(0xFFFDE047).copy(alpha = 0.65f), radius = r * 0.10f, center = Offset(-r * 0.08f, -r * 0.98f))
                drawOval(Color(0xFF16A34A), Offset(r * 0.02f, -r * 1.24f), Size(r * 0.22f, r * 0.12f))
            }

            PetSpecies.BABY_PENGUIN -> {
                // Flippers
                drawOval(Color(0xFF334155), Offset(-r * 1.18f, -r * 0.08f), Size(r * 0.42f, r * 0.72f))
                drawOval(Color(0xFF334155), Offset(r * 0.76f, -r * 0.08f), Size(r * 0.42f, r * 0.72f))
                // Feet
                drawOval(Color(0xFFF59E0B), Offset(-r * 0.56f, r * 0.76f), Size(r * 0.44f, r * 0.22f))
                drawOval(Color(0xFFF59E0B), Offset(r * 0.12f, r * 0.76f), Size(r * 0.44f, r * 0.22f))
                // Round dark body
                drawOval(Color(0xFF334155), Offset(-r * 0.98f, -r * 0.82f), Size(r * 1.96f, r * 1.72f))
                // Snowy belly/face
                drawOval(Color.White, Offset(-r * 0.76f, -r * 0.46f), Size(r * 1.52f, r * 1.26f))
                drawCuteFace(ink, r, happy, strokeW = strokeW, drawMouth = false)
                // Orange beak
                val beak = Path().apply {
                    moveTo(-r * 0.18f, r * 0.04f)
                    lineTo(r * 0.18f, r * 0.04f)
                    lineTo(0f, r * 0.26f)
                    close()
                }
                drawPath(beak, Color(0xFFF97316))
            }

            PetSpecies.DUCKLING -> {
                // Little tuft on top
                drawOval(Color(0xFFFACC15), Offset(-r * 0.14f, -r * 1.06f), Size(r * 0.28f, r * 0.34f))
                // Wings
                drawOval(Color(0xFFFDE047), Offset(-r * 1.16f, r * 0.02f), Size(r * 0.40f, r * 0.56f))
                drawOval(Color(0xFFFDE047), Offset(r * 0.76f, r * 0.02f), Size(r * 0.40f, r * 0.56f))
                // Fluffy yellow body
                drawOval(Color(0xFFFEF08A), Offset(-r * 0.98f, -r * 0.78f), Size(r * 1.96f, r * 1.68f))
                drawCuteFace(ink, r, happy, strokeW = strokeW, drawMouth = false)
                // Cute plump beak
                drawOval(Color(0xFFF97316), Offset(-r * 0.24f, r * 0.04f), Size(r * 0.48f, r * 0.24f))
            }
        }

        // Draw equipped accessory overlay
        when (accessoryKey) {
            "ribbon" -> {
                val ry = -r * 0.78f
                drawOval(Color(0xFFEC4899), Offset(-r * 0.46f, ry - r * 0.16f), Size(r * 0.42f, r * 0.32f))
                drawOval(Color(0xFFEC4899), Offset(r * 0.04f, ry - r * 0.16f), Size(r * 0.42f, r * 0.32f))
                drawCircle(Color(0xFFF472B6), radius = r * 0.14f, center = Offset(0f, ry))
            }
            "crown" -> {
                val crown = Path().apply {
                    moveTo(-r * 0.44f, -r * 0.68f)
                    lineTo(-r * 0.50f, -r * 1.20f)
                    lineTo(-r * 0.20f, -r * 0.92f)
                    lineTo(0f, -r * 1.32f)
                    lineTo(r * 0.20f, -r * 0.92f)
                    lineTo(r * 0.50f, -r * 1.20f)
                    lineTo(r * 0.44f, -r * 0.68f)
                    close()
                }
                drawPath(crown, Color(0xFFFACC15))
                drawPath(crown, Color(0xFFD97706), style = Stroke(width = strokeW * 0.8f))
                drawCircle(Color(0xFFF43F5E), r * 0.08f, Offset(0f, -r * 0.84f))
            }
            "sunglasses" -> {
                drawRoundRect(Color(0xFF111827), Offset(-r * 0.62f, -r * 0.28f), Size(r * 0.52f, r * 0.30f), CornerRadius(r * 0.08f, r * 0.08f))
                drawRoundRect(Color(0xFF111827), Offset(r * 0.10f, -r * 0.28f), Size(r * 0.52f, r * 0.30f), CornerRadius(r * 0.08f, r * 0.08f))
                drawLine(Color(0xFF111827), Offset(-r * 0.10f, -r * 0.16f), Offset(r * 0.10f, -r * 0.16f), strokeW * 1.2f)
                drawLine(Color.White.copy(alpha = 0.55f), Offset(-r * 0.52f, -r * 0.20f), Offset(-r * 0.34f, -r * 0.08f), strokeW * 0.8f, StrokeCap.Round)
            }
            "wizard_hat" -> {
                drawOval(Color(0xFF4C1D95), Offset(-r * 0.86f, -r * 0.82f), Size(r * 1.72f, r * 0.28f))
                val hat = Path().apply {
                    moveTo(-r * 0.56f, -r * 0.72f)
                    lineTo(r * 0.08f, -r * 1.62f)
                    lineTo(r * 0.56f, -r * 0.72f)
                    close()
                }
                drawPath(hat, Color(0xFF6D28D9))
                drawCircle(Color(0xFFFDE047), r * 0.10f, Offset(0f, -r * 1.08f))
            }
            "flower" -> {
                val fx = -r * 0.54f
                val fy = -r * 0.62f
                for (i in 0 until 5) {
                    val a = Math.toRadians(i * 72.0)
                    drawCircle(
                        Color(0xFFF9A8D4),
                        radius = r * 0.16f,
                        center = Offset(fx + (kotlin.math.cos(a) * r * 0.18f).toFloat(), fy + (kotlin.math.sin(a) * r * 0.18f).toFloat())
                    )
                }
                drawCircle(Color(0xFFFACC15), radius = r * 0.11f, center = Offset(fx, fy))
            }
            "scarf" -> {
                drawRoundRect(
                    Color(0xFFEF4444),
                    topLeft = Offset(-r * 0.78f, r * 0.44f),
                    size = Size(r * 1.56f, r * 0.28f),
                    cornerRadius = CornerRadius(r * 0.14f, r * 0.14f)
                )
                drawRoundRect(
                    Color(0xFFDC2626),
                    topLeft = Offset(r * 0.24f, r * 0.54f),
                    size = Size(r * 0.26f, r * 0.50f),
                    cornerRadius = CornerRadius(r * 0.10f, r * 0.10f)
                )
            }
        }
    }
}

private fun DrawScope.drawTriangleEar(
    x1: Float, y1: Float, x2: Float, y2: Float, x3: Float, y3: Float,
    outerColor: Color, innerColor: Color
) {
    val outer = Path().apply {
        moveTo(x1, y1); lineTo(x2, y2); lineTo(x3, y3); close()
    }
    drawPath(outer, outerColor)
    val cx = (x1 + x2 + x3) / 3f
    val cy = (y1 + y2 + y3) / 3f
    val inner = Path().apply {
        moveTo(cx + (x1 - cx) * 0.55f, cy + (y1 - cy) * 0.55f)
        lineTo(cx + (x2 - cx) * 0.55f, cy + (y2 - cy) * 0.55f)
        lineTo(cx + (x3 - cx) * 0.55f, cy + (y3 - cy) * 0.55f)
        close()
    }
    drawPath(inner, innerColor)
}

private fun DrawScope.drawCuteFace(
    ink: Color,
    r: Float,
    happy: Boolean,
    offsetY: Float = 0f,
    dogNose: Boolean = false,
    drawMouth: Boolean = true,
    strokeW: Float = 3f,
) {
    // Sparkling eyes
    drawCircle(ink, radius = r * 0.11f, center = Offset(-r * 0.34f, -r * 0.10f + offsetY))
    drawCircle(Color.White, radius = r * 0.042f, center = Offset(-r * 0.37f, -r * 0.14f + offsetY))
    drawCircle(ink, radius = r * 0.11f, center = Offset(r * 0.34f, -r * 0.10f + offsetY))
    drawCircle(Color.White, radius = r * 0.042f, center = Offset(r * 0.31f, -r * 0.14f + offsetY))

    // Rosy blush cheeks
    drawOval(
        Color(0xFFFF8BA7).copy(alpha = 0.58f),
        topLeft = Offset(-r * 0.66f, r * 0.04f + offsetY),
        size = Size(r * 0.28f, r * 0.16f)
    )
    drawOval(
        Color(0xFFFF8BA7).copy(alpha = 0.58f),
        topLeft = Offset(r * 0.38f, r * 0.04f + offsetY),
        size = Size(r * 0.28f, r * 0.16f)
    )

    if (dogNose) {
        drawOval(ink, Offset(-r * 0.11f, r * 0.04f + offsetY), Size(r * 0.22f, r * 0.14f))
    }

    if (drawMouth) {
        val mouth = Path().apply {
            if (happy) {
                moveTo(-r * 0.16f, r * 0.22f + offsetY)
                quadraticTo(0f, r * 0.38f + offsetY, r * 0.16f, r * 0.22f + offsetY)
            } else {
                moveTo(-r * 0.12f, r * 0.26f + offsetY)
                lineTo(r * 0.12f, r * 0.26f + offsetY)
            }
        }
        drawPath(mouth, ink, style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round))
    }
}
