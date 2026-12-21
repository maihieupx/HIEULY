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

        // Check menstrual cycle reminders
        val profile = session.cycleProfile
        if (profile != null && profile.partnerReminders) {
            val pred = CycleCalculator.predict(profile)
            when (pred.daysUntilNextPeriod) {
                3 -> HieulyNotificationManager.showReminderNotification(
                    applicationContext,
                    "Còn 3 ngày nữa đến kỳ kinh",
                    pred.partnerCareTip,
                    "cycle"
                )
                1 -> HieulyNotificationManager.showReminderNotification(
                    applicationContext,
                    "Ngày mai dự kiến đến tháng",
                    "Nhớ chuẩn bị trà ấm, túi chườm và đồ ngọt cho người ấy nhé ❤️",
                    "cycle"
                )
                0 -> HieulyNotificationManager.showReminderNotification(
                    applicationContext,
                    "Hôm nay là ngày dự kiến đầu kỳ",
                    pred.partnerCareTip,
                    "cycle"
                )
            }
        }

        // Check love milestones
        val couple = session.couple
        if (couple != null) {
            val start = runCatching { LocalDate.parse(couple.loveStartDate.take(10)) }.getOrNull()
            if (start != null) {
                val today = LocalDate.now()
                val days = if (today.isBefore(start)) 0L else ChronoUnit.DAYS.between(start, today) + 1L
                if (days > 0 && (days % 100L == 0L || days % 365L == 0L)) {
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
