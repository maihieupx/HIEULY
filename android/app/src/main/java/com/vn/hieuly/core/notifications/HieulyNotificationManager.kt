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
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.vn.hieuly.MainActivity
import com.vn.hieuly.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicInteger

object HieulyNotificationManager {
    private const val CHANNEL_SCREEN_NOTE = "hieuly_screen_note_v3"
    private const val CHANNEL_UPDATES = "hieuly_updates_v3"
    private const val CHANNEL_MOOD_REMINDER = "hieuly_mood_reminder_v3"
    private const val CHANNEL_PERIOD_CARE = "hieuly_period_care_v1"

    const val MOOD_REMINDER_NOTIF_ID = 1999
    const val PERIOD_CARE_NOTIF_ID = 1998
    private val nextId = AtomicInteger(2000)

    private fun brieflyWakeCpu(context: Context) {
        runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return
            @Suppress("DEPRECATION")
            val wl = pm.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "HIEULY:NotifWake")
            wl.setReferenceCounted(false)
            wl.acquire(2500L)
        }
    }

    private fun defaultSoundUri(): Uri =
        RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

    private fun notificationAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    fun ensureChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // Remove legacy v2 channels & removed chat channel
        listOf("hieuly_screen_note_v2", "hieuly_chat_v2", "hieuly_chat_v3", "hieuly_updates_v2").forEach { oldId ->
            runCatching { nm.deleteNotificationChannel(oldId) }
        }
        val soundUri = defaultSoundUri()
        val audioAttrs = notificationAudioAttributes()
        val pattern = longArrayOf(0, 220, 120, 220)

        val noteChannel = NotificationChannel(
            CHANNEL_SCREEN_NOTE,
            "Note màn hình khóa",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Hiển thị nét vẽ realtime từ người yêu trên màn hình khóa"
            setSound(soundUri, audioAttrs)
            enableVibration(true)
            vibrationPattern = pattern
            enableLights(true)
            setShowBadge(true)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }
        val updatesChannel = NotificationChannel(
            CHANNEL_UPDATES,
            "Cập nhật & Nhắc nhở cặp đôi",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Thông báo nổi kèm âm thanh khi có thay đổi mới trong app"
            setSound(soundUri, audioAttrs)
            enableVibration(true)
            vibrationPattern = pattern
            enableLights(true)
            setShowBadge(true)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }
        val moodReminderChannel = NotificationChannel(
            CHANNEL_MOOD_REMINDER,
            "Nhắc nhở Hũ tâm trạng",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Nhắc riêng bạn mỗi 15 phút khi chưa cập nhật Hũ tâm trạng đúng giờ"
            setSound(soundUri, audioAttrs)
            enableVibration(true)
            vibrationPattern = pattern
            enableLights(true)
            setShowBadge(true)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
        }
        val periodCareChannel = NotificationChannel(
            CHANNEL_PERIOD_CARE,
            "Chăm sóc riêng ngày đèn đỏ",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Nhắc riêng bạn nữ thay băng, giữ ấm và uống nước ấm trong kỳ kinh"
            setSound(soundUri, audioAttrs)
            enableVibration(true)
            vibrationPattern = pattern
            enableLights(true)
            setShowBadge(true)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
        }
        nm.createNotificationChannels(
            listOf(noteChannel, updatesChannel, moodReminderChannel, periodCareChannel)
        )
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
        val title = "$authorName vừa gửi Note mới ❤️"
        val body = caption.ifBlank { "Chạm để xem và vẽ lại cho người ấy" }
        UnreadActivityStore.add(context, title, body, "screen_note")
        if (!canPostNotifications(context)) return
        brieflyWakeCpu(context)
        ensureChannels(context)
        runCatching {
            val builder = NotificationCompat.Builder(context, CHANNEL_SCREEN_NOTE)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setSound(defaultSoundUri())
                .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(false)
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

    fun showUpdateNotification(
        context: Context,
        title: String,
        body: String,
        route: String,
    ) {
        UnreadActivityStore.add(context, title, body, route)
        if (!canPostNotifications(context)) return
        brieflyWakeCpu(context)
        ensureChannels(context)
        runCatching {
            val notif = NotificationCompat.Builder(context, CHANNEL_UPDATES)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setSound(defaultSoundUri())
                .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(false)
                .setAutoCancel(true)
                .setContentIntent(openAppIntent(context, route))
                .build()
            NotificationManagerCompat.from(context).notify(nextId.incrementAndGet(), notif)
        }
    }

    fun showMoodReminderNotification(
        context: Context,
        title: String,
        body: String,
        stableId: String? = null,
    ) {
        UnreadActivityStore.add(context, title, body, "mood", stableId = stableId, isTask = true)
        if (!canPostNotifications(context)) return
        brieflyWakeCpu(context)
        ensureChannels(context)
        runCatching {
            val notif = NotificationCompat.Builder(context, CHANNEL_MOOD_REMINDER)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setSound(defaultSoundUri())
                .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE or NotificationCompat.DEFAULT_LIGHTS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOnlyAlertOnce(false)
                .setAutoCancel(true)
                .setContentIntent(openAppIntent(context, "mood"))
                .build()
            NotificationManagerCompat.from(context).notify(MOOD_REMINDER_NOTIF_ID, notif)
        }
    }

    fun cancelMoodReminder(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(MOOD_REMINDER_NOTIF_ID)
        }
    }

    fun showPeriodCareNotification(
        context: Context,
        title: String,
        body: String,
    ) {
        if (!canPostNotifications(context)) return
        brieflyWakeCpu(context)
        ensureChannels(context)
        runCatching {
            val notif = NotificationCompat.Builder(context, CHANNEL_PERIOD_CARE)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setSound(defaultSoundUri())
                .setDefaults(NotificationCompat.DEFAULT_SOUND or NotificationCompat.DEFAULT_VIBRATE)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setOnlyAlertOnce(false)
                .setAutoCancel(true)
                .setContentIntent(openAppIntent(context, "cycle"))
                .build()
            NotificationManagerCompat.from(context).notify(PERIOD_CARE_NOTIF_ID, notif)
        }
    }

    fun cancelPeriodCareReminder(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(PERIOD_CARE_NOTIF_ID)
        }
    }

    fun showReminderNotification(context: Context, title: String, body: String, route: String = "cycle") {
        showUpdateNotification(context, title, body, route)
    }

    /** One-time cleanup: restores the phone's lock screen wallpaper back to its original state if this app had previously overwritten it. */
    suspend fun restoreOriginalLockScreenWallpaper(context: Context): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val wm = WallpaperManager.getInstance(context)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    wm.clear(WallpaperManager.FLAG_LOCK)
                }
                Unit
            }
        }
}
