package com.vn.hieuly.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.data.SessionStore
import com.vn.hieuly.core.model.MoodEntry
import com.vn.hieuly.core.model.MoodSlot
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

object MoodJarReminder {
    const val ACTION_MOOD_REMINDER = "com.vn.hieuly.ACTION_MOOD_REMINDER"
    private const val PREFS_NAME = "hieuly_mood_reminder_prefs"
    private const val WORK_NAME = "hieuly_mood_jar_reminder_15m"
    private const val ALARM_REQ_CODE = 9101
    private const val REPEAT_INTERVAL_MS = 15L * 60L * 1000L

    private val monthFmt = DateTimeFormatter.ofPattern("yyyy-MM")

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun doneKey(userId: String, dateIso: String, slotKey: String) =
        "done_${userId}_${dateIso}_${slotKey}"

    fun isSlotDoneLocal(context: Context, userId: String, dateIso: String, slotKey: String): Boolean =
        prefs(context).getBoolean(doneKey(userId, dateIso, slotKey), false)

    fun markSlotDone(context: Context, userId: String, dateIso: String, slotKey: String) {
        if (userId.isBlank()) return
        prefs(context).edit().putBoolean(doneKey(userId, dateIso, slotKey), true).apply()
        val todayIso = LocalDate.now().toString()
        val currentSlot = MoodSlot.currentSlot(LocalTime.now().hour)
        if (dateIso == todayIso && slotKey.equals(currentSlot.apiKey, ignoreCase = true)) {
            HieulyNotificationManager.cancelMoodReminder(context)
            UnreadActivityStore.dismiss(context, "mood_pending_${dateIso}_${slotKey.lowercase()}")
            scheduleNextSlotStart(context)
        }
    }

    fun syncDoneSlotsFromServerList(
        context: Context,
        userId: String,
        dateIso: String,
        entries: List<MoodEntry>,
    ) {
        if (userId.isBlank()) return
        val myEntries = entries.filter { it.userId == userId && it.entryDate == dateIso && !it.id.startsWith("temp_") }
        val editor = prefs(context).edit()
        val doneSlots = myEntries.map { MoodSlot.fromKey(it.slot) }.toSet()
        MoodSlot.entries.forEach { slot ->
            editor.putBoolean(doneKey(userId, dateIso, slot.apiKey), slot in doneSlots)
        }
        editor.apply()

        val todayIso = LocalDate.now().toString()
        val nowHour = LocalTime.now().hour
        if (dateIso == todayIso && nowHour >= MoodSlot.MORNING.minHour) {
            val activeSlot = MoodSlot.currentSlot(nowHour)
            if (activeSlot in doneSlots) {
                HieulyNotificationManager.cancelMoodReminder(context)
                scheduleNextSlotStart(context)
            }
        }
    }

    fun ensureScheduled(context: Context) {
        val req = PeriodicWorkRequestBuilder<MoodJarReminderWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            req
        )
        scheduleNextAlarm(context, nextCheckTriggerAtMillis())
    }

    fun scheduleNextSlotStart(context: Context) {
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        val nextStart: LocalDateTime = when {
            now.hour < MoodSlot.MORNING.minHour -> today.atTime(MoodSlot.MORNING.minHour, 0)
            now.hour < MoodSlot.NOON.minHour -> today.atTime(MoodSlot.NOON.minHour, 0)
            now.hour < MoodSlot.EVENING.minHour -> today.atTime(MoodSlot.EVENING.minHour, 0)
            else -> today.plusDays(1).atTime(MoodSlot.MORNING.minHour, 0)
        }
        val millis = nextStart.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        scheduleNextAlarm(context, millis)
    }

    private fun nextCheckTriggerAtMillis(): Long {
        val now = LocalDateTime.now()
        return if (now.hour < MoodSlot.MORNING.minHour) {
            now.toLocalDate()
                .atTime(MoodSlot.MORNING.minHour, 0)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        } else {
            System.currentTimeMillis() + REPEAT_INTERVAL_MS
        }
    }

    fun scheduleNextAlarm(context: Context, triggerAtMillis: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, MoodJarReminderReceiver::class.java).apply {
            action = ACTION_MOOD_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val safeTrigger = maxOf(triggerAtMillis, System.currentTimeMillis() + 60_000L)
        runCatching {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, safeTrigger, pi)
        }
    }

    /**
     * Checks ONLY the current logged-in user (never sends anything to partner).
     * If it is time for a mood slot (10h / 14h / 21h) and they haven't updated it yet,
     * shows a heads-up notification with system default sound and schedules another check in 15 minutes.
     */
    suspend fun checkAndNotify(context: Context) {
        val session = SessionStore(context).current()
        val user = session.user
        val couple = session.couple
        if (user == null || couple == null || session.token.isBlank()) return

        val now = LocalTime.now()
        if (now.hour < MoodSlot.MORNING.minHour) {
            scheduleNextSlotStart(context)
            return
        }

        val today = LocalDate.now()
        val todayIso = today.toString()
        val activeSlot = MoodSlot.currentSlot(now.hour)

        // Fast local check first
        if (isSlotDoneLocal(context, user.id, todayIso, activeSlot.apiKey)) {
            HieulyNotificationManager.cancelMoodReminder(context)
            scheduleNextSlotStart(context)
            return
        }

        // Verify against server in case user updated from another device/session
        val api = runCatching { context.appContainer.api }.getOrNull()
        if (api != null) {
            val monthKey = today.format(monthFmt)
            api.getMoods(monthKey).onSuccess { list ->
                syncDoneSlotsFromServerList(context, user.id, todayIso, list)
                if (isSlotDoneLocal(context, user.id, todayIso, activeSlot.apiKey)) {
                    return
                }
            }
        }

        // Not updated yet -> notify ONLY this user and repeat in 15 minutes!
        val title = "Đến giờ cập nhật Hũ tâm trạng (${activeSlot.labelVi})!"
        val body = "Bạn chưa thả cảm xúc buổi ${activeSlot.labelVi.lowercase()} hôm nay. Chạm để cập nhật ngay nhé (nhắc lại sau 15 phút)."
        val stableId = "mood_pending_${todayIso}_${activeSlot.apiKey.lowercase()}"
        HieulyNotificationManager.showMoodReminderNotification(context, title, body, stableId = stableId)
        scheduleNextAlarm(context, System.currentTimeMillis() + REPEAT_INTERVAL_MS)
    }
}

class MoodJarReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
                    MoodJarReminder.ensureScheduled(context.applicationContext)
                } else {
                    MoodJarReminder.checkAndNotify(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class MoodJarReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        MoodJarReminder.checkAndNotify(applicationContext)
        return Result.success()
    }
}
