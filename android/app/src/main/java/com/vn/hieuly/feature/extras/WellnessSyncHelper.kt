package com.vn.hieuly.feature.extras

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import com.vn.hieuly.core.model.AppUsageEntry
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Calendar
import kotlin.coroutines.resume

data class LocalWellnessSnapshot(
    val screenTimeMinutes: Int,
    val topApps: List<AppUsageEntry>,
    val steps: Int,
    val sleepMinutes: Int,
    val healthSource: String,
    val healthPermissionGranted: Boolean,
)

object WellnessSyncHelper {

    val HEALTH_PERMISSIONS: Set<String> = setOf(
        HealthPermission.getReadPermission(StepsRecord::class),
        HealthPermission.getReadPermission(SleepSessionRecord::class),
    )

    private val IGNORED_PACKAGES = setOf(
        "com.android.systemui",
        "com.android.launcher",
        "com.android.launcher3",
        "com.oplus.launcher",
        "com.oppo.launcher",
        "com.sec.android.app.launcher",
        "com.google.android.apps.nexuslauncher",
        "com.coloros.safecenter",
        "com.oplus.safecenter",
        "com.android.settings",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
    )

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            @Suppress("DEPRECATION")
            appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun hasActivityPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return true
        return ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACTIVITY_RECOGNITION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isHealthConnectAvailable(context: Context): Boolean {
        return runCatching {
            HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE
        }.getOrDefault(false)
    }

    suspend fun hasHealthConnectPermissions(context: Context): Boolean {
        if (!isHealthConnectAvailable(context)) return false
        return runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            val granted = client.permissionController.getGrantedPermissions()
            granted.containsAll(HEALTH_PERMISSIONS)
        }.getOrDefault(false)
    }

    fun openUsageAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }

    fun detectHealthAppLabel(context: Context): String {
        val pm = context.packageManager
        val candidates = listOf(
            "com.sec.android.app.shealth" to "Samsung Health",
            "com.heytap.health" to "OPPO Health",
            "com.google.android.apps.healthdata" to "Health Connect",
        )
        for ((pkg, label) in candidates) {
            if (runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess) return label
        }
        return if (isHealthConnectAvailable(context)) "Health Connect" else "Cảm biến máy"
    }

    fun openHealthConnectSettings(context: Context) {
        val candidates = listOf(
            Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS"),
            Intent("android.health.connect.action.HEALTH_HOME_SETTINGS"),
            context.packageManager.getLaunchIntentForPackage("com.sec.android.app.shealth"),
            context.packageManager.getLaunchIntentForPackage("com.heytap.health"),
        )
        for (i in candidates) {
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (runCatching { context.startActivity(i) }.isSuccess) return
            }
        }
    }

    /**
     * Tính chính xác Thời gian sử dụng màn hình hôm nay (00:00 -> hiện tại) bằng UsageEvents
     * (khớp Digital Wellbeing trên OPPO ColorOS & Samsung One UI thay vì bucket 24h trượt).
     */
    fun readTodayScreenTime(context: Context): Pair<Int, List<AppUsageEntry>> {
        if (!hasUsageAccess(context)) return 0 to emptyList()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return 0 to emptyList()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        val end = System.currentTimeMillis()
        if (end <= start) return 0 to emptyList()

        val perAppMs = mutableMapOf<String, Long>()
        val activeStartMs = mutableMapOf<String, Long>()

        val events = runCatching { usm.queryEvents(start, end) }.getOrNull()
        if (events != null) {
            val event = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(event)
                val pkg = event.packageName ?: continue
                if (pkg == context.packageName || pkg in IGNORED_PACKAGES) continue

                when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        if (!activeStartMs.containsKey(pkg)) {
                            activeStartMs[pkg] = event.timeStamp
                        }
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED -> {
                        val started = activeStartMs.remove(pkg)
                        if (started != null && event.timeStamp > started) {
                            val delta = (event.timeStamp - started).coerceAtMost(4 * 3600_000L)
                            perAppMs[pkg] = (perAppMs[pkg] ?: 0L) + delta
                        }
                    }
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE,
                    UsageEvents.Event.KEYGUARD_SHOWN -> {
                        // Close any active app session when screen turns off / locks
                        activeStartMs.forEach { (openPkg, started) ->
                            if (event.timeStamp > started) {
                                val delta = (event.timeStamp - started).coerceAtMost(4 * 3600_000L)
                                perAppMs[openPkg] = (perAppMs[openPkg] ?: 0L) + delta
                            }
                        }
                        activeStartMs.clear()
                    }
                }
            }
            // Close apps still open right now
            activeStartMs.forEach { (openPkg, started) ->
                if (end > started) {
                    val delta = (end - started).coerceAtMost(2 * 3600_000L)
                    perAppMs[openPkg] = (perAppMs[openPkg] ?: 0L) + delta
                }
            }
        }

        // Only fallback to queryUsageStats if queryEvents gave nothing
        if (perAppMs.isEmpty()) {
            val stats = runCatching { usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end) }.getOrNull().orEmpty()
            stats.forEach { s ->
                val pkg = s.packageName ?: return@forEach
                if (pkg != context.packageName && pkg !in IGNORED_PACKAGES && s.totalTimeInForeground >= 60_000L) {
                    perAppMs[pkg] = maxOf(perAppMs[pkg] ?: 0L, s.totalTimeInForeground)
                }
            }
        }

        val pm = context.packageManager
        val filtered = perAppMs.filter { (_, ms) -> ms >= 30_000L }
        val totalMins = (filtered.values.sum() / 60_000L).toInt().coerceIn(0, 1440)
        val topApps = filtered.entries
            .sortedByDescending { it.value }
            .take(10)
            .map { (pkg, ms) ->
                val label = runCatching {
                    val info = pm.getApplicationInfo(pkg, 0)
                    pm.getApplicationLabel(info).toString()
                }.getOrDefault(pkg.substringAfterLast('.'))
                AppUsageEntry(
                    appName = label,
                    packageName = pkg,
                    minutes = (ms / 60_000L).toInt().coerceAtLeast(1)
                )
            }
        return totalMins to topApps
    }

    /**
     * Đọc thật số bước chân hôm nay và giấc ngủ đêm qua từ Health Connect (gồm cả OPPO Health & Samsung Health).
     */
    suspend fun readHealthConnectData(context: Context): Pair<Int, Int> {
        if (!hasHealthConnectPermissions(context)) return 0 to 0
        return runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val startOfDay = today.atStartOfDay(zone).toInstant()
            val now = Instant.now()

            // Today's steps
            val stepsAgg = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
                )
            )
            val steps = (stepsAgg[StepsRecord.COUNT_TOTAL] ?: 0L).toInt().coerceAtLeast(0)

            // Last night's sleep (yesterday 18:00 -> now)
            val sleepStart = today.minusDays(1).atTime(18, 0).atZone(zone).toInstant()
            val sleepResp = client.readRecords(
                ReadRecordsRequest(
                    recordType = SleepSessionRecord::class,
                    timeRangeFilter = TimeRangeFilter.between(sleepStart, now)
                )
            )
            val sleepMins = sleepResp.records.sumOf { rec ->
                Duration.between(rec.startTime, rec.endTime).toMinutes().coerceAtLeast(0L)
            }.toInt().coerceIn(0, 1200)

            steps to sleepMins
        }.getOrDefault(0 to 0)
    }

    suspend fun readHardwareStepsSnapshot(context: Context): Int {
        if (!hasActivityPermission(context)) return 0
        val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return 0
        val sensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER) ?: return 0
        val reading = withTimeoutOrNull(1800L) {
            suspendCancellableCoroutine<Int> { cont ->
                val listener = object : SensorEventListener {
                    override fun onSensorChanged(event: SensorEvent?) {
                        val value = event?.values?.firstOrNull()?.toInt() ?: 0
                        sm.unregisterListener(this)
                        if (cont.isActive) cont.resume(value)
                    }
                    override fun onAccuracyChanged(s: Sensor?, accuracy: Int) {}
                }
                sm.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
                cont.invokeOnCancellation { sm.unregisterListener(listener) }
            }
        } ?: return 0

        val prefs = context.getSharedPreferences("hieuly_steps", Context.MODE_PRIVATE)
        val today = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())
        val savedDate = prefs.getString("date", "")
        var base = prefs.getInt("base", -1)
        if (savedDate != today || base < 0 || reading < base) {
            base = reading
            prefs.edit().putString("date", today).putInt("base", base).apply()
        }
        return (reading - base).coerceAtLeast(0)
    }

    suspend fun collectTodaySnapshot(context: Context): LocalWellnessSnapshot {
        val (mins, apps) = readTodayScreenTime(context)
        val hcGranted = hasHealthConnectPermissions(context)
        val (hcSteps, hcSleep) = if (hcGranted) readHealthConnectData(context) else (0 to 0)
        val steps = if (hcSteps > 0) hcSteps else readHardwareStepsSnapshot(context)
        val source = detectHealthAppLabel(context)
        return LocalWellnessSnapshot(
            screenTimeMinutes = mins,
            topApps = apps,
            steps = steps,
            sleepMinutes = hcSleep,
            healthSource = source,
            healthPermissionGranted = hcGranted
        )
    }
}
