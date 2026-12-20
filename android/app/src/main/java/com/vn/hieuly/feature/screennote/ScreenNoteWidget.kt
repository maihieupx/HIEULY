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
        val noteFile = session.latestNotePath.takeIf { it.isNotBlank() }?.let { File(it) }
        val bitmap = if (noteFile != null && noteFile.exists()) {
            runCatching { BitmapFactory.decodeFile(noteFile.absolutePath) }.getOrNull()
        } else null

        val timeText = if (session.latestNoteTime > 0L) {
            SimpleDateFormat("HH:mm • dd/MM", Locale.getDefault()).format(Date(session.latestNoteTime))
        } else "Chưa có nét vẽ"

        provideContent {
            ScreenNoteWidgetContent(
                author = session.latestNoteAuthor.ifBlank { "HIEULY" },
                caption = session.latestNoteCaption.ifBlank { "Chạm để vẽ lời nhắc lên màn hình người yêu" },
                timeText = timeText,
                bitmap = bitmap
            )
        }
    }
}

@Composable
private fun ScreenNoteWidgetContent(
    author: String,
    caption: String,
    timeText: String,
    bitmap: android.graphics.Bitmap?,
) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(22.dp)
            .background(Color(0xFFF3EEFF))
            .clickable(actionStartActivity<MainActivity>()),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                provider = ImageProvider(bitmap),
                contentDescription = "Lời nhắc vẽ",
                contentScale = ContentScale.Crop,
                modifier = GlanceModifier.fillMaxSize()
            )
        }
        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(12.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .cornerRadius(12.dp)
                    .background(Color(0xCCFFFFFF))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "$author • $timeText",
                        style = TextStyle(
                            color = ColorProvider(Color(0xFF5B4BB7)),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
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
}

class ScreenNoteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ScreenNoteWidget()
}
