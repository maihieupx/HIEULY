package com.vn.hieuly

import android.content.Context
import android.graphics.BitmapFactory
import androidx.glance.appwidget.updateAll
import com.vn.hieuly.core.data.SessionStore
import com.vn.hieuly.core.data.SettingsRepository
import com.vn.hieuly.core.model.ScreenNote
import com.vn.hieuly.core.network.HieulyApiClient
import com.vn.hieuly.core.network.RealtimeClient
import com.vn.hieuly.core.notifications.HieulyNotificationManager
import com.vn.hieuly.feature.screennote.ScreenNoteWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import java.io.File

class AppContainer(val context: Context) {
    val settings = SettingsRepository(context)
    val sessionStore = SessionStore(context)
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var cachedBaseUrl: String = BuildConfig.API_BASE_URL

    @Volatile
    var cachedToken: String = ""

    val api = HieulyApiClient(
        baseUrlProvider = { cachedBaseUrl },
        tokenProvider = { cachedToken },
    )

    val realtime = RealtimeClient(
        okHttp = api.okHttp,
        baseUrlProvider = { cachedBaseUrl },
        tokenProvider = { cachedToken },
    )

    private val json = Json { ignoreUnknownKeys = true }

    init {
        appScope.launch {
            settings.appearance.collect { app ->
                cachedBaseUrl = app.serverUrl
            }
        }
        appScope.launch {
            sessionStore.session.collect { sess ->
                cachedToken = sess.token
                if (sess.token.isNotBlank() && sess.couple != null) {
                    realtime.connect()
                }
            }
        }
        appScope.launch {
            realtime.events.collect { env ->
                val sess = sessionStore.current()
                val myId = sess.user?.id.orEmpty()
                val partnerName = sess.couple?.partnerCoupleNickname(myId) ?: "Người yêu"
                val appSettings = settings.appearance.first()

                when (env.type) {
                    "screen_note_updated" -> {
                        val note = env.payload?.let { runCatching { json.decodeFromJsonElement<ScreenNote>(it) }.getOrNull() }
                        if (note != null) {
                            handleIncomingScreenNote(note, myId, partnerName, appSettings.autoLockWallpaper, appSettings.lockScreenNotifEnabled)
                        }
                    }
                    "chat_message" -> {
                        if (env.senderId != null && env.senderId != myId) {
                            val text = env.payload?.get("content")?.toString()?.trim('"').orEmpty()
                            val msgType = env.payload?.get("msgType")?.toString()?.trim('"').orEmpty()
                            val preview = if (msgType == "drawing") "Đã gửi một nét vẽ 🎨" else text.ifBlank { "Tin nhắn mới" }
                            HieulyNotificationManager.showChatNotification(context, partnerName, preview)
                        }
                    }
                    "wishlist_reminder" -> {
                        if (env.senderId != null && env.senderId != myId) {
                            val msg = env.payload?.get("message")?.toString()?.trim('"').orEmpty()
                            HieulyNotificationManager.showReminderNotification(
                                context,
                                "$partnerName gửi lời nhắc Wishlist",
                                msg.ifBlank { "Nhớ lưu món đồ bạn thích nhé!" },
                                "wishlist"
                            )
                        }
                    }
                }
            }
        }
    }

    suspend fun handleIncomingScreenNote(
        note: ScreenNote,
        myId: String,
        authorName: String,
        autoLockWallpaper: Boolean,
        showNotif: Boolean,
    ) {
        val url = api.mediaUrl(note.imageKey)
        val bytes = api.downloadBytes(url).getOrNull() ?: return
        val dir = File(context.filesDir, "screen_notes").apply { mkdirs() }
        val file = File(dir, "latest_note.png")
        file.writeBytes(bytes)

        val resolvedAuthor = if (note.authorId == myId) "Bạn" else authorName
        sessionStore.saveLatestScreenNote(file.absolutePath, note.caption, resolvedAuthor, note.createdAt)
        runCatching { ScreenNoteWidget().updateAll(context) }

        val bitmap = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
        if (note.authorId != myId && showNotif) {
            HieulyNotificationManager.showScreenNoteNotification(context, resolvedAuthor, note.caption, bitmap)
        }
        if (note.authorId != myId && autoLockWallpaper && bitmap != null) {
            HieulyNotificationManager.applyLockScreenWallpaper(context, bitmap)
        }
    }
}
