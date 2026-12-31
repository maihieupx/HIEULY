package com.vn.hieuly.core.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.vn.hieuly.core.cycle.CycleCalculator
import com.vn.hieuly.core.data.SessionStore
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

class CycleReminderWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val session = SessionStore(applicationContext).current()
        HieulyNotificationManager.ensureChannels(applicationContext)
        val prefs = applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val today = LocalDate.now()
        val todayIso = today.toString()
        val user = session.user

        // 1. Gender-aware & irregular-aware menstrual cycle reminders (at most once per calendar day)
        val profile = session.cycleProfile
        if (profile != null && prefs.getString(KEY_LAST_CYCLE_DATE, "") != todayIso) {
            val pred = CycleCalculator.predict(profile, session.cyclePeriods, today)
            val isFemale = user?.isFemale == true
            val reminderPair: Pair<String, String>? = if (isFemale) {
                when {
                    pred.needsEndPeriodConfirm -> "Bạn đã sạch kinh chưa? ✨" to
                        "Kỳ kinh đã sang ngày thứ ${pred.currentPeriodDay} — chạm để xác nhận 'Đã sạch kinh' giúp dự báo kỳ sau chuẩn hơn nhé!"
                    pred.isDueToday -> "Hôm nay dự kiến đến tháng 🌸" to
                        "Nếu đã có kinh hoặc kỳ này đến muộn, bạn có thể cập nhật trạng thái ngay trên lịch chu kỳ nhé!"
                    !pred.isCurrentlyBleeding && pred.daysUntilNextPeriod == 2 -> "Dự kiến ~2 ngày nữa đến kỳ 🌸" to
                        "Khung dự báo ±${pred.variationDays} ngày • Nhớ chuẩn bị sẵn băng dự phòng trong túi, uống nước ấm và ngủ sớm nhé 💕"
                    pred.isLate && pred.lateDays == pred.variationDays + 2 -> "Kỳ kinh đang chậm ${pred.lateDays} ngày 🌸" to
                        "Nếu do stress, thức khuya hay thay đổi sinh hoạt, bạn có thể ghi nhận yếu tố bên ngoài hoặc cập nhật ngày dự kiến kỳ tới nhé!"
                    else -> null
                }
            } else if (profile.partnerReminders) {
                when {
                    pred.isDueToday -> "Hôm nay dự kiến đầu kỳ của người ấy 🌸" to pred.partnerCareTip
                    !pred.isCurrentlyBleeding && pred.daysUntilNextPeriod == 3 -> "Còn khoảng 3 ngày nữa đến kỳ kinh" to pred.partnerCareTip
                    !pred.isCurrentlyBleeding && pred.daysUntilNextPeriod == 1 -> "Ngày mai dự kiến đến tháng ❤️" to
                        "Nhớ chuẩn bị trà ấm, túi chườm và đồ ngọt nhỏ cho người ấy nhé!"
                    pred.isLate && pred.lateDays == 3 -> "Kỳ kinh của người ấy đang trễ 3 ngày" to pred.partnerCareTip
                    else -> null
                }
            } else {
                null
            }

            if (reminderPair != null) {
                prefs.edit().putString(KEY_LAST_CYCLE_DATE, todayIso).apply()
                HieulyNotificationManager.showReminderNotification(
                    applicationContext,
                    reminderPair.first,
                    reminderPair.second,
                    "cycle"
                )
            }
        }

        // 2. Love milestones (at most once per milestone day)
        val couple = session.couple
        if (couple != null && prefs.getString(KEY_LAST_MILESTONE_DATE, "") != todayIso) {
            val start = runCatching { LocalDate.parse(couple.loveStartDate.take(10)) }.getOrNull()
            if (start != null) {
                val days = if (today.isBefore(start)) 0L else ChronoUnit.DAYS.between(start, today) + 1L
                if (days > 0 && (days % 100L == 0L || days % 365L == 0L)) {
                    prefs.edit().putString(KEY_LAST_MILESTONE_DATE, todayIso).apply()
                    HieulyNotificationManager.showReminderNotification(
                        applicationContext,
                        "Chúc mừng $days ngày yêu nhau! 🎉",
                        "Cả hai hãy dành cho nhau một lời chúc hoặc nét vẽ thật ngọt ngào hôm nay nhé!",
                        "home"
                    )
                }
            }
        }

        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "hieuly_daily_reminders"
        private const val PREFS_NAME = "hieuly_cycle_worker_prefs"
        private const val KEY_LAST_CYCLE_DATE = "last_cycle_remind_date"
        private const val KEY_LAST_MILESTONE_DATE = "last_milestone_remind_date"

        fun schedule(context: Context) {
            val req = PeriodicWorkRequestBuilder<CycleReminderWorker>(12, TimeUnit.HOURS).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                req
            )
        }
    }
}
