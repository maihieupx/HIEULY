package com.vn.hieuly

import android.app.Application
import android.content.Context
import com.vn.hieuly.core.notifications.CycleReminderWorker
import com.vn.hieuly.core.notifications.HieulyNotificationManager
import com.vn.hieuly.core.notifications.MoodJarReminder
import com.vn.hieuly.core.notifications.UnreadActivityStore

class HieulyApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        HieulyNotificationManager.ensureChannels(this)
        UnreadActivityStore.ensureLoaded(this)
        CycleReminderWorker.schedule(this)
        MoodJarReminder.ensureScheduled(this)
    }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as HieulyApp).container
