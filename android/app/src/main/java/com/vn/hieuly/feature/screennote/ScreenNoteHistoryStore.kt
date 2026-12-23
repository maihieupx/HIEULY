package com.vn.hieuly.feature.screennote

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class CachedPartnerNote(
    val id: String,
    val authorName: String,
    val caption: String,
    val filePath: String,
    val createdAt: Long,
)

object ScreenNoteHistoryStore {
    private const val PREFS = "hieuly_screen_notes_history"
    private const val KEY_LIST = "partner_notes_json"
    private const val KEY_INDEX = "current_widget_index"
    private const val MAX_ITEMS = 15

    private val json = Json { ignoreUnknownKeys = true }

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun notesDir(context: Context): File =
        File(context.filesDir, "screen_notes").apply { mkdirs() }

    fun getPartnerNotes(context: Context): List<CachedPartnerNote> {
        val raw = prefs(context).getString(KEY_LIST, null).orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<CachedPartnerNote>>(raw) }
            .getOrDefault(emptyList())
            .filter { File(it.filePath).exists() }
            .sortedByDescending { it.createdAt }
    }

    fun getWidgetIndex(context: Context, size: Int): Int {
        if (size <= 0) return 0
        return prefs(context).getInt(KEY_INDEX, 0).coerceIn(0, size - 1)
    }

    fun setWidgetIndex(context: Context, index: Int) {
        prefs(context).edit().putInt(KEY_INDEX, index.coerceAtLeast(0)).apply()
    }

    fun stepWidgetIndex(context: Context, delta: Int): Int {
        val list = getPartnerNotes(context)
        if (list.isEmpty()) return 0
        val cur = getWidgetIndex(context, list.size)
        val next = (cur + delta).coerceIn(0, list.size - 1)
        setWidgetIndex(context, next)
        return next
    }

    fun upsertPartnerNote(context: Context, note: CachedPartnerNote, resetToNewest: Boolean = true) {
        val existing = getPartnerNotes(context).toMutableList()
        existing.removeAll { it.id == note.id }
        existing.add(0, note)
        val sorted = existing.sortedByDescending { it.createdAt }
        val kept = sorted.take(MAX_ITEMS)
        val dropped = sorted.drop(MAX_ITEMS)
        dropped.forEach { runCatching { File(it.filePath).delete() } }

        val editor = prefs(context).edit()
            .putString(KEY_LIST, json.encodeToString(kept))
        if (resetToNewest) {
            editor.putInt(KEY_INDEX, 0)
        }
        editor.apply()
    }
}
