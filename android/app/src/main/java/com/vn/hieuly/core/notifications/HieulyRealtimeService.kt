package com.vn.hieuly.core.notifications

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.vn.hieuly.MainActivity
import com.vn.hieuly.R
import com.vn.hieuly.appContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Ultra-lightweight 24/7 ForegroundService keeping HIEULY's realtime WebSocket alive
 * even when the app is swiped away or the screen is off/locked in Doze mode.
 * Uses a silent IMPORTANCE_MIN notification (no sound, no vibration, hidden on lock screen).
 */
class HieulyRealtimeService : Service() {

    companion object {
        private const val CHANNEL_KEEPALIVE = "hieuly_realtime_keepalive_v1"
        private const val SERVICE_NOTIF_ID = 1001
        const val ACTION_ENSURE_ALIVE = "com.vn.hieuly.ACTION_ENSURE_REALTIME_ALIVE"

        fun start(context: Context) {
            val appCtx = context.applicationContext
            val intent = Intent(appCtx, HieulyRealtimeService::class.java)
            runCatching {
                ContextCompat.startForegroundService(appCtx, intent)
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            runCatching {
                appCtx.stopService(Intent(appCtx, HieulyRealtimeService::class.java))
            }
        }

        fun scheduleWatchdog(context: Context, delayMs: Long = 5 * 60_000L) {
            val appCtx = context.applicationContext
            val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val intent = Intent(appCtx, HieulyRealtimeWatchdogReceiver::class.java).apply {
                action = ACTION_ENSURE_ALIVE
            }
            val pi = PendingIntent.getBroadcast(
                appCtx,
                7771,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val triggerAt = SystemClock.elapsedRealtime() + delayMs
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    am.setAndAllowWhileIdle(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                } else {
                    am.set(AlarmManager.ELAPSED_REALTIME_WAKEUP, triggerAt, pi)
                }
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureKeepAliveChannel()
        startForegroundCompat()
        registerNetworkWatcher()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundCompat()
        val container = applicationContext.appContainer
        if (container.cachedToken.isBlank()) {
            serviceScope.launch {
                val sess = container.sessionStore.current()
                if (sess.token.isBlank() || sess.couple == null) {
                    stopSelf()
                } else {
                    container.cachedToken = sess.token
                    container.realtime.connect()
                    startHealthLoop()
                }
            }
        } else {
            container.realtime.connect()
            startHealthLoop()
        }
        scheduleWatchdog(this)
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        // Re-schedule immediately if the user swipes the app away from Recents
        scheduleWatchdog(applicationContext, delayMs = 1500L)
    }

    override fun onDestroy() {
        monitorJob?.cancel()
        unregisterNetworkWatcher()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startHealthLoop() {
        if (monitorJob?.isActive == true) return
        monitorJob = serviceScope.launch {
            val container = applicationContext.appContainer
            while (isActive) {
                if (container.cachedToken.isNotBlank()) {
                    if (!container.realtime.connected.value) {
                        container.realtime.reconnectNow()
                    }
                }
                delay(20_000L)
            }
        }
    }

    private fun registerNetworkWatcher() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                val container = applicationContext.appContainer
                if (container.cachedToken.isNotBlank()) {
                    container.realtime.reconnectNow()
                    serviceScope.launch {
                        container.syncPartnerScreenNotesForWidget()
                        container.syncTodayMoodsForWidget()
                    }
                }
            }
        }
        runCatching {
            cm.registerDefaultNetworkCallback(cb)
            networkCallback = cb
        }
    }

    private fun unregisterNetworkWatcher() {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        networkCallback?.let { runCatching { cm.unregisterNetworkCallback(it) } }
        networkCallback = null
    }

    private fun ensureKeepAliveChannel() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ch = NotificationChannel(
            CHANNEL_KEEPALIVE,
            "Kết nối realtime HIEULY",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Giữ kết nối nhận thông báo và Note tức thì khi ở ngoài ứng dụng"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
            enableLights(false)
            lockscreenVisibility = NotificationCompat.VISIBILITY_SECRET
        }
        nm.createNotificationChannel(ch)
    }

    private fun buildSilentNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pi = PendingIntent.getActivity(
            this,
            1001,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_KEEPALIVE)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("HIEULY đang kết nối realtime")
            .setContentText("Nhận thông báo & Note tức thì")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setSilent(true)
            .setOngoing(true)
            .setShowWhen(false)
            .setContentIntent(pi)
            .build()
    }

    private fun startForegroundCompat() {
        val notif = buildSilentNotification()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(SERVICE_NOTIF_ID, notif, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            } else {
                startForeground(SERVICE_NOTIF_ID, notif)
            }
        }
    }
}

class HieulyRealtimeWatchdogReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val container = context.applicationContext.appContainer
                val sess = container.sessionStore.current()
                if (sess.token.isNotBlank() && sess.couple != null) {
                    container.cachedToken = sess.token
                    HieulyRealtimeService.start(context)
                    container.realtime.connect()
                    container.syncPartnerScreenNotesForWidget()
                    container.syncTodayMoodsForWidget()
                    HieulyRealtimeService.scheduleWatchdog(context)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
