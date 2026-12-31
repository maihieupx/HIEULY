package com.vn.hieuly.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class UserProfile(
    val id: String = "",
    val email: String = "",
    val fullName: String = "",
    val nickname: String = "",
    val gender: String = "",
    val avatarUrl: String = "",
    val coupleId: String? = null,
    val createdAt: Long = 0L,
) {
    val displayName: String
        get() = nickname.ifBlank { fullName.ifBlank { "Bạn" } }

    val isFemale: Boolean
        get() = gender.equals("female", ignoreCase = true)

    val isMale: Boolean
        get() = gender.equals("male", ignoreCase = true)
}

@Serializable
data class CoupleInfo(
    val id: String = "",
    val inviteCode: String = "",
    val user1Id: String = "",
    val user2Id: String? = null,
    val isLocked: Boolean = false,
    val loveStartDate: String = "2026-01-01",
    val nicknameForUser1: String = "",
    val nicknameForUser2: String = "",
    val chatTheme: String = "lavender_cloud",
    val vanishMode: Boolean = false,
    val createdAt: Long = 0L,
    val user1: UserProfile? = null,
    val user2: UserProfile? = null,
) {
    fun myCoupleNickname(myId: String): String {
        return if (myId == user1Id) {
            nicknameForUser1.ifBlank { user1?.displayName ?: "Mình" }
        } else {
            nicknameForUser2.ifBlank { user2?.displayName ?: "Mình" }
        }
    }

    fun partnerCoupleNickname(myId: String): String {
        return if (myId == user1Id) {
            nicknameForUser2.ifBlank { user2?.displayName ?: "Người yêu" }
        } else {
            nicknameForUser1.ifBlank { user1?.displayName ?: "Người yêu" }
        }
    }

    fun partnerUser(myId: String): UserProfile? = if (myId == user1Id) user2 else user1
}

@Serializable
data class AuthResponse(
    val token: String = "",
    val user: UserProfile,
    val couple: CoupleInfo? = null,
)

@Serializable
data class MeResponse(
    val user: UserProfile,
    val couple: CoupleInfo? = null,
)

@Serializable
data class CoupleResponse(
    val couple: CoupleInfo? = null,
)

@Serializable
data class UserResponse(
    val user: UserProfile,
)

enum class MoodType(
    val apiKey: String,
    val labelVi: String,
    val colorHex: Long,
    val notifLabelVi: String,
) {
    // 5 original moods — kept 100% unchanged
    KISS("kiss", "Kiss", 0xFFF9D5D8L, "Hôn gió 😘"),
    GREAT("great", "Tuyệt vời", 0xFFFBD3EEL, "Tuyệt vời ✨"),
    NORMAL("normal", "Bình thường", 0xFFF5E2B8L, "Bình thường 🙂"),
    TIRED("tired", "Mệt mỏi", 0xFF91D4FAL, "Mệt mỏi 😔"),
    ANGRY("angry", "Giận dữ", 0xFFF08D9AL, "Giận dỗi 😠"),

    // 11 new basic moods — matching kawaii pastel mochi style
    HAPPY("happy", "Vui vẻ", 0xFFFFE699L, "Vui vẻ 😊"),
    LOVING("loving", "Yêu thương", 0xFFFFC9DEL, "Yêu thương 😍"),
    EXCITED("excited", "Háo hức", 0xFFDEC9FFL, "Háo hức 🤩"),
    SHY("shy", "Ngại ngùng", 0xFFFFD6BAL, "Ngại ngùng ☺️"),
    CHILL("chill", "Thư giãn", 0xFFB8F2D0L, "Thư giãn 😌"),
    MISSING("missing", "Nhớ nhung", 0xFFC9D6FFL, "Nhớ nhung 🥺"),
    SAD("sad", "Buồn bã", 0xFFAECBFAL, "Buồn bã 😢"),
    WORRIED("worried", "Lo lắng", 0xFFB6E6E9L, "Lo lắng 😰"),
    SLEEPY("sleepy", "Buồn ngủ", 0xFFC3E2FFL, "Buồn ngủ 😴"),
    HUNGRY("hungry", "Đói bụng", 0xFFFFE0B2L, "Đói bụng 😋"),
    SULKY("sulky", "Dỗi hờn", 0xFFF7B7D2L, "Dỗi hờn 😣");

    companion object {
        fun fromKey(key: String): MoodType =
            entries.firstOrNull { it.apiKey.equals(key, ignoreCase = true) } ?: GREAT

        fun fromKeyOrNull(key: String): MoodType? =
            entries.firstOrNull { it.apiKey.equals(key, ignoreCase = true) }
    }
}

enum class MoodSlot(val apiKey: String, val labelVi: String, val minHour: Int) {
    MORNING("morning", "Sáng", 10),
    NOON("noon", "Trưa", 14),
    EVENING("evening", "Tối", 21);

    fun isUnlocked(hour: Int = java.time.LocalTime.now().hour): Boolean = hour >= minHour

    companion object {
        fun fromKey(key: String): MoodSlot =
            entries.firstOrNull { it.apiKey.equals(key, ignoreCase = true) } ?: MORNING

        fun currentSlot(hour: Int = java.time.LocalTime.now().hour): MoodSlot = when {
            hour >= EVENING.minHour -> EVENING
            hour >= NOON.minHour -> NOON
            else -> MORNING
        }
    }
}

@Serializable
data class MoodEntry(
    val id: String,
    val coupleId: String = "",
    val userId: String,
    val moodType: String,
    val slot: String = "morning",
    val note: String = "",
    val entryDate: String,
    val monthKey: String = "",
    val posX: Float = 0.5f,
    val rotation: Float = 0f,
    val createdAt: Long = 0L,
)

@Serializable
data class MoodListResponse(
    val items: List<MoodEntry> = emptyList(),
    val month: String = "",
)

@Serializable
data class MoodItemResponse(val item: MoodEntry)

@Serializable
data class WishlistItem(
    val id: String,
    val coupleId: String = "",
    val ownerId: String,
    val tabType: String = "like",
    val title: String,
    val priceText: String = "",
    val productUrl: String = "",
    val imageUrl: String = "",
    val note: String = "",
    val isFulfilled: Boolean = false,
    val createdAt: Long = 0L,
)

@Serializable
data class WishlistListResponse(val items: List<WishlistItem> = emptyList())

@Serializable
data class WishlistItemResponse(val item: WishlistItem)

@Serializable
data class ChatMessage(
    val id: String,
    val coupleId: String = "",
    val senderId: String,
    val msgType: String = "text",
    val content: String = "",
    val mediaKey: String = "",
    val replyToId: String? = null,
    val reactions: Map<String, String> = emptyMap(),
    val isPinned: Boolean = false,
    val isVanish: Boolean = false,
    val isEdited: Boolean = false,
    val isUnsent: Boolean = false,
    val seenAt: Long? = null,
    val createdAt: Long = 0L,
)

@Serializable
data class ChatListResponse(val items: List<ChatMessage> = emptyList())

@Serializable
data class ChatItemResponse(val item: ChatMessage)

@Serializable
data class ReactionResponse(val reactions: Map<String, String> = emptyMap())

@Serializable
data class PinResponse(val isPinned: Boolean = false)

@Serializable
data class MediaUploadResponse(val key: String, val url: String)

@Serializable
data class CyclePhaseOverrides(
    val follicularStart: String = "",
    val fertileStart: String = "",
    val fertileEnd: String = "",
    val ovulationDate: String = "",
    val lutealStart: String = "",
    val pmsStart: String = "",
    val currentPhase: String = "",
    val currentPhaseSetDate: String = "",
    val menstrualStage: String = "",
    val ovulationSignal: String = "",
    val note: String = "",
) {
    val hasAnyOverride: Boolean
        get() = follicularStart.isNotBlank() ||
            fertileStart.isNotBlank() ||
            fertileEnd.isNotBlank() ||
            ovulationDate.isNotBlank() ||
            lutealStart.isNotBlank() ||
            pmsStart.isNotBlank() ||
            currentPhase.isNotBlank() ||
            menstrualStage.isNotBlank() ||
            ovulationSignal.isNotBlank() ||
            note.isNotBlank()
}

@Serializable
data class CycleProfile(
    val coupleId: String = "",
    val trackerUserId: String = "",
    val lastPeriodStart: String = "",
    val lastPeriodEnd: String = "",
    val periodIsActive: Boolean = false,
    val expectedNextOverride: String = "",
    val cycleLength: Int = 28,
    val periodLength: Int = 5,
    val lutealLength: Int = 14,
    val partnerReminders: Boolean = true,
    val shareSymptoms: Boolean = true,
    val irregularMode: Boolean = true,
    val cycleVariationDays: Int = 3,
    val cycleFactors: List<String> = emptyList(),
    val phaseOverrides: CyclePhaseOverrides = CyclePhaseOverrides(),
    val updatedAt: Long = 0L,
)

@Serializable
data class CyclePeriod(
    val id: String = "",
    val coupleId: String = "",
    val startDate: String = "",
    val endDate: String = "",
    val cycleLengthDays: Int = 0,
    val periodLengthDays: Int = 0,
    val factors: List<String> = emptyList(),
    val note: String = "",
    val createdAt: Long = 0L,
)

@Serializable
data class CycleLog(
    val id: String = "",
    val coupleId: String = "",
    val logDate: String = "",
    val flowLevel: Int = 0,
    val painLevel: Int = 0,
    val symptoms: List<String> = emptyList(),
    val moodTags: List<String> = emptyList(),
    val factors: List<String> = emptyList(),
    val waterCups: Int = 0,
    val padChanges: Int = 0,
    val note: String = "",
    val createdAt: Long = 0L,
)

@Serializable
data class CycleResponse(
    val profile: CycleProfile? = null,
    val logs: List<CycleLog> = emptyList(),
    val periods: List<CyclePeriod> = emptyList(),
)

@Serializable
data class CycleProfileResponse(val profile: CycleProfile)

@Serializable
data class CycleLogResponse(
    val item: CycleLog,
    val profile: CycleProfile? = null,
    val periods: List<CyclePeriod> = emptyList(),
    val autoStartedPeriod: Boolean = false,
)

@Serializable
data class ScreenNote(
    val id: String,
    val coupleId: String = "",
    val authorId: String,
    val imageKey: String,
    val caption: String = "",
    val bgStyle: String = "lavender",
    val createdAt: Long = 0L,
)

@Serializable
data class ScreenNoteLatestResponse(val item: ScreenNote? = null)

@Serializable
data class ScreenNoteListResponse(val items: List<ScreenNote> = emptyList())

@Serializable
data class ScreenNoteItemResponse(val item: ScreenNote)

@Serializable
data class RealtimeEnvelope(
    val type: String,
    val senderId: String? = null,
    val timestamp: Long = 0L,
    val payload: JsonObject? = null,
)

// ---------- Daily Question (SumOne style) ----------
@Serializable
data class DailyQuestionToday(
    val date: String = "",
    val questionText: String = "",
    val myAnswer: String = "",
    val partnerAnswer: String = "",
    val partnerAnswered: Boolean = false,
    val bothAnswered: Boolean = false,
)

@Serializable
data class DailyQuestionHistoryItem(
    val id: String = "",
    val questionDate: String = "",
    val questionText: String = "",
    val myAnswer: String = "",
    val partnerAnswer: String = "",
)

@Serializable
data class DailyQuestionResponse(
    val today: DailyQuestionToday = DailyQuestionToday(),
    val streak: Int = 0,
    val history: List<DailyQuestionHistoryItem> = emptyList(),
)

// ---------- Locket Photos ----------
@Serializable
data class LocketPhoto(
    val id: String = "",
    val coupleId: String = "",
    val senderId: String = "",
    val imageKey: String = "",
    val caption: String = "",
    val reactions: Map<String, String> = emptyMap(),
    val createdAt: Long = 0L,
)

@Serializable
data class LocketListResponse(val items: List<LocketPhoto> = emptyList())

@Serializable
data class LocketItemResponse(val item: LocketPhoto)

// ---------- Shared Memories ----------
@Serializable
data class MemoryItem(
    val id: String = "",
    val coupleId: String = "",
    val authorId: String = "",
    val title: String = "",
    val memoryDate: String = "",
    val imageKey: String = "",
    val note: String = "",
    val createdAt: Long = 0L,
)

@Serializable
data class MemoryListResponse(val items: List<MemoryItem> = emptyList())

@Serializable
data class MemoryItemResponse(val item: MemoryItem)

// ---------- Shared Events & Countdown ----------
@Serializable
data class CoupleEvent(
    val id: String = "",
    val coupleId: String = "",
    val authorId: String = "",
    val title: String = "",
    val eventDate: String = "",
    val eventType: String = "date",
    val note: String = "",
    val createdAt: Long = 0L,
)

@Serializable
data class CoupleEventListResponse(val items: List<CoupleEvent> = emptyList())

@Serializable
data class CoupleEventItemResponse(val item: CoupleEvent)

// ---------- Couple Virtual Pet: My Talking Tom Edition ----------
@Serializable
data class CouplePet(
    val coupleId: String = "",
    val petName: String = "Tom",
    val petType: String = "talking_tom",
    val xp: Int = 0,
    val level: Int = 1,
    val age: Int = 0,
    val ageStage: String = "Sơ sinh",
    val ageDays: Int = 1,
    val xpInAge: Int = 0,
    val xpForNextAge: Int = 300,
    val happiness: Int = 80,
    val hunger: Int = 72,
    val hygiene: Int = 85,
    val energy: Int = 85,
    val coins: Int = 60,
    val furColor: String = "tom_grey",
    val eyeColor: String = "tom_green",
    val accessory: String = "none",
    val outfit: String = "none",
    val roomTheme: String = "cozy",
    val isSleeping: Boolean = false,
    val sleepStartedAt: Long = 0L,
    val birthAt: Long = 0L,
    val lastDecayAt: Long = 0L,
    val pantry: Map<String, Int> = mapOf("milk" to 2, "salmon" to 1, "strawberry" to 2),
    val claimedBirthdays: List<String> = emptyList(),
    val unlockedItems: List<String> = listOf("none", "ribbon", "lavender", "cozy", "tom_grey", "tom_green"),
    val lastFedBy: String = "",
    val lastFedAt: Long = 0L,
    val streakDays: Int = 1,
    val updatedAt: Long = 0L,
)

@Serializable
data class PetLog(
    val id: String = "",
    val userId: String = "",
    val userName: String = "Bạn",
    val action: String = "",
    val detail: String = "",
    val createdAt: Long = 0L,
)

@Serializable
data class CouplePetResponse(
    val pet: CouplePet,
    val logs: List<PetLog> = emptyList(),
)

// ---------- Love Coupons ----------
@Serializable
data class LoveCoupon(
    val id: String = "",
    val coupleId: String = "",
    val creatorId: String = "",
    val title: String = "",
    val description: String = "",
    val emoji: String = "🎟️",
    val isRedeemed: Boolean = false,
    val redeemedBy: String = "",
    val redeemedAt: Long = 0L,
    val createdAt: Long = 0L,
)

@Serializable
data class LoveCouponListResponse(val items: List<LoveCoupon> = emptyList())

@Serializable
data class LoveCouponItemResponse(val item: LoveCoupon)

// ---------- Wellness: Screen Time, Steps & Sleep ----------
@Serializable
data class AppUsageEntry(
    val appName: String = "",
    val packageName: String = "",
    val minutes: Int = 0,
)

@Serializable
data class WellnessStats(
    val userId: String = "",
    val statDate: String = "",
    val screenTimeMinutes: Int = 0,
    val topApps: List<AppUsageEntry> = emptyList(),
    val steps: Int = 0,
    val sleepMinutes: Int = 0,
    val healthSource: String = "",
    val updatedAt: Long = 0L,
)

@Serializable
data class WellnessResponse(
    val date: String = "",
    val mine: WellnessStats = WellnessStats(),
    val partner: WellnessStats = WellnessStats(),
)

@Serializable
data class WellnessSyncResponse(
    val ok: Boolean = true,
    val mine: WellnessStats = WellnessStats(),
)

@Serializable
data class CycleAiResponse(
    val reply: String = "",
    val summary: String = "",
    val phase: String = "",
    val source: String = "",
)

@Serializable
data class CloudAppearanceDto(
    val themeMode: String? = null,
    val themeId: String? = null,
    val glassEnabled: Boolean? = null,
    val glassBlurDp: Float? = null,
    val glassOpacity: Float? = null,
    val glassRefraction: Float? = null,
    val glassDispersion: Float? = null,
    val wallpaperDimAlpha: Float? = null,
    val autoLockWallpaper: Boolean? = null,
    val lockScreenNotifEnabled: Boolean? = null,
    val chatBorderEffect: String? = null,
    val widgetBgDim: Float? = null,
)

@Serializable
data class CloudUserSettingsResponse(
    val exists: Boolean = false,
    val appearance: CloudAppearanceDto = CloudAppearanceDto(),
    val wallpaperKey: String = "",
    val wallpaperUrl: String = "",
    val widgetBgKey: String = "",
    val widgetBgUrl: String = "",
    val updatedAt: Long = 0L,
)
