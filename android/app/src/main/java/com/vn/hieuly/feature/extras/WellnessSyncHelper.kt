package com.vn.hieuly.feature.extras

import android.app.AppOpsManager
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
import com.vn.hieuly.core.model.AppUsageEntry
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar
import kotlin.coroutines.resume

data class LocalWellnessSnapshot(
    val screenTimeMinutes: Int,
    val topApps: List<AppUsageEntry>,
    val steps: Int,
    val healthSource: String,
)

object WellnessSyncHelper {

    fun hasUsageAccess(context: Context): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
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
            val installed = runCatching { pm.getPackageInfo(pkg, 0) }.isSuccess
            if (installed) return label
        }
        return "Cảm biến bước chân"
    }

    fun openHealthSettings(context: Context) {
        val candidates = listOf(
            Intent("androidx.health.ACTION_HEALTH_CONNECT_SETTINGS"),
            Intent("android.health.connect.action.HEALTH_HOME_SETTINGS"),
            context.packageManager.getLaunchIntentForPackage("com.sec.android.app.shealth"),
            context.packageManager.getLaunchIntentForPackage("com.heytap.health"),
        )
        for (i in candidates) {
            if (i != null) {
                i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                val ok = runCatching { context.startActivity(i) }.isSuccess
                if (ok) return
            }
        }
        openUsageAccessSettings(context)
    }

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
        val stats = runCatching { usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end) }.getOrNull().orEmpty()
        if (stats.isEmpty()) return 0 to emptyList()

        val pm = context.packageManager
        val aggregated = mutableMapOf<String, Long>()
        stats.forEach { s ->
            if (s.totalTimeInForeground >= 60_000L && s.packageName != context.packageName) {
                aggregated[s.packageName] = (aggregated[s.packageName] ?: 0L) + s.totalTimeInForeground
            }
        }

        val totalMins = (aggregated.values.sum() / 60_000L).toInt().coerceIn(0, 1440)
        val topApps = aggregated.entries
            .sortedByDescending { it.value }
            .take(6)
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

        // Delta relative to first reading stored today (accurate daily steps even without Health Connect!)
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
        val steps = readHardwareStepsSnapshot(context)
        val source = detectHealthAppLabel(context)
        return LocalWellnessSnapshot(
            screenTimeMinutes = mins,
            topApps = apps,
            steps = steps,
            healthSource = source
        )
    }
}
