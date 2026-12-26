package com.vn.hieuly.core.notifications

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

@Serializable
data class PendingNotice(
    val id: String,
    val title: String,
    val body: String,
    val route: String,
    val createdAt: Long = System.currentTimeMillis(),
    val isTask: Boolean = false,
)

object UnreadActivityStore {
    private const val PREFS = "hieuly_unread_notices"
    private const val KEY_LIST = "items_json"
    private const val MAX_ITEMS = 30

    private val json = Json { ignoreUnknownKeys = true }
    private val _items = MutableStateFlow<List<PendingNotice>>(emptyList())
    val items: StateFlow<List<PendingNotice>> = _items.asStateFlow()

    @Volatile
    private var loaded = false

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun ensureLoaded(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            val raw = prefs(context).getString(KEY_LIST, null).orEmpty()
            _items.value = if (raw.isBlank()) {
                emptyList()
            } else {
                runCatching { json.decodeFromString<List<PendingNotice>>(raw) }
                    .getOrDefault(emptyList())
                    .sortedByDescending { it.createdAt }
            }
            loaded = true
        }
    }

    private fun persist(context: Context, list: List<PendingNotice>) {
        val trimmed = list.sortedByDescending { it.createdAt }.take(MAX_ITEMS)
        _items.value = trimmed
        prefs(context).edit().putString(KEY_LIST, json.encodeToString(trimmed)).apply()
    }

    fun add(
        context: Context,
        title: String,
        body: String,
        route: String,
        stableId: String? = null,
        isTask: Boolean = false,
    ) {
        ensureLoaded(context)
        val id = stableId?.takeIf { it.isNotBlank() } ?: "n_${UUID.randomUUID()}"
        val current = _items.value.toMutableList()
        current.removeAll { it.id == id }
        current.add(
            0,
            PendingNotice(
                id = id,
                title = title,
                body = body,
                route = route.ifBlank { "home" },
                createdAt = System.currentTimeMillis(),
                isTask = isTask,
            )
        )
        persist(context, current)
    }

    fun dismiss(context: Context, id: String) {
        ensureLoaded(context)
        val next = _items.value.filterNot { it.id == id }
        if (next.size != _items.value.size) {
            persist(context, next)
        }
    }

    fun dismissByPrefix(context: Context, prefix: String) {
        ensureLoaded(context)
        val next = _items.value.filterNot { it.id.startsWith(prefix) }
        if (next.size != _items.value.size) {
            persist(context, next)
        }
    }

    fun dismissByRoute(context: Context, route: String) {
        ensureLoaded(context)
        val next = _items.value.filterNot { !it.isTask && it.route == route }
        if (next.size != _items.value.size) {
            persist(context, next)
        }
    }

    fun clearAllNonTasks(context: Context) {
        ensureLoaded(context)
        val next = _items.value.filter { it.isTask }
        persist(context, next)
    }

    fun clearAll(context: Context) {
        ensureLoaded(context)
        if (_items.value.isNotEmpty()) {
            persist(context, emptyList())
        }
    }
}
