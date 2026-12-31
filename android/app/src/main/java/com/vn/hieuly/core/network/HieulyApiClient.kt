package com.vn.hieuly.core.network

import com.vn.hieuly.core.model.AuthResponse
import com.vn.hieuly.core.model.ChatItemResponse
import com.vn.hieuly.core.model.ChatListResponse
import com.vn.hieuly.core.model.ChatMessage
import com.vn.hieuly.core.model.CoupleEvent
import com.vn.hieuly.core.model.CoupleEventItemResponse
import com.vn.hieuly.core.model.CoupleEventListResponse
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.CouplePet
import com.vn.hieuly.core.model.CouplePetResponse
import com.vn.hieuly.core.model.CoupleResponse
import com.vn.hieuly.core.model.CycleLog
import com.vn.hieuly.core.model.CycleLogResponse
import com.vn.hieuly.core.model.CycleProfile
import com.vn.hieuly.core.model.CycleProfileResponse
import com.vn.hieuly.core.model.CycleResponse
import com.vn.hieuly.core.model.DailyQuestionResponse
import com.vn.hieuly.core.model.LocketItemResponse
import com.vn.hieuly.core.model.LocketListResponse
import com.vn.hieuly.core.model.LocketPhoto
import com.vn.hieuly.core.model.LoveCoupon
import com.vn.hieuly.core.model.LoveCouponItemResponse
import com.vn.hieuly.core.model.LoveCouponListResponse
import com.vn.hieuly.core.model.MeResponse
import com.vn.hieuly.core.model.MediaUploadResponse
import com.vn.hieuly.core.model.MemoryItem
import com.vn.hieuly.core.model.MemoryItemResponse
import com.vn.hieuly.core.model.MemoryListResponse
import com.vn.hieuly.core.model.MoodEntry
import com.vn.hieuly.core.model.MoodItemResponse
import com.vn.hieuly.core.model.MoodListResponse
import com.vn.hieuly.core.model.PinResponse
import com.vn.hieuly.core.model.ReactionResponse
import com.vn.hieuly.core.model.ScreenNote
import com.vn.hieuly.core.model.ScreenNoteItemResponse
import com.vn.hieuly.core.model.ScreenNoteLatestResponse
import com.vn.hieuly.core.model.ScreenNoteListResponse
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.model.UserResponse
import com.vn.hieuly.core.model.WishlistItem
import com.vn.hieuly.core.model.WishlistItemResponse
import com.vn.hieuly.core.model.WishlistListResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException

private class ApiHttpException(val code: Int, message: String) : IOException(message)

class HieulyApiClient(
    private val baseUrlProvider: () -> String,
    private val tokenProvider: () -> String,
) {
    val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val jsonMedia = "application/json; charset=utf-8".toMediaType()

    val okHttp: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .connectionPool(okhttp3.ConnectionPool(8, 5, TimeUnit.MINUTES))
        .pingInterval(20, TimeUnit.SECONDS)
        .retryOnConnectionFailure(true)
        .build()

    private fun baseUrl(): String = baseUrlProvider().trim().trimEnd('/')

    fun mediaUrl(key: String): String {
        if (key.isBlank()) return ""
        return when {
            key.startsWith("http") -> key
            key.startsWith("/") -> "${baseUrl()}$key"
            else -> "${baseUrl()}/api/media/$key"
        }
    }

    private fun friendlyNetworkMessage(e: Throwable): String = when (e) {
        is SocketTimeoutException -> "Kết nối máy chủ quá thời gian (timeout). Vui lòng thử lại."
        is UnknownHostException -> "Không tìm thấy máy chủ. Kiểm tra lại kết nối mạng."
        is ConnectException -> "Không kết nối được tới máy chủ. Vui lòng thử lại."
        is SSLException -> "Lỗi kết nối bảo mật (SSL). Vui lòng kiểm tra giờ hệ thống hoặc mạng."
        else -> e.message ?: "Lỗi kết nối mạng"
    }

    private suspend fun execute(
        method: String,
        path: String,
        body: JsonObject? = null,
        requiresAuth: Boolean = true,
    ): Result<String> = withContext(Dispatchers.IO) {
        val maxAttempts = 3
        var lastError: Throwable? = null
        for (attempt in 1..maxAttempts) {
            try {
                val builder = Request.Builder().url("${baseUrl()}$path")
                if (requiresAuth) {
                    val token = tokenProvider()
                    if (token.isNotBlank()) builder.header("Authorization", "Bearer $token")
                }
                val reqBody = body?.toString()?.toRequestBody(jsonMedia)
                when (method) {
                    "GET" -> builder.get()
                    "POST" -> builder.post(reqBody ?: "{}".toRequestBody(jsonMedia))
                    "PUT" -> builder.put(reqBody ?: "{}".toRequestBody(jsonMedia))
                    "PATCH" -> builder.patch(reqBody ?: "{}".toRequestBody(jsonMedia))
                    "DELETE" -> builder.delete(reqBody)
                }
                okHttp.newCall(builder.build()).execute().use { res ->
                    val text = res.body?.string().orEmpty()
                    if (!res.isSuccessful) {
                        val msg = runCatching {
                            json.parseToJsonElement(text).jsonObject["error"]?.jsonPrimitive?.content
                        }.getOrNull() ?: "Lỗi máy chủ (${res.code})"
                        throw ApiHttpException(res.code, msg)
                    }
                    return@withContext Result.success(text)
                }
            } catch (e: ApiHttpException) {
                // Retry on transient gateway/timeout/rate-limit/server errors
                if (attempt < maxAttempts && e.code in listOf(408, 429, 500, 502, 503, 504)) {
                    lastError = e
                    delay(if (attempt == 1) 350L else 850L)
                } else {
                    return@withContext Result.failure(e)
                }
            } catch (e: IOException) {
                lastError = e
                if (attempt < maxAttempts) {
                    delay(if (attempt == 1) 350L else 850L)
                } else {
                    return@withContext Result.failure(IOException(friendlyNetworkMessage(e), e))
                }
            } catch (e: Throwable) {
                return@withContext Result.failure(e)
            }
        }
        Result.failure(IOException(friendlyNetworkMessage(lastError ?: IOException("Lỗi kết nối")), lastError))
    }

    suspend fun loginWithGoogle(idToken: String): Result<AuthResponse> =
        execute("POST", "/api/auth/google", buildJsonObject { put("idToken", idToken) }, requiresAuth = false)
            .mapCatching { json.decodeFromString<AuthResponse>(it) }

    suspend fun loginDemo(email: String, fullName: String, nickname: String = ""): Result<AuthResponse> =
        execute(
            "POST",
            "/api/auth/demo",
            buildJsonObject {
                put("email", email)
                put("fullName", fullName)
                put("nickname", nickname)
            },
            requiresAuth = false
        ).mapCatching { json.decodeFromString<AuthResponse>(it) }

    suspend fun getMe(): Result<MeResponse> =
        execute("GET", "/api/me").mapCatching { json.decodeFromString<MeResponse>(it) }

    suspend fun updateMe(
        fullName: String,
        nickname: String,
        gender: String? = null,
        avatarUrl: String? = null,
    ): Result<UserProfile> =
        execute(
            "PATCH",
            "/api/me",
            buildJsonObject {
                put("fullName", fullName)
                put("nickname", nickname)
                gender?.let { put("gender", it) }
                avatarUrl?.let { put("avatarUrl", it) }
            }
        ).mapCatching { json.decodeFromString<UserResponse>(it).user }

    suspend fun createCouple(loveStartDate: String, myCoupleNickname: String): Result<CoupleInfo?> =
        execute(
            "POST",
            "/api/couple/create",
            buildJsonObject {
                put("loveStartDate", loveStartDate)
                put("myCoupleNickname", myCoupleNickname)
            }
        ).mapCatching { json.decodeFromString<CoupleResponse>(it).couple }

    suspend fun joinCouple(inviteCode: String, myCoupleNickname: String): Result<CoupleInfo?> =
        execute(
            "POST",
            "/api/couple/join",
            buildJsonObject {
                put("inviteCode", inviteCode)
                put("myCoupleNickname", myCoupleNickname)
            }
        ).mapCatching { json.decodeFromString<CoupleResponse>(it).couple }

    suspend fun getCouple(): Result<CoupleInfo?> =
        execute("GET", "/api/couple").mapCatching { json.decodeFromString<CoupleResponse>(it).couple }

    suspend fun updateCouple(
        loveStartDate: String? = null,
        nicknameForUser1: String? = null,
        nicknameForUser2: String? = null,
        chatTheme: String? = null,
        vanishMode: Boolean? = null,
    ): Result<CoupleInfo?> =
        execute(
            "PATCH",
            "/api/couple",
            buildJsonObject {
                loveStartDate?.let { put("loveStartDate", it) }
                nicknameForUser1?.let { put("nicknameForUser1", it) }
                nicknameForUser2?.let { put("nicknameForUser2", it) }
                chatTheme?.let { put("chatTheme", it) }
                vanishMode?.let { put("vanishMode", it) }
            }
        ).mapCatching { json.decodeFromString<CoupleResponse>(it).couple }

    // Mood Jar
    suspend fun getMoods(monthKey: String): Result<List<MoodEntry>> =
        execute("GET", "/api/moods?month=$monthKey")
            .mapCatching { json.decodeFromString<MoodListResponse>(it).items }

    suspend fun dropMood(
        moodType: String,
        note: String,
        entryDate: String,
        slot: String = "morning",
    ): Result<MoodEntry> =
        execute(
            "POST",
            "/api/moods",
            buildJsonObject {
                put("moodType", moodType)
                put("slot", slot)
                put("note", note)
                put("entryDate", entryDate)
            }
        ).mapCatching { json.decodeFromString<MoodItemResponse>(it).item }

    // Wishlist
    suspend fun getWishlist(): Result<List<WishlistItem>> =
        execute("GET", "/api/wishlist")
            .mapCatching { json.decodeFromString<WishlistListResponse>(it).items }

    suspend fun addWishlistItem(
        tabType: String,
        title: String,
        priceText: String = "",
        productUrl: String = "",
        imageUrl: String = "",
        note: String = "",
    ): Result<WishlistItem> =
        execute(
            "POST",
            "/api/wishlist",
            buildJsonObject {
                put("tabType", tabType)
                put("title", title)
                put("priceText", priceText)
                put("productUrl", productUrl)
                put("imageUrl", imageUrl)
                put("note", note)
            }
        ).mapCatching { json.decodeFromString<WishlistItemResponse>(it).item }

    suspend fun toggleWishlistFulfilled(id: String, fulfilled: Boolean): Result<Unit> =
        execute("PATCH", "/api/wishlist/$id", buildJsonObject { put("isFulfilled", fulfilled) }).map { }

    suspend fun deleteWishlistItem(id: String): Result<Unit> =
        execute("DELETE", "/api/wishlist/$id").map { }

    suspend fun sendWishlistReminder(message: String): Result<Unit> =
        execute("POST", "/api/wishlist/remind", buildJsonObject { put("message", message) }).map { }

    // Chat
    suspend fun getChatMessages(): Result<List<ChatMessage>> =
        execute("GET", "/api/chat/messages")
            .mapCatching { json.decodeFromString<ChatListResponse>(it).items }

    suspend fun sendChatMessage(
        msgType: String,
        content: String,
        mediaKey: String = "",
        replyToId: String? = null,
        isVanish: Boolean = false,
    ): Result<ChatMessage> =
        execute(
            "POST",
            "/api/chat/messages",
            buildJsonObject {
                put("msgType", msgType)
                put("content", content)
                put("mediaKey", mediaKey)
                replyToId?.let { put("replyToId", it) }
                put("isVanish", isVanish)
            }
        ).mapCatching { json.decodeFromString<ChatItemResponse>(it).item }

    suspend fun reactMessage(id: String, emoji: String): Result<Map<String, String>> =
        execute("POST", "/api/chat/messages/$id/react", buildJsonObject { put("emoji", emoji) })
            .mapCatching { json.decodeFromString<ReactionResponse>(it).reactions }

    suspend fun editMessage(id: String, content: String): Result<Unit> =
        execute("PATCH", "/api/chat/messages/$id", buildJsonObject { put("content", content) }).map { }

    suspend fun unsendMessage(id: String): Result<Unit> =
        execute("DELETE", "/api/chat/messages/$id").map { }

    suspend fun pinMessage(id: String): Result<Boolean> =
        execute("POST", "/api/chat/messages/$id/pin")
            .mapCatching { json.decodeFromString<PinResponse>(it).isPinned }

    suspend fun markChatSeen(): Result<Unit> =
        execute("POST", "/api/chat/seen").map { }

    suspend fun clearVanishMessages(): Result<Unit> =
        execute("POST", "/api/chat/vanish/clear").map { }

    // Media upload
    suspend fun uploadMediaBase64(
        base64: String,
        contentType: String = "image/png",
        prefix: String = "chat",
    ): Result<MediaUploadResponse> =
        execute(
            "POST",
            "/api/media/upload",
            buildJsonObject {
                put("base64", base64)
                put("contentType", contentType)
                put("prefix", prefix)
            }
        ).mapCatching { json.decodeFromString<MediaUploadResponse>(it) }

    suspend fun downloadBytes(url: String): Result<ByteArray> = withContext(Dispatchers.IO) {
        val maxAttempts = 3
        var lastError: Throwable? = null
        for (attempt in 1..maxAttempts) {
            try {
                val req = Request.Builder().url(url).get().build()
                okHttp.newCall(req).execute().use { res ->
                    if (!res.isSuccessful) throw ApiHttpException(res.code, "Tải ảnh lỗi (${res.code})")
                    val bytes = res.body?.bytes() ?: throw IOException("Dữ liệu ảnh trống")
                    return@withContext Result.success(bytes)
                }
            } catch (e: ApiHttpException) {
                if (attempt < maxAttempts && e.code in listOf(408, 429, 500, 502, 503, 504)) {
                    lastError = e
                    delay(if (attempt == 1) 350L else 800L)
                } else {
                    return@withContext Result.failure(e)
                }
            } catch (e: IOException) {
                lastError = e
                if (attempt < maxAttempts) delay(if (attempt == 1) 350L else 800L)
                else return@withContext Result.failure(IOException(friendlyNetworkMessage(e), e))
            }
        }
        Result.failure(lastError ?: IOException("Tải ảnh lỗi"))
    }

    // Cycle
    suspend fun getCycle(): Result<CycleResponse> =
        execute("GET", "/api/cycle").mapCatching { json.decodeFromString<CycleResponse>(it) }

    suspend fun saveCycleProfile(
        lastPeriodStart: String,
        cycleLength: Int,
        periodLength: Int,
        lutealLength: Int = 14,
        partnerReminders: Boolean = true,
        shareSymptoms: Boolean = true,
        irregularMode: Boolean = true,
        cycleVariationDays: Int = 3,
        expectedNextOverride: String? = null,
        cycleFactors: List<String>? = null,
    ): Result<CycleResponse> =
        execute(
            "PUT",
            "/api/cycle",
            buildJsonObject {
                put("lastPeriodStart", lastPeriodStart)
                put("cycleLength", cycleLength)
                put("periodLength", periodLength)
                put("lutealLength", lutealLength)
                put("partnerReminders", partnerReminders)
                put("shareSymptoms", shareSymptoms)
                put("irregularMode", irregularMode)
                put("cycleVariationDays", cycleVariationDays)
                expectedNextOverride?.let { put("expectedNextOverride", it) }
                cycleFactors?.let { put("cycleFactors", JsonArray(it.map(::JsonPrimitive))) }
            }
        ).mapCatching { json.decodeFromString<CycleResponse>(it) }

    suspend fun performCyclePeriodAction(
        action: String,
        date: String? = null,
        expectedDate: String? = null,
        periodId: String? = null,
        factors: List<String>? = null,
        irregularMode: Boolean? = null,
        note: String? = null,
        lastPeriodStart: String? = null,
        lastPeriodEnd: String? = null,
        periodIsActive: Boolean? = null,
        phaseOverrides: com.vn.hieuly.core.model.CyclePhaseOverrides? = null,
        resetUpcoming: Boolean? = null,
        todayFlowLevel: Int? = null,
    ): Result<CycleResponse> =
        execute(
            "POST",
            "/api/cycle/period-action",
            buildJsonObject {
                put("action", action)
                date?.let { put("date", it) }
                expectedDate?.let { put("expectedDate", it) }
                periodId?.let { put("periodId", it) }
                factors?.let { put("factors", JsonArray(it.map(::JsonPrimitive))) }
                irregularMode?.let { put("irregularMode", it) }
                note?.let { put("note", it) }
                lastPeriodStart?.let { put("lastPeriodStart", it) }
                lastPeriodEnd?.let { put("lastPeriodEnd", it) }
                periodIsActive?.let { put("periodIsActive", it) }
                resetUpcoming?.let { put("resetUpcoming", it) }
                todayFlowLevel?.let { put("todayFlowLevel", it) }
                phaseOverrides?.let { ov ->
                    put(
                        "phaseOverrides",
                        buildJsonObject {
                            put("follicularStart", ov.follicularStart)
                            put("fertileStart", ov.fertileStart)
                            put("fertileEnd", ov.fertileEnd)
                            put("ovulationDate", ov.ovulationDate)
                            put("lutealStart", ov.lutealStart)
                            put("pmsStart", ov.pmsStart)
                            put("currentPhase", ov.currentPhase)
                            put("menstrualStage", ov.menstrualStage)
                            put("ovulationSignal", ov.ovulationSignal)
                            put("note", ov.note)
                        }
                    )
                }
            }
        ).mapCatching { json.decodeFromString<CycleResponse>(it) }

    suspend fun sendCycleCare(
        action: String,
        message: String,
        title: String = "",
    ): Result<Unit> =
        execute(
            "POST",
            "/api/cycle/care",
            buildJsonObject {
                put("action", action)
                put("message", message)
                if (title.isNotBlank()) put("title", title)
            }
        ).map { }

    suspend fun addCycleLog(
        logDate: String,
        flowLevel: Int,
        symptoms: List<String>,
        note: String,
        painLevel: Int = 0,
        moodTags: List<String>? = null,
        factors: List<String>? = null,
        waterCups: Int? = null,
        padChanges: Int? = null,
        autoStartPeriod: Boolean = true,
    ): Result<CycleLogResponse> =
        execute(
            "POST",
            "/api/cycle/logs",
            buildJsonObject {
                put("logDate", logDate)
                put("flowLevel", flowLevel)
                put("painLevel", painLevel)
                put("symptoms", JsonArray(symptoms.map { JsonPrimitive(it) }))
                moodTags?.let { put("moodTags", JsonArray(it.map(::JsonPrimitive))) }
                factors?.let { put("factors", JsonArray(it.map(::JsonPrimitive))) }
                waterCups?.let { put("waterCups", it) }
                padChanges?.let { put("padChanges", it) }
                put("note", note)
                put("autoStartPeriod", autoStartPeriod)
            }
        ).mapCatching { json.decodeFromString<CycleLogResponse>(it) }

    // Screen Notes
    suspend fun getLatestScreenNote(): Result<ScreenNote?> =
        execute("GET", "/api/screen-notes/latest")
            .mapCatching { json.decodeFromString<ScreenNoteLatestResponse>(it).item }

    suspend fun getScreenNotes(): Result<List<ScreenNote>> =
        execute("GET", "/api/screen-notes")
            .mapCatching { json.decodeFromString<ScreenNoteListResponse>(it).items }

    suspend fun sendScreenNote(
        imageBase64: String,
        caption: String,
        bgStyle: String,
    ): Result<ScreenNote> =
        execute(
            "POST",
            "/api/screen-notes",
            buildJsonObject {
                put("imageBase64", imageBase64)
                put("caption", caption)
                put("bgStyle", bgStyle)
            }
        ).mapCatching { json.decodeFromString<ScreenNoteItemResponse>(it).item }

    suspend fun deleteScreenNote(id: String): Result<Unit> =
        execute("DELETE", "/api/screen-notes/$id").map { }

    // Daily Question (SumOne style)
    suspend fun getDailyQuestion(): Result<DailyQuestionResponse> =
        execute("GET", "/api/daily-question")
            .mapCatching { json.decodeFromString<DailyQuestionResponse>(it) }

    suspend fun answerDailyQuestion(answer: String): Result<DailyQuestionResponse> =
        execute("POST", "/api/daily-question/answer", buildJsonObject { put("answer", answer) })
            .mapCatching { json.decodeFromString<DailyQuestionResponse>(it) }

    // Locket Photos
    suspend fun getLocketPhotos(): Result<List<LocketPhoto>> =
        execute("GET", "/api/locket")
            .mapCatching { json.decodeFromString<LocketListResponse>(it).items }

    suspend fun postLocketPhoto(imageBase64: String, caption: String): Result<LocketPhoto> =
        execute(
            "POST",
            "/api/locket",
            buildJsonObject {
                put("imageBase64", imageBase64)
                put("caption", caption)
            }
        ).mapCatching { json.decodeFromString<LocketItemResponse>(it).item }

    suspend fun reactLocketPhoto(id: String, emoji: String): Result<Map<String, String>> =
        execute("POST", "/api/locket/$id/react", buildJsonObject { put("emoji", emoji) })
            .mapCatching { json.decodeFromString<ReactionResponse>(it).reactions }

    // Memories
    suspend fun getMemories(): Result<List<MemoryItem>> =
        execute("GET", "/api/memories")
            .mapCatching { json.decodeFromString<MemoryListResponse>(it).items }

    suspend fun addMemory(
        title: String,
        memoryDate: String,
        note: String,
        imageBase64: String? = null,
    ): Result<MemoryItem> =
        execute(
            "POST",
            "/api/memories",
            buildJsonObject {
                put("title", title)
                put("memoryDate", memoryDate)
                put("note", note)
                if (!imageBase64.isNullOrBlank()) put("imageBase64", imageBase64)
            }
        ).mapCatching { json.decodeFromString<MemoryItemResponse>(it).item }

    suspend fun deleteMemory(id: String): Result<Unit> =
        execute("DELETE", "/api/memories/$id").map { }

    // Events & Countdown
    suspend fun getEvents(): Result<List<CoupleEvent>> =
        execute("GET", "/api/events")
            .mapCatching { json.decodeFromString<CoupleEventListResponse>(it).items }

    suspend fun addEvent(
        title: String,
        eventDate: String,
        eventType: String,
        note: String,
    ): Result<CoupleEvent> =
        execute(
            "POST",
            "/api/events",
            buildJsonObject {
                put("title", title)
                put("eventDate", eventDate)
                put("eventType", eventType)
                put("note", note)
            }
        ).mapCatching { json.decodeFromString<CoupleEventItemResponse>(it).item }

    suspend fun deleteEvent(id: String): Result<Unit> =
        execute("DELETE", "/api/events/$id").map { }

    // Couple Virtual Pet / Plant Studio
    suspend fun getPet(): Result<CouplePetResponse> =
        execute("GET", "/api/pet")
            .mapCatching { json.decodeFromString<CouplePetResponse>(it) }

    suspend fun interactPet(
        action: String,
        petName: String? = null,
        petType: String? = null,
        furColor: String? = null,
        eyeColor: String? = null,
        accessory: String? = null,
        outfit: String? = null,
        roomTheme: String? = null,
        itemKey: String? = null,
        score: Int? = null,
    ): Result<CouplePetResponse> =
        execute(
            "POST",
            "/api/pet/interact",
            buildJsonObject {
                put("action", action)
                if (!petName.isNullOrBlank()) put("petName", petName)
                if (!petType.isNullOrBlank()) put("petType", petType)
                if (!furColor.isNullOrBlank()) put("furColor", furColor)
                if (!eyeColor.isNullOrBlank()) put("eyeColor", eyeColor)
                if (!accessory.isNullOrBlank()) put("accessory", accessory)
                if (!outfit.isNullOrBlank()) put("outfit", outfit)
                if (!roomTheme.isNullOrBlank()) put("roomTheme", roomTheme)
                if (!itemKey.isNullOrBlank()) put("itemKey", itemKey)
                if (score != null) put("score", score)
            }
        ).mapCatching { json.decodeFromString<CouplePetResponse>(it) }

    // Love Coupons
    suspend fun getCoupons(): Result<List<LoveCoupon>> =
        execute("GET", "/api/coupons")
            .mapCatching { json.decodeFromString<LoveCouponListResponse>(it).items }

    suspend fun createCoupon(title: String, description: String, emoji: String): Result<LoveCoupon> =
        execute(
            "POST",
            "/api/coupons",
            buildJsonObject {
                put("title", title)
                put("description", description)
                put("emoji", emoji)
            }
        ).mapCatching { json.decodeFromString<LoveCouponItemResponse>(it).item }

    suspend fun redeemCoupon(id: String): Result<LoveCoupon> =
        execute("POST", "/api/coupons/$id/redeem")
            .mapCatching { json.decodeFromString<LoveCouponItemResponse>(it).item }

    // Wellness: Screen Time, Steps & Sleep
    suspend fun getWellness(date: String? = null): Result<com.vn.hieuly.core.model.WellnessResponse> {
        val qs = if (!date.isNullOrBlank()) "?date=$date" else ""
        return execute("GET", "/api/wellness$qs")
            .mapCatching { json.decodeFromString<com.vn.hieuly.core.model.WellnessResponse>(it) }
    }

    suspend fun syncWellness(
        screenTimeMinutes: Int,
        topApps: List<com.vn.hieuly.core.model.AppUsageEntry>,
        steps: Int,
        sleepMinutes: Int,
        healthSource: String,
    ): Result<com.vn.hieuly.core.model.WellnessSyncResponse> =
        execute(
            "POST",
            "/api/wellness/sync",
            buildJsonObject {
                put("screenTimeMinutes", screenTimeMinutes)
                put("steps", steps)
                put("sleepMinutes", sleepMinutes)
                put("healthSource", healthSource)
                put(
                    "topApps",
                    JsonArray(
                        topApps.map { app ->
                            buildJsonObject {
                                put("appName", app.appName)
                                put("packageName", app.packageName)
                                put("minutes", app.minutes)
                            }
                        }
                    )
                )
            }
        ).mapCatching { json.decodeFromString<com.vn.hieuly.core.model.WellnessSyncResponse>(it) }

    suspend fun askCycleAi(
        question: String,
    ): Result<com.vn.hieuly.core.model.CycleAiResponse> =
        execute(
            "POST",
            "/api/cycle/ai-assist",
            buildJsonObject {
                put("question", question)
            }
        ).mapCatching { json.decodeFromString<com.vn.hieuly.core.model.CycleAiResponse>(it) }

    suspend fun deleteCoupon(id: String): Result<Unit> =
        execute("DELETE", "/api/coupons/$id").map { }

    // Per-user Appearance Settings Cloud Sync
    suspend fun getMySettings(): Result<com.vn.hieuly.core.model.CloudUserSettingsResponse> =
        execute("GET", "/api/me/settings")
            .mapCatching { json.decodeFromString<com.vn.hieuly.core.model.CloudUserSettingsResponse>(it) }

    suspend fun saveMySettings(
        appearance: com.vn.hieuly.core.model.CloudAppearanceDto? = null,
        wallpaperKey: String? = null,
        widgetBgKey: String? = null,
    ): Result<com.vn.hieuly.core.model.CloudUserSettingsResponse> =
        execute(
            "PUT",
            "/api/me/settings",
            buildJsonObject {
                appearance?.let { a ->
                    put(
                        "appearance",
                        buildJsonObject {
                            a.themeMode?.let { put("themeMode", it) }
                            a.themeId?.let { put("themeId", it) }
                            a.glassEnabled?.let { put("glassEnabled", it) }
                            a.glassBlurDp?.let { put("glassBlurDp", it) }
                            a.glassOpacity?.let { put("glassOpacity", it) }
                            a.glassRefraction?.let { put("glassRefraction", it) }
                            a.glassDispersion?.let { put("glassDispersion", it) }
                            a.wallpaperDimAlpha?.let { put("wallpaperDimAlpha", it) }
                            a.autoLockWallpaper?.let { put("autoLockWallpaper", it) }
                            a.lockScreenNotifEnabled?.let { put("lockScreenNotifEnabled", it) }
                            a.chatBorderEffect?.let { put("chatBorderEffect", it) }
                            a.widgetBgDim?.let { put("widgetBgDim", it) }
                        }
                    )
                }
                wallpaperKey?.let { put("wallpaperKey", it) }
                widgetBgKey?.let { put("widgetBgKey", it) }
            }
        ).mapCatching { json.decodeFromString<com.vn.hieuly.core.model.CloudUserSettingsResponse>(it) }
}
