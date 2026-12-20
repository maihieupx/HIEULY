package com.vn.hieuly.feature.mood

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.MoodEntry
import com.vn.hieuly.core.model.MoodSlot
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.random.Random

/** Rigid-body circle inside the glass jar for real 2D bounce & roll physics. */
private class JarBody(
    val id: String,
    val entry: MoodEntry,
    val mood: MoodType,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var radius: Float,
    var angleDeg: Float,
    var angularVelDeg: Float,
)

private data class JarBounds(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float,
    val bodyTop: Float,
    val bodyBottom: Float,
    val cornerRadius: Float,
    val blobRadius: Float,
)

private fun computeJarBounds(canvasW: Float, canvasH: Float, density: Float): JarBounds {
    val dp = density
    val jarW = minOf(canvasW * 0.88f, 320f * dp)
    val jarH = minOf(canvasH * 0.90f, 380f * dp)
    val left = (canvasW - jarW) / 2f
    val top = (canvasH - jarH) / 2f + 10f * dp
    val bodyTop = top + 34f * dp
    val bodyBottom = top + jarH - 10f * dp
    val cornerR = jarW * 0.22f
    val blobR = (jarW / 10.6f).coerceIn(17f * dp, 26f * dp)
    return JarBounds(left, top, jarW, jarH, bodyTop, bodyBottom, cornerR, blobR)
}

@Composable
fun MoodJarScreen(
    user: UserProfile,
    couple: CoupleInfo,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val density = LocalDensity.current.density
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Hũ của mình, 1 = Hũ của người yêu
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var entries by remember { mutableStateOf<List<MoodEntry>>(emptyList()) }
    var selectedSlot by remember { mutableStateOf(MoodSlot.currentSlot()) }
    var selectedMood by remember { mutableStateOf<MoodType?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var inspectedEntry by remember { mutableStateOf<MoodEntry?>(null) }
    var isDropping by remember { mutableStateOf(false) }

    val todayIso = remember { LocalDate.now().toString() }
    val monthKey = remember(currentMonth) { currentMonth.format(DateTimeFormatter.ofPattern("yyyy-MM")) }
    val monthTitle = remember(currentMonth) { "Tháng ${currentMonth.monthValue}, ${currentMonth.year}" }
    val partnerNick = couple.partnerCoupleNickname(user.id)

    val myTodayEntries = remember(entries, user.id, todayIso) {
        entries.filter { it.userId == user.id && it.entryDate == todayIso }
    }
    val completedSlots = remember(myTodayEntries) {
        myTodayEntries.map { MoodSlot.fromKey(it.slot) }.toSet()
    }
    val remainingToday = (3 - completedSlots.size).coerceAtLeast(0)

    fun nextOpenSlot(after: MoodSlot): MoodSlot? =
        MoodSlot.entries.firstOrNull { it !in completedSlots && it != after }
            ?: MoodSlot.entries.firstOrNull { it !in completedSlots }

    fun refreshMoods() {
        scope.launch {
            container.api.getMoods(monthKey).onSuccess { list ->
                entries = list
                val todayDone = list.filter { it.userId == user.id && it.entryDate == todayIso }
                val doneSet = todayDone.map { MoodSlot.fromKey(it.slot) }.toSet()
                val slotToUse = if (selectedSlot !in doneSet) selectedSlot else MoodSlot.entries.firstOrNull { it !in doneSet }
                if (slotToUse != null) selectedSlot = slotToUse
                selectedMood = todayDone.lastOrNull()?.let { MoodType.fromKey(it.moodType) }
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

    // ---------- 2D Physics World State ----------
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val bodies = remember { mutableStateListOf<JarBody>() }
    var physicsTick by remember { mutableLongStateOf(0L) }
    var simActive by remember { mutableStateOf(false) }

    // Synchronize bodies when visible entries / tab / month / canvas size changes
    LaunchedEffect(visibleEntries, selectedTab, monthKey, canvasSize) {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) return@LaunchedEffect
        val bounds = computeJarBounds(canvasSize.width.toFloat(), canvasSize.height.toFloat(), density)
        val existingById = bodies.associateBy { it.id }

        // If tab or month changed completely (no overlap), rebuild settled positions cleanly
        val overlap = visibleEntries.any { it.id in existingById }
        if (!overlap && visibleEntries.isNotEmpty()) {
            bodies.clear()
            val usableW = (bounds.width - bounds.blobRadius * 2f - 28f * density).coerceAtLeast(bounds.blobRadius)
            val cols = (usableW / (bounds.blobRadius * 2.08f)).toInt().coerceAtLeast(3)
            visibleEntries.forEachIndexed { idx, entry ->
                val row = idx / cols
                val col = idx % cols
                val stagger = if (row % 2 == 1) bounds.blobRadius * 0.65f else 0f
                val bx = (bounds.left + bounds.blobRadius + 16f * density + col * bounds.blobRadius * 2.08f + stagger)
                    .coerceIn(bounds.left + bounds.blobRadius + 10f * density, bounds.left + bounds.width - bounds.blobRadius - 10f * density)
                val by = (bounds.bodyBottom - bounds.blobRadius - 14f * density - row * bounds.blobRadius * 1.95f)
                    .coerceAtLeast(bounds.bodyTop + bounds.blobRadius)
                bodies.add(
                    JarBody(
                        id = entry.id,
                        entry = entry,
                        mood = MoodType.fromKey(entry.moodType),
                        x = bx,
                        y = by,
                        vx = Random.nextFloat() * 40f - 20f,
                        vy = 0f,
                        radius = bounds.blobRadius,
                        angleDeg = entry.rotation,
                        angularVelDeg = 0f
                    )
                )
            }
            simActive = true
            return@LaunchedEffect
        }

        // Remove entries that no longer belong in this view
        bodies.removeAll { b -> visibleEntries.none { it.id == b.id } }

        // Spawn newly added entries right from the jar mouth with downward fall velocity + spin!
        var spawnedNew = false
        visibleEntries.forEach { entry ->
            val current = existingById[entry.id]
            if (current == null) {
                val centerX = bounds.left + bounds.width * 0.5f
                val spawnX = centerX + (entry.posX - 0.5f) * (bounds.width * 0.34f)
                val spawnY = bounds.bodyTop - bounds.blobRadius * 0.25f
                bodies.add(
                    JarBody(
                        id = entry.id,
                        entry = entry,
                        mood = MoodType.fromKey(entry.moodType),
                        x = spawnX,
                        y = spawnY,
                        vx = (Random.nextFloat() - 0.5f) * 280f * density,
                        vy = 180f * density,
                        radius = bounds.blobRadius,
                        angleDeg = Random.nextFloat() * 60f - 30f,
                        angularVelDeg = (Random.nextFloat() - 0.5f) * 320f
                    )
                )
                spawnedNew = true
            } else {
                current.radius = bounds.blobRadius
            }
        }
        if (spawnedNew) {
            simActive = true
        }
    }

    // Continuous physics loop driven by display vsync (auto-sleeps when blobs settle)
    LaunchedEffect(simActive, canvasSize) {
        if (!simActive || canvasSize.width <= 0 || canvasSize.height <= 0) return@LaunchedEffect
        val bounds = computeJarBounds(canvasSize.width.toFloat(), canvasSize.height.toFloat(), density)
        val gravity = 2050f * density
        val wallRestitution = 0.46f
        val ballRestitution = 0.40f
        val floorFriction = 0.88f
        val wallLeft = bounds.left + 8f * density
        val wallRight = bounds.left + bounds.width - 8f * density
        val floorY = bounds.bodyBottom - 10f * density
        val ceilingY = bounds.bodyTop + 6f * density
        val cornerR = bounds.cornerRadius

        var lastNanos = 0L
        var quietFrames = 0

        while (simActive) {
            withFrameNanos { frameNanos ->
                val rawDt = if (lastNanos == 0L) 1f / 60f else (frameNanos - lastNanos) / 1_000_000_000f
                lastNanos = frameNanos
                val frameDt = rawDt.coerceIn(0.004f, 0.024f)
                val substeps = 2
                val dt = frameDt / substeps

                repeat(substeps) {
                    // 1. Integrate gravity, velocity, rotation
                    for (b in bodies) {
                        b.vy += gravity * dt
                        b.vx *= 0.996f
                        b.vy *= 0.999f
                        b.angularVelDeg *= 0.988f
                        b.x += b.vx * dt
                        b.y += b.vy * dt
                        b.angleDeg += b.angularVelDeg * dt
                    }

                    // 2. Pairwise elastic circle-circle collisions (multiple solver passes)
                    repeat(4) {
                        val n = bodies.size
                        for (i in 0 until n) {
                            val a = bodies[i]
                            for (j in i + 1 until n) {
                                val b = bodies[j]
                                val dx = b.x - a.x
                                val dy = b.y - a.y
                                val dist = hypot(dx, dy)
                                val minDist = a.radius + b.radius
                                if (dist < minDist && dist > 0.0001f) {
                                    val nx = dx / dist
                                    val ny = dy / dist
                                    val overlap = (minDist - dist) * 0.50f
                                    a.x -= nx * overlap
                                    a.y -= ny * overlap
                                    b.x += nx * overlap
                                    b.y += ny * overlap

                                    val rvx = b.vx - a.vx
                                    val rvy = b.vy - a.vy
                                    val relNormal = rvx * nx + rvy * ny
                                    if (relNormal < 0f) {
                                        val jImp = -(1f + ballRestitution) * relNormal * 0.5f
                                        a.vx -= jImp * nx
                                        a.vy -= jImp * ny
                                        b.vx += jImp * nx
                                        b.vy += jImp * ny

                                        // Tangential friction & spin transfer so blobs roll off each other
                                        val tx = -ny
                                        val ty = nx
                                        val relTan = rvx * tx + rvy * ty
                                        val fImp = -relTan * 0.16f
                                        a.vx -= fImp * tx
                                        a.vy -= fImp * ty
                                        b.vx += fImp * tx
                                        b.vy += fImp * ty

                                        val spinDelta = (relTan / a.radius.coerceAtLeast(1f)) * (180f / PI.toFloat()) * 0.25f
                                        a.angularVelDeg += spinDelta
                                        b.angularVelDeg -= spinDelta
                                    }
                                } else if (dist <= 0.0001f) {
                                    a.x -= 1f
                                    b.x += 1f
                                }
                            }
                        }
                    }

                    // 3. Curved glass jar wall / floor / rounded-corner collision & rolling
                    for (b in bodies) {
                        // Left wall
                        if (b.x - b.radius < wallLeft) {
                            b.x = wallLeft + b.radius
                            if (b.vx < 0f) {
                                b.vx = -b.vx * wallRestitution
                                b.vy *= 0.94f
                                b.angularVelDeg = (b.vy / b.radius) * (180f / PI.toFloat()) * 0.65f
                            }
                        }
                        // Right wall
                        if (b.x + b.radius > wallRight) {
                            b.x = wallRight - b.radius
                            if (b.vx > 0f) {
                                b.vx = -b.vx * wallRestitution
                                b.vy *= 0.94f
                                b.angularVelDeg = -(b.vy / b.radius) * (180f / PI.toFloat()) * 0.65f
                            }
                        }
                        // Floor
                        if (b.y + b.radius > floorY) {
                            b.y = floorY - b.radius
                            if (b.vy > 0f) {
                                b.vy = if (abs(b.vy) < 42f * density) 0f else -b.vy * wallRestitution
                                b.vx *= floorFriction
                                // Realistic rolling angle velocity matching horizontal speed
                                b.angularVelDeg = (b.vx / b.radius) * (180f / PI.toFloat())
                            }
                        }
                        // Ceiling (allows newly spawned blob entering neck to fall smoothly inside)
                        if (b.y - b.radius < ceilingY && b.vy < 0f) {
                            b.y = ceilingY + b.radius
                            b.vy = -b.vy * 0.3f
                        }

                        // Rounded bottom-left corner arc
                        val lcX = wallLeft + cornerR
                        val lcY = floorY - cornerR
                        if (b.x < lcX && b.y > lcY) {
                            val dx = b.x - lcX
                            val dy = b.y - lcY
                            val dist = sqrt(dx * dx + dy * dy)
                            val maxR = cornerR - b.radius
                            if (dist > maxR && dist > 0.0001f) {
                                val nx = dx / dist
                                val ny = dy / dist
                                b.x = lcX + nx * maxR
                                b.y = lcY + ny * maxR
                                val vn = b.vx * nx + b.vy * ny
                                if (vn > 0f) {
                                    b.vx -= (1f + wallRestitution) * vn * nx
                                    b.vy -= (1f + wallRestitution) * vn * ny
                                    val tx = -ny
                                    val ty = nx
                                    val vt = b.vx * tx + b.vy * ty
                                    b.vx -= vt * 0.14f * tx
                                    b.vy -= vt * 0.14f * ty
                                    b.angularVelDeg = (vt / b.radius) * (180f / PI.toFloat())
                                }
                            }
                        }

                        // Rounded bottom-right corner arc
                        val rcX = wallRight - cornerR
                        val rcY = floorY - cornerR
                        if (b.x > rcX && b.y > rcY) {
                            val dx = b.x - rcX
                            val dy = b.y - rcY
                            val dist = sqrt(dx * dx + dy * dy)
                            val maxR = cornerR - b.radius
                            if (dist > maxR && dist > 0.0001f) {
                                val nx = dx / dist
                                val ny = dy / dist
                                b.x = rcX + nx * maxR
                                b.y = rcY + ny * maxR
                                val vn = b.vx * nx + b.vy * ny
                                if (vn > 0f) {
                                    b.vx -= (1f + wallRestitution) * vn * nx
                                    b.vy -= (1f + wallRestitution) * vn * ny
                                    val tx = -ny
                                    val ty = nx
                                    val vt = b.vx * tx + b.vy * ty
                                    b.vx -= vt * 0.14f * tx
                                    b.vy -= vt * 0.14f * ty
                                    b.angularVelDeg = -(vt / b.radius) * (180f / PI.toFloat())
                                }
                            }
                        }
                    }
                }

                // Trigger canvas redraw
                physicsTick++

                // Sleep when all blobs have settled
                val maxSpeed = bodies.maxOfOrNull { hypot(it.vx, it.vy) } ?: 0f
                if (maxSpeed < 10f * density) {
                    quietFrames++
                    if (quietFrames > 40) {
                        for (b in bodies) {
                            b.vx = 0f
                            b.vy = 0f
                            b.angularVelDeg = 0f
                        }
                        simActive = false
                    }
                } else {
                    quietFrames = 0
                }
            }
        }
    }

    fun shakeJar() {
        if (bodies.isEmpty()) return
        for (b in bodies) {
            b.vx += (Random.nextFloat() - 0.5f) * 900f * density
            b.vy -= (420f + Random.nextFloat() * 520f) * density
            b.angularVelDeg += (Random.nextFloat() - 0.5f) * 720f
        }
        simActive = true
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 96.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HieulyTopBar(title = "Hũ tâm trạng", onBack = onBack)

        Spacer(Modifier.height(2.dp))
        Text(
            text = "Hôm nay bạn thế nào?",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = palette.textPrimary
        )
        Text(
            text = if (remainingToday > 0) {
                "Còn $remainingToday/3 lần thả hôm nay (Sáng • Trưa • Tối)"
            } else {
                "Bạn đã thả đủ 3 lần hôm nay ❤️"
            },
            fontSize = 12.sp,
            color = palette.textSecondary
        )
        Spacer(Modifier.height(8.dp))

        // 3 Daily Slot Pills: Sáng | Trưa | Tối
        Row(
            modifier = Modifier
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MoodSlot.entries.forEach { slot ->
                val done = slot in completedSlots
                val active = selectedSlot == slot
                val bg = when {
                    active -> palette.accent
                    done -> Color(0xFF10B981).copy(alpha = 0.16f)
                    else -> Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.70f)
                }
                val fg = when {
                    active -> Color.White
                    done -> Color(0xFF0E9F6E)
                    else -> palette.textPrimary
                }
                Row(
                    modifier = Modifier
                        .background(bg, RoundedCornerShape(18.dp))
                        .border(
                            width = if (active) 0.dp else 1.dp,
                            color = if (done) Color(0xFF10B981).copy(alpha = 0.45f) else palette.stroke,
                            shape = RoundedCornerShape(18.dp)
                        )
                        .clickable {
                            selectedSlot = slot
                            if (done) statusText = "Buổi ${slot.labelVi} bạn đã thả rồi!"
                        }
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (done) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            tint = fg,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = slot.labelVi,
                        fontSize = 12.sp,
                        fontWeight = if (active || done) FontWeight.Bold else FontWeight.Medium,
                        color = fg
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // 5 Mood Selector Blobs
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
                        .clickable(enabled = !isDropping) {
                            if (completedSlots.size >= 3) {
                                statusText = "Hôm nay bạn đã thả đủ 3 lần (Sáng, Trưa, Tối) rồi!"
                                return@clickable
                            }
                            if (selectedSlot in completedSlots) {
                                val next = nextOpenSlot(selectedSlot)
                                if (next != null) {
                                    selectedSlot = next
                                    statusText = "Chuyển sang buổi ${next.labelVi} nhé — chạm lại để thả!"
                                }
                                return@clickable
                            }
                            selectedMood = mood
                            selectedTab = 0
                            isDropping = true
                            val targetSlot = selectedSlot
                            scope.launch {
                                val res = container.api.dropMood(mood.apiKey, "", todayIso, targetSlot.apiKey)
                                res.onSuccess { entry ->
                                    entries = entries + entry
                                    statusText = "Đã thả ${mood.labelVi} (${targetSlot.labelVi}) vào hũ!"
                                    val open = MoodSlot.entries.firstOrNull {
                                        it != targetSlot && it !in completedSlots
                                    }
                                    if (open != null) selectedSlot = open
                                }.onFailure { err ->
                                    statusText = err.message
                                }
                                isDropping = false
                            }
                        }
                        .padding(vertical = 2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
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
                        Canvas(modifier = Modifier.size(46.dp)) {
                            drawMoodBlob(mood, center, size.minDimension * 0.44f, isSelected)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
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

        Spacer(Modifier.height(8.dp))

        // Tabs: Hũ của mình | Hũ của [Partner]
        Row(
            modifier = Modifier.padding(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            MoodTab("Hũ của mình", selected = selectedTab == 0, onClick = { selectedTab = 0 })
            MoodTab("Hũ của $partnerNick", selected = selectedTab == 1, onClick = { selectedTab = 1 })
        }

        Spacer(Modifier.height(8.dp))

        // Month selector
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(palette.accentSoft.copy(alpha = 0.7f), CircleShape)
                    .clickable { currentMonth = currentMonth.minusMonths(1) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Tháng trước", tint = palette.accent)
            }
            Text(
                text = monthTitle,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = palette.textPrimary
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .background(palette.accentSoft.copy(alpha = 0.7f), CircleShape)
                    .clickable { currentMonth = currentMonth.plusMonths(1) },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Tháng sau", tint = palette.accent)
            }
        }

        // Glass Jar Canvas with REAL 2D Physics Blobs
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 24.dp)
                .onSizeChanged { canvasSize = it }
                .pointerInput(Unit) {
                    detectTapGestures { tap ->
                        val hit = bodies.lastOrNull { hypot(tap.x - it.x, tap.y - it.y) <= it.radius * 1.15f }
                        if (hit != null) {
                            inspectedEntry = hit.entry
                        } else {
                            // Tapping empty jar gives a playful bounce impulse!
                            shakeJar()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE")
                val tick = physicsTick

                val bounds = computeJarBounds(size.width, size.height, density)
                val jarW = bounds.width
                val jarH = bounds.height
                val left = bounds.left
                val top = bounds.top
                val bodyTop = bounds.bodyTop
                val bodyBottom = bounds.bodyBottom

                // Bottom soft shadow
                drawOval(
                    color = Color(0xFF4C3A7A).copy(alpha = 0.16f),
                    topLeft = Offset(left + jarW * 0.08f, top + jarH - 18.dp.toPx()),
                    size = Size(jarW * 0.84f, 26.dp.toPx())
                )

                // Jar body path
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
                    topLeft = Offset(left + jarW * 0.08f, bodyBottom - 44.dp.toPx()),
                    size = Size(jarW * 0.84f, 32.dp.toPx())
                )

                // Render physics-driven mood blobs (bouncing, colliding & rolling!)
                for (b in bodies) {
                    rotate(degrees = b.angleDeg, pivot = Offset(b.x, b.y)) {
                        drawMoodBlob(b.mood, Offset(b.x, b.y), b.radius, false)
                    }
                }

                // Glass outer outline & glossy side highlights
                drawPath(
                    path = jarPath,
                    color = Color.White.copy(alpha = 0.82f),
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.72f),
                    start = Offset(left + jarW * 0.10f, bodyTop + 74.dp.toPx()),
                    end = Offset(left + jarW * 0.10f, bodyBottom - 92.dp.toPx()),
                    strokeWidth = 7.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.55f),
                    start = Offset(left + jarW * 0.90f, bodyTop + 90.dp.toPx()),
                    end = Offset(left + jarW * 0.90f, bodyBottom - 88.dp.toPx()),
                    strokeWidth = 5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Pink lid band
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(Color(0xFFF3B3C7), Color(0xFFD888A1))),
                    topLeft = Offset(left + jarW * 0.10f, top + 18.dp.toPx()),
                    size = Size(jarW * 0.80f, 18.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                // Lid top disc
                drawOval(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFD7D6E8))),
                    topLeft = Offset(left + jarW * 0.11f, top + 6.dp.toPx()),
                    size = Size(jarW * 0.78f, 22.dp.toPx())
                )
                // Pearl knob
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, Color(0xFFBDBAD4)),
                        center = Offset(size.width / 2f - 4.dp.toPx(), top + 2.dp.toPx()),
                        radius = 16.dp.toPx()
                    ),
                    radius = 11.dp.toPx(),
                    center = Offset(size.width / 2f, top + 7.dp.toPx())
                )
            }
        }

        // Bottom row: status + Shake jar + Share jar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = statusText ?: "${visibleEntries.size} cảm xúc trong tháng",
                fontSize = 11.sp,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.86f),
                    shadowElevation = 3.dp,
                    modifier = Modifier.clickable { shakeJar() }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Text("Lắc hũ", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.88f),
                    shadowElevation = 4.dp,
                    modifier = Modifier.clickable {
                        shareMoodJarBitmap(context, monthTitle, if (selectedTab == 0) "Mình" else partnerNick, visibleEntries)
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                        Text("Chia sẻ hũ", color = palette.textPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }
            }
        }
    }

    inspectedEntry?.let { entry ->
        val mood = MoodType.fromKey(entry.moodType)
        val slot = MoodSlot.fromKey(entry.slot)
        AlertDialog(
            onDismissRequest = { inspectedEntry = null },
            title = { Text("Cảm xúc: ${mood.labelVi}") },
            text = { Text("Ngày: ${entry.entryDate}\nBuổi: ${slot.labelVi}\n${entry.note.ifBlank { "Không có ghi chú thêm" }}") },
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
        Spacer(Modifier.height(5.dp))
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
