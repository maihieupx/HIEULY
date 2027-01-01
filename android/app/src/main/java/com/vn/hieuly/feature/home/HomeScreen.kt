package com.vn.hieuly.feature.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.cycle.CycleCalculator
import com.vn.hieuly.core.data.CachedSession
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.notifications.PendingNotice
import com.vn.hieuly.core.notifications.UnreadActivityStore
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.AvatarBadge
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    user: UserProfile,
    couple: CoupleInfo,
    onNavigate: (String) -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val session by container.sessionStore.session.collectAsStateWithLifecycle(
        initialValue = CachedSession()
    )
    val wsConnected by container.realtime.connected.collectAsStateWithLifecycle()
    val pendingNotices by UnreadActivityStore.items.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        UnreadActivityStore.ensureLoaded(context)
    }

    val startDate = remember(couple.loveStartDate) {
        runCatching { LocalDate.parse(couple.loveStartDate.take(10)) }.getOrElse { LocalDate.now() }
    }
    val today = LocalDate.now()
    // Count inclusively: the love start date itself is Day 1 (e.g. 2026-08-05 -> 2026-12-21 = 139 days)
    val totalDays = remember(startDate, today) {
        if (today.isBefore(startDate)) 0L else ChronoUnit.DAYS.between(startDate, today) + 1L
    }
    val period = remember(startDate, today) { Period.between(startDate, today) }
    val nextMilestone = remember(totalDays) {
        listOf(100L, 200L, 300L, 365L, 500L, 730L, 1000L, 1095L, 1500L, 2000L).firstOrNull { it > totalDays }
            ?: (((totalDays / 100L) + 1L) * 100L)
    }

    LaunchedEffect(couple.id) {
        if (!container.cachedCycleLoaded) {
            container.api.getCycle().onSuccess { resp ->
                container.cachedCycleProfile = resp.profile
                container.cachedCycleLogs = resp.logs
                container.cachedCyclePeriods = resp.periods
                container.cachedCycleLoaded = true
                container.sessionStore.saveCycleData(resp.profile, resp.periods)
            }
        }
    }

    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "cycle_updated") {
                container.api.getCycle().onSuccess { resp ->
                    container.cachedCycleProfile = resp.profile
                    container.cachedCycleLogs = resp.logs
                    container.cachedCyclePeriods = resp.periods
                    container.cachedCycleLoaded = true
                    container.sessionStore.saveCycleData(resp.profile, resp.periods)
                }
            }
        }
    }

    val effectiveCycleProfile = session.cycleProfile ?: container.cachedCycleProfile
    val effectiveCyclePeriods = session.cyclePeriods.ifEmpty { container.cachedCyclePeriods }
    val cyclePred = remember(effectiveCycleProfile, effectiveCyclePeriods, today) {
        effectiveCycleProfile?.let { CycleCalculator.predict(it, effectiveCyclePeriods, today) }
    }

    // Live Couple Pet summary (0ms from RAM cache / widget prefs, synced realtime on "pet_updated")
    var petState by remember { mutableStateOf(container.cachedPet) }
    val fallbackPet = remember(context) {
        com.vn.hieuly.feature.extras.WidgetStore.getPetSummary(context)
    }
    LaunchedEffect(couple.id) {
        if (petState == null) {
            container.api.getPet().onSuccess { resp ->
                container.cachedPet = resp.pet
                container.cachedPetLogs = resp.logs
                petState = resp.pet
            }
        }
    }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "pet_updated") {
                container.api.getPet().onSuccess { resp ->
                    container.cachedPet = resp.pet
                    container.cachedPetLogs = resp.logs
                    petState = resp.pet
                }
            }
        }
    }

    val myNick = couple.myCoupleNickname(user.id)
    val partnerNick = couple.partnerCoupleNickname(user.id)

    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Floating Liquid Glass Header
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 26.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                    Text(
                        text = "HIEULY",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = palette.textPrimary,
                        letterSpacing = 1.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(if (wsConnected) Color(0xFF10B981) else Color(0xFFF59E0B), CircleShape)
                        )
                        Text(
                            text = if (couple.isLocked) "Đã khóa 2 người" else "Chờ ghép đôi",
                            fontSize = 12.sp,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GlassCircleIconButton(onClick = { onNavigate("settings") }) {
                        Icon(Icons.Default.Settings, contentDescription = "Cài đặt", tint = palette.textPrimary, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }

        // 1. Đếm ngày yêu (Love Counter Hero Liquid Glass Card)
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 28.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        AvatarBadge(
                            name = myNick,
                            size = 58.dp,
                            bgColor = Color(0xFF7B6CCB),
                            avatarUrl = user.avatarUrl
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .background(
                                Brush.linearGradient(listOf(Color(0xFFFB7185), Color(0xFFF472B6))),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        AvatarBadge(
                            name = partnerNick,
                            size = 58.dp,
                            bgColor = Color(0xFFF472B6),
                            avatarUrl = couple.partnerUser(user.id)?.avatarUrl.orEmpty()
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                val longestNick = maxOf(myNick.length, partnerNick.length)
                val nickFontSize = when {
                    longestNick <= 10 -> 13f
                    longestNick <= 16 -> 12f
                    else -> 11f
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = myNick,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                        textAlign = TextAlign.Center,
                        softWrap = true,
                        maxLines = 3,
                        fontWeight = FontWeight.Bold,
                        fontSize = nickFontSize.sp,
                        lineHeight = (nickFontSize + 3f).sp,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.width(44.dp))
                    Text(
                        text = partnerNick,
                        modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                        textAlign = TextAlign.Center,
                        softWrap = true,
                        maxLines = 3,
                        fontWeight = FontWeight.Bold,
                        fontSize = nickFontSize.sp,
                        lineHeight = (nickFontSize + 3f).sp,
                        color = palette.textPrimary
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Đã bên nhau",
                    fontSize = 13.sp,
                    color = palette.textSecondary,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "$totalDays ngày",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = palette.accent,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "${period.years} năm • ${period.months} tháng • ${period.days} ngày",
                    fontSize = 13.sp,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .background(Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.36f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Còn ${nextMilestone - totalDays} ngày đến mốc $nextMilestone ngày yêu",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent,
                        textAlign = TextAlign.Center
                    )
                }

                // Merged Unread Notifications & Incomplete Tasks inside the same Liquid Glass card!
                Spacer(Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = if (palette.isDark) 0.18f else 0.45f))
                )
                Spacer(Modifier.height(14.dp))

                val noticeTimeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (pendingNotices.isNotEmpty()) Icons.Default.Notifications else Icons.Default.NotificationsNone,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(19.dp)
                            )
                            Text(
                                text = "Thông báo chưa xem",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = palette.textPrimary
                            )
                            if (pendingNotices.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .background(Color(0xFFEC4899), CircleShape)
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${pendingNotices.size}",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        if (pendingNotices.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.danger.copy(alpha = 0.14f))
                                    .clickable { UnreadActivityStore.clearAll(context) }
                                    .padding(horizontal = 10.dp, vertical = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Xóa tất cả",
                                    fontSize = 11.5.sp,
                                    color = palette.danger,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (pendingNotices.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .background(
                                    Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.28f),
                                    RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Bạn đã xem và hoàn thành hết thông báo rồi",
                                fontSize = 12.5.sp,
                                color = palette.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            )
                        }
                    } else {
                        pendingNotices.take(6).forEach { notice: PendingNotice ->
                            key(notice.id) {
                                SwipeToDeleteNoticeRow(
                                    notice = notice,
                                    noticeTimeFmt = noticeTimeFmt,
                                    onOpen = {
                                        if (!notice.isTask) {
                                            UnreadActivityStore.dismiss(context, notice.id)
                                        }
                                        onNavigate(notice.route)
                                    },
                                    onDelete = {
                                        UnreadActivityStore.dismiss(context, notice.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Tóm tắt chu kỳ (xếp trên Wishlist)
        val shortDateFmt = remember { DateTimeFormatter.ofPattern("dd/MM") }
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            onClick = { onNavigate("cycle") }
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(
                            Color(cyclePred?.phase?.colorHex ?: 0xFFF43F5E).copy(alpha = 0.16f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = Color(cyclePred?.phase?.colorHex ?: 0xFFF43F5E)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            cyclePred == null -> "Chưa thiết lập lịch chu kỳ"
                            cyclePred.hasManualPhaseOverride ->
                                "Ngày ${cyclePred.currentDayOfCycle} • ${cyclePred.phase.titleVi} (tự cập nhật)"
                            cyclePred.isCurrentlyBleeding ->
                                "Ngày thứ ${cyclePred.currentPeriodDay} kỳ kinh • ${cyclePred.phase.titleVi}"
                            cyclePred.isDueToday ->
                                "Ngày ${cyclePred.currentDayOfCycle} • Dự kiến đến kỳ hôm nay"
                            cyclePred.isLate ->
                                "Ngày ${cyclePred.currentDayOfCycle} • Chậm dự kiến ${cyclePred.lateDays} ngày"
                            else -> "Ngày ${cyclePred.currentDayOfCycle} • ${cyclePred.phase.titleVi}"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = when {
                            cyclePred == null -> "Chạm để xem chi tiết chu kỳ"
                            cyclePred.isCurrentlyBleeding ->
                                "Giữ ấm bụng & nghỉ ngơi • Kỳ tới dự kiến ${cyclePred.nextPeriodStart.format(shortDateFmt)}"
                            cyclePred.isDueToday ->
                                "Khung dự báo ±${cyclePred.variationDays} ngày • Chạm để cập nhật trạng thái"
                            cyclePred.isLate ->
                                "Dự kiến ${cyclePred.nextPeriodStart.format(shortDateFmt)} (±${cyclePred.variationDays} ngày) • Chạm để cập nhật"
                            else ->
                                "Còn ~${cyclePred.daysUntilNextPeriod} ngày (±${cyclePred.variationDays}n) • Rụng trứng ${cyclePred.ovulationDay.format(shortDateFmt)}"
                        },
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3. Thú cưng (tách riêng bên dưới lịch chu kỳ để dễ nhấn)
        val petName = petState?.petName?.ifBlank { fallbackPet.first } ?: fallbackPet.first
        val petAge = petState?.age ?: fallbackPet.second
        val petStage = petState?.ageStage?.ifBlank { fallbackPet.third } ?: fallbackPet.third
        val petStreak = petState?.streakDays ?: fallbackPet.fourth
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            onClick = { onNavigate("pet") }
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .background(
                            Color(0xFFF59E0B).copy(alpha = 0.16f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Pets,
                        contentDescription = "Thú cưng",
                        tint = Color(0xFFF59E0B)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Thú cưng • $petName",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    val petSubtitle = when {
                        petState == null -> "$petAge tuổi • $petStage • Chạm để chăm sóc"
                        petState!!.isSleeping -> "$petAge tuổi • $petStage • Đang ngủ 😴"
                        else -> "$petAge tuổi • $petStage • No ${petState!!.hunger}% • Vui ${petState!!.happiness}%"
                    }
                    Text(
                        text = petSubtitle,
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFF59E0B).copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "🔥 $petStreak",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFEA580C)
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                        contentDescription = null,
                        tint = palette.textSecondary.copy(alpha = 0.6f),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

/**
 * Silky 120Hz swipe-left-to-reveal-delete row: dragging left exposes a crisp red Delete button
 * in the revealed gap on the right, snapping open/closed with spring physics.
 */
@Composable
private fun SwipeToDeleteNoticeRow(
    notice: PendingNotice,
    noticeTimeFmt: SimpleDateFormat,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val revealWidthDp = 76.dp
    val revealWidthPx = with(density) { revealWidthDp.toPx() }
    val offsetX = remember { Animatable(0f) }

    val (icon, tint) = when (notice.route) {
        "screen_note" -> Icons.Default.Brush to Color(0xFF2563EB)
        "mood" -> Icons.Default.Mood to Color(0xFFF59E0B)
        "cycle" -> Icons.Default.CalendarMonth to Color(0xFFF43F5E)
        "wishlist" -> Icons.Default.CardGiftcard to Color(0xFF8B5CF6)
        "pet" -> Icons.Default.Pets to Color(0xFF10B981)
        else -> Icons.Default.Notifications to palette.accent
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .clip(RoundedCornerShape(16.dp))
    ) {
        // Revealed right-side Delete button (visible in the exposed gap when swiped left)
        if (offsetX.value < -2f) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(revealWidthDp - 4.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFFEF4444))
                    .clickable {
                        scope.launch {
                            offsetX.snapTo(0f)
                            onDelete()
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Xóa thông báo",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Xóa",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Foreground draggable notification row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(offsetX.value.roundToInt(), 0) }
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Color.White.copy(alpha = if (palette.isDark) 0.14f else 0.42f),
                    RoundedCornerShape(16.dp)
                )
                .pointerInput(revealWidthPx) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                val target = if (offsetX.value <= -revealWidthPx * 0.42f) -revealWidthPx else 0f
                                offsetX.animateTo(
                                    target,
                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                                )
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                offsetX.animateTo(
                                    0f,
                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium)
                                )
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            val next = (offsetX.value + dragAmount).coerceIn(-revealWidthPx, 0f)
                            if (next != offsetX.value) {
                                change.consume()
                                scope.launch { offsetX.snapTo(next) }
                            }
                        }
                    )
                }
                .clickable {
                    if (offsetX.value < -8f) {
                        scope.launch {
                            offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium))
                        }
                    } else {
                        onOpen()
                    }
                }
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(tint.copy(alpha = 0.18f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notice.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f).padding(end = 6.dp)
                    )
                    Text(
                        text = if (notice.isTask) "Chưa xong" else noticeTimeFmt.format(Date(notice.createdAt)),
                        fontSize = 10.sp,
                        color = if (notice.isTask) Color(0xFFEA580C) else palette.textSecondary,
                        fontWeight = if (notice.isTask) FontWeight.Bold else FontWeight.Normal
                    )
                }
                Text(
                    text = notice.body,
                    fontSize = 11.5.sp,
                    color = palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
