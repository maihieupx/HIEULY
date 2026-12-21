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
import com.vn.hieuly.core.data.SessionStore
import java.time.LocalDate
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
        val bg = WidgetStore.loadBgBitmap(context)
        val dimAlpha = WidgetStore.getBgDim(context)
        val myAvatar = WidgetStore.loadCircularAvatar(WidgetStore.avatarMeFile(context))
        val partnerAvatar = WidgetStore.loadCircularAvatar(WidgetStore.avatarPartnerFile(context))

        provideContent {
            LoveDaysWidgetContent(
                days = days,
                namesLabel = "$myName  •  $partnerName",
                bgBitmap = bg,
                dimAlpha = dimAlpha,
                myAvatar = myAvatar,
                partnerAvatar = partnerAvatar,
            )
        }
    }
}

@Composable
private fun LoveDaysWidgetContent(
    days: Long,
    namesLabel: String,
    bgBitmap: Bitmap?,
    dimAlpha: Float,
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
                contentDescription = "Nền widget ngày yêu",
                contentScale = ContentScale.Crop,
                modifier = GlanceModifier.fillMaxSize()
            )
            val scrim = Color(0xFF000000).copy(alpha = dimAlpha.coerceIn(0f, 0.7f))
            Box(modifier = GlanceModifier.fillMaxSize().background(scrim)) {}
        }

        Column(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AvatarTile(myAvatar, namesLabel.substringBefore(" ").take(1).ifBlank { "H" })
                Spacer(GlanceModifier.width(8.dp))
                Text("❤️", style = TextStyle(fontSize = 18.sp))
                Spacer(GlanceModifier.width(8.dp))
                AvatarTile(partnerAvatar, namesLabel.substringAfter("•").trim().take(1).ifBlank { "L" })
            }
            Spacer(GlanceModifier.height(6.dp))
            Text(
                text = "$days ngày",
                style = TextStyle(
                    color = ColorProvider(Color.White),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = namesLabel,
                maxLines = 1,
                style = TextStyle(
                    color = ColorProvider(Color(0xFFE9D5FF)),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                )
            )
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
            modifier = GlanceModifier.size(44.dp).cornerRadius(22.dp)
        )
    } else {
        Box(
            modifier = GlanceModifier.size(44.dp).cornerRadius(22.dp).background(Color(0x99FFFFFF)),
            contentAlignment = Alignment.Center
        ) {
            Text(initial, style = TextStyle(color = ColorProvider(Color(0xFF4C1D95)), fontSize = 18.sp, fontWeight = FontWeight.Bold))
        }
    }
}

class LoveDaysWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LoveDaysWidget()
}

// ---------- 2. Cycle Summary Widget ----------
class CycleSummaryWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val (title, subtitle) = WidgetStore.getCycleSummary(context)
        provideContent {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(22.dp)
                    .background(Color(0xFFFCE7F3))
                    .clickable(actionStartActivity<MainActivity>())
                    .padding(14.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Column(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "🌸 Chu kỳ yêu thương",
                        style = TextStyle(color = ColorProvider(Color(0xFFBE185D)), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(GlanceModifier.height(4.dp))
                    Text(
                        text = title,
                        maxLines = 1,
                        style = TextStyle(color = ColorProvider(Color(0xFF4A044E)), fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    )
                    Spacer(GlanceModifier.height(2.dp))
                    Text(
                        text = subtitle,
                        maxLines = 2,
                        style = TextStyle(color = ColorProvider(Color(0xFF831843)), fontSize = 11.5.sp)
                    )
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
        provideContent {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(22.dp)
                    .background(Color(0xFFEDE9FE))
                    .clickable(actionStartActivity<MainActivity>())
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🐱", style = TextStyle(fontSize = 26.sp))
                    Text(
                        text = name,
                        maxLines = 1,
                        style = TextStyle(color = ColorProvider(Color(0xFF4C1D95)), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "$age tuổi • $stage",
                        maxLines = 1,
                        style = TextStyle(color = ColorProvider(Color(0xFF6D28D9)), fontSize = 11.sp)
                    )
                    Text(
                        text = "🔥 $streak ngày",
                        style = TextStyle(color = ColorProvider(Color(0xFFEA580C)), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

class PetStatusWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PetStatusWidget()
}
