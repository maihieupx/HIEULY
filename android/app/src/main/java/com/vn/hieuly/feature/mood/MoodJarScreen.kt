package com.vn.hieuly.feature.mood

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.MoodEntry
import com.vn.hieuly.core.model.MoodType
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.HieulyTopBar
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter

@Composable
fun MoodJarScreen(
    user: UserProfile,
    couple: CoupleInfo,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Hũ của mình, 1 = Hũ của người yêu
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var entries by remember { mutableStateOf<List<MoodEntry>>(emptyList()) }
    var selectedMood by remember { mutableStateOf<MoodType?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var inspectedEntry by remember { mutableStateOf<MoodEntry?>(null) }

    val monthKey = remember(currentMonth) { currentMonth.format(DateTimeFormatter.ofPattern("yyyy-MM")) }
    val monthTitle = remember(currentMonth) { "Tháng ${currentMonth.monthValue}, ${currentMonth.year}" }
    val partnerNick = couple.partnerCoupleNickname(user.id)

    fun refreshMoods() {
        scope.launch {
            container.api.getMoods(monthKey).onSuccess { list ->
                entries = list
                val latestMine = list.lastOrNull { it.userId == user.id && it.entryDate == LocalDate.now().toString() }
                selectedMood = latestMine?.let { MoodType.fromKey(it.moodType) }
            }
        }
    }

    LaunchedEffect(monthKey) { refreshMoods() }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "mood_dropped") refreshMoods()
        }
    }

    val visibleEntries = remember(entries, selectedTab, user.id) {
        if (selectedTab == 0) entries.filter { it.userId == user.id }
        else entries.filter { it.userId != user.id }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HieulyTopBar(title = "Hũ tâm trạng", onBack = onBack)

        Spacer(Modifier.height(4.dp))
        Text(
            text = "Hôm nay bạn thế nào?",
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = selectedMood?.let { "Bạn đã thả ${it.labelVi}" } ?: "Chạm vào cảm xúc để thả vào hũ",
            fontSize = 14.sp,
            color = palette.textSecondary
        )
        Spacer(Modifier.height(14.dp))

        // 5 Mood Selector Blobs matching screenshot
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            MoodType.entries.forEach { mood ->
                val isSelected = selectedMood == mood
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .weight(1f)
                        .clickable {
                            selectedMood = mood
                            selectedTab = 0
                            scope.launch {
                                val res = container.api.dropMood(mood.apiKey, "", LocalDate.now().toString())
                                res.onSuccess { entry ->
                                    entries = entries + entry
                                    statusText = "Đã thả ${mood.labelVi} vào hũ!"
                                }.onFailure { statusText = it.message }
                            }
                        }
                        .padding(vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .then(
                                if (isSelected) Modifier.shadow(
                                    elevation = 14.dp,
                                    shape = CircleShape,
                                    ambientColor = moodColor(mood),
                                    spotColor = moodColor(mood)
                                ) else Modifier
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(48.dp)) {
                            drawMoodBlob(mood, center, size.minDimension * 0.44f, isSelected)
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = mood.labelVi,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) palette.textPrimary else palette.textSecondary
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Tabs: Hũ của mình | Hũ của [Partner]
        Row(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            MoodTab("Hũ của mình", selected = selectedTab == 0, onClick = { selectedTab = 0 })
            MoodTab("Hũ của $partnerNick", selected = selectedTab == 1, onClick = { selectedTab = 1 })
        }

        Spacer(Modifier.height(12.dp))

        // Month selector
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(palette.accentSoft.copy(alpha = 0.7f), CircleShape)
                    .clickable { currentMonth = currentMonth.minusMonths(1) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Tháng trước", tint = palette.accent)
            }
            Text(
                text = monthTitle,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = palette.textPrimary
            )
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(palette.accentSoft.copy(alpha = 0.7f), CircleShape)
                    .clickable { currentMonth = currentMonth.plusMonths(1) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Tháng sau", tint = palette.accent)
            }
        }

        Spacer(Modifier.height(6.dp))

        // Glass Jar Canvas with pink lid, knob, specular reflections & mood blobs
        val dropProgress by animateFloatAsState(
            targetValue = visibleEntries.size.toFloat(),
            animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
            label = "jarDrop"
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 28.dp)
                .clickable {
                    visibleEntries.lastOrNull()?.let { inspectedEntry = it }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val jarW = minOf(size.width * 0.88f, 320.dp.toPx())
                val jarH = minOf(size.height * 0.90f, 390.dp.toPx())
                val left = (size.width - jarW) / 2f
                val top = (size.height - jarH) / 2f + 12.dp.toPx()

                // Bottom soft shadow
                drawOval(
                    color = Color(0xFF4C3A7A).copy(alpha = 0.16f),
                    topLeft = Offset(left + jarW * 0.08f, top + jarH - 18.dp.toPx()),
                    size = Size(jarW * 0.84f, 26.dp.toPx())
                )

                // Jar body path
                val bodyTop = top + 36.dp.toPx()
                val bodyBottom = top + jarH - 8.dp.toPx()
                val jarPath = Path().apply {
                    moveTo(left + jarW * 0.14f, bodyTop)
                    lineTo(left + jarW * 0.86f, bodyTop)
                    cubicTo(
                        left + jarW * 0.98f, bodyTop + 18.dp.toPx(),
                        left + jarW, bodyTop + 56.dp.toPx(),
                        left + jarW, bodyTop + 92.dp.toPx()
                    )
                    lineTo(left + jarW, bodyBottom - 54.dp.toPx())
                    cubicTo(
                        left + jarW, bodyBottom,
                        left + jarW * 0.80f, bodyBottom,
                        left + jarW * 0.50f, bodyBottom
                    )
                    cubicTo(
                        left + jarW * 0.20f, bodyBottom,
                        left, bodyBottom,
                        left, bodyBottom - 54.dp.toPx()
                    )
                    lineTo(left, bodyTop + 92.dp.toPx())
                    cubicTo(
                        left, bodyTop + 56.dp.toPx(),
                        left + jarW * 0.02f, bodyTop + 18.dp.toPx(),
                        left + jarW * 0.14f, bodyTop
                    )
                    close()
                }

                // Translucent glass fill
                drawPath(
                    path = jarPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.58f),
                            Color(0xFFEAE8F8).copy(alpha = 0.42f),
                            Color(0xFFD5D1EC).copy(alpha = 0.56f),
                        ),
                        startY = bodyTop,
                        endY = bodyBottom
                    )
                )

                // Inner rim floor oval
                drawOval(
                    color = Color(0xFF9C96BE).copy(alpha = 0.22f),
                    topLeft = Offset(left + jarW * 0.08f, bodyBottom - 46.dp.toPx()),
                    size = Size(jarW * 0.84f, 34.dp.toPx())
                )

                // Mood blobs settled inside the jar
                val cols = 4
                val blobR = (jarW / 10.5f).coerceIn(18.dp.toPx(), 28.dp.toPx())
                visibleEntries.forEachIndexed { idx, entry ->
                    val mood = MoodType.fromKey(entry.moodType)
                    val row = idx / cols
                    val col = idx % cols
                    val baseX = left + jarW * 0.20f + (col + (if (row % 2 == 1) 0.35f else 0f)) * (blobR * 2.05f)
                    val clampedX = baseX.coerceIn(left + blobR + 14.dp.toPx(), left + jarW - blobR - 14.dp.toPx())
                    val targetY = bodyBottom - blobR - 16.dp.toPx() - row * (blobR * 1.72f)
                    val animatedY = if (idx == visibleEntries.lastIndex) {
                        val frac = (dropProgress - idx).coerceIn(0f, 1f)
                        bodyTop + 30.dp.toPx() + (targetY - (bodyTop + 30.dp.toPx())) * frac
                    } else targetY

                    rotate(degrees = entry.rotation, pivot = Offset(clampedX, animatedY)) {
                        drawMoodBlob(mood, Offset(clampedX, animatedY), blobR, false)
                    }
                }

                // Glass outer outline & glossy side highlights
                drawPath(
                    path = jarPath,
                    color = Color.White.copy(alpha = 0.78f),
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.72f),
                    start = Offset(left + jarW * 0.10f, bodyTop + 78.dp.toPx()),
                    end = Offset(left + jarW * 0.10f, bodyBottom - 95.dp.toPx()),
                    strokeWidth = 7.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(left + jarW * 0.90f, bodyTop + 92.dp.toPx()),
                    end = Offset(left + jarW * 0.90f, bodyBottom - 90.dp.toPx()),
                    strokeWidth = 5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Pink lid band
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFF3B3C7), Color(0xFFD888A1))),
                    topLeft = Offset(left + jarW * 0.10f, top + 20.dp.toPx()),
                    size = Size(jarW * 0.80f, 18.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                // Lid top disc
                drawOval(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFD7D6E8))),
                    topLeft = Offset(left + jarW * 0.11f, top + 8.dp.toPx()),
                    size = Size(jarW * 0.78f, 22.dp.toPx())
                )
                // Pearl knob
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xFFBDBAD4)),
                        center = Offset(size.width / 2f - 4.dp.toPx(), top + 4.dp.toPx()),
                        radius = 16.dp.toPx()
                    ),
                    radius = 11.dp.toPx(),
                    center = Offset(size.width / 2f, top + 9.dp.toPx())
                )
            }
        }

        // Bottom row: dot indicator + Share jar button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = statusText ?: "${visibleEntries.size} cảm xúc trong tháng",
                fontSize = 12.sp,
                color = palette.textSecondary
            )
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.White.copy(alpha = 0.88f),
                shadowElevation = 4.dp,
                modifier = Modifier.clickable {
                    shareMoodJarBitmap(context, monthTitle, if (selectedTab == 0) "Mình" else partnerNick, visibleEntries)
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                    Text("Chia sẻ hũ", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }
    }

    inspectedEntry?.let { entry ->
        val mood = MoodType.fromKey(entry.moodType)
        AlertDialog(
            onDismissRequest = { inspectedEntry = null },
            title = { Text("Cảm xúc: ${mood.labelVi}") },
            text = { Text("Ngày: ${entry.entryDate}\n${entry.note.ifBlank { "Không có ghi chú thêm" }}") },
            confirmButton = {
                TextButton(onClick = { inspectedEntry = null }) { Text("Đóng") }
            }
        )
    }
}

@Composable
private fun MoodTab(title: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalHlyPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = title,
            fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) palette.accent else palette.textSecondary
        )
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 88.dp else 0.dp)
                .height(3.dp)
                .background(palette.accent, RoundedCornerShape(2.dp))
        )
    }
}

private fun moodColor(mood: MoodType): Color = when (mood) {
    MoodType.GREAT -> Color(0xFFFBD3EE)
    MoodType.KISS -> Color(0xFFF9D5D8)
    MoodType.NORMAL -> Color(0xFFF5E2B8)
    MoodType.TIRED -> Color(0xFF91D4FA)
    MoodType.ANGRY -> Color(0xFFF08D9A)
}

private fun DrawScope.drawMoodBlob(mood: MoodType, center: Offset, r: Float, glowing: Boolean) {
    if (glowing) {
        drawCircle(
            color = moodColor(mood).copy(alpha = 0.45f),
            radius = r * 1.30f,
            center = center
        )
    }
    translate(center.x, center.y) {
        val fill = moodColor(mood)
        when (mood) {
            MoodType.KISS -> {
                val heart = Path().apply {
                    moveTo(0f, r * 0.78f)
                    cubicTo(-r * 1.15f, r * 0.10f, -r * 1.05f, -r * 0.85f, 0f, -r * 0.30f)
                    cubicTo(r * 1.05f, -r * 0.85f, r * 1.15f, r * 0.10f, 0f, r * 0.78f)
                    close()
                }
                drawPath(heart, fill)
            }
            MoodType.NORMAL -> {
                drawRoundRect(
                    color = fill,
                    topLeft = Offset(-r * 0.92f, -r * 0.88f),
                    size = Size(r * 1.84f, r * 1.76f),
                    cornerRadius = CornerRadius(r * 0.62f, r * 0.62f)
                )
            }
            else -> {
                drawCircle(color = fill, radius = r, center = Offset.Zero)
            }
        }

        // Cute cheeks
        drawCircle(Color(0xFFFF8BA7).copy(alpha = 0.45f), radius = r * 0.16f, center = Offset(-r * 0.46f, r * 0.14f))
        drawCircle(Color(0xFFFF8BA7).copy(alpha = 0.45f), radius = r * 0.16f, center = Offset(r * 0.46f, r * 0.14f))

        // Eyes & expression
        val ink = Color(0xFF3E3550)
        val stroke = Stroke(width = r * 0.11f, cap = StrokeCap.Round)
        when (mood) {
            MoodType.GREAT -> {
                drawLine(ink, Offset(-r * 0.42f, -r * 0.16f), Offset(-r * 0.22f, -r * 0.04f), strokeWidth = r * 0.1f, cap = StrokeCap.Round)
                drawLine(ink, Offset(-r * 0.42f, r * 0.08f), Offset(-r * 0.22f, -r * 0.04f), strokeWidth = r * 0.1f, cap = StrokeCap.Round)
                drawLine(ink, Offset(r * 0.42f, -r * 0.16f), Offset(r * 0.22f, -r * 0.04f), strokeWidth = r * 0.1f, cap = StrokeCap.Round)
                drawLine(ink, Offset(r * 0.42f, r * 0.08f), Offset(r * 0.22f, -r * 0.04f), strokeWidth = r * 0.1f, cap = StrokeCap.Round)
                val smile = Path().apply {
                    moveTo(-r * 0.20f, r * 0.20f)
                    quadraticTo(0f, r * 0.48f, r * 0.20f, r * 0.20f)
                }
                drawPath(smile, ink, style = stroke)
            }
            MoodType.KISS -> {
                drawCircle(ink, radius = r * 0.08f, center = Offset(-r * 0.28f, -r * 0.10f))
                drawCircle(ink, radius = r * 0.08f, center = Offset(r * 0.28f, -r * 0.10f))
                val kiss = Path().apply {
                    moveTo(0f, r * 0.08f)
                    quadraticTo(r * 0.18f, r * 0.16f, 0f, r * 0.24f)
                    quadraticTo(r * 0.18f, r * 0.32f, 0f, r * 0.40f)
                }
                drawPath(kiss, ink, style = stroke)
            }
            MoodType.NORMAL -> {
                drawCircle(ink, radius = r * 0.07f, center = Offset(-r * 0.26f, -r * 0.08f))
                drawCircle(ink, radius = r * 0.07f, center = Offset(r * 0.26f, -r * 0.08f))
                drawLine(ink, Offset(-r * 0.10f, r * 0.24f), Offset(r * 0.12f, r * 0.24f), strokeWidth = r * 0.09f, cap = StrokeCap.Round)
            }
            MoodType.TIRED -> {
                drawLine(ink, Offset(-r * 0.42f, -r * 0.06f), Offset(-r * 0.18f, -r * 0.14f), strokeWidth = r * 0.1f, cap = StrokeCap.Round)
                drawLine(ink, Offset(r * 0.18f, -r * 0.14f), Offset(r * 0.42f, -r * 0.06f), strokeWidth = r * 0.1f, cap = StrokeCap.Round)
                val sad = Path().apply {
                    moveTo(-r * 0.20f, r * 0.34f)
                    quadraticTo(0f, r * 0.12f, r * 0.20f, r * 0.34f)
                }
                drawPath(sad, ink, style = stroke)
            }
            MoodType.ANGRY -> {
                drawLine(ink, Offset(-r * 0.44f, -r * 0.20f), Offset(-r * 0.16f, -r * 0.02f), strokeWidth = r * 0.1f, cap = StrokeCap.Round)
                drawLine(ink, Offset(r * 0.44f, -r * 0.20f), Offset(r * 0.16f, -r * 0.02f), strokeWidth = r * 0.1f, cap = StrokeCap.Round)
                val frown = Path().apply {
                    moveTo(-r * 0.18f, r * 0.34f)
                    quadraticTo(0f, r * 0.16f, r * 0.18f, r * 0.34f)
                }
                drawPath(frown, ink, style = stroke)
            }
        }
    }
}

private fun shareMoodJarBitmap(context: Context, monthTitle: String, ownerName: String, entries: List<MoodEntry>) {
    runCatching {
        val bmp = Bitmap.createBitmap(720, 900, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        c.drawColor(android.graphics.Color.parseColor("#EFE9FD"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = android.graphics.Color.parseColor("#2A2242")
        p.textSize = 44f
        p.textAlign = Paint.Align.CENTER
        p.isFakeBoldText = true
        c.drawText("Hũ tâm trạng • $ownerName", 360f, 110f, p)
        p.textSize = 30f
        p.isFakeBoldText = false
        c.drawText("$monthTitle (${entries.size} cảm xúc)", 360f, 160f, p)

        p.color = android.graphics.Color.argb(140, 255, 255, 255)
        c.drawRoundRect(RectF(140f, 230f, 580f, 770f), 90f, 90f, p)

        val colors = mapOf(
            "great" to "#FBD3EE", "kiss" to "#F9D5D8", "normal" to "#F5E2B8",
            "tired" to "#91D4FA", "angry" to "#F08D9A"
        )
        entries.forEachIndexed { i, e ->
            p.color = android.graphics.Color.parseColor(colors[e.moodType] ?: "#FBD3EE")
            val cx = 210f + (i % 4) * 95f
            val cy = 700f - (i / 4) * 85f
            c.drawCircle(cx, cy, 38f, p)
        }

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "hieuly_mood_jar.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Hũ tâm trạng HIEULY - $monthTitle")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(share, "Chia sẻ hũ tâm trạng"))
    }
}
