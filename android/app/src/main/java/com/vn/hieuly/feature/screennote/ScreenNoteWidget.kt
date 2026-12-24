package com.vn.hieuly.feature.screennote

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import com.vn.hieuly.core.data.SessionStore
import com.vn.hieuly.core.data.SettingsRepository
import com.vn.hieuly.feature.extras.WidgetStore
import kotlinx.coroutines.flow.first
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val KEY_ACTIVE_NOTE_INDEX = intPreferencesKey("active_note_index")
private val KEY_REFRESH_TICK = intPreferencesKey("refresh_tick")

class ScreenNoteWidget : GlanceAppWidget() {

    companion object {
        /**
         * Forces every placed ScreenNoteWidget instance to recompose immediately via Preferences state.
         * Passing resetToNewest=true also jumps the widget straight to index 0 (the newest note).
         */
        suspend fun refreshAll(context: Context, resetToNewest: Boolean = false) {
            val mgr = androidx.glance.appwidget.GlanceAppWidgetManager(context)
            val ids = mgr.getGlanceIds(ScreenNoteWidget::class.java)
            if (resetToNewest) {
                ScreenNoteHistoryStore.setWidgetIndex(context, 0)
            }
            for (glanceId in ids) {
                runCatching {
                    updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
                        prefs.toMutablePreferences().apply {
                            if (resetToNewest) {
                                this[KEY_ACTIVE_NOTE_INDEX] = 0
                            }
                            this[KEY_REFRESH_TICK] = (prefs[KEY_REFRESH_TICK] ?: 0) + 1
                        }
                    }
                    ScreenNoteWidget().update(context, glanceId)
                }
            }
        }
    }

    override val stateDefinition = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val session = SessionStore(context).current()
        val myId = session.user?.id.orEmpty()
        val partnerName = session.couple?.partnerCoupleNickname(myId)?.takeIf { it.isNotBlank() } ?: "Người yêu"
        val app = SettingsRepository(context).appearance.first()
        val dimAlpha = WidgetStore.getBgDim(context)
        val bgBitmap = WidgetStore.loadLiquidGlassBgBitmap(
            context = context,
            glassEnabled = app.glassEnabled,
            glassBlurDp = app.glassBlurDp,
            glassOpacity = app.glassOpacity,
            dimAlpha = dimAlpha,
        )

        provideContent {
            // Read Glance Preferences state inside provideContent so EVERY click recomposes immediately!
            val prefs = currentState<Preferences>()
            val storedIdx = prefs[KEY_ACTIVE_NOTE_INDEX]
            val refreshTick = prefs[KEY_REFRESH_TICK] ?: 0
            @Suppress("UNUSED_VARIABLE") val _tick = refreshTick

            // Widget resets every midnight (00:00): only show partner notes sent TODAY!
            val cachedNotes = ScreenNoteHistoryStore.getTodayPartnerNotes(context)
            val activeIdx = if (cachedNotes.isNotEmpty()) {
                (storedIdx ?: ScreenNoteHistoryStore.getWidgetIndex(context, cachedNotes.size))
                    .coerceIn(0, cachedNotes.size - 1)
            } else 0
            val activeNote = cachedNotes.getOrNull(activeIdx)

            // Fallback to single cached latest partner note ONLY if it was sent today
            val fallbackValid = activeNote == null &&
                session.latestNoteAuthor.isNotBlank() &&
                !session.latestNoteAuthor.equals("Bạn", ignoreCase = true) &&
                ScreenNoteHistoryStore.isFromToday(session.latestNoteTime)

            val filePath = activeNote?.filePath
                ?: if (fallbackValid) session.latestNotePath else ""
            val bitmap = filePath.takeIf { it.isNotBlank() }?.let { path ->
                val f = File(path)
                if (f.exists()) runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull() else null
            }

            val author = activeNote?.authorName?.ifBlank { partnerName }
                ?: if (fallbackValid) session.latestNoteAuthor.ifBlank { partnerName } else partnerName
            val caption = (activeNote?.caption ?: if (fallbackValid) session.latestNoteCaption else "").trim()
            val createdAt = activeNote?.createdAt ?: if (fallbackValid) session.latestNoteTime else 0L
            val timeText = if (bitmap != null && createdAt > 0L) {
                SimpleDateFormat("HH:mm • dd/MM", Locale.getDefault()).format(Date(createdAt))
            } else ""

            val totalCount = if (cachedNotes.isNotEmpty()) cachedNotes.size else if (bitmap != null) 1 else 0

            ScreenNoteWidgetContent(
                partnerName = partnerName,
                author = author,
                caption = caption,
                timeText = timeText,
                bitmap = bitmap,
                bgBitmap = bgBitmap,
                currentIndex = activeIdx,
                totalCount = totalCount,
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
    bitmap: Bitmap?,
    bgBitmap: Bitmap?,
    currentIndex: Int,
    totalCount: Int,
) {
    val hasBg = bgBitmap != null
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .cornerRadius(24.dp)
            .background(if (hasBg) Color(0xFF4C1D95) else Color(0xFFF3EEFF))
    ) {
        if (bgBitmap != null) {
            Image(
                provider = ImageProvider(bgBitmap),
                contentDescription = "Nền kính lỏng widget lời nhắc",
                contentScale = ContentScale.Crop,
                modifier = GlanceModifier.fillMaxSize()
            )
        }

        Column(
            modifier = GlanceModifier
                .fillMaxSize()
                .padding(horizontal = 9.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (bitmap != null) {
                // Sample edge color so the rounded card seamlessly blends with the drawing (pure white for new notes!)
                val cardBg = runCatching {
                    val px = bitmap.getPixel(4.coerceAtMost(bitmap.width - 1), 4.coerceAtMost(bitmap.height - 1))
                    Color(px)
                }.getOrDefault(Color.White)

                // Seamless rounded card (all 4 corners rounded) strictly ABOVE the footer bar!
                Box(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .cornerRadius(18.dp)
                        .background(cardBg)
                        .clickable(actionStartActivity<MainActivity>()),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        provider = ImageProvider(bitmap),
                        contentDescription = "Lời nhắc vẽ từ $author",
                        contentScale = ContentScale.Fit,
                        modifier = GlanceModifier
                            .fillMaxSize()
                            .padding(4.dp)
                    )
                }

                Spacer(modifier = GlanceModifier.height(6.dp))

                // Frosted liquid glass footer pill strictly below the white drawing card
                val glassPillBg = if (hasBg) Color(0x52FFFFFF) else Color(0xDCFFFFFF)
                val glassBtnBg = if (hasBg) Color(0x5EFFFFFF) else Color(0xFFFFFFFF)
                val glassBtnInactiveBg = if (hasBg) Color(0x28FFFFFF) else Color(0x66FFFFFF)
                val glassHeaderColor = if (hasBg) Color.White else Color(0xFF4C3BA0)
                val glassCaptionColor = if (hasBg) Color(0xFFF3E8FF) else Color(0xFF211738)
                val glassBtnInactiveText = if (hasBg) Color(0x99FFFFFF) else Color(0xFF9F95BF)

                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .cornerRadius(14.dp)
                        .background(glassPillBg)
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (totalCount > 1) {
                        val canNewer = currentIndex > 0 // left button -> newer
                        Box(
                            modifier = GlanceModifier
                                .size(28.dp)
                                .cornerRadius(14.dp)
                                .background(if (canNewer) glassBtnBg else glassBtnInactiveBg)
                                .clickable(actionRunCallback<NewerScreenNoteAction>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "‹",
                                style = TextStyle(
                                    color = ColorProvider(if (canNewer) glassHeaderColor else glassBtnInactiveText),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(5.dp))
                    }

                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .clickable(actionStartActivity<MainActivity>()),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        val header = buildString {
                            append(author)
                            if (timeText.isNotBlank()) append(" • $timeText")
                            if (totalCount > 1) append("  (${currentIndex + 1}/$totalCount)")
                        }
                        Text(
                            text = header,
                            maxLines = 1,
                            style = TextStyle(
                                color = ColorProvider(glassHeaderColor),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        )
                        if (caption.isNotBlank()) {
                            Text(
                                text = caption,
                                maxLines = 1,
                                style = TextStyle(
                                    color = ColorProvider(glassCaptionColor),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    textAlign = TextAlign.Center
                                )
                            )
                        }
                    }

                    if (totalCount > 1) {
                        Spacer(modifier = GlanceModifier.width(5.dp))
                        val canOlder = currentIndex < totalCount - 1 // right button -> older
                        Box(
                            modifier = GlanceModifier
                                .size(28.dp)
                                .cornerRadius(14.dp)
                                .background(if (canOlder) glassBtnBg else glassBtnInactiveBg)
                                .clickable(actionRunCallback<OlderScreenNoteAction>()),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "›",
                                style = TextStyle(
                                    color = ColorProvider(if (canOlder) glassHeaderColor else glassBtnInactiveText),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = GlanceModifier
                        .fillMaxSize()
                        .clickable(actionStartActivity<MainActivity>())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = GlanceModifier
                            .cornerRadius(16.dp)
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
                            color = ColorProvider(if (hasBg) Color.White else Color(0xFF2D2150)),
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
                            color = ColorProvider(if (hasBg) Color(0xFFE9D5FF) else Color(0xFF6B5F8A)),
                            fontSize = 11.sp,
                            textAlign = TextAlign.Center
                        )
                    )
                }
            }
        }
    }
}

class OlderScreenNoteAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val nextIdx = ScreenNoteHistoryStore.stepWidgetIndex(context, +1)
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            prefs.toMutablePreferences().apply {
                this[KEY_ACTIVE_NOTE_INDEX] = nextIdx
                this[KEY_REFRESH_TICK] = (prefs[KEY_REFRESH_TICK] ?: 0) + 1
            }
        }
        ScreenNoteWidget().update(context, glanceId)
    }
}

class NewerScreenNoteAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val nextIdx = ScreenNoteHistoryStore.stepWidgetIndex(context, -1)
        updateAppWidgetState(context, PreferencesGlanceStateDefinition, glanceId) { prefs ->
            prefs.toMutablePreferences().apply {
                this[KEY_ACTIVE_NOTE_INDEX] = nextIdx
                this[KEY_REFRESH_TICK] = (prefs[KEY_REFRESH_TICK] ?: 0) + 1
            }
        }
        ScreenNoteWidget().update(context, glanceId)
    }
}

class ScreenNoteWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ScreenNoteWidget()
}
