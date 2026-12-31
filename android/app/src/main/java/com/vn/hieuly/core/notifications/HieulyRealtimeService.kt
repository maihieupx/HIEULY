package com.vn.hieuly.core.notifications

import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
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
 * Silent background keep-alive helper (NO persistent notification shown in the shade or lock screen).
 * Keeps HIEULY's realtime WebSocket & NetworkCallback active cleanly without ForegroundService noise,
 * backed by an AlarmManager Doze-safe watchdog so notifications stay fast & zero-clutter.
 */
class HieulyRealtimeService : Service() {

    companion object {
        private const val LEGACY_CHANNEL_KEEPALIVE = "hieuly_realtime_keepalive_v1"
        private const val LEGACY_SERVICE_NOTIF_ID = 1001
        const val ACTION_ENSURE_ALIVE = "com.vn.hieuly.ACTION_ENSURE_REALTIME_ALIVE"

        fun dismissLegacyNotification(context: Context) {
            runCatching {
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                nm.cancel(LEGACY_SERVICE_NOTIF_ID)
                nm.deleteNotificationChannel(LEGACY_CHANNEL_KEEPALIVE)
            }
        }

        fun start(context: Context) {
            val appCtx = context.applicationContext
            dismissLegacyNotification(appCtx)
            scheduleWatchdog(appCtx)
            runCatching {
                appCtx.startService(Intent(appCtx, HieulyRealtimeService::class.java))
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            dismissLegacyNotification(appCtx)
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
        dismissLegacyNotification(this)
        registerNetworkWatcher()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        dismissLegacyNotification(this)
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
        scheduleWatchdog(applicationContext, delayMs = 2000L)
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
            var loopTick = 0
            while (isActive) {
                if (container.cachedToken.isNotBlank()) {
                    val wsUp = container.realtime.connected.value
                    if (!wsUp) {
                        container.realtime.reconnectNow()
                        // Fast fallback sync while WebSocket is down so Notes never lag
                        container.syncPartnerScreenNotesForWidget()
                    } else if (loopTick % 4 == 0) {
                        // Lightweight safety-net poll every ~2 min even when WS looks alive
                        container.syncPartnerScreenNotesForWidget()
                    }
                }
                loopTick++
                delay(30_000L)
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
                        container.syncCycleForWidget()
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
}

class HieulyRealtimeWatchdogReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                HieulyRealtimeService.dismissLegacyNotification(context)
                val container = context.applicationContext.appContainer
                val sess = container.sessionStore.current()
                if (sess.token.isNotBlank() && sess.couple != null) {
                    container.cachedToken = sess.token
                    container.realtime.connect()
                    container.syncPartnerScreenNotesForWidget()
                    container.syncTodayMoodsForWidget()
                    container.syncCycleForWidget()
                    HieulyRealtimeService.scheduleWatchdog(context)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
