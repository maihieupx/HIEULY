package com.vn.hieuly.feature.extras

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.vn.hieuly.MainActivity
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.cycle.CycleCalculator
import com.vn.hieuly.core.cycle.CyclePhase
import com.vn.hieuly.core.data.SessionStore
import com.vn.hieuly.core.data.SettingsRepository
import kotlinx.coroutines.flow.first
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

private fun computeInclusiveLoveDays(startIso: String): Long {
    return runCatching {
        val start = LocalDate.parse(startIso.take(10))
        val today = LocalDate.now()
        (ChronoUnit.DAYS.between(start, today) + 1L).coerceAtLeast(1L)
    }.getOrDefault(1L)
}

// ---------- 1. Love Days Widget with Couple Avatars & Custom Cropped Background ----------
class LoveDaysWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val session = SessionStore(context).current()
        val couple = session.couple
        val user = session.user
        val days = computeInclusiveLoveDays(couple?.loveStartDate ?: "2026-08-05")
        val myName = if (couple != null && user != null) couple.myCoupleNickname(user.id) else "Mình"
        val partnerName = if (couple != null && user != null) couple.partnerCoupleNickname(user.id) else "Người yêu"
        val partnerUser = if (couple != null && user != null) couple.partnerUser(user.id) else null

        // Self-healing avatar sync: if cached file is missing or URL changed, fetch right now!
        val api = runCatching { context.appContainer.api }.getOrNull()
        if (api != null) {
            val myUrl = user?.avatarUrl?.let { if (it.isNotBlank()) api.mediaUrl(it) else "" } ?: ""
            val pUrl = partnerUser?.avatarUrl?.let { if (it.isNotBlank()) api.mediaUrl(it) else "" } ?: ""
            if (myUrl.isNotBlank() && !WidgetStore.avatarMeFile(context).exists()) {
                WidgetStore.cacheAvatarFromUrl(myUrl, WidgetStore.avatarMeFile(context))
            }
            if (pUrl.isNotBlank() && !WidgetStore.avatarPartnerFile(context).exists()) {
                WidgetStore.cacheAvatarFromUrl(pUrl, WidgetStore.avatarPartnerFile(context))
            }
        }

        val app = SettingsRepository(context).appearance.first()
        val dimAlpha = WidgetStore.getBgDim(context)
        val bg = WidgetStore.loadLiquidGlassBgBitmap(
            context = context,
            glassEnabled = app.glassEnabled,
            glassBlurDp = app.glassBlurDp,
            glassOpacity = app.glassOpacity,
            dimAlpha = dimAlpha,
        )
        val myAvatar = WidgetStore.loadCircularAvatar(WidgetStore.avatarMeFile(context))
        val partnerAvatar = WidgetStore.loadCircularAvatar(WidgetStore.avatarPartnerFile(context))

        provideContent {
            LoveDaysWidgetContent(
                days = days,
                myName = myName,
                partnerName = partnerName,
                bgBitmap = bg,
                myAvatar = myAvatar,
                partnerAvatar = partnerAvatar,
            )
        }
    }
}

@Composable
private fun LoveDaysWidgetContent(
    days: Long,
    myName: String,
    partnerName: String,
    bgBitmap: Bitmap?,
    myAvatar: Bitmap?,
    partnerAvatar: Bitmap?,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(Color(0xFF4C1D95))
            .clickable(actionStartActivity<MainActivity>()),
        contentAlignment = Alignment.Center
    ) {
        if (bgBitmap != null) {
            Image(
                provider = ImageProvider(bgBitmap),
                contentDescription = "Nền kính lỏng widget ngày yêu",
                contentScale = ContentScale.Crop,
                modifier = GlanceModifier.fillMaxSize()
            )
        }

        // Balanced wide 2-column layout filling the 4x2 widget evenly!
        Row(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Left: Couple avatars + names
            Column(
                modifier = GlanceModifier.defaultWeight(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AvatarTile(myAvatar, myName.take(1).ifBlank { "H" })
                    Spacer(GlanceModifier.width(6.dp))
                    Text("❤️", style = TextStyle(fontSize = 18.sp))
                    Spacer(GlanceModifier.width(6.dp))
                    AvatarTile(partnerAvatar, partnerName.take(1).ifBlank { "L" })
                }
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    text = "$myName • $partnerName",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFF3E8FF)),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                )
            }

            Spacer(GlanceModifier.width(12.dp))

            // Right: Hero Love Days count
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$days",
                    style = TextStyle(
                        color = ColorProvider(Color.White),
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Text(
                    text = "NGÀY BÊN NHAU",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFFE9D5FF)),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
            }
        }
    }
}

@Composable
private fun AvatarTile(bmp: Bitmap?, initial: String) {
    if (bmp != null) {
        Image(
            provider = ImageProvider(bmp),
            contentDescription = initial,
            contentScale = ContentScale.Crop,
            modifier = GlanceModifier.size(54.dp).cornerRadius(27.dp)
        )
    } else {
        Box(
            modifier = GlanceModifier.size(54.dp).cornerRadius(27.dp).background(Color(0xAAFFFFFF)),
            contentAlignment = Alignment.Center
        ) {
            Text(initial, style = TextStyle(color = ColorProvider(Color(0xFF4C1D95)), fontSize = 20.sp, fontWeight = FontWeight.Bold))
        }
    }
}

class LoveDaysWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LoveDaysWidget()
}

// ---------- 2. Cycle Summary Widget (4x2: Mini Calendar Left + Gender-Aware Summary Right) ----------
class CycleSummaryWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val session = SessionStore(context).current()
        val user = session.user
        val couple = session.couple
        val profile = session.cycleProfile
        val isFemale = user?.isFemale == true
        val partnerName = if (couple != null && user != null) {
            couple.partnerCoupleNickname(user.id).ifBlank { "Người yêu" }
        } else "Người yêu"

        val app = SettingsRepository(context).appearance.first()
        val dimAlpha = WidgetStore.getBgDim(context)
        val bg = WidgetStore.loadLiquidGlassBgBitmap(
            context = context,
            glassEnabled = app.glassEnabled,
            glassBlurDp = app.glassBlurDp,
            glassOpacity = app.glassOpacity,
            dimAlpha = dimAlpha,
        )
        val hasBg = bg != null
        val calBitmap = WidgetStore.renderCycleCalendarBitmap(
            profile = profile,
            yearMonth = YearMonth.now(),
            hasBg = hasBg,
        )

        val pred = profile?.let { CycleCalculator.predict(it) }
        val phaseShort = when (pred?.phase) {
            CyclePhase.MENSTRUAL -> "Đèn đỏ"
            CyclePhase.FOLLICULAR -> "Nang trứng"
            CyclePhase.FERTILE -> "Dễ thụ thai"
            CyclePhase.OVULATION -> "Rụng trứng"
            CyclePhase.LUTEAL -> "Hoàng thể"
            CyclePhase.PMS -> "Tiền kỳ (PMS)"
            null -> ""
        }

        val tagText = if (isFemale) "🌸 Chu kỳ của bạn" else "💗 $partnerName"
        val heroText: String
        val subLine: String
        val tipLine: String
        if (pred == null) {
            heroText = "Chưa thiết lập"
            subLine = "Mở app để xem"
            tipLine = if (isFemale) "Cập nhật ngày kỳ gần nhất" else "Chờ người ấy cập nhật"
        } else if (isFemale) {
            heroText = "Ngày ${pred.currentDayOfCycle}"
            subLine = when {
                pred.phase == CyclePhase.MENSTRUAL -> "Đang trong kỳ kinh"
                pred.isLate -> "Trễ ${pred.lateDays} ngày • $phaseShort"
                else -> "Còn ${pred.daysUntilNextPeriod} ngày tới kỳ"
            }
            tipLine = when (pred.phase) {
                CyclePhase.MENSTRUAL -> "Giữ ấm & nghỉ ngơi"
                CyclePhase.FOLLICULAR -> "Năng lượng cao, ngủ đủ"
                CyclePhase.FERTILE -> "Dễ thụ thai • Theo dõi nhé"
                CyclePhase.OVULATION -> "Hôm nay rụng trứng"
                CyclePhase.PMS -> "Sắp đến kỳ • Thư giãn nhé"
                CyclePhase.LUTEAL -> "Uống đủ nước, ngủ sớm"
            }
        } else {
            heroText = when {
                pred.phase == CyclePhase.MENSTRUAL -> "Đang đến kỳ"
                pred.isLate -> "Trễ ${pred.lateDays} ngày"
                else -> "Còn ${pred.daysUntilNextPeriod} ngày"
            }
            subLine = "Ngày ${pred.currentDayOfCycle} • $phaseShort"
            tipLine = when (pred.phase) {
                CyclePhase.MENSTRUAL -> "Pha trà ấm, túi chườm"
                CyclePhase.FOLLICULAR -> "Rủ đi ăn ngon, hẹn hò"
                CyclePhase.FERTILE -> "Nhẹ nhàng & tinh tế hơn"
                CyclePhase.OVULATION -> "Quan tâm, khen người ấy"
                CyclePhase.PMS -> "Đồ ngọt nhỏ & hỏi thăm"
                CyclePhase.LUTEAL -> "Lắng nghe, nhắc ngủ sớm"
            }
        }

        val phaseColor = Color(pred?.phase?.colorHex ?: 0xFFF43F5E)

        provideContent {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(24.dp)
                    .background(if (hasBg) Color(0xFF4C1D95) else Color(0xFFFCE7F3))
                    .clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center
            ) {
                if (bg != null) {
                    Image(
                        provider = ImageProvider(bg),
                        contentDescription = "Nền kính lỏng widget chu kỳ",
                        contentScale = ContentScale.Crop,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }

                Row(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Mini Monthly Cycle Calendar
                    Box(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            provider = ImageProvider(calBitmap),
                            contentDescription = "Lịch chu kỳ tháng này",
                            contentScale = ContentScale.Fit,
                            modifier = GlanceModifier.fillMaxSize()
                        )
                    }

                    Spacer(GlanceModifier.width(10.dp))

                    // Right: Short, balanced, gender-aware summary
                    Column(
                        modifier = GlanceModifier
                            .width(136.dp)
                            .padding(end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = tagText,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(if (hasBg) Color(0xFFFBCFE8) else Color(0xFFBE185D)),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(GlanceModifier.height(4.dp))
                        Text(
                            text = heroText,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(if (hasBg) Color.White else Color(0xFF4A044E)),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(GlanceModifier.height(4.dp))
                        Box(
                            modifier = GlanceModifier
                                .cornerRadius(8.dp)
                                .background(phaseColor.copy(alpha = if (hasBg) 0.36f else 0.18f))
                                .padding(horizontal = 7.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = subLine,
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(if (hasBg) Color.White else Color(0xFF4A044E)),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Spacer(GlanceModifier.height(6.dp))
                        Text(
                            text = tipLine,
                            maxLines = 2,
                            style = TextStyle(
                                color = ColorProvider(if (hasBg) Color(0xFFF3E8FF) else Color(0xFF831843)),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}

class CycleSummaryWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = CycleSummaryWidget()
}

// ---------- 3. Pet Status Widget (Mèo Tom) ----------
class PetStatusWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (name, age, stage, streak) = WidgetStore.getPetSummary(context)
        val app = SettingsRepository(context).appearance.first()
        val dimAlpha = WidgetStore.getBgDim(context)
        val bg = WidgetStore.loadLiquidGlassBgBitmap(
            context = context,
            glassEnabled = app.glassEnabled,
            glassBlurDp = app.glassBlurDp,
            glassOpacity = app.glassOpacity,
            dimAlpha = dimAlpha,
        )
        val hasBg = bg != null
        provideContent {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(24.dp)
                    .background(if (hasBg) Color(0xFF4C1D95) else Color(0xFFEDE9FE))
                    .clickable(actionStartActivity<MainActivity>()),
                contentAlignment = Alignment.Center
            ) {
                if (bg != null) {
                    Image(
                        provider = ImageProvider(bg),
                        contentDescription = "Nền kính lỏng widget thú cưng",
                        contentScale = ContentScale.Crop,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }
                Column(
                    modifier = GlanceModifier.padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("🐱", style = TextStyle(fontSize = 26.sp))
                    Text(
                        text = name,
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(if (hasBg) Color.White else Color(0xFF4C1D95)),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                    Text(
                        text = "$age tuổi • $stage",
                        maxLines = 1,
                        style = TextStyle(
                            color = ColorProvider(if (hasBg) Color(0xFFE9D5FF) else Color(0xFF6D28D9)),
                            fontSize = 11.sp
                        )
                    )
                    Text(
                        text = "🔥 $streak ngày",
                        style = TextStyle(
                            color = ColorProvider(if (hasBg) Color(0xFFFED7AA) else Color(0xFFEA580C)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}

class PetStatusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PetStatusWidget()
}
