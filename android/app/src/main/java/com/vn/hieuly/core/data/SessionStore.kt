package com.vn.hieuly.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.CyclePeriod
import com.vn.hieuly.core.model.CycleProfile
import com.vn.hieuly.core.model.UserProfile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.IOException

private val Context.sessionStore: DataStore<Preferences> by preferencesDataStore(name = "hieuly_session")

data class CachedSession(
    val token: String = "",
    val user: UserProfile? = null,
    val couple: CoupleInfo? = null,
    val cycleProfile: CycleProfile? = null,
    val cyclePeriods: List<CyclePeriod> = emptyList(),
    val latestNotePath: String = "",
    val latestNoteCaption: String = "",
    val latestNoteAuthor: String = "",
    val latestNoteTime: Long = 0L,
)

class SessionStore(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private object Keys {
        val TOKEN = stringPreferencesKey("jwt_token")
        val USER_JSON = stringPreferencesKey("user_json")
        val COUPLE_JSON = stringPreferencesKey("couple_json")
        val CYCLE_JSON = stringPreferencesKey("cycle_json")
        val CYCLE_PERIODS_JSON = stringPreferencesKey("cycle_periods_json")
        val LATEST_NOTE_PATH = stringPreferencesKey("latest_note_path")
        val LATEST_NOTE_CAPTION = stringPreferencesKey("latest_note_caption")
        val LATEST_NOTE_AUTHOR = stringPreferencesKey("latest_note_author")
        val LATEST_NOTE_TIME = stringPreferencesKey("latest_note_time")
    }

    val session: Flow<CachedSession> = context.sessionStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }
        .map { p ->
            val user = p[Keys.USER_JSON]?.let { runCatching { json.decodeFromString<UserProfile>(it) }.getOrNull() }
            val couple = p[Keys.COUPLE_JSON]?.let { runCatching { json.decodeFromString<CoupleInfo>(it) }.getOrNull() }
            val cycle = p[Keys.CYCLE_JSON]?.let { runCatching { json.decodeFromString<CycleProfile>(it) }.getOrNull() }
            val periods = p[Keys.CYCLE_PERIODS_JSON]?.let {
                runCatching { json.decodeFromString<List<CyclePeriod>>(it) }.getOrNull()
            }.orEmpty()
            CachedSession(
                token = p[Keys.TOKEN].orEmpty(),
                user = user,
                couple = couple,
                cycleProfile = cycle,
                cyclePeriods = periods,
                latestNotePath = p[Keys.LATEST_NOTE_PATH].orEmpty(),
                latestNoteCaption = p[Keys.LATEST_NOTE_CAPTION].orEmpty(),
                latestNoteAuthor = p[Keys.LATEST_NOTE_AUTHOR].orEmpty(),
                latestNoteTime = p[Keys.LATEST_NOTE_TIME]?.toLongOrNull() ?: 0L,
            )
        }

    suspend fun current(): CachedSession = session.first()

    suspend fun saveAuth(token: String, user: UserProfile, couple: CoupleInfo?) {
        context.sessionStore.edit { p ->
            p[Keys.TOKEN] = token
            p[Keys.USER_JSON] = json.encodeToString(user)
            if (couple != null) p[Keys.COUPLE_JSON] = json.encodeToString(couple)
            else p.remove(Keys.COUPLE_JSON)
        }
    }

    suspend fun saveUser(user: UserProfile) {
        context.sessionStore.edit { it[Keys.USER_JSON] = json.encodeToString(user) }
    }

    suspend fun saveCouple(couple: CoupleInfo?) {
        context.sessionStore.edit { p ->
            if (couple != null) p[Keys.COUPLE_JSON] = json.encodeToString(couple)
            else p.remove(Keys.COUPLE_JSON)
        }
    }

    suspend fun saveCycleProfile(profile: CycleProfile) {
        context.sessionStore.edit { it[Keys.CYCLE_JSON] = json.encodeToString(profile) }
    }

    suspend fun saveCycleData(profile: CycleProfile?, periods: List<CyclePeriod> = emptyList()) {
        context.sessionStore.edit { p ->
            if (profile != null) p[Keys.CYCLE_JSON] = json.encodeToString(profile)
            p[Keys.CYCLE_PERIODS_JSON] = json.encodeToString(periods)
        }
    }

    suspend fun saveLatestScreenNote(path: String, caption: String, authorName: String, timestamp: Long) {
        context.sessionStore.edit { p ->
            p[Keys.LATEST_NOTE_PATH] = path
            p[Keys.LATEST_NOTE_CAPTION] = caption
            p[Keys.LATEST_NOTE_AUTHOR] = authorName
            p[Keys.LATEST_NOTE_TIME] = timestamp.toString()
        }
    }

    suspend fun clear() {
        context.sessionStore.edit { it.clear() }
    }
}
