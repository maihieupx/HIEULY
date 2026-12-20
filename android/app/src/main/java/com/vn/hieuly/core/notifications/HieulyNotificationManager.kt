package com.vn.hieuly.core.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.vn.hieuly.MainActivity
import com.vn.hieuly.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

object HieulyNotificationManager {
    private const val CHANNEL_SCREEN_NOTE = "hieuly_screen_note_v2"
    private const val CHANNEL_CHAT = "hieuly_chat_v2"
    private const val CHANNEL_UPDATES = "hieuly_updates_v2"

    private const val GROUP_CHAT = "com.vn.hieuly.CHAT"
    private val nextId = AtomicInteger(2000)

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val noteChannel = NotificationChannel(
            CHANNEL_SCREEN_NOTE,
            "Lời nhắc vẽ lên màn hình",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Hiển thị nét vẽ realtime từ người yêu trên màn hình khóa"
            enableVibration(true)
            enableLights(true)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }
        val chatChannel = NotificationChannel(
            CHANNEL_CHAT,
            "Tin nhắn cặp đôi",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Thông báo tin nhắn, ảnh và nét vẽ mới từ người yêu"
            enableVibration(true)
            enableLights(true)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }
        val updatesChannel = NotificationChannel(
            CHANNEL_UPDATES,
            "Cập nhật & Nhắc nhở cặp đôi",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Thông báo hũ tâm trạng, wishlist, cập nhật kỳ kinh và hồ sơ cặp đôi"
            enableVibration(true)
            enableLights(true)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannels(listOf(noteChannel, chatChannel, updatesChannel))
    }

    private fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                return false
            }
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun openAppIntent(context: Context, dest: String = "home"): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("open_route", dest)
        }
        return PendingIntent.getActivity(
            context,
            dest.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun showScreenNoteNotification(
        context: Context,
        authorName: String,
        caption: String,
        bitmap: Bitmap?,
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        runCatching {
            val builder = NotificationCompat.Builder(context, CHANNEL_SCREEN_NOTE)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("$authorName vừa vẽ lên màn hình của bạn ❤️")
                .setContentText(caption.ifBlank { "Chạm để xem và vẽ lại cho người ấy" })
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(openAppIntent(context, "screen_note"))

            if (bitmap != null) {
                builder.setStyle(
                    NotificationCompat.BigPictureStyle()
                        .bigPicture(bitmap)
                        .setSummaryText(caption.ifBlank { "Lời nhắc realtime từ $authorName" })
                )
            }

            NotificationManagerCompat.from(context).notify(nextId.incrementAndGet(), builder.build())
        }
    }

    fun showChatNotification(context: Context, senderName: String, message: String) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        runCatching {
            val notif = NotificationCompat.Builder(context, CHANNEL_CHAT)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(senderName)
                .setContentText(message)
                .setStyle(NotificationCompat.BigTextStyle().bigText(message))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setGroup(GROUP_CHAT)
                .setAutoCancel(true)
                .setContentIntent(openAppIntent(context, "chat"))
                .build()
            NotificationManagerCompat.from(context).notify(nextId.incrementAndGet(), notif)
        }
    }

    fun showUpdateNotification(
        context: Context,
        title: String,
        body: String,
        route: String,
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        runCatching {
            val notif = NotificationCompat.Builder(context, CHANNEL_UPDATES)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_EVENT)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(openAppIntent(context, route))
                .build()
            NotificationManagerCompat.from(context).notify(nextId.incrementAndGet(), notif)
        }
    }

    fun showReminderNotification(context: Context, title: String, body: String, route: String = "cycle") {
        showUpdateNotification(context, title, body, route)
    }

    /** Optional user-enabled feature: sets lock screen wallpaper only (Google Play compliant). */
    suspend fun applyLockScreenWallpaper(context: Context, bitmap: Bitmap): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val wm = WallpaperManager.getInstance(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    wm.setBitmap(bitmap, null, true, WallpaperManager.FLAG_LOCK)
                } else {
                    wm.setBitmap(bitmap)
                }
                Unit
            }
        }
}
