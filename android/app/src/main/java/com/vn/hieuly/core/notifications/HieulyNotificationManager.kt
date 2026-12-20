package com.vn.hieuly.core.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.WallpaperManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.vn.hieuly.MainActivity
import com.vn.hieuly.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object HieulyNotificationManager {
    private const val CHANNEL_SCREEN_NOTE = "hieuly_screen_note"
    private const val CHANNEL_CHAT = "hieuly_chat"
    private const val CHANNEL_REMINDERS = "hieuly_reminders"

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val noteChannel = NotificationChannel(
            CHANNEL_SCREEN_NOTE,
            "Lời nhắc vẽ lên màn hình",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Hiển thị nét vẽ realtime từ người yêu trên màn hình khóa"
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }
        val chatChannel = NotificationChannel(
            CHANNEL_CHAT,
            "Tin nhắn cặp đôi",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Thông báo tin nhắn mới từ người yêu"
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }
        val reminderChannel = NotificationChannel(
            CHANNEL_REMINDERS,
            "Nhắc ngày yêu & Chu kỳ",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Nhắc kỷ niệm, wishlist và ngày đến tháng của người yêu"
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannels(listOf(noteChannel, chatChannel, reminderChannel))
    }

    private fun openAppIntent(context: Context, dest: String = "home"): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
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
        runCatching {
            val builder = NotificationCompat.Builder(context, CHANNEL_SCREEN_NOTE)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("$authorName vừa vẽ lên màn hình của bạn ❤️")
                .setContentText(caption.ifBlank { "Chạm để xem và vẽ lại cho người ấy" })
                .setPriority(NotificationCompat.PRIORITY_HIGH)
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

            NotificationManagerCompat.from(context).notify(1001, builder.build())
        }
    }

    fun showChatNotification(context: Context, senderName: String, message: String) {
        runCatching {
            val notif = NotificationCompat.Builder(context, CHANNEL_CHAT)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(senderName)
                .setContentText(message)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(openAppIntent(context, "chat"))
                .build()
            NotificationManagerCompat.from(context).notify(1002, notif)
        }
    }

    fun showReminderNotification(context: Context, title: String, body: String, route: String = "cycle") {
        runCatching {
            val notif = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setAutoCancel(true)
                .setContentIntent(openAppIntent(context, route))
                .build()
            NotificationManagerCompat.from(context).notify(route.hashCode(), notif)
        }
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
