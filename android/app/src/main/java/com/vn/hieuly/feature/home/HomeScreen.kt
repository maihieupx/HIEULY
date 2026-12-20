package com.vn.hieuly.feature.home

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.cycle.CycleCalculator
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.MoodEntry
import com.vn.hieuly.core.model.MoodType
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.AvatarBadge
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass
import java.io.File
import java.time.LocalDate
import java.time.Period
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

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
        initialValue = com.vn.hieuly.core.data.CachedSession()
    )
    val wsConnected by container.realtime.connected.collectAsStateWithLifecycle()

    var partnerLatestMood by remember { mutableStateOf<MoodEntry?>(null) }

    val startDate = remember(couple.loveStartDate) {
        runCatching { LocalDate.parse(couple.loveStartDate.take(10)) }.getOrElse { LocalDate.now() }
    }
    val today = LocalDate.now()
    val totalDays = remember(startDate, today) { ChronoUnit.DAYS.between(startDate, today).coerceAtLeast(0) }
    val period = remember(startDate, today) { Period.between(startDate, today) }
    val nextMilestone = remember(totalDays) {
        listOf(100L, 200L, 300L, 365L, 500L, 730L, 1000L, 1095L, 1500L, 2000L).firstOrNull { it > totalDays }
            ?: (((totalDays / 100L) + 1L) * 100L)
    }

    LaunchedEffect(couple.id) {
        val monthKey = today.format(DateTimeFormatter.ofPattern("yyyy-MM"))
        container.api.getMoods(monthKey).onSuccess { list ->
            partnerLatestMood = list.lastOrNull { it.userId != user.id }
        }
        container.api.getCycle().onSuccess { resp ->
            resp.profile?.let { container.sessionStore.saveCycleProfile(it) }
        }
    }

    val cyclePred = remember(session.cycleProfile) {
        session.cycleProfile?.let { CycleCalculator.predict(it) }
    }
    val noteBitmap = remember(session.latestNotePath) {
        val f = File(session.latestNotePath)
        if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap() }.getOrNull() else null
    }

    val myNick = couple.myCoupleNickname(user.id)
    val partnerNick = couple.partnerCoupleNickname(user.id)

    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp)
            .padding(top = 12.dp, bottom = 110.dp),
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
                            text = if (couple.isLocked) "Đã khóa 2 người • ${couple.inviteCode}" else "Chờ ghép đôi • Mã: ${couple.inviteCode}",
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
                    GlassCircleIconButton(onClick = { onNavigate("screen_note") }) {
                        Icon(Icons.Default.Brush, contentDescription = "Vẽ màn hình", tint = palette.accent, modifier = Modifier.size(19.dp))
                    }
                    GlassCircleIconButton(onClick = { onNavigate("settings") }) {
                        Icon(Icons.Default.Settings, contentDescription = "Cài đặt", tint = palette.textPrimary, modifier = Modifier.size(19.dp))
                    }
                }
            }
        }

        // Love Counter Hero Liquid Glass Card — perfectly centered & symmetrical
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 28.dp,
            tintAlpha = 0.62f,
            useShader = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Row 1: Avatars & Heart (exact vertical + horizontal center alignment)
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
                // Row 2: Full nicknames aligned directly underneath each avatar (shared uniform size + multi-line wrap, never truncated)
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
            }
        }

        // Realtime Screen-Note Preview Card
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            tintAlpha = 0.66f,
            onClick = { onNavigate("screen_note") }
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.Lock, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text("Lời nhắc trên màn hình khóa", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = palette.textPrimary)
                    }
                    Text("Vẽ ngay →", fontSize = 12.sp, color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(10.dp))
                if (noteBitmap != null) {
                    Image(
                        bitmap = noteBitmap,
                        contentDescription = "Nét vẽ mới nhất",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(18.dp))
                    )
                    if (session.latestNoteCaption.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${session.latestNoteAuthor}: ${session.latestNoteCaption}",
                            fontSize = 13.sp,
                            color = palette.textSecondary
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .background(Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.32f), RoundedCornerShape(18.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Chạm để vẽ lời nhắc đầu tiên lên màn hình $partnerNick",
                            fontSize = 13.sp,
                            color = palette.accent,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Cycle reminder summary card
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            tintAlpha = 0.66f,
            onClick = { onNavigate("cycle") }
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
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
                        text = if (cyclePred != null) {
                            "${cyclePred.phase.titleVi} • Còn ${cyclePred.daysUntilNextPeriod} ngày tới kỳ"
                        } else {
                            "Thiết lập lịch chu kỳ"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = cyclePred?.partnerCareTip ?: "Nhận nhắc ngày đến tháng tự động để quan tâm người ấy đúng lúc.",
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        maxLines = 2
                    )
                }
            }
        }

        // Quick 2x2 Navigation Tiles
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile(
                modifier = Modifier.weight(1f),
                title = "Hũ tâm trạng",
                subtitle = partnerLatestMood?.let { "$partnerNick: ${MoodType.fromKey(it.moodType).labelVi}" } ?: "Thả cảm xúc hôm nay",
                icon = Icons.Default.Mood,
                iconTint = Color(0xFFEC4899),
                onClick = { onNavigate("mood") }
            )
            QuickTile(
                modifier = Modifier.weight(1f),
                title = "Wishlist",
                subtitle = "Món đồ yêu thích",
                icon = Icons.Default.CardGiftcard,
                iconTint = Color(0xFF7B6CCB),
                onClick = { onNavigate("wishlist") }
            )
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            QuickTile(
                modifier = Modifier.weight(1f),
                title = "Box Chat",
                subtitle = "Nhắn tin & vẽ trực tiếp",
                icon = Icons.Default.ChatBubble,
                iconTint = Color(0xFF6366F1),
                onClick = { onNavigate("chat") }
            )
            QuickTile(
                modifier = Modifier.weight(1f),
                title = "Vẽ màn hình",
                subtitle = "Realtime lên màn khóa",
                icon = Icons.Default.Brush,
                iconTint = Color(0xFF10B981),
                onClick = { onNavigate("screen_note") }
            )
        }
    }
}

@Composable
private fun QuickTile(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
) {
    val palette = LocalHlyPalette.current
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = 22.dp,
        tintAlpha = 0.66f,
        onClick = onClick
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(iconTint.copy(alpha = 0.14f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.textPrimary)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, fontSize = 11.sp, color = palette.textSecondary, maxLines = 1)
        }
    }
}
