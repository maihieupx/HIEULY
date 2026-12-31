package com.vn.hieuly

import android.content.Context
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.glance.appwidget.updateAll
import com.vn.hieuly.core.data.AppearanceSettings
import com.vn.hieuly.core.data.SessionStore
import com.vn.hieuly.core.data.SettingsRepository
import com.vn.hieuly.core.data.WallpaperStore
import com.vn.hieuly.core.model.CloudAppearanceDto
import com.vn.hieuly.core.model.CoupleEvent
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.CouplePet
import com.vn.hieuly.core.model.CycleLog
import com.vn.hieuly.core.model.CyclePeriod
import com.vn.hieuly.core.model.CycleProfile
import com.vn.hieuly.core.model.DailyQuestionResponse
import com.vn.hieuly.core.model.MemoryItem
import com.vn.hieuly.core.model.MoodEntry
import com.vn.hieuly.core.model.PetLog
import com.vn.hieuly.core.model.ScreenNote
import com.vn.hieuly.core.model.WellnessResponse
import com.vn.hieuly.core.model.WishlistItem
import com.vn.hieuly.feature.extras.DetailedScreenTime
import com.vn.hieuly.feature.extras.WellnessSyncHelper
import java.time.YearMonth
import java.util.concurrent.ConcurrentHashMap
import com.vn.hieuly.core.network.HieulyApiClient
import com.vn.hieuly.core.network.RealtimeClient
import com.vn.hieuly.core.notifications.HieulyNotificationManager
import com.vn.hieuly.core.notifications.HieulyRealtimeService
import com.vn.hieuly.core.notifications.MoodJarReminder
import com.vn.hieuly.feature.extras.WidgetStore
import com.vn.hieuly.feature.screennote.CachedPartnerNote
import com.vn.hieuly.feature.screennote.ScreenNoteHistoryStore
import com.vn.hieuly.feature.screennote.ScreenNoteWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.io.File

class AppContainer(val context: Context) {
    val settings = SettingsRepository(context)
    val sessionStore = SessionStore(context)
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var cachedBaseUrl: String = BuildConfig.API_BASE_URL

    @Volatile
    var cachedToken: String = ""

    // In-memory screen caches to eliminate default-data flash and latency when switching tabs & sub-screens
    @Volatile
    var cachedCycleProfile: CycleProfile? = null
    @Volatile
    var cachedCycleLogs: List<CycleLog> = emptyList()
    @Volatile
    var cachedCyclePeriods: List<CyclePeriod> = emptyList()
    @Volatile
    var cachedCycleLoaded: Boolean = false
    @Volatile
    var cachedPet: CouplePet? = null
    @Volatile
    var cachedPetLogs: List<PetLog> = emptyList()
    @Volatile
    var cachedWishlist: List<WishlistItem>? = null
    @Volatile
    var cachedScreenNotes: List<ScreenNote>? = null
    @Volatile
    var cachedDailyQuestion: DailyQuestionResponse? = null
    @Volatile
    var cachedMemories: List<MemoryItem>? = null
    @Volatile
    var cachedEvents: List<CoupleEvent>? = null
    @Volatile
    var cachedWellnessToday: WellnessResponse? = null
    @Volatile
    var cachedLocalScreenTime: DetailedScreenTime? = null
    val cachedMoodsByMonth = ConcurrentHashMap<String, List<MoodEntry>>()

    fun clearScreenCaches() {
        cachedCycleProfile = null
        cachedCycleLogs = emptyList()
        cachedCyclePeriods = emptyList()
        cachedCycleLoaded = false
        cachedPet = null
        cachedPetLogs = emptyList()
        cachedWishlist = null
        cachedScreenNotes = null
        cachedDailyQuestion = null
        cachedMemories = null
        cachedEvents = null
        cachedWellnessToday = null
        cachedLocalScreenTime = null
        cachedMoodsByMonth.clear()
    }

    fun preloadCoreScreens() {
        val currentMonth = YearMonth.now().toString()
        appScope.launch {
            api.getCycle().onSuccess { resp ->
                cachedCycleProfile = resp.profile
                cachedCycleLogs = resp.logs
                cachedCyclePeriods = resp.periods
                cachedCycleLoaded = true
                sessionStore.saveCycleData(resp.profile, resp.periods)
            }
        }
        appScope.launch {
            api.getPet().onSuccess { resp ->
                cachedPet = resp.pet
                cachedPetLogs = resp.logs
            }
        }
        appScope.launch {
            api.getMoods(currentMonth).onSuccess { list ->
                cachedMoodsByMonth[currentMonth] = list
            }
        }
        appScope.launch {
            api.getWishlist().onSuccess { list ->
                cachedWishlist = list
            }
        }
        appScope.launch {
            api.getScreenNotes().onSuccess { list ->
                cachedScreenNotes = list.sortedByDescending { it.createdAt }
            }
        }
        appScope.launch {
            api.getDailyQuestion().onSuccess { resp ->
                cachedDailyQuestion = resp
            }
        }
        appScope.launch {
            api.getMemories().onSuccess { list ->
                cachedMemories = list
            }
        }
        appScope.launch {
            api.getEvents().onSuccess { list ->
                cachedEvents = list
            }
        }
        appScope.launch {
            api.getWellness().onSuccess { resp ->
                cachedWellnessToday = resp
            }
        }
        appScope.launch(Dispatchers.Default) {
            if (WellnessSyncHelper.hasUsageAccess(context)) {
                cachedLocalScreenTime = WellnessSyncHelper.readDetailedScreenTimeToday(context)
            }
        }
    }

    val api = HieulyApiClient(
        baseUrlProvider = { cachedBaseUrl },
        tokenProvider = { cachedToken },
    )

    val realtime = RealtimeClient(
        baseOkHttp = api.okHttp,
        baseUrlProvider = { cachedBaseUrl },
        tokenProvider = { cachedToken },
    )

    private val json = Json { ignoreUnknownKeys = true }

    @Volatile
    private var settingsRestoredForToken: String = ""

    @Volatile
    private var applyingCloudSettings: Boolean = false

    private var cloudPushJob: Job? = null

    init {
        HieulyNotificationManager.ensureChannels(context)
        // One-time cleanup: if the removed lock-screen wallpaper feature was ever enabled, restore the device's original lock screen wallpaper
        appScope.launch {
            val prefs = context.getSharedPreferences("hieuly_migrations", Context.MODE_PRIVATE)
            if (!prefs.getBoolean("lock_wp_restored_v180", false)) {
                val currentApp = settings.appearance.first()
                if (currentApp.autoLockWallpaper) {
                    HieulyNotificationManager.restoreOriginalLockScreenWallpaper(context)
                    settings.setAutoLockWallpaper(false)
                }
                prefs.edit().putBoolean("lock_wp_restored_v180", true).apply()
            }
        }
        appScope.launch {
            settings.appearance.collect { app ->
                cachedBaseUrl = app.serverUrl
                if (cachedToken.isNotBlank() && settingsRestoredForToken == cachedToken && !applyingCloudSettings) {
                    scheduleCloudSettingsPush(app)
                }
            }
        }
        appScope.launch {
            sessionStore.session.collect { sess ->
                cachedToken = sess.token
                if (cachedCycleProfile == null && sess.cycleProfile != null) {
                    cachedCycleProfile = sess.cycleProfile
                }
                if (cachedCyclePeriods.isEmpty() && sess.cyclePeriods.isNotEmpty()) {
                    cachedCyclePeriods = sess.cyclePeriods
                }
                if (sess.token.isNotBlank() && sess.couple != null) {
                    realtime.connect()
                    HieulyRealtimeService.start(context)
                    MoodJarReminder.ensureScheduled(context)
                } else if (sess.token.isBlank()) {
                    HieulyRealtimeService.stop(context)
                }
            }
        }
        appScope.launch {
            var wasConnected = false
            realtime.connected.collect { isConnected ->
                if (isConnected && !wasConnected && cachedToken.isNotBlank()) {
                    // Catch up immediately on any missed screen notes / moods / cycle updates after WebSocket reconnect
                    appScope.launch { syncPartnerScreenNotesForWidget() }
                    appScope.launch { syncTodayMoodsForWidget() }
                    appScope.launch { syncCycleForWidget() }
                }
                wasConnected = isConnected
            }
        }
        appScope.launch {
            realtime.events.collect { env ->
                val sess = sessionStore.current()
                val myId = sess.user?.id.orEmpty()
                val isFromPartner = env.senderId != null && env.senderId != myId
                val partnerName = sess.couple?.partnerCoupleNickname(myId) ?: "Người yêu"
                val appSettings = settings.appearance.first()
                val payload = env.payload

                when (env.type) {
                    "screen_note_updated" -> {
                        val note = payload?.let { runCatching { json.decodeFromJsonElement<ScreenNote>(it) }.getOrNull() }
                        if (note != null) {
                            cachedScreenNotes = (listOf(note) + (cachedScreenNotes ?: emptyList()))
                                .distinctBy { it.id }
                                .sortedByDescending { it.createdAt }
                            handleIncomingScreenNote(
                                note = note,
                                myId = myId,
                                authorName = partnerName,
                                showNotif = appSettings.lockScreenNotifEnabled
                            )
                        }
                    }

                    "screen_note_deleted" -> {
                        val deletedId = payload.str("id")
                        if (deletedId.isNotBlank()) {
                            cachedScreenNotes = cachedScreenNotes?.filterNot { it.id == deletedId }
                            ScreenNoteHistoryStore.removePartnerNote(context, deletedId)
                            runCatching { ScreenNoteWidget.refreshAll(context, resetToNewest = false) }
                        }
                    }

                    "mood_dropped" -> {
                        val dropped = payload?.let { runCatching { json.decodeFromJsonElement<MoodEntry>(it) }.getOrNull() }
                        if (dropped != null && dropped.monthKey.isNotBlank()) {
                            val cur = cachedMoodsByMonth[dropped.monthKey].orEmpty()
                            if (cur.none { it.id == dropped.id }) {
                                cachedMoodsByMonth[dropped.monthKey] = cur + dropped
                            }
                        }
                        appScope.launch { syncTodayMoodsForWidget() }
                        if (isFromPartner) {
                            val moodLabel = com.vn.hieuly.core.model.MoodType
                                .fromKeyOrNull(payload.str("moodType"))
                                ?.notifLabelVi
                                ?: "tâm trạng mới"
                            val slotLabel = when (payload.str("slot")) {
                                "morning" -> "buổi sáng"
                                "noon" -> "buổi trưa"
                                "evening" -> "buổi tối"
                                else -> ""
                            }
                            val note = payload.str("note")
                            val body = buildString {
                                append("Đã thả $moodLabel")
                                if (slotLabel.isNotBlank()) append(" ($slotLabel)")
                                if (note.isNotBlank()) append("\n\"$note\"")
                            }
                            HieulyNotificationManager.showUpdateNotification(
                                context = context,
                                title = "$partnerName vừa cập nhật Hũ tâm trạng",
                                body = body,
                                route = "mood"
                            )
                        }
                    }

                    "wishlist_updated" -> {
                        appScope.launch { api.getWishlist().onSuccess { cachedWishlist = it } }
                        if (isFromPartner) {
                            val deleted = payload.bool("deleted") == true
                            if (!deleted) {
                                val title = payload.str("title")
                                val note = payload.str("note")
                                val body = when {
                                    title.isNotBlank() && note.isNotBlank() -> "$title — $note"
                                    title.isNotBlank() -> "Vừa thêm/cập nhật: $title"
                                    else -> "Danh sách Wishlist vừa có thay đổi mới"
                                }
                                HieulyNotificationManager.showUpdateNotification(
                                    context = context,
                                    title = "Wishlist của $partnerName vừa cập nhật 🎁",
                                    body = body,
                                    route = "wishlist"
                                )
                            }
                        }
                    }

                    "wishlist_reminder" -> if (isFromPartner) {
                        val msg = payload.str("message")
                        HieulyNotificationManager.showUpdateNotification(
                            context = context,
                            title = "$partnerName gửi lời nhắc Wishlist",
                            body = msg.ifBlank { "Nhớ lưu món đồ bạn thích nhé!" },
                            route = "wishlist"
                        )
                    }

                    "cycle_updated" -> {
                        val hasProfile = payload?.containsKey("lastPeriodStart") == true
                        if (hasProfile) {
                            val profile = runCatching { json.decodeFromJsonElement<CycleProfile>(payload!!) }.getOrNull()
                            if (profile != null) {
                                cachedCycleProfile = profile
                                sessionStore.saveCycleProfile(profile)
                            }
                        }
                        appScope.launch {
                            api.getCycle().onSuccess { resp ->
                                cachedCycleProfile = resp.profile
                                cachedCycleLogs = resp.logs
                                cachedCyclePeriods = resp.periods
                                cachedCycleLoaded = true
                                sessionStore.saveCycleData(resp.profile, resp.periods)
                                com.vn.hieuly.feature.extras.WidgetStore.refreshCycleWidgetOnly(context)
                            }
                        }
                        if (isFromPartner) {
                            if (hasProfile) {
                                val eventKind = payload.str("eventKind")
                                val start = payload.str("lastPeriodStart")
                                val end = payload.str("lastPeriodEnd")
                                val expectedOverride = payload.str("expectedNextOverride")
                                val len = payload.int("cycleLength")
                                val factors = (payload?.get("cycleFactors") as? JsonArray)
                                    ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                                    .orEmpty()
                                val (notifTitle, notifBody) = when (eventKind) {
                                    "period_started" -> "$partnerName vừa bắt đầu đến tháng 🩸" to
                                        buildString {
                                            append("Ngày đầu kỳ: $start • Hãy chuẩn bị trà ấm, túi chườm và ôm thương người ấy nhiều hơn nhé ❤️")
                                            if (factors.isNotEmpty()) append("\nYếu tố ghi nhận: ${factors.joinToString(", ")}")
                                        }
                                    "period_ended" -> "$partnerName đã sạch kinh ✨" to
                                        "Kỳ kinh đã kết thúc${if (end.isNotBlank()) " ($end)" else ""}. Nhớ hỏi thăm và rủ người ấy ăn ngon lấy lại năng lượng nhé!"
                                    "upcoming_updated" -> if (expectedOverride.isNotBlank()) {
                                        "$partnerName vừa cập nhật dự kiến kỳ tới 📅" to buildString {
                                            append("Dự kiến kỳ tiếp theo: $expectedOverride")
                                            if (factors.isNotEmpty()) append(" • Yếu tố: ${factors.joinToString(", ")}")
                                        }
                                    } else {
                                        "$partnerName vừa cập nhật dự báo chu kỳ 🌸" to buildString {
                                            append("Đã đặt lại dự báo chu kỳ tự động")
                                            if (factors.isNotEmpty()) append(" • Yếu tố: ${factors.joinToString(", ")}")
                                        }
                                    }
                                    "factors_updated" -> "$partnerName vừa cập nhật yếu tố chu kỳ 🌸" to
                                        if (factors.isNotEmpty()) "Yếu tố ảnh hưởng: ${factors.joinToString(", ")}"
                                        else "Đã xóa các yếu tố bên ngoài ảnh hưởng chu kỳ"
                                    "phases_updated" -> {
                                        val updatedLabels = (payload?.get("updatedPhaseLabels") as? JsonArray)
                                            ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                                            .orEmpty()
                                        "$partnerName vừa cập nhật giai đoạn chu kỳ 🌸" to
                                            if (updatedLabels.isNotEmpty()) "Đã cập nhật: ${updatedLabels.joinToString(", ")}"
                                            else "Chạm để xem lịch và các giai đoạn mới nhất"
                                    }
                                    "phases_reset" -> "$partnerName đã đặt lại giai đoạn mặc định 🌸" to
                                        "Chu kỳ đã quay về tính toán tự động theo lịch sử"
                                    else -> "$partnerName vừa cập nhật kỳ kinh 🌸" to buildString {
                                        append("Kỳ gần nhất: $start")
                                        if (len != null && len > 0) append(" • Chu kỳ TB $len ngày")
                                    }
                                }
                                HieulyNotificationManager.showUpdateNotification(
                                    context = context,
                                    title = notifTitle,
                                    body = notifBody,
                                    route = "cycle"
                                )
                            } else {
                                val logDate = payload.str("logDate")
                                val flowLevel = payload.int("flowLevel") ?: 0
                                val painLevel = payload.int("painLevel") ?: 0
                                val flowLabel = when (flowLevel) {
                                    1 -> "máu báo / ra chút"
                                    2 -> "ra ít"
                                    3 -> "vừa"
                                    4 -> "nhiều"
                                    5 -> "rất nhiều"
                                    else -> ""
                                }
                                val painLabel = when (painLevel) {
                                    1 -> "đau nhẹ"
                                    2 -> "đau vừa"
                                    3 -> "đau bụng nhiều"
                                    else -> ""
                                }
                                val symptoms = (payload?.get("symptoms") as? JsonArray)
                                    ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                                    .orEmpty()
                                val moodTags = (payload?.get("moodTags") as? JsonArray)
                                    ?.mapNotNull { it.jsonPrimitive.contentOrNull }
                                    .orEmpty()
                                val allTags = (symptoms + moodTags).distinct()
                                val note = payload.str("note")
                                val parts = mutableListOf<String>()
                                if (logDate.isNotBlank()) parts += "Ngày $logDate"
                                if (flowLabel.isNotBlank()) parts += "Lượng kinh: $flowLabel"
                                if (painLabel.isNotBlank()) parts += "Đau bụng: $painLabel"
                                if (allTags.isNotEmpty()) parts += allTags.joinToString(", ")
                                if (note.isNotBlank()) parts += "\"$note\""
                                HieulyNotificationManager.showUpdateNotification(
                                    context = context,
                                    title = "$partnerName vừa ghi nhật ký chu kỳ 🌸",
                                    body = parts.joinToString(" • ").ifBlank { "Chạm để xem chi tiết chu kỳ" },
                                    route = "cycle"
                                )
                            }
                        }
                    }

                    "couple_updated" -> {
                        val updatedCouple = payload?.let { runCatching { json.decodeFromJsonElement<CoupleInfo>(it) }.getOrNull() }
                        if (updatedCouple != null) {
                            sessionStore.saveCouple(updatedCouple)
                            val me = sessionStore.current().user
                            val myUrl = me?.avatarUrl?.let { if (it.isNotBlank()) api.mediaUrl(it) else "" } ?: ""
                            val partnerUrl = me?.let { updatedCouple.partnerUser(it.id)?.avatarUrl }?.let { if (it.isNotBlank()) api.mediaUrl(it) else "" } ?: ""
                            com.vn.hieuly.feature.extras.WidgetStore.syncAvatarsIfChanged(context, myUrl, partnerUrl)
                            com.vn.hieuly.feature.extras.WidgetStore.refreshAllWidgets(context)
                        }
                        if (isFromPartner) {
                            HieulyNotificationManager.showUpdateNotification(
                                context = context,
                                title = "$partnerName vừa cập nhật hồ sơ cặp đôi",
                                body = "Chạm để xem biệt danh hoặc thông tin mới nhất ❤️",
                                route = "settings"
                            )
                        }
                    }

                    "cycle_care" -> if (isFromPartner) {
                        val customTitle = payload.str("title")
                        val msg = payload.str("message")
                        HieulyNotificationManager.showUpdateNotification(
                            context = context,
                            title = customTitle.ifBlank { "$partnerName vừa gửi lời quan tâm ❤️" },
                            body = msg.ifBlank { "Nhớ giữ ấm và nghỉ ngơi nhé!" },
                            route = "cycle"
                        )
                    }

                    "daily_question_updated" -> {
                        appScope.launch { api.getDailyQuestion().onSuccess { cachedDailyQuestion = it } }
                        if (isFromPartner) {
                            val both = payload.bool("bothAnswered") == true
                            val body = if (both) "Cả hai đã trả lời! Chạm để mở khóa câu trả lời của nhau ✨"
                            else "$partnerName đã trả lời rồi — trả lời ngay để mở khóa nhé!"
                            HieulyNotificationManager.showUpdateNotification(
                                context = context,
                                title = "Câu hỏi mỗi ngày 💌",
                                body = body,
                                route = "daily_question"
                            )
                        }
                    }

                    "locket_photo" -> if (isFromPartner) {
                        val caption = payload.str("caption")
                        HieulyNotificationManager.showUpdateNotification(
                            context = context,
                            title = "$partnerName vừa gửi ảnh Locket mới 📸",
                            body = caption.ifBlank { "Chạm để xem và thả tim ngay!" },
                            route = "locket"
                        )
                    }

                    "locket_reaction" -> if (isFromPartner) {
                        val emoji = payload.str("emoji")
                        if (emoji.isNotBlank()) {
                            HieulyNotificationManager.showUpdateNotification(
                                context = context,
                                title = "$partnerName thả $emoji vào ảnh Locket",
                                body = "Chạm để xem khoảnh khắc của hai bạn",
                                route = "locket"
                            )
                        }
                    }

                    "memory_updated" -> {
                        appScope.launch { api.getMemories().onSuccess { cachedMemories = it } }
                        if (isFromPartner && payload.bool("deleted") != true) {
                            val title = payload.str("title")
                            HieulyNotificationManager.showUpdateNotification(
                                context = context,
                                title = "$partnerName vừa lưu kỷ niệm mới 📖",
                                body = title.ifBlank { "Chạm để mở Album kỷ niệm" },
                                route = "memories"
                            )
                        }
                    }

                    "event_updated" -> {
                        appScope.launch { api.getEvents().onSuccess { cachedEvents = it } }
                        if (isFromPartner && payload.bool("deleted") != true) {
                            val title = payload.str("title")
                            val date = payload.str("eventDate")
                            HieulyNotificationManager.showUpdateNotification(
                                context = context,
                                title = "$partnerName vừa thêm lịch hẹn 📅",
                                body = listOf(title, date).filter { it.isNotBlank() }.joinToString(" • ").ifBlank { "Chạm để xem đếm ngược sự kiện" },
                                route = "events"
                            )
                        }
                    }

                    "wellness_updated" -> {
                        appScope.launch { api.getWellness().onSuccess { cachedWellnessToday = it } }
                    }

                    "pet_updated" -> {
                        appScope.launch {
                            api.getPet().onSuccess { resp ->
                                cachedPet = resp.pet
                                cachedPetLogs = resp.logs
                            }
                        }
                        val petName = payload.str("petName").ifBlank { "Mèo Tom" }
                        val age = payload.int("age") ?: 0
                        val stage = payload.str("ageStage").ifBlank { "Sơ sinh" }
                        val streak = payload.int("streakDays") ?: 1
                        com.vn.hieuly.feature.extras.WidgetStore.savePetSummary(context, petName, age, stage, streak)
                        appScope.launch { com.vn.hieuly.feature.extras.WidgetStore.refreshPetWidgetOnly(context) }
                        if (isFromPartner) {
                            val action = payload.str("action")
                            val actText = when (action) {
                                "feed" -> "vừa cho $petName ăn 🍎"
                                "water" -> "vừa tưới nước cho $petName 💧"
                                "play" -> "vừa chơi cùng $petName 🎾"
                                "rename" -> "vừa chăm chút hồ sơ $petName"
                                else -> "vừa vuốt ve $petName ❤️"
                            }
                            HieulyNotificationManager.showUpdateNotification(
                                context = context,
                                title = "Thú cưng chung • $petName",
                                body = "$partnerName $actText",
                                route = "pet"
                            )
                        }
                    }
                }
            }
        }
    }

    suspend fun handleIncomingScreenNote(
        note: ScreenNote,
        myId: String,
        authorName: String,
        showNotif: Boolean,
    ) {
        // Screen notes are strictly one-way: only display notes drawn by the partner, never our own.
        if (myId.isBlank() || note.authorId == myId) return

        val url = api.mediaUrl(note.imageKey)
        val bytes = api.downloadBytes(url).getOrNull() ?: return
        val dir = ScreenNoteHistoryStore.notesDir(context)
        val file = File(dir, "latest_note.png")
        file.writeBytes(bytes)
        val historyFile = File(dir, "partner_${note.id}.png")
        historyFile.writeBytes(bytes)

        val resolvedAuthor = authorName.ifBlank { "Người yêu" }
        sessionStore.saveLatestScreenNote(file.absolutePath, note.caption, resolvedAuthor, note.createdAt)
        ScreenNoteHistoryStore.upsertPartnerNote(
            context,
            CachedPartnerNote(
                id = note.id,
                authorName = resolvedAuthor,
                caption = note.caption,
                filePath = historyFile.absolutePath,
                createdAt = note.createdAt,
            ),
            resetToNewest = true
        )
        runCatching { ScreenNoteWidget.refreshAll(context, resetToNewest = true) }

        val bitmap = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
        if (showNotif) {
            HieulyNotificationManager.showScreenNoteNotification(context, resolvedAuthor, note.caption, bitmap)
        }
    }

    private fun toCloudDto(app: AppearanceSettings): CloudAppearanceDto = CloudAppearanceDto(
        themeMode = app.themeMode.name,
        themeId = app.themeId,
        glassEnabled = app.glassEnabled,
        glassBlurDp = app.glassBlurDp,
        glassOpacity = app.glassOpacity,
        glassRefraction = app.glassRefraction,
        glassDispersion = app.glassDispersion,
        wallpaperDimAlpha = app.wallpaperDimAlpha,
        autoLockWallpaper = false,
        lockScreenNotifEnabled = app.lockScreenNotifEnabled,
        chatBorderEffect = app.chatBorderEffect,
        widgetBgDim = WidgetStore.getBgDim(context),
    )

    private fun scheduleCloudSettingsPush(app: AppearanceSettings) {
        cloudPushJob?.cancel()
        cloudPushJob = appScope.launch {
            delay(1200)
            runCatching { WidgetStore.refreshAllWidgets(context) }
            if (cachedToken.isBlank() || applyingCloudSettings) return@launch
            api.saveMySettings(appearance = toCloudDto(app))
        }
    }

    suspend fun pushSettingsToCloudNow() {
        if (cachedToken.isBlank()) return
        val app = settings.appearance.first()
        api.saveMySettings(appearance = toCloudDto(app))
    }

    suspend fun uploadAndSyncWallpaper(localPath: String) {
        if (cachedToken.isBlank()) return
        val file = File(localPath)
        if (!file.exists()) return
        val b64 = runCatching { Base64.encodeToString(file.readBytes(), Base64.NO_WRAP) }.getOrNull() ?: return
        val ct = if (file.name.lowercase().endsWith(".png")) "image/png" else "image/jpeg"
        api.uploadMediaBase64(b64, contentType = ct, prefix = "wallpaper").onSuccess { res ->
            settings.setCloudWallpaperKeySync(res.key)
            val app = settings.appearance.first()
            api.saveMySettings(appearance = toCloudDto(app), wallpaperKey = res.key)
        }
    }

    suspend fun clearCloudWallpaper() {
        settings.setCloudWallpaperKeySync("")
        if (cachedToken.isBlank()) return
        val app = settings.appearance.first()
        api.saveMySettings(appearance = toCloudDto(app), wallpaperKey = "")
    }

    suspend fun uploadAndSyncWidgetBg() {
        if (cachedToken.isBlank()) return
        val file = WidgetStore.bgFile(context)
        if (!file.exists()) return
        val b64 = runCatching { Base64.encodeToString(file.readBytes(), Base64.NO_WRAP) }.getOrNull() ?: return
        api.uploadMediaBase64(b64, contentType = "image/jpeg", prefix = "widget_bg").onSuccess { res ->
            settings.setCloudWidgetBgKeySync(res.key)
            val app = settings.appearance.first()
            api.saveMySettings(appearance = toCloudDto(app), widgetBgKey = res.key)
        }
    }

    suspend fun clearCloudWidgetBg() {
        settings.setCloudWidgetBgKeySync("")
        if (cachedToken.isBlank()) return
        val app = settings.appearance.first()
        api.saveMySettings(appearance = toCloudDto(app), widgetBgKey = "")
    }

    /** Restores this Google account's saved wallpaper, widget bg, and liquid glass settings (e.g. after reinstall). */
    suspend fun restoreSettingsFromCloud(explicitToken: String = "") {
        val token = explicitToken.ifBlank { cachedToken }
        if (token.isBlank()) return
        cachedToken = token
        if (settingsRestoredForToken == token) return
        api.getMySettings().onSuccess { resp ->
            if (!resp.exists) {
                // First time for this account: seed cloud from current local preferences
                settingsRestoredForToken = token
                pushSettingsToCloudNow()
                return@onSuccess
            }
            applyingCloudSettings = true
            try {
                val localApp = settings.appearance.first()
                var restoredWallpaperPath: String? = null
                if (resp.wallpaperKey.isNotBlank()) {
                    val localFile = localApp.wallpaperPath.takeIf { it.isNotBlank() }?.let { File(it) }
                    val needsDownload = localFile == null || !localFile.exists() ||
                        settings.getCloudWallpaperKeySync() != resp.wallpaperKey
                    if (needsDownload) {
                        val wpUrl = api.mediaUrl(resp.wallpaperKey)
                        val bytes = api.downloadBytes(wpUrl).getOrNull()
                        if (bytes != null && bytes.isNotEmpty()) {
                            val bmp = runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size) }.getOrNull()
                            if (bmp != null) {
                                restoredWallpaperPath = WallpaperStore.saveWallpaperBitmap(context, bmp)
                                bmp.recycle()
                            }
                        }
                    }
                    if (restoredWallpaperPath != null || (localFile != null && localFile.exists())) {
                        settings.setCloudWallpaperKeySync(resp.wallpaperKey)
                    }
                }

                if (resp.widgetBgKey.isNotBlank()) {
                    val bgFile = WidgetStore.bgFile(context)
                    val needsBgDownload = !bgFile.exists() ||
                        settings.getCloudWidgetBgKeySync() != resp.widgetBgKey
                    if (needsBgDownload) {
                        val bgUrl = api.mediaUrl(resp.widgetBgKey)
                        val bytes = api.downloadBytes(bgUrl).getOrNull()
                        if (bytes != null && bytes.isNotEmpty()) {
                            runCatching { bgFile.writeBytes(bytes) }
                        }
                    }
                    if (bgFile.exists()) {
                        settings.setCloudWidgetBgKeySync(resp.widgetBgKey)
                    }
                }

                resp.appearance.widgetBgDim?.let { WidgetStore.setBgDim(context, it) }
                settings.applyCloudAppearance(
                    dto = resp.appearance,
                    wallpaperPath = restoredWallpaperPath,
                    wallpaperKey = resp.wallpaperKey.ifBlank { null },
                    widgetBgKey = resp.widgetBgKey.ifBlank { null },
                )
                runCatching { WidgetStore.refreshAllWidgets(context) }
                settingsRestoredForToken = token
            } finally {
                applyingCloudSettings = false
            }
        }
    }

    /** Downloads and caches partner's recent screen notes so the widget can browse history offline. */
    suspend fun syncPartnerScreenNotesForWidget() {
        val sess = sessionStore.current()
        val myId = sess.user?.id.orEmpty()
        val couple = sess.couple ?: return
        if (myId.isBlank() || cachedToken.isBlank()) return
        val partnerName = couple.partnerCoupleNickname(myId).ifBlank { "Người yêu" }

        api.getScreenNotes().onSuccess { list ->
            val partnerNotes = list.filter { it.authorId != myId }.sortedByDescending { it.createdAt }.take(15)
            val dir = ScreenNoteHistoryStore.notesDir(context)
            val existingNotes = ScreenNoteHistoryStore.getPartnerNotes(context)
            val existingIds = existingNotes.mapTo(HashSet()) { it.id }
            val prevNewestTime = existingNotes.maxOfOrNull { it.createdAt } ?: 0L
            var changed = false
            var newestUnseen: Pair<ScreenNote, File>? = null

            partnerNotes.forEach { note ->
                val historyFile = File(dir, "partner_${note.id}.png")
                if (!historyFile.exists() || note.id !in existingIds) {
                    val bytes = api.downloadBytes(api.mediaUrl(note.imageKey)).getOrNull()
                    if (bytes != null && bytes.isNotEmpty()) {
                        runCatching { historyFile.writeBytes(bytes) }
                        ScreenNoteHistoryStore.upsertPartnerNote(
                            context,
                            CachedPartnerNote(
                                id = note.id,
                                authorName = partnerName,
                                caption = note.caption,
                                filePath = historyFile.absolutePath,
                                createdAt = note.createdAt,
                            ),
                            resetToNewest = false
                        )
                        if (existingIds.isNotEmpty() && note.createdAt > prevNewestTime &&
                            (newestUnseen == null || note.createdAt > newestUnseen!!.first.createdAt)
                        ) {
                            newestUnseen = note to historyFile
                        }
                        changed = true
                    }
                }
            }

            if (changed) {
                partnerNotes.firstOrNull()?.let { newest ->
                    val nf = File(dir, "partner_${newest.id}.png")
                    if (nf.exists()) {
                        sessionStore.saveLatestScreenNote(nf.absolutePath, newest.caption, partnerName, newest.createdAt)
                    }
                }
                runCatching { ScreenNoteWidget.refreshAll(context, resetToNewest = true) }

                // Fire notification if a brand-new partner Note arrived while WebSocket was down/missed
                newestUnseen?.let { (note, nf) ->
                    val bmp = runCatching { BitmapFactory.decodeFile(nf.absolutePath) }.getOrNull()
                    HieulyNotificationManager.showScreenNoteNotification(context, partnerName, note.caption, bmp)
                }
            }
        }
    }

    /** Syncs today's shared mood jar entries to the home-screen MoodJarWidget in realtime. */
    suspend fun syncTodayMoodsForWidget() {
        val today = java.time.LocalDate.now()
        val monthKey = today.format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM"))
        val todayIso = today.toString()
        api.getMoods(monthKey).onSuccess { list ->
            cachedMoodsByMonth[monthKey] = list
            WidgetStore.saveTodayMoods(context, todayIso, list)
            runCatching { com.vn.hieuly.feature.extras.MoodJarWidget().updateAll(context) }
        }
    }

    /** Syncs latest cycle profile & period episodes into RAM, SessionStore, and CycleSummaryWidget on reconnect. */
    suspend fun syncCycleForWidget() {
        if (cachedToken.isBlank()) return
        api.getCycle().onSuccess { resp ->
            cachedCycleProfile = resp.profile
            cachedCycleLogs = resp.logs
            cachedCyclePeriods = resp.periods
            cachedCycleLoaded = true
            sessionStore.saveCycleData(resp.profile, resp.periods)
            WidgetStore.refreshCycleWidgetOnly(context)
        }
    }
}

private fun JsonObject?.str(key: String): String =
    runCatching { this?.get(key)?.jsonPrimitive?.contentOrNull.orEmpty() }.getOrDefault("")

private fun JsonObject?.int(key: String): Int? =
    runCatching { this?.get(key)?.jsonPrimitive?.intOrNull }.getOrNull()

private fun JsonObject?.bool(key: String): Boolean? =
    runCatching { this?.get(key)?.jsonPrimitive?.booleanOrNull }.getOrNull()
