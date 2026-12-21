package com.vn.hieuly.feature.extras

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Process
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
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

data class HourlyBucket(
    val socialMins: Float = 0f,
    val videoMins: Float = 0f,
    val utilityMins: Float = 0f,
    val otherMins: Float = 0f,
) {
    val totalMins: Float get() = socialMins + videoMins + utilityMins + otherMins
}

data class DetailedScreenTime(
    val totalMinutes: Int = 0,
    val topApps: List<AppUsageEntry> = emptyList(),
    val hourlyBuckets: List<HourlyBucket> = List(24) { HourlyBucket() },
    val socialMinutes: Int = 0,
    val videoMinutes: Int = 0,
    val utilityMinutes: Int = 0,
    val otherMinutes: Int = 0,
)

data class LocalWellnessSnapshot(
    val screenTimeMinutes: Int,
    val topApps: List<AppUsageEntry>,
    val steps: Int,
    val sleepMinutes: Int,
    val healthSource: String,
    val healthPermissionGranted: Boolean,
    val detailedScreenTime: DetailedScreenTime = DetailedScreenTime(),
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
        "com.oneplus.launcher",
        "com.sec.android.app.launcher",
        "com.google.android.apps.nexuslauncher",
        "com.miui.home",
        "com.huawei.android.launcher",
        "com.coloros.safecenter",
        "com.oplus.safecenter",
        "com.android.settings",
        "com.google.android.permissioncontroller",
        "com.android.permissioncontroller",
        "com.oplus.gesture",
        "com.android.incallui",
        "com.coloros.colordirectservice",
        "com.oplus.colordirectservice",
        "com.coloros.assistantscreen",
        "com.oplus.exserviceui",
        "com.coloros.smartsidebar",
        "com.oplus.smartsidebar",
        "com.heytap.speechassist",
        "com.heytap.quicksearchbox",
        "com.oplus.screenrecorder",
        "com.coloros.lockassistant",
        "com.oplus.aod",
        "com.oplus.wallpapers",
    )

    private val appIconCache = mutableMapOf<String, ImageBitmap>()

    fun getAppIconBitmap(context: Context, packageName: String): ImageBitmap? {
        if (packageName.isBlank()) return null
        appIconCache[packageName]?.let { return it }
        return runCatching {
            val drawable = context.packageManager.getApplicationIcon(packageName)
            val bmp = drawable.toBitmap(width = 96, height = 96).asImageBitmap()
            appIconCache[packageName] = bmp
            bmp
        }.getOrNull()
    }

    private fun getHomeLauncherPackages(context: Context): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        val matches = runCatching {
            context.packageManager.queryIntentActivities(intent, PackageManager.MATCH_DEFAULT_ONLY)
        }.getOrDefault(emptyList())
        return matches.mapNotNull { it.activityInfo?.packageName }.toSet()
    }

    private fun getLaunchablePackages(context: Context): Set<String> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val matches = runCatching {
            context.packageManager.queryIntentActivities(intent, 0)
        }.getOrDefault(emptyList())
        return matches.mapNotNull { it.activityInfo?.packageName }.toSet()
    }

    private fun isIgnoredPackage(
        pkg: String,
        selfPkg: String,
        homePkgs: Set<String>,
        launchablePkgs: Set<String>,
        label: String?,
    ): Boolean {
        if (pkg == selfPkg) return true
        if (pkg in IGNORED_PACKAGES || pkg in homePkgs) return true
        val lowerPkg = pkg.lowercase()
        if (
            lowerPkg.contains("launcher") ||
            lowerPkg.contains("systemui") ||
            lowerPkg.contains(".home") ||
            lowerPkg.contains("colordirect") ||
            lowerPkg.contains("smartsidebar") ||
            lowerPkg.contains("exserviceui") ||
            lowerPkg.contains("assistantscreen") ||
            lowerPkg.contains("lockassistant")
        ) return true
        val lowerLbl = (label ?: "").lowercase()
        if (lowerLbl.contains("màn hình chính") || lowerLbl == "system ui" || lowerLbl == "launcher" || lowerLbl.contains("colordirect")) return true
        // Like Android Digital Wellbeing: only count real user-launchable apps (exclude hidden system services!)
        if (launchablePkgs.isNotEmpty() && pkg !in launchablePkgs) return true
        return false
    }

    private fun classifyAppCategory(pkg: String, appInfo: ApplicationInfo?): String {
        val p = pkg.lowercase()
        return when {
            p.contains("messenger") || p.contains("facebook") || p.contains("orca") ||
                p.contains("tiktok") || p.contains("instagram") || p.contains("zalo") ||
                p.contains("telegram") || p.contains("whatsapp") || p.contains("discord") ||
                p.contains("threads") || p.contains("twitter") || p.contains("x.android") ||
                p.contains("snapchat") || p.contains("line") -> "social"
            p.contains("youtube") || p.contains("netflix") || p.contains("spotify") ||
                p.contains("music") || p.contains("video") || p.contains("twitch") -> "video"
            p.contains("chrome") || p.contains("gmail") || p.contains("docs") ||
                p.contains("office") || p.contains("calendar") || p.contains("notes") ||
                p.contains("calculator") || p.contains("maps") || p.contains("antigravity") ||
                p.contains("vscode") || p.contains("drive") -> "utility"
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appInfo != null -> when (appInfo.category) {
                ApplicationInfo.CATEGORY_SOCIAL -> "social"
                ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_AUDIO, ApplicationInfo.CATEGORY_GAME -> "video"
                ApplicationInfo.CATEGORY_PRODUCTIVITY, ApplicationInfo.CATEGORY_MAPS -> "utility"
                else -> "other"
            }
            else -> "other"
        }
    }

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

    fun isHealthConnectAvailable(context: Context): Boolean =
        runCatching { HealthConnectClient.getSdkStatus(context) == HealthConnectClient.SDK_AVAILABLE }.getOrDefault(false)

    suspend fun hasHealthConnectPermissions(context: Context): Boolean {
        if (!isHealthConnectAvailable(context)) return false
        return runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            client.permissionController.getGrantedPermissions().containsAll(HEALTH_PERMISSIONS)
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
     * Tính chính xác Thời gian sử dụng màn hình của 1 ngày (daysAgo = 0: hôm nay, 1: hôm qua, ...):
     * - Theo dõi theo từng (packageName, className) và gộp các khoảng thời gian chồng lấp (merge intervals)
     *   để KHÔNG bao giờ bị mất phút khi chuyển màn hình trong Messenger/TikTok!
     * - Quét lùi 6 giờ trước 00:00 để không mất phiên mở xuyên nửa đêm.
     * - Loại bỏ hoàn toàn colordirectservice, dịch vụ nền ẩn và màn hình chính (như Digital Wellbeing).
     */
    fun readDetailedScreenTimeForDay(context: Context, daysAgo: Int = 0): DetailedScreenTime {
        if (!hasUsageAccess(context)) return DetailedScreenTime()
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return DetailedScreenTime()
        val pm = context.packageManager
        val homePkgs = getHomeLauncherPackages(context)
        val launchablePkgs = getLaunchablePackages(context)

        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -daysAgo.coerceIn(0, 14))
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val startOfDay = cal.timeInMillis
        val endOfDay = if (daysAgo == 0) {
            System.currentTimeMillis()
        } else {
            startOfDay + 24 * 3600_000L
        }
        if (endOfDay <= startOfDay) return DetailedScreenTime()

        val labelCache = mutableMapOf<String, String>()
        val infoCache = mutableMapOf<String, ApplicationInfo?>()
        fun resolveInfo(pkg: String): Pair<String, ApplicationInfo?> {
            val info = infoCache.getOrPut(pkg) {
                runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
            }
            val label = labelCache.getOrPut(pkg) {
                runCatching { if (info != null) pm.getApplicationLabel(info).toString() else pkg.substringAfterLast('.') }
                    .getOrDefault(pkg.substringAfterLast('.'))
            }
            return label to info
        }

        // Collect raw [start, end] intervals per package (supports multi-activity apps like Messenger!)
        val rawIntervals = mutableMapOf<String, MutableList<Pair<Long, Long>>>()
        // Track active start timestamp per "pkg/className"
        val activeActivities = mutableMapOf<String, Long>()
        var screenOn = true

        fun recordInterval(pkg: String, sMs: Long, eMs: Long) {
            val s = maxOf(sMs, startOfDay)
            val e = minOf(eMs, endOfDay)
            if (e <= s) return
            val (label, _) = resolveInfo(pkg)
            if (isIgnoredPackage(pkg, context.packageName, homePkgs, launchablePkgs, label)) return
            rawIntervals.getOrPut(pkg) { mutableListOf() }.add(s to e)
        }

        val queryStart = startOfDay - 6 * 3600_000L
        val events = runCatching { usm.queryEvents(queryStart, endOfDay) }.getOrNull()
        if (events != null) {
            val ev = UsageEvents.Event()
            while (events.hasNextEvent()) {
                events.getNextEvent(ev)
                val pkg = ev.packageName ?: continue
                val cls = ev.className ?: ""
                val key = "$pkg|$cls"
                when (ev.eventType) {
                    UsageEvents.Event.SCREEN_INTERACTIVE -> {
                        screenOn = true
                    }
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE -> {
                        screenOn = false
                        activeActivities.forEach { (k, st) ->
                            val openPkg = k.substringBefore('|')
                            recordInterval(openPkg, st, ev.timeStamp)
                        }
                        activeActivities.clear()
                    }
                    UsageEvents.Event.ACTIVITY_RESUMED -> {
                        if (screenOn || ev.timeStamp >= startOfDay) {
                            activeActivities[key] = ev.timeStamp
                        }
                    }
                    UsageEvents.Event.ACTIVITY_PAUSED,
                    UsageEvents.Event.ACTIVITY_STOPPED -> {
                        val st = activeActivities.remove(key)
                        if (st != null) {
                            recordInterval(pkg, st, ev.timeStamp)
                        } else {
                            // Fallback if className was empty on pause
                            val fallbackKey = activeActivities.keys.firstOrNull { it.startsWith("$pkg|") }
                            if (fallbackKey != null) {
                                val fSt = activeActivities.remove(fallbackKey)
                                if (fSt != null) recordInterval(pkg, fSt, ev.timeStamp)
                            }
                        }
                    }
                }
            }
            activeActivities.forEach { (k, st) ->
                val openPkg = k.substringBefore('|')
                recordInterval(openPkg, st, endOfDay)
            }
        }

        // Merge overlapping intervals per package so Messenger screen transitions NEVER drop or double-count!
        val perAppMs = mutableMapOf<String, Long>()
        val hourlySocial = FloatArray(24)
        val hourlyVideo = FloatArray(24)
        val hourlyUtility = FloatArray(24)
        val hourlyOther = FloatArray(24)

        rawIntervals.forEach { (pkg, list) ->
            if (list.isEmpty()) return@forEach
            list.sortBy { it.first }
            val merged = mutableListOf<Pair<Long, Long>>()
            var curS = list[0].first
            var curE = list[0].second
            for (i in 1 until list.size) {
                val (ns, ne) = list[i]
                if (ns <= curE) {
                    curE = maxOf(curE, ne)
                } else {
                    merged.add(curS to curE)
                    curS = ns
                    curE = ne
                }
            }
            merged.add(curS to curE)

            val (_, info) = resolveInfo(pkg)
            val cat = classifyAppCategory(pkg, info)
            var pkgTotal = 0L
            merged.forEach { (s, e) ->
                pkgTotal += (e - s)
                var cursor = s
                while (cursor < e) {
                    val hourIdx = (((cursor - startOfDay) / 3600_000L).toInt()).coerceIn(0, 23)
                    val hourEnd = startOfDay + (hourIdx + 1) * 3600_000L
                    val segEnd = minOf(e, hourEnd)
                    val mins = (segEnd - cursor) / 60_000f
                    when (cat) {
                        "social" -> hourlySocial[hourIdx] += mins
                        "video" -> hourlyVideo[hourIdx] += mins
                        "utility" -> hourlyUtility[hourIdx] += mins
                        else -> hourlyOther[hourIdx] += mins
                    }
                    cursor = segEnd
                }
            }
            perAppMs[pkg] = pkgTotal
        }

        // Reconcile against Digital Wellbeing aggregate bucket if it reports slightly higher (never drops!)
        val bucketStats = runCatching {
            usm.queryAndAggregateUsageStats(startOfDay, endOfDay)
        }.getOrNull()
        bucketStats?.forEach { (pkg, stat) ->
            val (label, _) = resolveInfo(pkg)
            if (isIgnoredPackage(pkg, context.packageName, homePkgs, launchablePkgs, label)) return@forEach
            val bucketMs = stat.totalTimeInForeground
            val evtMs = perAppMs[pkg] ?: 0L
            // Only use bucket when strictly matching this day's range and within reasonable bounds
            if (bucketMs > evtMs && bucketMs <= (endOfDay - startOfDay)) {
                val extraMins = (bucketMs - evtMs) / 60_000L
                if (extraMins in 1L..240L && daysAgo == 0) {
                    perAppMs[pkg] = bucketMs
                }
            }
        }

        val filtered = perAppMs.filter { (_, ms) -> ms >= 30_000L }
        val totalMins = (filtered.values.sum() / 60_000L).toInt().coerceIn(0, 1440)
        val topApps = filtered.entries
            .sortedByDescending { it.value }
            .take(12)
            .map { (pkg, ms) ->
                val (label, _) = resolveInfo(pkg)
                AppUsageEntry(
                    appName = label,
                    packageName = pkg,
                    minutes = (ms / 60_000L).toInt().coerceAtLeast(1)
                )
            }

        val buckets = (0..23).map { h ->
            HourlyBucket(
                socialMins = hourlySocial[h].coerceAtMost(60f),
                videoMins = hourlyVideo[h].coerceAtMost(60f),
                utilityMins = hourlyUtility[h].coerceAtMost(60f),
                otherMins = hourlyOther[h].coerceAtMost(60f),
            )
        }

        return DetailedScreenTime(
            totalMinutes = totalMins,
            topApps = topApps,
            hourlyBuckets = buckets,
            socialMinutes = hourlySocial.sum().toInt(),
            videoMinutes = hourlyVideo.sum().toInt(),
            utilityMinutes = hourlyUtility.sum().toInt(),
            otherMinutes = hourlyOther.sum().toInt(),
        )
    }

    fun readDetailedScreenTimeToday(context: Context): DetailedScreenTime =
        readDetailedScreenTimeForDay(context, 0)

    suspend fun readHealthConnectData(context: Context): Pair<Int, Int> {
        if (!hasHealthConnectPermissions(context)) return 0 to 0
        return runCatching {
            val client = HealthConnectClient.getOrCreate(context)
            val zone = ZoneId.systemDefault()
            val today = LocalDate.now(zone)
            val startOfDay = today.atStartOfDay(zone).toInstant()
            val now = Instant.now()

            val stepsAgg = client.aggregate(
                AggregateRequest(
                    metrics = setOf(StepsRecord.COUNT_TOTAL),
                    timeRangeFilter = TimeRangeFilter.between(startOfDay, now)
                )
            )
            val steps = (stepsAgg[StepsRecord.COUNT_TOTAL] ?: 0L).toInt().coerceAtLeast(0)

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
        val detailed = readDetailedScreenTimeToday(context)
        val hcGranted = hasHealthConnectPermissions(context)
        val (hcSteps, hcSleep) = if (hcGranted) readHealthConnectData(context) else (0 to 0)
        val steps = if (hcSteps > 0) hcSteps else readHardwareStepsSnapshot(context)
        val source = detectHealthAppLabel(context)
        return LocalWellnessSnapshot(
            screenTimeMinutes = detailed.totalMinutes,
            topApps = detailed.topApps,
            steps = steps,
            sleepMinutes = hcSleep,
            healthSource = source,
            healthPermissionGranted = hcGranted,
            detailedScreenTime = detailed,
        )
    }
}
