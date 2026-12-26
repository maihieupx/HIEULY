package com.vn.hieuly

import android.app.Application
import android.content.Context
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.vn.hieuly.core.notifications.CycleReminderWorker
import com.vn.hieuly.core.notifications.HieulyNotificationManager
import com.vn.hieuly.core.notifications.MoodJarReminder
import com.vn.hieuly.core.notifications.UnreadActivityStore
import java.io.File

class HieulyApp : Application(), ImageLoaderFactory {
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

    /** Shared high-speed Coil ImageLoader reusing HIEULY's pooled OkHttpClient + 25% RAM & 64MB Disk cache. */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .okHttpClient { container.api.okHttp }
            .memoryCache {
                MemoryCache.Builder(this)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(File(cacheDir, "hieuly_img_cache"))
                    .maxSizeBytes(64L * 1024L * 1024L)
                    .build()
            }
            .respectCacheHeaders(false)
            .crossfade(160)
            .build()
}

val Context.appContainer: AppContainer
    get() = (applicationContext as HieulyApp).container
