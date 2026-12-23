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
import kotlinx.coroutines.launch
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

        val pred = profile?.let { CycleCalculator.predict(it) }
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
            heroText = "Ngày ${pred.currentDayOfCycle}"
            subLine = when {
                pred.phase == CyclePhase.MENSTRUAL -> "Đang trong kỳ kinh"
                pred.isLate -> "Trễ ${pred.lateDays} ngày • $phaseShort"
                else -> "Còn ${pred.daysUntilNextPeriod} ngày tới kỳ"
            }
            tipLine = when (pred.phase) {
                CyclePhase.MENSTRUAL -> "Giữ ấm bụng & nghỉ ngơi sớm nhé"
                CyclePhase.FOLLICULAR -> "Năng lượng dồi dào, giữ nhịp ngủ ngon"
                CyclePhase.FERTILE -> "Dễ thụ thai • Lắng nghe cơ thể"
                CyclePhase.OVULATION -> "Hôm nay rụng trứng • Uống đủ nước"
                CyclePhase.PMS -> "Sắp đến kỳ • Ăn nhẹ, thư giãn nhé"
                CyclePhase.LUTEAL -> "Ngày bình thường • Uống đủ nước, ngủ sớm"
            }
        } else {
            heroText = when {
                pred.phase == CyclePhase.MENSTRUAL -> "Đang đến kỳ"
                pred.isLate -> "Trễ ${pred.lateDays} ngày"
                else -> "Còn ${pred.daysUntilNextPeriod} ngày"
            }
            subLine = "Ngày ${pred.currentDayOfCycle} • $phaseShort"
            tipLine = when (pred.phase) {
                CyclePhase.MENSTRUAL -> "Pha trà ấm & chuẩn bị túi chườm nhé"
                CyclePhase.FOLLICULAR -> "Ngày vui vẻ • Rủ đi ăn ngon, hẹn hò"
                CyclePhase.FERTILE -> "Nhẹ nhàng & tinh tế bên người ấy"
                CyclePhase.OVULATION -> "Quan tâm & dành lời khen ngọt ngào"
                CyclePhase.PMS -> "Mua đồ ngọt nhỏ & hỏi thăm nhẹ"
                CyclePhase.LUTEAL -> "Ngày thường • Lắng nghe, nhắc ngủ sớm"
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

// ---------- 4. Shared Mood Jar Widget (Native RemoteViews + ViewFlipper @ ~22 FPS directly inside Launcher!) ----------
object MoodJarWidgetPrefs {
    private const val PREF_NAME = "hieuly_mood_jar_native_widget"
    private const val KEY_MODE_PREFIX = "mode_"
    private const val KEY_SHUFFLE_PREFIX = "shuffle_"

    fun isMonthMode(context: Context, appWidgetId: Int): Boolean =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean("$KEY_MODE_PREFIX$appWidgetId", false)

    fun toggleMonthMode(context: Context, appWidgetId: Int): Boolean {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val next = !prefs.getBoolean("$KEY_MODE_PREFIX$appWidgetId", false)
        prefs.edit().putBoolean("$KEY_MODE_PREFIX$appWidgetId", next).apply()
        return next
    }

    fun getShuffleSeed(context: Context, appWidgetId: Int): Int =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getInt("$KEY_SHUFFLE_PREFIX$appWidgetId", 0)

    fun nextShuffleSeed(context: Context, appWidgetId: Int): Int {
        val prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val next = prefs.getInt("$KEY_SHUFFLE_PREFIX$appWidgetId", 0) + 1
        prefs.edit().putInt("$KEY_SHUFFLE_PREFIX$appWidgetId", next).apply()
        return next
    }
}

class MoodJarWidgetReceiver : android.appwidget.AppWidgetProvider() {

    companion object {
        const val ACTION_TOGGLE_MODE = "com.vn.hieuly.ACTION_MOOD_JAR_TOGGLE_MODE"
        const val ACTION_BOUNCE = "com.vn.hieuly.ACTION_MOOD_JAR_BOUNCE"
        private const val EXTRA_WIDGET_ID = "extra_widget_id"
        private val activeBounceSeq = java.util.concurrent.atomic.AtomicInteger(0)

        private val FRAME_VIEW_IDS = intArrayOf(
            com.vn.hieuly.R.id.jar_frame_0,
            com.vn.hieuly.R.id.jar_frame_1,
            com.vn.hieuly.R.id.jar_frame_2,
            com.vn.hieuly.R.id.jar_frame_3,
            com.vn.hieuly.R.id.jar_frame_4,
            com.vn.hieuly.R.id.jar_frame_5,
            com.vn.hieuly.R.id.jar_frame_6,
            com.vn.hieuly.R.id.jar_frame_7,
            com.vn.hieuly.R.id.jar_frame_8,
            com.vn.hieuly.R.id.jar_frame_9,
            com.vn.hieuly.R.id.jar_frame_10,
            com.vn.hieuly.R.id.jar_frame_11,
        )

        private fun toCompactRgb565(src: android.graphics.Bitmap, w: Int = 320, h: Int = 160): android.graphics.Bitmap {
            val scaled = android.graphics.Bitmap.createScaledBitmap(src, w, h, true)
            val out = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.RGB_565)
            android.graphics.Canvas(out).drawBitmap(scaled, 0f, 0f, null)
            if (scaled !== src) scaled.recycle()
            return out
        }

        private suspend fun bindCommonHeaderAndRows(
            context: Context,
            appWidgetId: Int,
            rv: android.widget.RemoteViews,
            compactBg: Boolean,
        ): Triple<Boolean, Boolean, List<com.vn.hieuly.core.model.MoodEntry>> {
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
            val isMonthMode = MoodJarWidgetPrefs.isMonthMode(context, appWidgetId)

            val primaryText = if (hasBg) android.graphics.Color.WHITE else android.graphics.Color.rgb(43, 34, 66)
            val subtleText = if (hasBg) android.graphics.Color.rgb(233, 213, 255) else android.graphics.Color.rgb(109, 40, 217)
            val activeText = if (hasBg) android.graphics.Color.rgb(59, 36, 117) else android.graphics.Color.rgb(76, 29, 149)

            val rootBgRes = if (hasBg) com.vn.hieuly.R.drawable.widget_mood_root_dark else com.vn.hieuly.R.drawable.widget_mood_root_light
            val pillBgRes = if (hasBg) com.vn.hieuly.R.drawable.widget_mood_pill_bg_dark else com.vn.hieuly.R.drawable.widget_mood_pill_bg_light
            val activeBgRes = if (hasBg) com.vn.hieuly.R.drawable.widget_mood_pill_active_dark else com.vn.hieuly.R.drawable.widget_mood_pill_active_light

            rv.setInt(com.vn.hieuly.R.id.mood_root, "setBackgroundResource", rootBgRes)
            if (bg != null) {
                rv.setViewVisibility(com.vn.hieuly.R.id.mood_bg_image, android.view.View.VISIBLE)
                rv.setImageViewBitmap(
                    com.vn.hieuly.R.id.mood_bg_image,
                    if (compactBg) toCompactRgb565(bg) else bg,
                )
            } else {
                rv.setViewVisibility(com.vn.hieuly.R.id.mood_bg_image, android.view.View.GONE)
            }

            rv.setInt(com.vn.hieuly.R.id.mood_mode_toggle, "setBackgroundResource", pillBgRes)
            rv.setInt(com.vn.hieuly.R.id.mood_row_me, "setBackgroundResource", pillBgRes)
            rv.setInt(com.vn.hieuly.R.id.mood_row_partner, "setBackgroundResource", pillBgRes)

            rv.setInt(com.vn.hieuly.R.id.mood_tab_today, "setBackgroundResource", if (!isMonthMode) activeBgRes else 0)
            rv.setTextColor(com.vn.hieuly.R.id.mood_tab_today, if (!isMonthMode) activeText else primaryText)
            rv.setInt(com.vn.hieuly.R.id.mood_tab_month, "setBackgroundResource", if (isMonthMode) activeBgRes else 0)
            rv.setTextColor(com.vn.hieuly.R.id.mood_tab_month, if (isMonthMode) activeText else primaryText)

            rv.setTextColor(com.vn.hieuly.R.id.mood_title, primaryText)
            rv.setTextViewText(com.vn.hieuly.R.id.mood_label_me, myLabel)
            rv.setTextColor(com.vn.hieuly.R.id.mood_label_me, primaryText)
            rv.setTextViewText(com.vn.hieuly.R.id.mood_label_partner, partnerLabel)
            rv.setTextColor(com.vn.hieuly.R.id.mood_label_partner, subtleText)

            val todayIso = LocalDate.now().toString()
            val monthKey = YearMonth.now().toString()
            val todayEntries = WidgetStore.getTodayMoods(context, todayIso)
            val jarEntries = if (isMonthMode) WidgetStore.getMonthMoods(context, monthKey) else todayEntries

            val myEntries = todayEntries.filter { it.userId == myId }
            val partnerEntries = todayEntries.filter { it.userId != myId }
            val barW = if (compactBg) 140 else 220
            val barH = if (compactBg) 38 else 60
            rv.setImageViewBitmap(com.vn.hieuly.R.id.mood_bar_me, WidgetStore.renderMoodSlotRowBitmap(myEntries, hasBg, barW, barH))
            rv.setImageViewBitmap(com.vn.hieuly.R.id.mood_bar_partner, WidgetStore.renderMoodSlotRowBitmap(partnerEntries, hasBg, barW, barH))

            // Click intents
            val toggleIntent = android.content.Intent(context, MoodJarWidgetReceiver::class.java).apply {
                action = ACTION_TOGGLE_MODE
                putExtra(EXTRA_WIDGET_ID, appWidgetId)
            }
            val togglePending = android.app.PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 1,
                toggleIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            rv.setOnClickPendingIntent(com.vn.hieuly.R.id.mood_mode_toggle, togglePending)

            val openIntent = android.content.Intent(context, MainActivity::class.java).apply {
                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("open_route", "mood")
            }
            val openPending = android.app.PendingIntent.getActivity(
                context,
                appWidgetId * 10 + 2,
                openIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            rv.setOnClickPendingIntent(com.vn.hieuly.R.id.mood_right_panel, openPending)

            return Triple(hasBg, isMonthMode, jarEntries)
        }

        private suspend fun updateWidgetResting(context: Context, appWidgetId: Int) {
            val mgr = android.appwidget.AppWidgetManager.getInstance(context)
            val rv = android.widget.RemoteViews(context.packageName, com.vn.hieuly.R.layout.widget_mood_jar)
            val (hasBg, isMonthMode, jarEntries) = bindCommonHeaderAndRows(context, appWidgetId, rv, compactBg = false)
            val shuffleSeed = MoodJarWidgetPrefs.getShuffleSeed(context, appWidgetId)
            val jarBitmap = WidgetStore.renderMoodJarBitmap(
                entries = jarEntries,
                hasBg = hasBg,
                isMonthMode = isMonthMode,
                bounceFrame = 0,
                shuffleSeed = shuffleSeed,
            )
            rv.setImageViewBitmap(com.vn.hieuly.R.id.mood_jar_image, jarBitmap)

            val bounceIntent = android.content.Intent(context, MoodJarWidgetReceiver::class.java).apply {
                action = ACTION_BOUNCE
                putExtra(EXTRA_WIDGET_ID, appWidgetId)
            }
            val bouncePending = android.app.PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 3,
                bounceIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            rv.setOnClickPendingIntent(com.vn.hieuly.R.id.mood_jar_image, bouncePending)
            mgr.updateAppWidget(appWidgetId, rv)
        }

        private suspend fun playWidgetBounceFlipper(context: Context, appWidgetId: Int, mySeq: Int) {
            val mgr = android.appwidget.AppWidgetManager.getInstance(context)
            val newSeed = MoodJarWidgetPrefs.nextShuffleSeed(context, appWidgetId)
            val rv = android.widget.RemoteViews(context.packageName, com.vn.hieuly.R.layout.widget_mood_jar_bounce)
            val (hasBg, isMonthMode, jarEntries) = bindCommonHeaderAndRows(context, appWidgetId, rv, compactBg = true)

            // 12 pre-rendered frames played natively inside Launcher's ViewFlipper at ~22 FPS (46ms/frame = ZERO IPC lag!)
            // Sized at 116x106 (~49KB/frame) + RGB_565 bg (~100KB) so total parcel stays safely under 1 MB Binder ceiling!
            for (i in FRAME_VIEW_IDS.indices) {
                val frameIdx = if (i == FRAME_VIEW_IDS.lastIndex) 0 else ((i + 1) * 17f / 11f).toInt().coerceIn(1, 17)
                val frameBmp = WidgetStore.renderMoodJarBitmap(
                    entries = jarEntries,
                    hasBg = hasBg,
                    isMonthMode = isMonthMode,
                    bounceFrame = frameIdx,
                    shuffleSeed = newSeed,
                    outW = 116,
                    outH = 106,
                )
                rv.setImageViewBitmap(FRAME_VIEW_IDS[i], frameBmp)
            }

            val bounceIntent = android.content.Intent(context, MoodJarWidgetReceiver::class.java).apply {
                action = ACTION_BOUNCE
                putExtra(EXTRA_WIDGET_ID, appWidgetId)
            }
            val bouncePending = android.app.PendingIntent.getBroadcast(
                context,
                appWidgetId * 10 + 3,
                bounceIntent,
                android.app.PendingIntent.FLAG_UPDATE_CURRENT or android.app.PendingIntent.FLAG_IMMUTABLE,
            )
            rv.setOnClickPendingIntent(com.vn.hieuly.R.id.mood_jar_flipper, bouncePending)

            if (activeBounceSeq.get() != mySeq) return
            mgr.updateAppWidget(appWidgetId, rv)

            // Let Launcher play the full 12-frame animation (12 * 46ms = 552ms), then swap back to crisp static resting jar!
            kotlinx.coroutines.delay(580L)
            if (activeBounceSeq.get() == mySeq) {
                updateWidgetResting(context, appWidgetId)
            }
        }

        suspend fun updateAll(context: Context) {
            val mgr = android.appwidget.AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(android.content.ComponentName(context, MoodJarWidgetReceiver::class.java))
            for (id in ids) {
                runCatching { updateWidgetResting(context, id) }
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: android.appwidget.AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        val pending = goAsync()
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            try {
                for (id in appWidgetIds) {
                    runCatching { updateWidgetResting(context, id) }
                }
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: android.content.Intent) {
        when (intent.action) {
            ACTION_TOGGLE_MODE -> {
                val widgetId = intent.getIntExtra(EXTRA_WIDGET_ID, android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID)
                if (widgetId != android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val pending = goAsync()
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        try {
                            activeBounceSeq.incrementAndGet()
                            MoodJarWidgetPrefs.toggleMonthMode(context, widgetId)
                            updateWidgetResting(context, widgetId)
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }
            ACTION_BOUNCE -> {
                val widgetId = intent.getIntExtra(EXTRA_WIDGET_ID, android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID)
                if (widgetId != android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val mySeq = activeBounceSeq.incrementAndGet()
                    val pending = goAsync()
                    kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
                        try {
                            playWidgetBounceFlipper(context, widgetId, mySeq)
                        } finally {
                            pending.finish()
                        }
                    }
                }
            }
            else -> super.onReceive(context, intent)
        }
    }
}
