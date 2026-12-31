package com.vn.hieuly.core.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.vn.hieuly.core.data.SessionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

data class PeriodSelfCareSnapshot(
    val dateIso: String = LocalDate.now().toString(),
    val waterCups: Int = 0,
    val padChanges: Int = 0,
    val intervalHours: Int = 0, // 0 = Tắt, 3, 4, 6
    val lastPadChangeAtMillis: Long = 0L,
    val nextReminderAtMillis: Long = 0L,
)

/**
 * Private local self-care tracker & AlarmManager hygiene reminder exclusively for the female user:
 * - Tracks warm-water cups (250ml each) and pad/tampon/cup changes per day with 0ms UI feedback.
 * - Schedules discreet local notifications every 3h / 4h / 6h (pausing overnight 00:00–06:29 -> 07:00)
 *   and automatically cancels when her period ends.
 */
object PeriodSelfCareReminder {
    const val ACTION_PAD_REMINDER = "com.vn.hieuly.ACTION_PAD_REMINDER"
    private const val PREFS = "hieuly_period_self_care"
    private const val ALARM_REQ_CODE = 9208

    private const val KEY_INTERVAL_HOURS = "pad_interval_hours"
    private const val KEY_LAST_CHANGE_MS = "last_pad_change_ms"
    private const val KEY_NEXT_REMIND_MS = "next_pad_remind_ms"

    private val _state = MutableStateFlow(PeriodSelfCareSnapshot())
    val state: StateFlow<PeriodSelfCareSnapshot> = _state.asStateFlow()

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun waterKey(dateIso: String) = "water_$dateIso"
    private fun padKey(dateIso: String) = "pads_$dateIso"

    fun refreshSnapshot(context: Context, dateIso: String = LocalDate.now().toString()): PeriodSelfCareSnapshot {
        val p = prefs(context)
        val snap = PeriodSelfCareSnapshot(
            dateIso = dateIso,
            waterCups = p.getInt(waterKey(dateIso), 0).coerceIn(0, 16),
            padChanges = p.getInt(padKey(dateIso), 0).coerceIn(0, 16),
            intervalHours = p.getInt(KEY_INTERVAL_HOURS, 0),
            lastPadChangeAtMillis = p.getLong(KEY_LAST_CHANGE_MS, 0L),
            nextReminderAtMillis = p.getLong(KEY_NEXT_REMIND_MS, 0L),
        )
        _state.value = snap
        return snap
    }

    fun syncFromServerLogIfHigher(context: Context, dateIso: String, serverWater: Int, serverPads: Int) {
        val p = prefs(context)
        val curW = p.getInt(waterKey(dateIso), 0)
        val curP = p.getInt(padKey(dateIso), 0)
        if (serverWater > curW || serverPads > curP) {
            p.edit()
                .putInt(waterKey(dateIso), maxOf(curW, serverWater).coerceIn(0, 16))
                .putInt(padKey(dateIso), maxOf(curP, serverPads).coerceIn(0, 16))
                .apply()
            if (dateIso == LocalDate.now().toString()) {
                refreshSnapshot(context, dateIso)
            }
        }
    }

    fun setWaterCups(context: Context, cups: Int, dateIso: String = LocalDate.now().toString()): PeriodSelfCareSnapshot {
        val clamped = cups.coerceIn(0, 16)
        prefs(context).edit().putInt(waterKey(dateIso), clamped).apply()
        return refreshSnapshot(context, dateIso)
    }

    fun recordPadChangedNow(context: Context, dateIso: String = LocalDate.now().toString()): PeriodSelfCareSnapshot {
        val p = prefs(context)
        val nextCount = (p.getInt(padKey(dateIso), 0) + 1).coerceIn(1, 16)
        val now = System.currentTimeMillis()
        val intervalH = p.getInt(KEY_INTERVAL_HOURS, 0)
        val editor = p.edit()
            .putInt(padKey(dateIso), nextCount)
            .putLong(KEY_LAST_CHANGE_MS, now)

        if (intervalH > 0) {
            val triggerAt = computeWakingTriggerMillis(now + intervalH * 3600_000L)
            editor.putLong(KEY_NEXT_REMIND_MS, triggerAt)
            editor.apply()
            scheduleAlarm(context, triggerAt)
        } else {
            editor.apply()
        }
        HieulyNotificationManager.cancelPeriodCareReminder(context)
        return refreshSnapshot(context, dateIso)
    }

    fun decrementPadChanges(context: Context, dateIso: String = LocalDate.now().toString()): PeriodSelfCareSnapshot {
        val p = prefs(context)
        val nextCount = (p.getInt(padKey(dateIso), 0) - 1).coerceAtLeast(0)
        p.edit().putInt(padKey(dateIso), nextCount).apply()
        return refreshSnapshot(context, dateIso)
    }

    fun setReminderIntervalHours(context: Context, hours: Int): PeriodSelfCareSnapshot {
        val clean = if (hours in listOf(3, 4, 6)) hours else 0
        val p = prefs(context)
        val now = System.currentTimeMillis()
        if (clean == 0) {
            p.edit()
                .putInt(KEY_INTERVAL_HOURS, 0)
                .putLong(KEY_NEXT_REMIND_MS, 0L)
                .apply()
            cancelAlarm(context)
            HieulyNotificationManager.cancelPeriodCareReminder(context)
        } else {
            val base = p.getLong(KEY_LAST_CHANGE_MS, 0L).takeIf { now - it in 0..(clean * 3600_000L) } ?: now
            val rawNext = base + clean * 3600_000L
            val triggerAt = computeWakingTriggerMillis(maxOf(rawNext, now + 5 * 60_000L))
            p.edit()
                .putInt(KEY_INTERVAL_HOURS, clean)
                .putLong(KEY_NEXT_REMIND_MS, triggerAt)
                .apply()
            scheduleAlarm(context, triggerAt)
        }
        return refreshSnapshot(context)
    }

    /** Automatically stops pad-change reminders once she marks her period ended. */
    fun stopWhenPeriodEnded(context: Context) {
        prefs(context).edit()
            .putInt(KEY_INTERVAL_HOURS, 0)
            .putLong(KEY_NEXT_REMIND_MS, 0L)
            .apply()
        cancelAlarm(context)
        HieulyNotificationManager.cancelPeriodCareReminder(context)
        refreshSnapshot(context)
    }

    fun restoreOnBoot(context: Context) {
        val p = prefs(context)
        val intervalH = p.getInt(KEY_INTERVAL_HOURS, 0)
        if (intervalH <= 0) return
        val savedNext = p.getLong(KEY_NEXT_REMIND_MS, 0L)
        val now = System.currentTimeMillis()
        val triggerAt = if (savedNext > now + 60_000L) {
            savedNext
        } else {
            computeWakingTriggerMillis(now + intervalH * 3600_000L)
        }
        p.edit().putLong(KEY_NEXT_REMIND_MS, triggerAt).apply()
        scheduleAlarm(context, triggerAt)
    }

    private fun computeWakingTriggerMillis(candidateMillis: Long): Long {
        val zone = ZoneId.systemDefault()
        val dt = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(candidateMillis), zone)
        return if (dt.hour in 0..5 || (dt.hour == 6 && dt.minute < 30)) {
            dt.toLocalDate().atTime(7, 0).atZone(zone).toInstant().toEpochMilli()
        } else {
            candidateMillis
        }
    }

    private fun scheduleAlarm(context: Context, triggerAtMillis: Long) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PeriodSelfCareReminderReceiver::class.java).apply {
            action = ACTION_PAD_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching {
            am.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                maxOf(triggerAtMillis, System.currentTimeMillis() + 60_000L),
                pi
            )
        }
    }

    private fun cancelAlarm(context: Context) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, PeriodSelfCareReminderReceiver::class.java).apply {
            action = ACTION_PAD_REMINDER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            ALARM_REQ_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        runCatching { am.cancel(pi) }
    }

    suspend fun handleAlarmFired(context: Context) {
        val p = prefs(context)
        val intervalH = p.getInt(KEY_INTERVAL_HOURS, 0)
        if (intervalH <= 0) return

        val sess = SessionStore(context).current()
        // Strictly private to female user while period hasn't been explicitly closed
        if (sess.user?.isFemale != true) {
            stopWhenPeriodEnded(context)
            return
        }
        val profile = sess.cycleProfile
        if (profile != null && !profile.periodIsActive && profile.lastPeriodEnd.isNotBlank()) {
            stopWhenPeriodEnded(context)
            return
        }

        val now = LocalDateTime.now()
        if (now.hour in 0..5 || (now.hour == 6 && now.minute < 30)) {
            val wakeMillis = computeWakingTriggerMillis(System.currentTimeMillis())
            p.edit().putLong(KEY_NEXT_REMIND_MS, wakeMillis).apply()
            scheduleAlarm(context, wakeMillis)
            return
        }

        val isMorningGreeting = now.hour == 7 && now.minute < 25
        val title = if (isMorningGreeting) {
            "Chào buổi sáng ngày đèn đỏ 🌸"
        } else {
            "Nhắc chăm sóc ngày đèn đỏ 🌸"
        }
        val body = if (isMorningGreeting) {
            "Đừng quên vệ sinh sạch sẽ, thay băng mới sau giấc ngủ đêm và uống một cốc nước ấm nhé 💕"
        } else {
            "Đã khoảng $intervalH giờ từ lần nhắc trước — nhớ kiểm tra thay băng/cốc và uống ngụm nước ấm giữ bụng nhé 💕"
        }
        HieulyNotificationManager.showPeriodCareNotification(context, title, body)

        val nextMillis = computeWakingTriggerMillis(System.currentTimeMillis() + intervalH * 3600_000L)
        p.edit().putLong(KEY_NEXT_REMIND_MS, nextMillis).apply()
        scheduleAlarm(context, nextMillis)
        refreshSnapshot(context)
    }
}

class PeriodSelfCareReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
                    PeriodSelfCareReminder.restoreOnBoot(context.applicationContext)
                } else {
                    PeriodSelfCareReminder.handleAlarmFired(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
