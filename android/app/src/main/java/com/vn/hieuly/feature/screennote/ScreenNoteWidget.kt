package com.vn.hieuly.feature.screennote

import android.content.Context
import android.graphics.BitmapFactory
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
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.vn.hieuly.MainActivity
import com.vn.hieuly.core.data.SessionStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ScreenNoteWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val session = SessionStore(context).current()
        val myId = session.user?.id.orEmpty()
        val partnerName = session.couple?.partnerCoupleNickname(myId)?.takeIf { it.isNotBlank() } ?: "Người yêu"

        // Never display our own drawing on our own widget (clears legacy cached "Bạn" notes).
        val isPartnerNote = session.latestNoteAuthor.isNotBlank() &&
            !session.latestNoteAuthor.equals("Bạn", ignoreCase = true)

        val noteFile = if (isPartnerNote) {
            session.latestNotePath.takeIf { it.isNotBlank() }?.let { File(it) }
        } else null

        val bitmap = if (noteFile != null && noteFile.exists()) {
            runCatching { BitmapFactory.decodeFile(noteFile.absolutePath) }.getOrNull()
        } else null

        val timeText = if (bitmap != null && session.latestNoteTime > 0L) {
            SimpleDateFormat("HH:mm • dd/MM", Locale.getDefault()).format(Date(session.latestNoteTime))
        } else ""

        provideContent {
            ScreenNoteWidgetContent(
                partnerName = partnerName,
                author = if (bitmap != null) session.latestNoteAuthor.ifBlank { partnerName } else partnerName,
                caption = if (bitmap != null) session.latestNoteCaption.trim() else "",
                timeText = timeText,
                bitmap = bitmap
            )
        }
    }
}

@Composable
private fun ScreenNoteWidgetContent(
    partnerName: String,
    author: String,
    caption: String,
    timeText: String,
    bitmap: android.graphics.Bitmap?,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(Color(0xFFF3EEFF))
            .clickable(actionStartActivity<MainActivity>()),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            // Fit drawing cleanly without cropping strokes on any widget aspect ratio
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = "Lời nhắc vẽ từ $author",
                contentScale = ContentScale.Fit,
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(6.dp)
            )
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(14.dp)
                        .background(Color(0xD8FFFFFF))
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = if (timeText.isNotBlank()) "$author • $timeText" else author,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(Color(0xFF5B4BB7)),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        if (caption.isNotBlank()) {
                            Spacer(modifier = GlanceModifier.height(1.dp))
                            Text(
                                text = caption,
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(Color(0xFF1F1635)),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                    }
                }
            }
        } else {
            // Balanced, centered empty state waiting for partner's drawing
            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = GlanceModifier
                        .cornerRadius(18.dp)
                        .background(Color(0xFFE4DAFF))
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "💌",
                        style = TextStyle(fontSize = 18.sp)
                    )
                }
                Spacer(modifier = GlanceModifier.height(8.dp))
                Text(
                    text = "Chưa có lời nhắc từ $partnerName",
                    maxLines = 1,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF2D2150)),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                )
                Spacer(modifier = GlanceModifier.height(3.dp))
                Text(
                    text = "Nét vẽ $partnerName gửi sẽ hiện ở đây • Chạm để vẽ tặng",
                    maxLines = 2,
                    style = TextStyle(
                        color = ColorProvider(Color(0xFF6B5F8A)),
                        fontSize = 11.sp,
                        textAlign = TextAlign.Center
                    )
                )
            }
        }
    }
}

class ScreenNoteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ScreenNoteWidget()
}
