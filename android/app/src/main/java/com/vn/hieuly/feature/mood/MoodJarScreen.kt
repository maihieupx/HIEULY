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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.vn.hieuly.core.notifications.MoodJarReminder
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt
import kotlin.random.Random

/** Plain mutable rigid-body (no Compose snapshot overhead inside the 60/120fps physics loop!). */
private class JarBody(
    var id: String,
    var entry: MoodEntry,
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

private fun computeJarBounds(
    canvasW: Float,
    canvasH: Float,
    density: Float,
    isMonthMode: Boolean,
    itemCount: Int = 1,
): JarBounds {
    val jarW = if (isMonthMode) {
        minOf(canvasW * 0.93f, 348f * density)
    } else {
        minOf(canvasW * 0.88f, 326f * density)
    }
    val jarH = if (isMonthMode) {
        minOf(canvasH * 0.95f, 396f * density)
    } else {
        minOf(canvasH * 0.93f, 385f * density)
    }
    val left = (canvasW - jarW) / 2f
    val top = (canvasH - jarH) / 2f + 5f * density
    val bodyTop = top + 28f * density
    val bodyBottom = top + jarH - 8f * density
    val cornerR = if (isMonthMode) jarW * 0.16f else jarW * 0.22f

    val innerW = (jarW - 16f * density).coerceAtLeast(60f * density)
    val innerH = (bodyBottom - bodyTop - 16f * density).coerceAtLeast(60f * density)

    val blobR = if (!isMonthMode) {
        // Hũ ngày (tối đa 6 icon của 2 người): icon to tròn, biểu cảm rõ nét!
        minOf(innerW * 0.12f, innerH * 0.145f)
            .coerceIn(20f * density, 31f * density)
    } else {
        // Hũ tháng: icon tự co giãn theo số lượng thực tế trong tháng!
        // Ít icon → to tròn căng đầy; càng nhiều → nhỏ dần đều để chứa trọn 186 icon (31 ngày × 2 người × 3 buổi)
        // và luôn lấp ~80% chiều cao bình (còn ~20% phía trên để lắc & thả nảy).
        val maxMonthR = minOf(innerW * 0.135f, innerH * 0.132f)
        com.vn.hieuly.feature.extras.MoodJarPacker.computeMonthRadius(
            itemCount = itemCount.coerceAtLeast(1),
            innerW = innerW,
            innerH = innerH,
            cornerR = cornerR,
            maxR = maxMonthR,
            targetFillFrac = 0.80f,
            stepXFactor = 2.04f,
            rowStepYFactor = 1.78f,
            wallPad = 2f * density,
            bottomPad = 2f * density,
        )
    }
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

    val today = remember { LocalDate.now() }
    val todayIso = remember { today.toString() }
    val dateFmt = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy") }
    val monthFmt = remember { DateTimeFormatter.ofPattern("yyyy-MM") }

    var viewMode by remember { mutableStateOf("day") } // "day" = Theo ngày, "month" = Cả tháng
    var selectedDate by remember { mutableStateOf(today) }
    val initialMonthKey = remember { YearMonth.from(today).format(monthFmt) }
    var entries by remember { mutableStateOf(container.cachedMoodsByMonth[initialMonthKey] ?: emptyList()) }
    var currentHour by remember { mutableIntStateOf(java.time.LocalTime.now().hour) }
    var selectedSlot by remember { mutableStateOf(MoodSlot.currentSlot(currentHour)) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(30_000L)
            currentHour = java.time.LocalTime.now().hour
        }
    }
    var selectedMood by remember { mutableStateOf<MoodType?>(null) }
    var statusText by remember { mutableStateOf<String?>(null) }
    var inspectedEntry by remember { mutableStateOf<MoodEntry?>(null) }
    var showHistoryDialog by remember { mutableStateOf(false) }

    val activeMonth = remember(selectedDate) { YearMonth.from(selectedDate) }
    val monthKey = remember(activeMonth) { activeMonth.format(monthFmt) }
    val monthTitle = remember(activeMonth) { "Tháng ${activeMonth.monthValue}, ${activeMonth.year}" }
    val dateTitle = remember(selectedDate, today) {
        if (selectedDate == today) "Hôm nay • ${selectedDate.format(dateFmt)}"
        else if (selectedDate == today.minusDays(1)) "Hôm qua • ${selectedDate.format(dateFmt)}"
        else selectedDate.format(dateFmt)
    }
    val myNick = when {
        user.isMale -> "Hiếu"
        user.isFemale -> "Ly"
        else -> couple.myCoupleNickname(user.id)
    }
    val partnerNick = when {
        user.isMale -> "Ly"
        user.isFemale -> "Hiếu"
        else -> couple.partnerCoupleNickname(user.id)
    }

    val myTodayEntries = remember(entries, user.id, todayIso) {
        entries.filter { it.userId == user.id && it.entryDate == todayIso }
    }
    val selectedDateIso = remember(selectedDate) { selectedDate.toString() }
    val isViewingToday = selectedDate == today
    val displayedMyEntries = remember(entries, user.id, selectedDateIso) {
        entries.filter { it.userId == user.id && it.entryDate == selectedDateIso }
    }
    val displayedPartnerEntries = remember(entries, user.id, selectedDateIso) {
        entries.filter { it.userId != user.id && it.entryDate == selectedDateIso }
    }
    val completedSlots = remember(myTodayEntries) {
        myTodayEntries.map { MoodSlot.fromKey(it.slot) }.toSet()
    }
    val remainingToday = (3 - completedSlots.size).coerceAtLeast(0)

    val isMonthMode = viewMode == "month"

    fun refreshMoods() {
        val cached = container.cachedMoodsByMonth[monthKey]
        if (cached != null) {
            entries = cached
        }
        scope.launch {
            container.api.getMoods(monthKey).onSuccess { list ->
                // Preserve any in-flight optimistic temp drops
                val temps = entries.filter { it.id.startsWith("temp_") }
                val merged = list + temps.filter { t -> list.none { it.entryDate == t.entryDate && it.slot == t.slot && it.userId == t.userId } }
                entries = merged
                container.cachedMoodsByMonth[monthKey] = merged

                // Only sync Today's reminders & Home-Screen Widget when loaded month IS the current month!
                if (monthKey == todayIso.take(7)) {
                    val todayDone = merged.filter { it.userId == user.id && it.entryDate == todayIso }
                    MoodJarReminder.syncDoneSlotsFromServerList(context, user.id, todayIso, merged)
                    com.vn.hieuly.feature.extras.WidgetStore.saveTodayMoods(context, todayIso, merged)
                    container.appScope.launch {
                        com.vn.hieuly.feature.extras.WidgetStore.refreshMoodWidgetOnly(context)
                    }
                    val doneSet = todayDone.map { MoodSlot.fromKey(it.slot) }.toSet()
                    if (selectedSlot in doneSet) {
                        MoodSlot.entries.firstOrNull { it !in doneSet && it.isUnlocked(currentHour) }?.let { selectedSlot = it }
                            ?: MoodSlot.entries.firstOrNull { it !in doneSet }?.let { selectedSlot = it }
                    }
                    selectedMood = todayDone.lastOrNull()?.let { MoodType.fromKey(it.moodType) }
                }
            }
        }
    }

    LaunchedEffect(monthKey) { refreshMoods() }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "mood_dropped" && env.senderId != user.id) refreshMoods()
        }
    }

    // 1 shared jar containing BOTH partners' mood entries!
    val visibleEntries = remember(entries, viewMode, selectedDate) {
        if (viewMode == "day") {
            val iso = selectedDate.toString()
            entries.filter { it.entryDate == iso }
        } else {
            entries
        }
    }

    // ---------- Zero-Lag 2D Physics Engine (plain ArrayList — zero snapshot churn!) ----------
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    val bodies = remember { ArrayList<JarBody>() }
    var lastViewSignature by remember { mutableStateOf("") }
    var physicsTick by remember { mutableIntStateOf(0) }
    var simActive by remember { mutableStateOf(false) }

    // Reusable paths to avoid per-frame GC churn
    val jarPath = remember { Path() }
    val tempPath = remember { Path() }

    fun spawnBodyAtMouth(entry: MoodEntry, bounds: JarBounds) {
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
                vx = (Random.nextFloat() - 0.5f) * 320f * density,
                vy = 260f * density,
                radius = bounds.blobRadius,
                angleDeg = Random.nextFloat() * 50f - 25f,
                angularVelDeg = (Random.nextFloat() - 0.5f) * 420f
            )
        )
        simActive = true
        physicsTick++
    }

    // Sync bodies when switching date/mode (Hũ ngày <-> Hũ tháng) or receiving remote entries
    LaunchedEffect(visibleEntries, viewMode, selectedDate, canvasSize) {
        if (canvasSize.width <= 0 || canvasSize.height <= 0) return@LaunchedEffect
        val bounds = computeJarBounds(
            canvasSize.width.toFloat(),
            canvasSize.height.toFloat(),
            density,
            isMonthMode = viewMode == "month",
            itemCount = visibleEntries.size,
        )
        val viewSig = "$viewMode|$selectedDate|${canvasSize.width}x${canvasSize.height}"

        if (viewSig != lastViewSignature) {
            lastViewSignature = viewSig
            bodies.clear()
            val r = bounds.blobRadius
            val wallLeft = bounds.left + 8f * density
            val wallRight = bounds.left + bounds.width - 8f * density
            val ceilingY = bounds.bodyTop + 6f * density
            val floorY = bounds.bodyBottom - 10f * density
            val slots = com.vn.hieuly.feature.extras.MoodJarPacker.computeHexSlots(
                r = r,
                itemCount = visibleEntries.size,
                left = wallLeft,
                top = ceilingY,
                width = (wallRight - wallLeft).coerceAtLeast(10f * density),
                height = (floorY - ceilingY).coerceAtLeast(10f * density),
                cornerR = bounds.cornerRadius,
                stepXFactor = 2.04f,
                rowStepYFactor = 1.78f,
                wallPad = 2f * density,
                bottomPad = 2f * density,
            )
            visibleEntries.forEachIndexed { idx, entry ->
                val slot = slots.getOrNull(idx) ?: return@forEachIndexed
                bodies.add(
                    JarBody(
                        id = entry.id,
                        entry = entry,
                        mood = MoodType.fromKey(entry.moodType),
                        x = slot.x,
                        y = slot.y,
                        vx = 0f,
                        vy = 0f,
                        radius = r,
                        angleDeg = entry.rotation,
                        angularVelDeg = 0f
                    )
                )
            }
            physicsTick++
            return@LaunchedEffect
        }

        // Smoothly resize existing icons when monthly count grows/shrinks so the jar stays ~80% full with zero overflow!
        var radiusChanged = false
        for (b in bodies) {
            if (abs(b.radius - bounds.blobRadius) > 0.25f * density) {
                b.radius = bounds.blobRadius
                radiusChanged = true
            }
        }

        // Remove bodies whose entry disappeared (e.g. failed optimistic drop)
        val validIds = visibleEntries.mapTo(HashSet()) { it.id }
        val removed = bodies.removeAll { it.id !in validIds }
        if (removed || radiusChanged) {
            simActive = true
            physicsTick++
        }

        // Spawn any new entry not yet in bodies
        val bodyIds = bodies.mapTo(HashSet()) { it.id }
        visibleEntries.forEach { entry ->
            if (entry.id !in bodyIds) {
                spawnBodyAtMouth(entry, bounds)
            }
        }
    }

    // Ultra-smooth 60/120fps physics loop (ZERO Compose state allocation per iteration!)
    LaunchedEffect(simActive, canvasSize, isMonthMode) {
        if (!simActive || canvasSize.width <= 0 || canvasSize.height <= 0) return@LaunchedEffect
        val bounds = computeJarBounds(
            canvasSize.width.toFloat(),
            canvasSize.height.toFloat(),
            density,
            isMonthMode = isMonthMode,
            itemCount = bodies.size.coerceAtLeast(1),
        )
        val gravity = 2400f * density
        val wallRestitution = 0.50f
        val ballRestitution = 0.42f
        val floorFriction = 0.89f
        val wallLeft = bounds.left + 8f * density
        val wallRight = bounds.left + bounds.width - 8f * density
        val floorY = bounds.bodyBottom - 10f * density
        val ceilingY = bounds.bodyTop + 4f * density
        val cornerR = bounds.cornerRadius
        val radToDeg = (180.0 / PI).toFloat()

        var lastNanos = 0L
        var quietFrames = 0

        while (simActive) {
            withFrameNanos { frameNanos ->
                val rawDt = if (lastNanos == 0L) 1f / 60f else (frameNanos - lastNanos) * 1e-9f
                lastNanos = frameNanos
                val frameDt = rawDt.coerceIn(0.004f, 0.022f)
                val dt = frameDt * 0.5f // 2 substeps
                val n = bodies.size

                repeat(2) {
                    var i = 0
                    while (i < n) {
                        val b = bodies[i]
                        b.vy += gravity * dt
                        b.vx *= 0.996f
                        b.vy *= 0.999f
                        b.angularVelDeg *= 0.988f
                        b.x += b.vx * dt
                        b.y += b.vy * dt
                        b.angleDeg += b.angularVelDeg * dt
                        i++
                    }

                    // 3 solver passes for crisp stacking & rolling without lag
                    repeat(3) {
                        var aIdx = 0
                        while (aIdx < n) {
                            val a = bodies[aIdx]
                            var bIdx = aIdx + 1
                            while (bIdx < n) {
                                val b = bodies[bIdx]
                                val dx = b.x - a.x
                                val dy = b.y - a.y
                                val minDist = a.radius + b.radius
                                val distSq = dx * dx + dy * dy
                                if (distSq < minDist * minDist && distSq > 0.0001f) {
                                    val dist = sqrt(distSq)
                                    val inv = 1f / dist
                                    val nx = dx * inv
                                    val ny = dy * inv
                                    val overlap = (minDist - dist) * 0.5f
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

                                        val tx = -ny
                                        val ty = nx
                                        val relTan = rvx * tx + rvy * ty
                                        val fImp = -relTan * 0.14f
                                        a.vx -= fImp * tx
                                        a.vy -= fImp * ty
                                        b.vx += fImp * tx
                                        b.vy += fImp * ty

                                        val spin = (relTan / a.radius) * radToDeg * 0.22f
                                        a.angularVelDeg += spin
                                        b.angularVelDeg -= spin
                                    }
                                }
                                bIdx++
                            }
                            aIdx++
                        }
                    }

                    // Jar wall / floor / curved corner collision + rolling
                    i = 0
                    while (i < n) {
                        val b = bodies[i]
                        if (b.x - b.radius < wallLeft) {
                            b.x = wallLeft + b.radius
                            if (b.vx < 0f) {
                                b.vx = -b.vx * wallRestitution
                                b.vy *= 0.94f
                                b.angularVelDeg = (b.vy / b.radius) * radToDeg * 0.65f
                            }
                        } else if (b.x + b.radius > wallRight) {
                            b.x = wallRight - b.radius
                            if (b.vx > 0f) {
                                b.vx = -b.vx * wallRestitution
                                b.vy *= 0.94f
                                b.angularVelDeg = -(b.vy / b.radius) * radToDeg * 0.65f
                            }
                        }
                        if (b.y + b.radius > floorY) {
                            b.y = floorY - b.radius
                            if (b.vy > 0f) {
                                b.vy = if (abs(b.vy) < 40f * density) 0f else -b.vy * wallRestitution
                                b.vx *= floorFriction
                                b.angularVelDeg = (b.vx / b.radius) * radToDeg
                            }
                        } else if (b.y - b.radius < ceilingY && b.vy < 0f) {
                            b.y = ceilingY + b.radius
                            b.vy = -b.vy * 0.3f
                        }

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
                                    b.angularVelDeg = (vt / b.radius) * radToDeg
                                }
                            }
                        }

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
                                    b.angularVelDeg = -(vt / b.radius) * radToDeg
                                }
                            }
                        }
                        i++
                    }
                }

                // Single state write per frame -> silky smooth!
                physicsTick++

                var maxSpd = 0f
                for (k in 0 until n) {
                    val s = hypot(bodies[k].vx, bodies[k].vy)
                    if (s > maxSpd) maxSpd = s
                }
                if (maxSpd < 10f * density) {
                    quietFrames++
                    if (quietFrames > 28) {
                        for (k in 0 until n) {
                            bodies[k].vx = 0f
                            bodies[k].vy = 0f
                            bodies[k].angularVelDeg = 0f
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
            b.vx += (Random.nextFloat() - 0.5f) * 950f * density
            b.vy -= (460f + Random.nextFloat() * 520f) * density
            b.angularVelDeg += (Random.nextFloat() - 0.5f) * 760f
        }
        simActive = true
        physicsTick++
    }

    fun dropMoodOptimistic(mood: MoodType) {
        val nowHour = java.time.LocalTime.now().hour
        currentHour = nowHour
        if (completedSlots.size >= 3) {
            statusText = "Hôm nay bạn đã thả đủ 3 lần (Sáng, Trưa, Tối) rồi!"
            return
        }
        if (selectedSlot in completedSlots) {
            val nextUnlocked = MoodSlot.entries.firstOrNull { it !in completedSlots && it.isUnlocked(nowHour) }
            if (nextUnlocked != null) {
                selectedSlot = nextUnlocked
                statusText = "Chuyển sang buổi ${nextUnlocked.labelVi} — chạm lại để thả!"
            } else {
                val nextLocked = MoodSlot.entries.firstOrNull { it !in completedSlots }
                if (nextLocked != null) {
                    selectedSlot = nextLocked
                    statusText = "Buổi ${nextLocked.labelVi} chỉ được thả sau ${nextLocked.minHour}:00!"
                }
            }
            return
        }
        if (!selectedSlot.isUnlocked(nowHour)) {
            statusText = "Buổi ${selectedSlot.labelVi} chỉ được thả sau ${selectedSlot.minHour}:00!"
            return
        }

        val targetSlot = selectedSlot
        val tempId = "temp_${System.nanoTime()}"
        val posX = 0.25f + Random.nextFloat() * 0.50f
        val tempEntry = MoodEntry(
            id = tempId,
            coupleId = couple.id,
            userId = user.id,
            moodType = mood.apiKey,
            slot = targetSlot.apiKey,
            note = "",
            entryDate = todayIso,
            monthKey = todayIso.take(7),
            posX = posX,
            rotation = Random.nextFloat() * 48f - 24f,
            createdAt = System.currentTimeMillis()
        )

        // Instant UI + Physics spawn on the VERY SAME FRAME (0ms lag!)
        selectedMood = mood
        if (selectedDate != today) selectedDate = today
        val updatedEntries = entries + tempEntry
        entries = updatedEntries
        if (canvasSize.width > 0 && canvasSize.height > 0) {
            val newVisibleCount = if (viewMode == "month") {
                updatedEntries.size
            } else {
                updatedEntries.count { it.entryDate == todayIso }
            }
            val bounds = computeJarBounds(
                canvasSize.width.toFloat(),
                canvasSize.height.toFloat(),
                density,
                isMonthMode = viewMode == "month",
                itemCount = newVisibleCount,
            )
            // Resize existing bodies in-place on the exact same frame when monthly jar shrinks to accommodate the new drop!
            for (b in bodies) b.radius = bounds.blobRadius
            spawnBodyAtMouth(tempEntry, bounds)
        }
        statusText = "Đã thả ${mood.labelVi} (${targetSlot.labelVi})!"
        MoodSlot.entries.firstOrNull { it != targetSlot && it !in completedSlots && it.isUnlocked(nowHour) }?.let { selectedSlot = it }
            ?: MoodSlot.entries.firstOrNull { it != targetSlot && it !in completedSlots }?.let { selectedSlot = it }

        // Persist to Cloudflare D1 asynchronously in background
        scope.launch {
            container.api.dropMood(mood.apiKey, "", todayIso, targetSlot.apiKey)
                .onSuccess { serverEntry ->
                    // Swap temp ID in place without restarting physics body!
                    bodies.firstOrNull { it.id == tempId }?.let {
                        it.id = serverEntry.id
                        it.entry = serverEntry
                    }
                    val synced = entries.map { if (it.id == tempId) serverEntry else it }
                    entries = synced
                    container.cachedMoodsByMonth[todayIso.take(7)] = synced
                    MoodJarReminder.markSlotDone(context, user.id, todayIso, targetSlot.apiKey)
                    com.vn.hieuly.feature.extras.WidgetStore.saveTodayMoods(context, todayIso, synced)
                    container.appScope.launch {
                        com.vn.hieuly.feature.extras.WidgetStore.refreshMoodWidgetOnly(context)
                    }
                }
                .onFailure { err ->
                    bodies.removeAll { it.id == tempId }
                    entries = entries.filterNot { it.id == tempId }
                    selectedSlot = targetSlot
                    statusText = err.message ?: "Không lưu được, thử lại nhé!"
                    physicsTick++
                }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(bottom = 100.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        HieulyTopBar(
            title = "Hũ tâm trạng",
            onBack = onBack,
            actions = {
                GlassCircleIconButton(onClick = { showHistoryDialog = true }) {
                    Icon(Icons.Default.History, contentDescription = "Lịch sử từng ngày", tint = palette.accent, modifier = Modifier.size(20.dp))
                }
            }
        )

        // 2 Daily Slot Bars (Liquid Glass): Row 1 = myNick (Hiếu/Ly), Row 2 = partnerNick (Ly/Hiếu)
        // Once a mood is dropped for a slot, display the dropped mood icon right there instead of "Sáng/Trưa/Tối"!
        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            cornerRadius = 22.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Row 1: Mình
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = myNick,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(50.dp)
                    )
                    MoodSlot.entries.forEach { slot ->
                        val droppedEntry = displayedMyEntries.lastOrNull { MoodSlot.fromKey(it.slot) == slot }
                        val done = droppedEntry != null
                        val unlocked = isViewingToday && slot.isUnlocked(currentHour)
                        val showLock = isViewingToday && !slot.isUnlocked(currentHour) && !done
                        val active = isViewingToday && selectedSlot == slot && !done
                        val bg = when {
                            done -> moodColor(MoodType.fromKey(droppedEntry.moodType)).copy(alpha = 0.22f)
                            active && unlocked -> palette.accent
                            active && !unlocked -> palette.textSecondary.copy(alpha = 0.22f)
                            else -> Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.45f)
                        }
                        val fg = when {
                            active && unlocked -> Color.White
                            showLock || !isViewingToday -> palette.textSecondary
                            else -> palette.textPrimary
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .background(bg, RoundedCornerShape(14.dp))
                                .clickable {
                                    currentHour = java.time.LocalTime.now().hour
                                    if (isViewingToday) {
                                        selectedSlot = slot
                                        when {
                                            done -> {
                                                val m = MoodType.fromKey(droppedEntry.moodType)
                                                statusText = "Buổi ${slot.labelVi} bạn đã thả ${m.labelVi}!"
                                            }
                                            !slot.isUnlocked(currentHour) -> statusText = "Buổi ${slot.labelVi} chỉ được thả sau ${slot.minHour}:00!"
                                        }
                                    } else {
                                        statusText = if (done) {
                                            val m = MoodType.fromKey(droppedEntry.moodType)
                                            "${selectedDate.format(dateFmt)} • ${slot.labelVi}: bạn đã thả ${m.labelVi}!"
                                        } else {
                                            "${selectedDate.format(dateFmt)} • ${slot.labelVi}: bạn chưa thả."
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                val droppedMood = MoodType.fromKey(droppedEntry.moodType)
                                Canvas(modifier = Modifier.size(26.dp)) {
                                    drawMoodBlob(droppedMood, center, size.minDimension * 0.44f, true, tempPath)
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    if (showLock) {
                                        Icon(Icons.Default.Lock, contentDescription = null, tint = fg, modifier = Modifier.size(11.dp))
                                    }
                                    val label = if (showLock) "${slot.labelVi} (${slot.minHour}h)" else slot.labelVi
                                    Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = fg, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }

                // Row 2: Người yêu
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = partnerNick,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.width(50.dp)
                    )
                    MoodSlot.entries.forEach { slot ->
                        val droppedEntry = displayedPartnerEntries.lastOrNull { MoodSlot.fromKey(it.slot) == slot }
                        val done = droppedEntry != null
                        val bg = if (done) {
                            moodColor(MoodType.fromKey(droppedEntry.moodType)).copy(alpha = 0.20f)
                        } else {
                            Color.White.copy(alpha = if (palette.isDark) 0.06f else 0.32f)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(34.dp)
                                .background(bg, RoundedCornerShape(14.dp))
                                .clickable {
                                    val prefix = if (isViewingToday) "" else "${selectedDate.format(dateFmt)} • "
                                    if (done) {
                                        val m = MoodType.fromKey(droppedEntry.moodType)
                                        statusText = "${prefix}Buổi ${slot.labelVi} $partnerNick đã thả ${m.labelVi}!"
                                    } else {
                                        statusText = "${prefix}Buổi ${slot.labelVi} $partnerNick chưa thả tâm trạng."
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (done) {
                                val droppedMood = MoodType.fromKey(droppedEntry.moodType)
                                Canvas(modifier = Modifier.size(26.dp)) {
                                    drawMoodBlob(droppedMood, center, size.minDimension * 0.44f, true, tempPath)
                                }
                            } else {
                                Text(
                                    text = slot.labelVi,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.textSecondary.copy(alpha = 0.72f),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // 16 Mood Selector Blobs: 2-row kawaii tray (5 untouched originals first on Row 1 + 11 new basic moods)
        val topRowMoods = remember {
            listOf(
                MoodType.KISS, MoodType.GREAT, MoodType.NORMAL, MoodType.TIRED,
                MoodType.ANGRY, MoodType.HAPPY, MoodType.LOVING, MoodType.EXCITED,
            )
        }
        val bottomRowMoods = remember {
            listOf(
                MoodType.SHY, MoodType.CHILL, MoodType.MISSING, MoodType.SAD,
                MoodType.WORRIED, MoodType.SLEEPY, MoodType.HUNGRY, MoodType.SULKY,
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf(topRowMoods, bottomRowMoods).forEach { rowMoods ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowMoods.forEach { mood ->
                        val isSelected = selectedMood == mood
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(60.dp)
                                .clickable { dropMoodOptimistic(mood) }
                                .padding(vertical = 1.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .then(
                                        if (isSelected) Modifier.shadow(
                                            elevation = 10.dp,
                                            shape = CircleShape,
                                            ambientColor = moodColor(mood),
                                            spotColor = moodColor(mood)
                                        ) else Modifier
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(38.dp)) {
                                    drawMoodBlob(mood, center, size.minDimension * 0.44f, isSelected, tempPath)
                                }
                            }
                            Text(
                                text = mood.labelVi,
                                fontSize = 9.5.sp,
                                lineHeight = 11.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                color = if (isSelected) palette.textPrimary else palette.textSecondary
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // 2 Distinct Jar Types: Hũ ngày (icon to) vs Hũ tháng (icon nhỏ chứa đủ 186 cảm xúc 2 người)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (!isMonthMode) {
                    "🩷 Hũ ngày (${visibleEntries.size}/6)"
                } else {
                    "💜 Hũ tháng (${visibleEntries.size}/${activeMonth.lengthOfMonth() * 6})"
                },
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            LiquidGlassCard(cornerRadius = 16.dp) {
                Row(modifier = Modifier.padding(2.dp)) {
                    ModeChip("Hũ ngày", selected = viewMode == "day") { viewMode = "day" }
                    ModeChip("Hũ tháng", selected = viewMode == "month") { viewMode = "month" }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Day-by-Day (or Month) Navigation Bar
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            GlassCircleIconButton(
                size = 32.dp,
                onClick = {
                    selectedDate = if (viewMode == "day") selectedDate.minusDays(1) else selectedDate.minusMonths(1)
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Trước", tint = palette.accent, modifier = Modifier.size(18.dp))
            }
            Text(
                text = if (viewMode == "day") dateTitle else monthTitle,
                fontWeight = FontWeight.Bold,
                fontSize = 13.5.sp,
                color = palette.textPrimary
            )
            GlassCircleIconButton(
                size = 32.dp,
                onClick = {
                    selectedDate = if (viewMode == "day") selectedDate.plusDays(1) else selectedDate.plusMonths(1)
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Sau", tint = palette.accent, modifier = Modifier.size(18.dp))
            }
        }

        // Glass Jar Canvas (2 distinct jars: Hũ ngày big icons vs Hũ tháng compact 186-capacity icons + 120fps physics!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp)
                .onSizeChanged { canvasSize = it }
                .pointerInput(isMonthMode) {
                    detectTapGestures { tap ->
                        // Pick the closest tapped blob within an ergonomic touch radius
                        val hit = bodies
                            .filter {
                                val hitR = maxOf(it.radius * 1.45f, 16f * density)
                                hypot(tap.x - it.x, tap.y - it.y) <= hitR
                            }
                            .minByOrNull { hypot(tap.x - it.x, tap.y - it.y) }
                        if (hit != null) {
                            inspectedEntry = hit.entry
                        } else {
                            shakeJar()
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_VARIABLE")
                val tick = physicsTick

                val bounds = computeJarBounds(
                    size.width,
                    size.height,
                    density,
                    isMonthMode,
                    itemCount = bodies.size.coerceAtLeast(1),
                )
                val jarW = bounds.width
                val jarH = bounds.height
                val left = bounds.left
                val top = bounds.top
                val bodyTop = bounds.bodyTop
                val bodyBottom = bounds.bodyBottom

                drawOval(
                    color = Color(0xFF4C3A7A).copy(alpha = 0.16f),
                    topLeft = Offset(left + jarW * 0.08f, top + jarH - 16.dp.toPx()),
                    size = Size(jarW * 0.84f, 24.dp.toPx())
                )

                val mouthIn = if (isMonthMode) 0.10f else 0.14f
                val bottomCurveH = if (isMonthMode) 36.dp.toPx() else 50.dp.toPx()
                val shoulderH = if (isMonthMode) 64.dp.toPx() else 88.dp.toPx()

                jarPath.reset()
                jarPath.apply {
                    moveTo(left + jarW * mouthIn, bodyTop)
                    lineTo(left + jarW * (1f - mouthIn), bodyTop)
                    cubicTo(
                        left + jarW * 0.99f, bodyTop + 14.dp.toPx(),
                        left + jarW, bodyTop + shoulderH * 0.58f,
                        left + jarW, bodyTop + shoulderH
                    )
                    lineTo(left + jarW, bodyBottom - bottomCurveH)
                    cubicTo(
                        left + jarW, bodyBottom,
                        left + jarW * 0.82f, bodyBottom,
                        left + jarW * 0.50f, bodyBottom
                    )
                    cubicTo(
                        left + jarW * 0.18f, bodyBottom,
                        left, bodyBottom,
                        left, bodyBottom - bottomCurveH
                    )
                    lineTo(left, bodyTop + shoulderH)
                    cubicTo(
                        left, bodyTop + shoulderH * 0.58f,
                        left + jarW * 0.01f, bodyTop + 14.dp.toPx(),
                        left + jarW * mouthIn, bodyTop
                    )
                    close()
                }

                drawPath(
                    path = jarPath,
                    brush = Brush.verticalGradient(
                        colors = if (isMonthMode) {
                            listOf(
                                Color.White.copy(alpha = 0.46f),
                                Color(0xFFE9E2FC).copy(alpha = 0.32f),
                                Color(0xFFCEC2F2).copy(alpha = 0.48f),
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.44f),
                                Color(0xFFEAE8F8).copy(alpha = 0.30f),
                                Color(0xFFD5D1EC).copy(alpha = 0.46f),
                            )
                        },
                        startY = bodyTop,
                        endY = bodyBottom
                    )
                )

                drawOval(
                    color = Color(0xFF9C96BE).copy(alpha = 0.20f),
                    topLeft = Offset(left + jarW * 0.08f, bodyBottom - 36.dp.toPx()),
                    size = Size(jarW * 0.84f, 26.dp.toPx())
                )

                // Subtle crystal capacity graduation marks on Hũ tháng!
                if (isMonthMode) {
                    val markCol = Color.White.copy(alpha = 0.55f)
                    for (step in 1..3) {
                        val my = bodyBottom - (bodyBottom - bodyTop) * (step * 0.22f)
                        val tickW = if (step == 2) 12.dp.toPx() else 7.dp.toPx()
                        drawLine(
                            color = markCol,
                            start = Offset(left + jarW - 6.dp.toPx() - tickW, my),
                            end = Offset(left + jarW - 6.dp.toPx(), my),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // Draw all physics bodies
                for (i in 0 until bodies.size) {
                    val b = bodies[i]
                    rotate(degrees = b.angleDeg, pivot = Offset(b.x, b.y)) {
                        drawMoodBlob(b.mood, Offset(b.x, b.y), b.radius, false, tempPath)
                    }
                }

                drawPath(jarPath, color = Color.White.copy(alpha = 0.84f), style = Stroke(width = 2.4.dp.toPx()))
                drawLine(
                    color = Color.White.copy(alpha = 0.72f),
                    start = Offset(left + jarW * 0.09f, bodyTop + 62.dp.toPx()),
                    end = Offset(left + jarW * 0.09f, bodyBottom - 72.dp.toPx()),
                    strokeWidth = 5.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.50f),
                    start = Offset(left + jarW * 0.91f, bodyTop + 76.dp.toPx()),
                    end = Offset(left + jarW * 0.91f, bodyBottom - 72.dp.toPx()),
                    strokeWidth = 3.8.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Distinct Lid per Jar Type: Rose-Pink for Hũ ngày vs Amethyst-Lavender for Hũ tháng!
                val lidColors = if (isMonthMode) {
                    listOf(Color(0xFFDAB8FC), Color(0xFF9E6FE0))
                } else {
                    listOf(Color(0xFFF3B3C7), Color(0xFFD888A1))
                }
                val lidIn = if (isMonthMode) 0.07f else 0.10f
                drawRoundRect(
                    brush = Brush.verticalGradient(lidColors),
                    topLeft = Offset(left + jarW * lidIn, top + 15.dp.toPx()),
                    size = Size(jarW * (1f - lidIn * 2f), 16.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                )
                drawOval(
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFFFFF), Color(0xFFD7D6E8))),
                    topLeft = Offset(left + jarW * (lidIn + 0.01f), top + 4.dp.toPx()),
                    size = Size(jarW * (1f - (lidIn + 0.01f) * 2f), 19.dp.toPx())
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, if (isMonthMode) Color(0xFFC4B0E8) else Color(0xFFBDBAD4)),
                        center = Offset(size.width / 2f - 4.dp.toPx(), top + 1.dp.toPx()),
                        radius = 15.dp.toPx()
                    ),
                    radius = 9.5.dp.toPx(),
                    center = Offset(size.width / 2f, top + 5.dp.toPx())
                )
            }
        }

        // Bottom status + Liquid Glass Action Row (full status text — never truncated with ...)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = statusText ?: "${visibleEntries.size} cảm xúc${if (viewMode == "day") " ngày này" else " tháng này"}",
                fontSize = 11.5.sp,
                color = palette.textSecondary,
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ActionGlassPill(Icons.Default.History, "Lịch sử") { showHistoryDialog = true }
                    ActionGlassPill(Icons.Default.Refresh, "Lắc") { shakeJar() }
                    ActionGlassPill(Icons.Default.Share, "Chia sẻ") {
                        shareMoodJarBitmap(
                            context,
                            if (viewMode == "day") dateTitle else monthTitle,
                            if (isMonthMode) "Hũ tháng hai đứa" else "Hũ ngày hai đứa",
                            visibleEntries,
                            isMonthMode = isMonthMode,
                        )
                    }
                }
            }
        }
    }

    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    // Detail dialog for tapped mood blob
    inspectedEntry?.let { entry ->
        val mood = MoodType.fromKey(entry.moodType)
        val slot = MoodSlot.fromKey(entry.slot)
        val timeText = if (entry.createdAt > 0L) timeFmt.format(Date(entry.createdAt)) else "--:--"
        val ownerName = if (entry.userId == user.id) myNick else partnerNick
        AlertDialog(
            onDismissRequest = { inspectedEntry = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Canvas(modifier = Modifier.size(34.dp)) {
                        drawMoodBlob(mood, center, size.minDimension * 0.44f, false, tempPath)
                    }
                    Text("Cảm xúc: ${mood.labelVi}")
                }
            },
            text = { Text("Người thả: $ownerName\nNgày: ${entry.entryDate}\nBuổi: ${slot.labelVi} • Lúc $timeText\n${entry.note.ifBlank { "Không có ghi chú thêm" }}") },
            confirmButton = { TextButton(onClick = { inspectedEntry = null }) { Text("Đóng") } }
        )
    }

    // Daily History Dialog — review every day's Sáng / Trưa / Tối moods with full text & drop time
    if (showHistoryDialog) {
        val grouped = remember(entries) {
            entries.groupBy { it.entryDate }.entries.sortedByDescending { it.key }
        }
        AlertDialog(
            onDismissRequest = { showHistoryDialog = false },
            title = {
                Text(
                    "Lịch sử hũ chung ($monthTitle)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (grouped.isEmpty()) {
                    Text("Chưa có cảm xúc nào được thả trong $monthTitle.", fontSize = 13.sp, color = palette.textSecondary)
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(grouped, key = { it.key }) { (dateStr, dayList) ->
                            val parsed = runCatching { LocalDate.parse(dateStr) }.getOrNull()
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(palette.accentSoft.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        if (parsed != null) {
                                            selectedDate = parsed
                                            viewMode = "day"
                                        }
                                        showHistoryDialog = false
                                    }
                                    .padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Text(
                                    text = parsed?.format(dateFmt) ?: dateStr,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = palette.textPrimary
                                )
                                MoodSlot.entries.forEach { slot ->
                                    val myEntry = dayList.firstOrNull { it.userId == user.id && MoodSlot.fromKey(it.slot) == slot }
                                    val partnerEntry = dayList.firstOrNull { it.userId != user.id && MoodSlot.fromKey(it.slot) == slot }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(Color.White.copy(alpha = 0.36f), RoundedCornerShape(10.dp))
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = slot.labelVi,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.textPrimary
                                        )
                                        listOf(myNick to myEntry, partnerNick to partnerEntry).forEach { (who, entry) ->
                                            val mood = entry?.let { MoodType.fromKey(it.moodType) }
                                            val timeStr = if (entry != null && entry.createdAt > 0L) timeFmt.format(Date(entry.createdAt)) else ""
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .background(
                                                        if (mood != null) moodColor(mood).copy(alpha = 0.62f) else Color.White.copy(alpha = 0.45f),
                                                        RoundedCornerShape(8.dp)
                                                    )
                                                    .padding(horizontal = 8.dp, vertical = 5.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(1f).padding(end = 6.dp),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        if (mood != null) {
                                                            Canvas(modifier = Modifier.size(18.dp)) {
                                                                drawMoodBlob(mood, center, size.minDimension * 0.44f, false, tempPath)
                                                            }
                                                        }
                                                        Text(
                                                            text = if (mood != null) "$who: ${mood.labelVi}" else "$who: Chưa thả",
                                                            fontSize = 11.5.sp,
                                                            color = Color(0xFF2B2242),
                                                            fontWeight = if (mood != null) FontWeight.SemiBold else FontWeight.Normal,
                                                        )
                                                    }
                                                    if (timeStr.isNotBlank()) {
                                                        Text(
                                                            text = timeStr,
                                                            fontSize = 10.5.sp,
                                                            color = Color(0xFF4B3F6B),
                                                            fontWeight = FontWeight.Medium
                                                        )
                                                    }
                                                }
                                                if (!entry?.note.isNullOrBlank()) {
                                                    Text(
                                                        text = entry!!.note,
                                                        fontSize = 10.5.sp,
                                                        color = Color(0xFF3E3550)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHistoryDialog = false }) { Text("Đóng") }
            }
        )
    }
}

@Composable
private fun ActionGlassPill(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    val palette = LocalHlyPalette.current
    LiquidGlassCard(cornerRadius = 18.dp, onClick = onClick) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = label, tint = palette.accent, modifier = Modifier.size(14.dp))
            Text(label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = palette.textPrimary)
        }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    val palette = LocalHlyPalette.current
    Box(
        modifier = Modifier
            .background(if (selected) palette.accent else Color.Transparent, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (selected) Color.White else palette.textSecondary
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
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) palette.accent else palette.textSecondary
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 68.dp else 0.dp)
                .height(3.dp)
                .background(palette.accent, RoundedCornerShape(2.dp))
        )
    }
}

private fun moodColor(mood: MoodType): Color = Color(mood.colorHex)

private fun DrawScope.drawMoodBlob(mood: MoodType, center: Offset, r: Float, glowing: Boolean, scratchPath: Path) {
    if (glowing) {
        drawCircle(color = moodColor(mood).copy(alpha = 0.45f), radius = r * 1.30f, center = center)
    }
    translate(center.x, center.y) {
        // Top leaf sprout behind head for CHILL matcha mochi
        if (mood == MoodType.CHILL) {
            drawLine(
                color = Color(0xFF43A047),
                start = Offset(0f, -r * 0.84f),
                end = Offset(r * 0.06f, -r * 0.98f),
                strokeWidth = (r * 0.10f).coerceAtLeast(1.2f),
                cap = StrokeCap.Round
            )
            rotate(degrees = -22f, pivot = Offset(r * 0.18f, -r * 0.96f)) {
                drawOval(
                    color = Color(0xFF66BB6A),
                    topLeft = Offset(r * 0.03f, -r * 1.04f),
                    size = Size(r * 0.30f, r * 0.16f)
                )
            }
        }

        val fill = moodColor(mood)
        when (mood) {
            MoodType.KISS -> {
                scratchPath.reset()
                scratchPath.moveTo(0f, r * 0.78f)
                scratchPath.cubicTo(-r * 1.15f, r * 0.10f, -r * 1.05f, -r * 0.85f, 0f, -r * 0.30f)
                scratchPath.cubicTo(r * 1.05f, -r * 0.85f, r * 1.15f, r * 0.10f, 0f, r * 0.78f)
                scratchPath.close()
                drawPath(scratchPath, fill)
            }
            MoodType.NORMAL, MoodType.LOVING, MoodType.CHILL, MoodType.WORRIED -> {
                val cr = if (mood == MoodType.LOVING) r * 0.65f else r * 0.62f
                drawRoundRect(
                    color = fill,
                    topLeft = Offset(-r * 0.92f, -r * 0.88f),
                    size = Size(r * 1.84f, r * 1.76f),
                    cornerRadius = CornerRadius(cr, cr)
                )
            }
            else -> drawCircle(color = fill, radius = r, center = Offset.Zero)
        }

        val cheekAlpha = when (mood) {
            MoodType.SHY -> 0.65f
            MoodType.SULKY -> 0.58f
            else -> 0.45f
        }
        val cheekR = when (mood) {
            MoodType.SHY -> r * 0.21f
            MoodType.SULKY -> r * 0.19f
            else -> r * 0.16f
        }
        drawCircle(Color(0xFFFF8BA7).copy(alpha = cheekAlpha), radius = cheekR, center = Offset(-r * 0.46f, r * 0.14f))
        drawCircle(Color(0xFFFF8BA7).copy(alpha = cheekAlpha), radius = cheekR, center = Offset(r * 0.46f, r * 0.14f))

        val ink = Color(0xFF3E3550)
        val strokeW = (r * 0.13f).coerceAtLeast(1.4f)
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        val thinStroke = Stroke(width = strokeW * 0.82f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        when (mood) {
            // --- 5 ORIGINAL MOODS (100% UNCHANGED) ---
            MoodType.GREAT -> {
                drawLine(ink, Offset(-r * 0.42f, -r * 0.16f), Offset(-r * 0.22f, -r * 0.04f), strokeWidth = strokeW, cap = StrokeCap.Round)
                drawLine(ink, Offset(-r * 0.42f, r * 0.08f), Offset(-r * 0.22f, -r * 0.04f), strokeWidth = strokeW, cap = StrokeCap.Round)
                drawLine(ink, Offset(r * 0.42f, -r * 0.16f), Offset(r * 0.22f, -r * 0.04f), strokeWidth = strokeW, cap = StrokeCap.Round)
                drawLine(ink, Offset(r * 0.42f, r * 0.08f), Offset(r * 0.22f, -r * 0.04f), strokeWidth = strokeW, cap = StrokeCap.Round)
                scratchPath.reset()
                scratchPath.moveTo(-r * 0.20f, r * 0.20f)
                scratchPath.quadraticTo(0f, r * 0.48f, r * 0.20f, r * 0.20f)
                drawPath(scratchPath, ink, style = stroke)
            }
            MoodType.KISS -> {
                drawCircle(ink, radius = r * 0.09f, center = Offset(-r * 0.28f, -r * 0.10f))
                drawCircle(ink, radius = r * 0.09f, center = Offset(r * 0.28f, -r * 0.10f))
                scratchPath.reset()
                scratchPath.moveTo(0f, r * 0.08f)
                scratchPath.quadraticTo(r * 0.20f, r * 0.16f, 0f, r * 0.24f)
                scratchPath.quadraticTo(r * 0.20f, r * 0.32f, 0f, r * 0.40f)
                drawPath(scratchPath, ink, style = stroke)
            }
            MoodType.NORMAL -> {
                drawCircle(ink, radius = r * 0.085f, center = Offset(-r * 0.26f, -r * 0.08f))
                drawCircle(ink, radius = r * 0.085f, center = Offset(r * 0.26f, -r * 0.08f))
                drawLine(ink, Offset(-r * 0.12f, r * 0.24f), Offset(r * 0.12f, r * 0.24f), strokeWidth = strokeW, cap = StrokeCap.Round)
            }
            MoodType.TIRED -> {
                drawLine(ink, Offset(-r * 0.42f, -r * 0.06f), Offset(-r * 0.18f, -r * 0.14f), strokeWidth = strokeW, cap = StrokeCap.Round)
                drawLine(ink, Offset(r * 0.18f, -r * 0.14f), Offset(r * 0.42f, -r * 0.06f), strokeWidth = strokeW, cap = StrokeCap.Round)
                scratchPath.reset()
                scratchPath.moveTo(-r * 0.20f, r * 0.34f)
                scratchPath.quadraticTo(0f, r * 0.12f, r * 0.20f, r * 0.34f)
                drawPath(scratchPath, ink, style = stroke)
            }
            MoodType.ANGRY -> {
                drawLine(ink, Offset(-r * 0.44f, -r * 0.20f), Offset(-r * 0.16f, -r * 0.02f), strokeWidth = strokeW, cap = StrokeCap.Round)
                drawLine(ink, Offset(r * 0.44f, -r * 0.20f), Offset(r * 0.16f, -r * 0.02f), strokeWidth = strokeW, cap = StrokeCap.Round)
                scratchPath.reset()
                scratchPath.moveTo(-r * 0.18f, r * 0.34f)
                scratchPath.quadraticTo(0f, r * 0.16f, r * 0.18f, r * 0.34f)
                drawPath(scratchPath, ink, style = stroke)
            }

            // --- 11 NEW KAWAII PASTEL MOCHI MOODS ---
            MoodType.HAPPY -> {
                scratchPath.reset()
                scratchPath.moveTo(-r * 0.40f, -r * 0.05f)
                scratchPath.quadraticTo(-r * 0.28f, -r * 0.24f, -r * 0.16f, -r * 0.05f)
                scratchPath.moveTo(r * 0.16f, -r * 0.05f)
                scratchPath.quadraticTo(r * 0.28f, -r * 0.24f, r * 0.40f, -r * 0.05f)
                drawPath(scratchPath, ink, style = stroke)

                scratchPath.reset()
                scratchPath.moveTo(-r * 0.22f, r * 0.18f)
                scratchPath.quadraticTo(0f, r * 0.45f, r * 0.22f, r * 0.18f)
                drawPath(scratchPath, ink, style = stroke)
            }
            MoodType.LOVING -> {
                val hr = r * 0.21f
                val hy = -r * 0.11f
                for (hx in floatArrayOf(-r * 0.29f, r * 0.29f)) {
                    scratchPath.reset()
                    scratchPath.moveTo(hx, hy + hr * 0.80f)
                    scratchPath.cubicTo(hx - hr * 1.18f, hy + hr * 0.08f, hx - hr * 1.05f, hy - hr * 0.88f, hx, hy - hr * 0.28f)
                    scratchPath.cubicTo(hx + hr * 1.05f, hy - hr * 0.88f, hx + hr * 1.18f, hy + hr * 0.08f, hx, hy + hr * 0.80f)
                    scratchPath.close()
                    drawPath(scratchPath, Color(0xFFE63973))
                }
                scratchPath.reset()
                scratchPath.moveTo(-r * 0.19f, r * 0.20f)
                scratchPath.quadraticTo(0f, r * 0.43f, r * 0.19f, r * 0.20f)
                drawPath(scratchPath, ink, style = stroke)
            }
            MoodType.EXCITED -> {
                val sr = r * 0.21f
                val si = r * 0.068f
                val sy = -r * 0.11f
                for (sx in floatArrayOf(-r * 0.29f, r * 0.29f)) {
                    scratchPath.reset()
                    scratchPath.moveTo(sx, sy - sr)
                    scratchPath.lineTo(sx + si, sy - si)
                    scratchPath.lineTo(sx + sr, sy)
                    scratchPath.lineTo(sx + si, sy + si)
                    scratchPath.lineTo(sx, sy + sr)
                    scratchPath.lineTo(sx - si, sy + si)
                    scratchPath.lineTo(sx - sr, sy)
                    scratchPath.lineTo(sx - si, sy - si)
                    scratchPath.close()
                    drawPath(scratchPath, ink)
                    drawCircle(Color.White, radius = r * 0.038f, center = Offset(sx, sy))
                }
                scratchPath.reset()
                scratchPath.moveTo(-r * 0.22f, r * 0.18f)
                scratchPath.lineTo(r * 0.22f, r * 0.18f)
                scratchPath.quadraticTo(0f, r * 0.54f, -r * 0.22f, r * 0.18f)
                scratchPath.close()
                drawPath(scratchPath, Color(0xFFF06292))
                drawPath(scratchPath, ink, style = thinStroke)
            }
            MoodType.SHY -> {
                val tickCol = Color(0xFFE85D88)
                val tickW = (strokeW * 0.65f).coerceAtLeast(1.0f)
                drawLine(tickCol, Offset(-r * 0.52f, r * 0.19f), Offset(-r * 0.45f, r * 0.09f), strokeWidth = tickW, cap = StrokeCap.Round)
                drawLine(tickCol, Offset(-r * 0.43f, r * 0.19f), Offset(-r * 0.36f, r * 0.09f), strokeWidth = tickW, cap = StrokeCap.Round)
                drawLine(tickCol, Offset(r * 0.36f, r * 0.19f), Offset(r * 0.43f, r * 0.09f), strokeWidth = tickW, cap = StrokeCap.Round)
                drawLine(tickCol, Offset(r * 0.45f, r * 0.19f), Offset(r * 0.52f, r * 0.09f), strokeWidth = tickW, cap = StrokeCap.Round)

                drawCircle(ink, radius = r * 0.088f, center = Offset(-r * 0.24f, -r * 0.08f))
                drawCircle(ink, radius = r * 0.088f, center = Offset(r * 0.24f, -r * 0.08f))
                drawLine(ink, Offset(-r * 0.36f, -r * 0.22f), Offset(-r * 0.20f, -r * 0.27f), strokeWidth = strokeW * 0.80f, cap = StrokeCap.Round)
                drawLine(ink, Offset(r * 0.20f, -r * 0.27f), Offset(r * 0.36f, -r * 0.22f), strokeWidth = strokeW * 0.80f, cap = StrokeCap.Round)

                scratchPath.reset()
                scratchPath.moveTo(-r * 0.20f, r * 0.22f)
                scratchPath.quadraticTo(-r * 0.10f, r * 0.36f, 0f, r * 0.23f)
                scratchPath.quadraticTo(r * 0.10f, r * 0.36f, r * 0.20f, r * 0.22f)
                drawPath(scratchPath, ink, style = stroke)
            }
            MoodType.CHILL -> {
                scratchPath.reset()
                scratchPath.moveTo(-r * 0.40f, -r * 0.12f)
                scratchPath.quadraticTo(-r * 0.28f, r * 0.04f, -r * 0.16f, -r * 0.12f)
                scratchPath.moveTo(r * 0.16f, -r * 0.12f)
                scratchPath.quadraticTo(r * 0.28f, r * 0.04f, r * 0.40f, -r * 0.12f)
                drawPath(scratchPath, ink, style = stroke)

                scratchPath.reset()
                scratchPath.moveTo(-r * 0.16f, r * 0.22f)
                scratchPath.quadraticTo(0f, r * 0.36f, r * 0.16f, r * 0.22f)
                drawPath(scratchPath, ink, style = stroke)
            }
            MoodType.MISSING -> {
                drawCircle(ink, radius = r * 0.145f, center = Offset(-r * 0.27f, -r * 0.08f))
                drawCircle(ink, radius = r * 0.145f, center = Offset(r * 0.27f, -r * 0.08f))
                drawCircle(Color.White, radius = r * 0.055f, center = Offset(-r * 0.31f, -r * 0.12f))
                drawCircle(Color.White, radius = r * 0.055f, center = Offset(r * 0.23f, -r * 0.12f))
                drawLine(ink, Offset(-r * 0.39f, -r * 0.24f), Offset(-r * 0.20f, -r * 0.30f), strokeWidth = strokeW * 0.80f, cap = StrokeCap.Round)
                drawLine(ink, Offset(r * 0.20f, -r * 0.30f), Offset(r * 0.39f, -r * 0.24f), strokeWidth = strokeW * 0.80f, cap = StrokeCap.Round)

                scratchPath.reset()
                scratchPath.moveTo(-r * 0.13f, r * 0.30f)
                scratchPath.quadraticTo(0f, r * 0.20f, r * 0.13f, r * 0.30f)
                drawPath(scratchPath, ink, style = stroke)

                val hx = r * 0.54f
                val hy = -r * 0.44f
                val hr = r * 0.16f
                scratchPath.reset()
                scratchPath.moveTo(hx, hy + hr * 0.80f)
                scratchPath.cubicTo(hx - hr * 1.18f, hy + hr * 0.08f, hx - hr * 1.05f, hy - hr * 0.88f, hx, hy - hr * 0.28f)
                scratchPath.cubicTo(hx + hr * 1.05f, hy - hr * 0.88f, hx + hr * 1.18f, hy + hr * 0.08f, hx, hy + hr * 0.80f)
                scratchPath.close()
                drawPath(scratchPath, Color(0xFFF45B9A))
            }
            MoodType.SAD -> {
                val tearW = (strokeW * 1.18f).coerceAtLeast(1.6f)
                drawLine(Color(0xFF38BDF8), Offset(-r * 0.29f, -r * 0.01f), Offset(-r * 0.29f, r * 0.34f), strokeWidth = tearW, cap = StrokeCap.Round)
                drawLine(Color(0xFF38BDF8), Offset(r * 0.29f, -r * 0.01f), Offset(r * 0.29f, r * 0.34f), strokeWidth = tearW, cap = StrokeCap.Round)

                scratchPath.reset()
                scratchPath.moveTo(-r * 0.41f, -r * 0.04f)
                scratchPath.quadraticTo(-r * 0.28f, -r * 0.18f, -r * 0.16f, -r * 0.08f)
                scratchPath.moveTo(r * 0.16f, -r * 0.08f)
                scratchPath.quadraticTo(r * 0.28f, -r * 0.18f, r * 0.41f, -r * 0.04f)
                drawPath(scratchPath, ink, style = stroke)

                scratchPath.reset()
                scratchPath.moveTo(-r * 0.18f, r * 0.36f)
                scratchPath.quadraticTo(0f, r * 0.18f, r * 0.18f, r * 0.36f)
                drawPath(scratchPath, ink, style = stroke)
            }
            MoodType.WORRIED -> {
                drawCircle(ink, radius = r * 0.085f, center = Offset(-r * 0.26f, -r * 0.04f))
                drawCircle(ink, radius = r * 0.085f, center = Offset(r * 0.26f, -r * 0.04f))
                drawLine(ink, Offset(-r * 0.40f, -r * 0.17f), Offset(-r * 0.18f, -r * 0.26f), strokeWidth = strokeW * 0.85f, cap = StrokeCap.Round)
                drawLine(ink, Offset(r * 0.18f, -r * 0.26f), Offset(r * 0.40f, -r * 0.17f), strokeWidth = strokeW * 0.85f, cap = StrokeCap.Round)

                scratchPath.reset()
                scratchPath.moveTo(-r * 0.24f, r * 0.28f)
                scratchPath.quadraticTo(-r * 0.12f, r * 0.17f, 0f, r * 0.28f)
                scratchPath.quadraticTo(r * 0.12f, r * 0.39f, r * 0.24f, r * 0.28f)
                drawPath(scratchPath, ink, style = stroke)

                scratchPath.reset()
                scratchPath.moveTo(r * 0.56f, -r * 0.54f)
                scratchPath.cubicTo(r * 0.42f, -r * 0.34f, r * 0.44f, -r * 0.18f, r * 0.56f, -r * 0.18f)
                scratchPath.cubicTo(r * 0.68f, -r * 0.18f, r * 0.70f, -r * 0.34f, r * 0.56f, -r * 0.54f)
                scratchPath.close()
                drawPath(scratchPath, Color(0xFF29B6F6))
            }
            MoodType.SLEEPY -> {
                scratchPath.reset()
                scratchPath.moveTo(-r * 0.40f, -r * 0.10f)
                scratchPath.quadraticTo(-r * 0.28f, r * 0.04f, -r * 0.16f, -r * 0.10f)
                scratchPath.moveTo(r * 0.16f, -r * 0.10f)
                scratchPath.quadraticTo(r * 0.28f, r * 0.04f, r * 0.40f, -r * 0.10f)
                drawPath(scratchPath, ink, style = stroke)

                drawCircle(Color(0xFFE57399), radius = r * 0.115f, center = Offset(0f, r * 0.26f))
                drawCircle(ink, radius = r * 0.115f, center = Offset(0f, r * 0.26f), style = thinStroke)

                scratchPath.reset()
                scratchPath.moveTo(r * 0.38f, -r * 0.54f)
                scratchPath.lineTo(r * 0.58f, -r * 0.54f)
                scratchPath.lineTo(r * 0.38f, -r * 0.34f)
                scratchPath.lineTo(r * 0.58f, -r * 0.34f)
                drawPath(
                    scratchPath,
                    Color(0xFF5B507A),
                    style = Stroke(width = (strokeW * 0.78f).coerceAtLeast(1.1f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
            MoodType.HUNGRY -> {
                drawCircle(ink, radius = r * 0.095f, center = Offset(-r * 0.27f, -r * 0.10f))
                drawCircle(ink, radius = r * 0.095f, center = Offset(r * 0.27f, -r * 0.10f))

                scratchPath.reset()
                scratchPath.moveTo(r * 0.02f, r * 0.26f)
                scratchPath.cubicTo(r * 0.04f, r * 0.50f, r * 0.26f, r * 0.46f, r * 0.22f, r * 0.21f)
                scratchPath.close()
                drawPath(scratchPath, Color(0xFFFB7185))

                scratchPath.reset()
                scratchPath.moveTo(-r * 0.24f, r * 0.18f)
                scratchPath.quadraticTo(0f, r * 0.40f, r * 0.24f, r * 0.18f)
                drawPath(scratchPath, ink, style = stroke)
            }
            MoodType.SULKY -> {
                drawCircle(ink, radius = r * 0.088f, center = Offset(-r * 0.22f, -r * 0.05f))
                drawCircle(ink, radius = r * 0.088f, center = Offset(r * 0.32f, -r * 0.05f))
                drawLine(ink, Offset(-r * 0.38f, -r * 0.20f), Offset(-r * 0.17f, -r * 0.15f), strokeWidth = strokeW * 0.85f, cap = StrokeCap.Round)
                drawLine(ink, Offset(r * 0.21f, -r * 0.15f), Offset(r * 0.42f, -r * 0.20f), strokeWidth = strokeW * 0.85f, cap = StrokeCap.Round)

                scratchPath.reset()
                scratchPath.moveTo(-r * 0.15f, r * 0.31f)
                scratchPath.quadraticTo(0f, r * 0.16f, r * 0.15f, r * 0.31f)
                drawPath(scratchPath, ink, style = stroke)

                scratchPath.reset()
                scratchPath.moveTo(-r * 0.22f, r * 0.20f)
                scratchPath.quadraticTo(-r * 0.30f, r * 0.27f, -r * 0.22f, r * 0.34f)
                drawPath(scratchPath, ink, style = thinStroke)
            }
        }
    }
}

private fun shareMoodJarBitmap(
    context: Context,
    title: String,
    ownerName: String,
    entries: List<MoodEntry>,
    isMonthMode: Boolean = false,
) {
    runCatching {
        val bmp = Bitmap.createBitmap(720, 920, Bitmap.Config.ARGB_8888)
        val c = AndroidCanvas(bmp)
        c.drawColor(android.graphics.Color.parseColor("#EFE9FD"))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = android.graphics.Color.parseColor("#2A2242")
        p.textSize = 42f
        p.textAlign = Paint.Align.CENTER
        p.isFakeBoldText = true
        c.drawText(ownerName, 360f, 105f, p)
        p.textSize = 29f
        p.isFakeBoldText = false
        c.drawText("$title (${entries.size} cảm xúc)", 360f, 154f, p)

        val jarRect = RectF(110f, 215f, 610f, 835f)
        p.color = android.graphics.Color.argb(165, 255, 255, 255)
        c.drawRoundRect(jarRect, 84f, 84f, p)
        val lidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isMonthMode) android.graphics.Color.parseColor("#B68CE8") else android.graphics.Color.parseColor("#EC98AE")
        }
        c.drawRoundRect(RectF(155f, 184f, 565f, 220f), 18f, 18f, lidPaint)

        c.save()
        val jarClip = android.graphics.Path().apply { addRoundRect(jarRect, 80f, 80f, android.graphics.Path.Direction.CW) }
        c.clipPath(jarClip)

        if (!isMonthMode) {
            // Hũ ngày: big 48px-radius icons (up to 6)
            val r = 48f
            val cols = 3
            val stepX = 126f
            val startX = 360f - stepX
            entries.take(6).forEachIndexed { i, e ->
                val col = i % cols
                val row = i / cols
                val cx = startX + col * stepX
                val cy = 745f - row * 108f
                com.vn.hieuly.feature.extras.WidgetStore.drawMoodBlob(
                    canvas = c,
                    cx = cx,
                    cy = cy,
                    r = r,
                    mood = MoodType.fromKey(e.moodType),
                    angleDeg = e.rotation,
                )
            }
        } else {
            // Hũ tháng: adaptive icon radius — big when few, shrinking smoothly to fit ALL 186 entries (~80% full)!
            val monthEntries = entries.take(186)
            val wallPad = 10f
            val innerLeft = jarRect.left + wallPad
            val innerTop = jarRect.top + wallPad
            val innerW = jarRect.width() - wallPad * 2f
            val innerH = jarRect.height() - wallPad * 2f
            val innerCornerR = 74f
            val maxR = minOf(innerW * 0.132f, innerH * 0.125f)
            val r = com.vn.hieuly.feature.extras.MoodJarPacker.computeMonthRadius(
                itemCount = monthEntries.size,
                innerW = innerW,
                innerH = innerH,
                cornerR = innerCornerR,
                maxR = maxR,
                targetFillFrac = 0.80f,
                stepXFactor = 2.04f,
                rowStepYFactor = 1.78f,
                wallPad = 2f,
                bottomPad = 2f,
            )
            val slots = com.vn.hieuly.feature.extras.MoodJarPacker.computeHexSlots(
                r = r,
                itemCount = monthEntries.size,
                left = innerLeft,
                top = innerTop,
                width = innerW,
                height = innerH,
                cornerR = innerCornerR,
                stepXFactor = 2.04f,
                rowStepYFactor = 1.78f,
                wallPad = 2f,
                bottomPad = 2f,
            )
            monthEntries.forEachIndexed { i, e ->
                val slot = slots.getOrNull(i) ?: return@forEachIndexed
                com.vn.hieuly.feature.extras.WidgetStore.drawMoodBlob(
                    canvas = c,
                    cx = slot.x,
                    cy = slot.y,
                    r = r,
                    mood = MoodType.fromKey(e.moodType),
                    angleDeg = e.rotation,
                )
            }
        }
        c.restore()

        val dir = File(context.cacheDir, "shared").apply { mkdirs() }
        val file = File(dir, "hieuly_mood_jar.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "Hũ tâm trạng HIEULY - $title")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(share, "Chia sẻ hũ tâm trạng"))
    }
}
