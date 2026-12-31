package com.vn.hieuly.feature.extras

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.vn.hieuly.MainActivity
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.cycle.CycleCalculator
import com.vn.hieuly.core.cycle.CyclePhase
import com.vn.hieuly.core.data.SessionStore
import com.vn.hieuly.core.data.SettingsRepository
import com.vn.hieuly.core.model.MoodSlot
import com.vn.hieuly.core.model.MoodType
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

private val KEY_CYCLE_MONTH_OFFSET = intPreferencesKey("cycle_month_offset")

// ---------- 2. Cycle Summary Widget (4x2: Interactive Mini Calendar Left + Gender-Aware Summary Right) ----------
class CycleSummaryWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val session = SessionStore(context).current()
        val user = session.user
        val couple = session.couple
        val profile = session.cycleProfile
        val periods = session.cyclePeriods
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

        val pred = profile?.let { CycleCalculator.predict(it, periods) }
        val phaseShort = when (pred?.phase) {
            CyclePhase.MENSTRUAL -> "Đèn đỏ"
            CyclePhase.FOLLICULAR -> "Nang trứng"
            CyclePhase.FERTILE -> "Dễ thụ thai"
            CyclePhase.OVULATION -> "Rụng trứng"
            CyclePhase.LUTEAL -> "Hoàng thể"
            CyclePhase.PMS -> "Tiền kỳ (PMS)"
            null -> "Ngày thường"
        }

        val tagText = if (isFemale) "🌸 Chu kỳ của bạn" else "💗 $partnerName"
        val heroText: String
        val subLine: String
        val tipLine: String
        if (pred == null) {
            heroText = if (isFemale) "Ngày thường" else "Hôm nay"
            subLine = "Chưa đặt lịch kỳ"
            tipLine = if (isFemale) {
                "Uống đủ nước & giữ tinh thần thoải mái nhé"
            } else {
                "Nhắn hỏi thăm $partnerName một câu ngọt ngào"
            }
        } else if (isFemale) {
            heroText = when {
                pred.hasManualPhaseOverride -> phaseShort
                pred.isCurrentlyBleeding -> "Kỳ ngày ${pred.currentPeriodDay}"
                else -> "Ngày ${pred.currentDayOfCycle}"
            }
            subLine = when {
                pred.hasManualPhaseOverride -> "Tự cập nhật • Ngày ${pred.currentDayOfCycle}"
                pred.isCurrentlyBleeding ->
                    if (pred.menstrualStageLabelVi.isNotBlank()) pred.menstrualStageLabelVi.substringAfter(" ")
                    else "Đang hành kinh"
                pred.isDueToday -> "Dự kiến hôm nay (±${pred.variationDays}n)"
                pred.isLate -> "Chậm ${pred.lateDays} ngày (±${pred.variationDays}n)"
                else -> "Còn ~${pred.daysUntilNextPeriod} ngày (±${pred.variationDays}n)"
            }
            tipLine = when {
                pred.isCurrentlyBleeding -> "Giữ ấm bụng, uống ấm & nghỉ sớm nhé"
                pred.isDueToday || pred.isLate -> "Chạm mở app để cập nhật kỳ tới nhé"
                pred.phase == CyclePhase.FOLLICULAR -> "Năng lượng dồi dào, giữ nhịp ngủ ngon"
                pred.phase == CyclePhase.FERTILE -> "Dễ thụ thai • Lắng nghe cơ thể"
                pred.phase == CyclePhase.OVULATION -> "Hôm nay rụng trứng • Uống đủ nước"
                pred.phase == CyclePhase.PMS -> "Sắp đến kỳ • Ăn nhẹ, thư giãn nhé"
                else -> "Ngày bình thường • Uống đủ nước, ngủ sớm"
            }
        } else {
            heroText = when {
                pred.isCurrentlyBleeding -> "Đang đến kỳ"
                pred.isDueToday -> "Dự kiến hôm nay"
                pred.isLate -> "Chậm ${pred.lateDays} ngày"
                else -> "Còn ~${pred.daysUntilNextPeriod} ngày"
            }
            subLine = if (pred.isCurrentlyBleeding) {
                "Ngày thứ ${pred.currentPeriodDay} kỳ kinh"
            } else {
                "Ngày ${pred.currentDayOfCycle} • $phaseShort"
            }
            tipLine = when {
                pred.isCurrentlyBleeding -> "Pha trà ấm & chuẩn bị túi chườm nhé"
                pred.isDueToday || pred.isLate -> "Nhẹ nhàng hỏi thăm, chuẩn bị đồ ấm"
                pred.phase == CyclePhase.FOLLICULAR -> "Ngày vui vẻ • Rủ đi ăn ngon, hẹn hò"
                pred.phase == CyclePhase.FERTILE -> "Nhẹ nhàng & tinh tế bên người ấy"
                pred.phase == CyclePhase.OVULATION -> "Quan tâm & dành lời khen ngọt ngào"
                pred.phase == CyclePhase.PMS -> "Mua đồ ngọt nhỏ & hỏi thăm nhẹ"
                else -> "Ngày thường • Lắng nghe, nhắc ngủ sớm"
            }
        }

        val phaseColor = Color(pred?.phase?.colorHex ?: 0xFFF43F5E)
        val glassBtnBg = if (hasBg) Color(0x46FFFFFF) else Color(0xB8FFFFFF)
        val glassBtnText = if (hasBg) Color.White else Color(0xFF4C3BA0)

        provideContent {
            val prefs = currentState<Preferences>()
            val monthOffset = prefs[KEY_CYCLE_MONTH_OFFSET] ?: 0
            val activeMonth = YearMonth.now().plusMonths(monthOffset.toLong())
            val calBitmap = WidgetStore.renderCycleCalendarBitmap(
                profile = profile,
                periods = periods,
                yearMonth = activeMonth,
                hasBg = hasBg,
                showHeader = false,
            )

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(24.dp)
                    .background(if (hasBg) Color(0xFF4C1D95) else Color(0xFFFCE7F3))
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
                        .padding(horizontal = 9.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Month Switcher Row (Liquid Glass rounded buttons) + Mini Calendar
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .padding(horizontal = 2.dp, vertical = 1.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .size(22.dp)
                                    .cornerRadius(11.dp)
                                    .background(glassBtnBg)
                                    .clickable(actionRunCallback<PrevCycleMonthAction>()),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "‹",
                                    style = TextStyle(
                                        color = ColorProvider(glassBtnText),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Text(
                                text = "Tháng ${activeMonth.monthValue}, ${activeMonth.year}",
                                maxLines = 1,
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .clickable(actionRunCallback<ResetCycleMonthAction>()),
                                style = TextStyle(
                                    color = ColorProvider(if (hasBg) Color.White else Color(0xFF2B2242)),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            )
                            Box(
                                modifier = GlanceModifier
                                    .size(22.dp)
                                    .cornerRadius(11.dp)
                                    .background(glassBtnBg)
                                    .clickable(actionRunCallback<NextCycleMonthAction>()),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "›",
                                    style = TextStyle(
                                        color = ColorProvider(glassBtnText),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                        Spacer(GlanceModifier.height(2.dp))
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .fillMaxWidth()
                                .clickable(actionStartActivity<MainActivity>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(calBitmap),
                                contentDescription = "Lịch chu kỳ tháng này",
                                contentScale = ContentScale.Fit,
                                modifier = GlanceModifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(GlanceModifier.width(8.dp))

                    // Right: Short, balanced, gender-aware summary (always visible + never clipped!)
                    Column(
                        modifier = GlanceModifier
                            .width(126.dp)
                            .fillMaxHeight()
                            .clickable(actionStartActivity<MainActivity>())
                            .padding(end = 2.dp, top = 2.dp, bottom = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = tagText,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(if (hasBg) Color(0xFFFBCFE8) else Color(0xFFBE185D)),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(GlanceModifier.height(2.dp))
                        Text(
                            text = heroText,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(if (hasBg) Color.White else Color(0xFF4A044E)),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Spacer(GlanceModifier.height(3.dp))
                        Box(
                            modifier = GlanceModifier
                                .cornerRadius(7.dp)
                                .background(phaseColor.copy(alpha = if (hasBg) 0.40f else 0.20f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = subLine,
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(if (hasBg) Color.White else Color(0xFF4A044E)),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Spacer(GlanceModifier.height(4.dp))
                        Text(
                            text = tipLine,
                            maxLines = 2,
                            style = TextStyle(
                                color = ColorProvider(if (hasBg) Color.White else Color(0xFF6B143B)),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}

class PrevCycleMonthAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            prefs.toMutablePreferences().apply {
                this[KEY_CYCLE_MONTH_OFFSET] = ((prefs[KEY_CYCLE_MONTH_OFFSET] ?: 0) - 1).coerceIn(-12, 12)
            }
        }
        CycleSummaryWidget().update(context, glanceId)
    }
}

class NextCycleMonthAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            prefs.toMutablePreferences().apply {
                this[KEY_CYCLE_MONTH_OFFSET] = ((prefs[KEY_CYCLE_MONTH_OFFSET] ?: 0) + 1).coerceIn(-12, 12)
            }
        }
        CycleSummaryWidget().update(context, glanceId)
    }
}

class ResetCycleMonthAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            prefs.toMutablePreferences().apply {
                this[KEY_CYCLE_MONTH_OFFSET] = 0
            }
        }
        CycleSummaryWidget().update(context, glanceId)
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

private val KEY_MOOD_JAR_MODE = intPreferencesKey("mood_jar_mode") // 0 = Hôm nay, 1 = Tháng
private val KEY_MOOD_JAR_BOUNCE = intPreferencesKey("mood_jar_bounce")
private val KEY_MOOD_JAR_SHUFFLE = intPreferencesKey("mood_jar_shuffle")

// ---------- 4. Shared Mood Jar Widget (4x2: Bigger Interactive Jar Left + Hiếu/Ly 3-Icon Bars Right) ----------
class MoodJarWidget : GlanceAppWidget() {

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val session = SessionStore(context).current()
        val user = session.user
        val myId = user?.id.orEmpty()
        val isMale = user?.isMale == true
        val isFemale = user?.isFemale == true

        val myLabel = when {
            isMale -> "Hiếu"
            isFemale -> "Ly"
            else -> "Bạn"
        }
        val partnerLabel = when {
            isMale -> "Ly"
            isFemale -> "Hiếu"
            else -> "Người yêu"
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
        val hasBg = bg != null
        val glassPillBg = if (hasBg) Color(0x46FFFFFF) else Color(0xB8FFFFFF)
        val glassActiveBg = if (hasBg) Color(0x78FFFFFF) else Color(0xFFFFFFFF)
        val primaryText = if (hasBg) Color.White else Color(0xFF2B2242)
        val subtleText = if (hasBg) Color(0xFFE9D5FF) else Color(0xFF6D28D9)

        provideContent {
            val prefs = currentState<Preferences>()
            val isMonthMode = (prefs[KEY_MOOD_JAR_MODE] ?: 0) == 1
            val bounceFrame = prefs[KEY_MOOD_JAR_BOUNCE] ?: 0
            val shuffleSeed = prefs[KEY_MOOD_JAR_SHUFFLE] ?: 0

            val todayIso = LocalDate.now().toString()
            val monthKey = YearMonth.now().toString()
            val todayEntries = WidgetStore.getTodayMoods(context, todayIso)
            val jarEntries = if (isMonthMode) {
                WidgetStore.getMonthMoods(context, monthKey)
            } else {
                todayEntries
            }

            val jarBitmap = WidgetStore.renderMoodJarBitmap(
                entries = jarEntries,
                hasBg = hasBg,
                isMonthMode = isMonthMode,
                bounceFrame = bounceFrame,
                shuffleSeed = shuffleSeed,
            )
            val myEntries = todayEntries.filter { it.userId == myId }
            val partnerEntries = todayEntries.filter { it.userId != myId }
            val myBarBmp = WidgetStore.renderMoodSlotRowBitmap(myEntries, hasBg)
            val partnerBarBmp = WidgetStore.renderMoodSlotRowBitmap(partnerEntries, hasBg)

            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(24.dp)
                    .background(if (hasBg) Color(0xFF4C1D95) else Color(0xFFF3EEFF)),
                contentAlignment = Alignment.Center
            ) {
                if (bg != null) {
                    Image(
                        provider = ImageProvider(bg),
                        contentDescription = "Nền kính lỏng widget hũ tâm trạng",
                        contentScale = ContentScale.Crop,
                        modifier = GlanceModifier.fillMaxSize()
                    )
                }

                Row(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left: Today/Month Liquid Glass toggle + Bigger Bouncing Jar
                    Column(
                        modifier = GlanceModifier
                            .width(126.dp)
                            .fillMaxHeight(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .cornerRadius(10.dp)
                                .background(glassPillBg)
                                .padding(2.dp)
                                .clickable(actionRunCallback<ToggleMoodJarModeAction>()),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .cornerRadius(8.dp)
                                    .background(if (!isMonthMode) glassActiveBg else Color.Transparent)
                                    .padding(vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Hôm nay",
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = ColorProvider(if (!isMonthMode) (if (hasBg) Color(0xFF3B2475) else Color(0xFF4C1D95)) else primaryText),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                            Box(
                                modifier = GlanceModifier
                                    .defaultWeight()
                                    .cornerRadius(8.dp)
                                    .background(if (isMonthMode) glassActiveBg else Color.Transparent)
                                    .padding(vertical = 2.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Tháng",
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = ColorProvider(if (isMonthMode) (if (hasBg) Color(0xFF3B2475) else Color(0xFF4C1D95)) else primaryText),
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                )
                            }
                        }
                        Spacer(GlanceModifier.height(2.dp))
                        Box(
                            modifier = GlanceModifier
                                .defaultWeight()
                                .fillMaxWidth()
                                .clickable(actionRunCallback<BounceMoodJarAction>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                provider = ImageProvider(jarBitmap),
                                contentDescription = "Chạm để nảy cảm xúc trong hũ",
                                contentScale = ContentScale.Fit,
                                modifier = GlanceModifier.fillMaxSize()
                            )
                        }
                    }

                    Spacer(GlanceModifier.width(10.dp))

                    // Right: Centered "Hũ tâm trạng" + 2 balanced Hiếu/Ly rows with centered 3 mood icons
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .fillMaxHeight()
                            .clickable(actionStartActivity<MainActivity>()),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Hũ tâm trạng",
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(primaryText),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        )
                        Spacer(GlanceModifier.height(10.dp))

                        // Row 1: Current user (Hiếu for male, Ly for female)
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .cornerRadius(12.dp)
                                .background(glassPillBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = myLabel,
                                maxLines = 1,
                                modifier = GlanceModifier.width(46.dp),
                                style = TextStyle(
                                    color = ColorProvider(primaryText),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Box(
                                modifier = GlanceModifier.defaultWeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    provider = ImageProvider(myBarBmp),
                                    contentDescription = "Tâm trạng của $myLabel",
                                    contentScale = ContentScale.Fit,
                                    modifier = GlanceModifier.height(28.dp).fillMaxWidth()
                                )
                            }
                        }

                        Spacer(GlanceModifier.height(8.dp))

                        // Row 2: Partner (Ly for male, Hiếu for female)
                        Row(
                            modifier = GlanceModifier
                                .fillMaxWidth()
                                .cornerRadius(12.dp)
                                .background(glassPillBg)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = partnerLabel,
                                maxLines = 1,
                                modifier = GlanceModifier.width(46.dp),
                                style = TextStyle(
                                    color = ColorProvider(subtleText),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                            Box(
                                modifier = GlanceModifier.defaultWeight(),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    provider = ImageProvider(partnerBarBmp),
                                    contentDescription = "Tâm trạng của $partnerLabel",
                                    contentScale = ContentScale.Fit,
                                    modifier = GlanceModifier.height(28.dp).fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

class ToggleMoodJarModeAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            val cur = prefs[KEY_MOOD_JAR_MODE] ?: 0
            prefs.toMutablePreferences().apply {
                this[KEY_MOOD_JAR_MODE] = if (cur == 0) 1 else 0
            }
        }
        MoodJarWidget().update(context, glanceId)
    }
}

class BounceMoodJarAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        // Bump shuffle seed so every tap reshuffles the pile & rotations, then play real gravity bounce!
        var newSeed = 1
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            newSeed = (prefs[KEY_MOOD_JAR_SHUFFLE] ?: 0) + 1
            prefs.toMutablePreferences().apply {
                this[KEY_MOOD_JAR_SHUFFLE] = newSeed
            }
        }
        val frames = (1..17).toList() + listOf(0)
        for (frame in frames) {
            updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                prefs.toMutablePreferences().apply {
                    this[KEY_MOOD_JAR_BOUNCE] = frame
                    this[KEY_MOOD_JAR_SHUFFLE] = newSeed
                }
            }
            MoodJarWidget().update(context, glanceId)
            if (frame != 0) {
                kotlinx.coroutines.delay(35L)
            }
        }
    }
}

class MoodJarWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MoodJarWidget()
}
