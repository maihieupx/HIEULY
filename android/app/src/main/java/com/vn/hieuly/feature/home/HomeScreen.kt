package com.vn.hieuly.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.cycle.CycleCalculator
import com.vn.hieuly.core.data.CachedSession
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.model.WishlistItem
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.AvatarBadge
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass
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
        initialValue = CachedSession()
    )
    val wsConnected by container.realtime.connected.collectAsStateWithLifecycle()

    var recentWishlists by remember { mutableStateOf<List<WishlistItem>>(emptyList()) }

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
        container.api.getWishlist().onSuccess { list ->
            recentWishlists = list.take(3)
        }
        container.api.getCycle().onSuccess { resp ->
            resp.profile?.let { container.sessionStore.saveCycleProfile(it) }
        }
    }

    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            when (env.type) {
                "wishlist_updated" -> {
                    container.api.getWishlist().onSuccess { recentWishlists = it.take(3) }
                }
                "cycle_updated" -> {
                    container.api.getCycle().onSuccess { resp ->
                        resp.profile?.let { container.sessionStore.saveCycleProfile(it) }
                    }
                }
            }
        }
    }

    val cyclePred = remember(session.cycleProfile) {
        session.cycleProfile?.let { CycleCalculator.predict(it) }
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
                    GlassCircleIconButton(onClick = { onNavigate("extras") }) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Tiện ích cặp đôi", tint = Color(0xFFEC4899), modifier = Modifier.size(19.dp))
                    }
                    GlassCircleIconButton(onClick = { onNavigate("screen_note") }) {
                        Icon(Icons.Default.Brush, contentDescription = "Vẽ màn hình", tint = palette.accent, modifier = Modifier.size(19.dp))
                    }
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
                        text = if (cyclePred != null) {
                            "Ngày ${cyclePred.currentDayOfCycle} • ${cyclePred.phase.titleVi}"
                        } else {
                            "Chưa thiết lập lịch chu kỳ"
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = palette.textPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (cyclePred != null) {
                            "Còn ${cyclePred.daysUntilNextPeriod} ngày tới kỳ • Rụng trứng ${cyclePred.ovulationDay.format(shortDateFmt)}"
                        } else {
                            "Chạm để xem chi tiết chu kỳ"
                        },
                        fontSize = 12.sp,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 3. Các Wishlist mới (Recent Wishlist Items)
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 24.dp,
            onClick = { onNavigate("wishlist") }
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Default.CardGiftcard, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text("Wishlist mới", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = palette.textPrimary)
                    }
                    Text("Xem tất cả →", fontSize = 12.sp, color = palette.accent, fontWeight = FontWeight.SemiBold)
                }

                if (recentWishlists.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(68.dp)
                            .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.28f), RoundedCornerShape(16.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Chưa có wishlist nào — chạm để thêm mong muốn mới",
                            fontSize = 12.5.sp,
                            color = palette.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                } else {
                    recentWishlists.forEach { item ->
                        val imgUrl = remember(item.imageUrl) { container.api.mediaUrl(item.imageUrl) }
                        val ownerLabel = if (item.ownerId == user.id) "Của mình" else partnerNick
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.26f), RoundedCornerShape(16.dp))
                                .padding(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (imgUrl.isNotBlank()) {
                                AsyncImage(
                                    model = imgUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            } else {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.accentSoft.copy(alpha = 0.55f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.FavoriteBorder,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.note.ifBlank { ownerLabel },
                                    fontSize = 11.5.sp,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = ownerLabel,
                                fontSize = 10.5.sp,
                                color = palette.accent,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(end = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
