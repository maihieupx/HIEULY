package com.vn.hieuly.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.vn.hieuly.BuildConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "hieuly_settings")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

data class AppearanceSettings(
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val themeId: String = "lavender_cloud",
    val glassEnabled: Boolean = true,
    val glassBlurDp: Float = 3f,
    val glassOpacity: Float = 0.07f,
    val glassRefraction: Float = 1.30f,
    val glassDispersion: Float = 1.45f,
    val wallpaperPath: String = "",
    val wallpaperDimAlpha: Float = 0.20f,
    val autoLockWallpaper: Boolean = false,
    val lockScreenNotifEnabled: Boolean = true,
    val chatBorderEffect: String = "neon_glow",
    val serverUrl: String = BuildConfig.API_BASE_URL,
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME = stringPreferencesKey("theme_mode")
        val THEME_ID = stringPreferencesKey("theme_id")
        val GLASS_ENABLED = booleanPreferencesKey("glass_enabled")
        val GLASS_BLUR = floatPreferencesKey("glass_blur_dp")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val GLASS_REFRACTION = floatPreferencesKey("glass_refraction")
        val GLASS_DISPERSION = floatPreferencesKey("glass_dispersion")
        val WALLPAPER_PATH = stringPreferencesKey("wallpaper_path")
        val WALLPAPER_DIM = floatPreferencesKey("wallpaper_dim")
        val AUTO_LOCK_WALLPAPER = booleanPreferencesKey("auto_lock_wallpaper")
        val LOCK_NOTIF = booleanPreferencesKey("lock_screen_notif")
        val CHAT_BORDER_EFFECT = stringPreferencesKey("chat_border_effect")
        val SERVER_URL = stringPreferencesKey("server_url")
        val CLOUD_WALLPAPER_KEY = stringPreferencesKey("cloud_wallpaper_key")
        val CLOUD_WIDGET_BG_KEY = stringPreferencesKey("cloud_widget_bg_key")
    }

    private val data: Flow<Preferences> = context.settingsStore.data
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }

    val appearance: Flow<AppearanceSettings> = data.map { p ->
        AppearanceSettings(
            themeMode = p[Keys.THEME]?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.LIGHT,
            themeId = p[Keys.THEME_ID]?.takeIf { it.isNotBlank() } ?: "lavender_cloud",
            glassEnabled = p[Keys.GLASS_ENABLED] ?: true,
            glassBlurDp = (p[Keys.GLASS_BLUR] ?: 3f).coerceIn(0f, 16f),
            glassOpacity = (p[Keys.GLASS_OPACITY] ?: 0.07f).coerceIn(0f, 0.45f),
            glassRefraction = (p[Keys.GLASS_REFRACTION] ?: 1.30f).coerceIn(0.4f, 2.2f),
            glassDispersion = (p[Keys.GLASS_DISPERSION] ?: 1.45f).coerceIn(0f, 2.6f),
            wallpaperPath = p[Keys.WALLPAPER_PATH].orEmpty(),
            wallpaperDimAlpha = (p[Keys.WALLPAPER_DIM] ?: 0.20f).coerceIn(0f, 0.70f),
            autoLockWallpaper = p[Keys.AUTO_LOCK_WALLPAPER] ?: false,
            lockScreenNotifEnabled = p[Keys.LOCK_NOTIF] ?: true,
            chatBorderEffect = p[Keys.CHAT_BORDER_EFFECT]?.takeIf { it.isNotBlank() } ?: "neon_glow",
            serverUrl = p[Keys.SERVER_URL]?.takeIf { it.isNotBlank() } ?: BuildConfig.API_BASE_URL,
        )
    }.distinctUntilChanged()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsStore.edit { it[Keys.THEME] = mode.name }
    }

    suspend fun setThemeId(id: String) {
        context.settingsStore.edit { it[Keys.THEME_ID] = id }
    }

    suspend fun setGlassEnabled(enabled: Boolean) {
        context.settingsStore.edit { it[Keys.GLASS_ENABLED] = enabled }
    }

    suspend fun setGlassBlurDp(blur: Float) {
        context.settingsStore.edit { it[Keys.GLASS_BLUR] = blur.coerceIn(0f, 16f) }
    }

    suspend fun setGlassOpacity(opacity: Float) {
        context.settingsStore.edit { it[Keys.GLASS_OPACITY] = opacity.coerceIn(0f, 0.45f) }
    }

    suspend fun setGlassRefraction(refraction: Float) {
        context.settingsStore.edit { it[Keys.GLASS_REFRACTION] = refraction.coerceIn(0.4f, 2.2f) }
    }

    suspend fun setGlassDispersion(dispersion: Float) {
        context.settingsStore.edit { it[Keys.GLASS_DISPERSION] = dispersion.coerceIn(0f, 2.6f) }
    }

    suspend fun setWallpaperPath(path: String) {
        context.settingsStore.edit { it[Keys.WALLPAPER_PATH] = path }
    }

    suspend fun setWallpaperDimAlpha(alpha: Float) {
        context.settingsStore.edit { it[Keys.WALLPAPER_DIM] = alpha.coerceIn(0f, 0.70f) }
    }

    suspend fun setAutoLockWallpaper(enabled: Boolean) {
        context.settingsStore.edit { it[Keys.AUTO_LOCK_WALLPAPER] = enabled }
    }

    suspend fun setLockScreenNotifEnabled(enabled: Boolean) {
        context.settingsStore.edit { it[Keys.LOCK_NOTIF] = enabled }
    }

    suspend fun setChatBorderEffect(effect: String) {
        context.settingsStore.edit { it[Keys.CHAT_BORDER_EFFECT] = effect }
    }

    suspend fun setServerUrl(url: String) {
        val cleaned = url.trim().trimEnd('/')
        if (cleaned.isNotBlank()) {
            context.settingsStore.edit { it[Keys.SERVER_URL] = cleaned }
        }
    }

    suspend fun setCloudWallpaperKey(key: String) {
        context.settingsStore.edit { it[Keys.CLOUD_WALLPAPER_KEY] = key }
    }

    suspend fun setCloudWidgetBgKey(key: String) {
        context.settingsStore.edit { it[Keys.CLOUD_WIDGET_BG_KEY] = key }
    }

    suspend fun applyCloudAppearance(
        dto: com.vn.hieuly.core.model.CloudAppearanceDto,
        wallpaperPath: String? = null,
        wallpaperKey: String? = null,
        widgetBgKey: String? = null,
    ) {
        context.settingsStore.edit { p ->
            dto.themeMode?.let { mode ->
                runCatching { ThemeMode.valueOf(mode) }.getOrNull()?.let { p[Keys.THEME] = it.name }
            }
            dto.themeId?.takeIf { it.isNotBlank() }?.let { p[Keys.THEME_ID] = it }
            dto.glassEnabled?.let { p[Keys.GLASS_ENABLED] = it }
            dto.glassBlurDp?.let { p[Keys.GLASS_BLUR] = it.coerceIn(0f, 16f) }
            dto.glassOpacity?.let { p[Keys.GLASS_OPACITY] = it.coerceIn(0f, 0.45f) }
            dto.glassRefraction?.let { p[Keys.GLASS_REFRACTION] = it.coerceIn(0.4f, 2.2f) }
            dto.glassDispersion?.let { p[Keys.GLASS_DISPERSION] = it.coerceIn(0f, 2.6f) }
            dto.wallpaperDimAlpha?.let { p[Keys.WALLPAPER_DIM] = it.coerceIn(0f, 0.70f) }
            dto.autoLockWallpaper?.let { p[Keys.AUTO_LOCK_WALLPAPER] = it }
            dto.lockScreenNotifEnabled?.let { p[Keys.LOCK_NOTIF] = it }
            dto.chatBorderEffect?.takeIf { it.isNotBlank() }?.let { p[Keys.CHAT_BORDER_EFFECT] = it }
            wallpaperPath?.let { p[Keys.WALLPAPER_PATH] = it }
            wallpaperKey?.let { p[Keys.CLOUD_WALLPAPER_KEY] = it }
            widgetBgKey?.let { p[Keys.CLOUD_WIDGET_BG_KEY] = it }
        }
    }

    fun getCloudWallpaperKeySync(): String =
        context.getSharedPreferences("hieuly_cloud_keys", Context.MODE_PRIVATE)
            .getString("wallpaper_key", "").orEmpty()

    fun setCloudWallpaperKeySync(key: String) {
        context.getSharedPreferences("hieuly_cloud_keys", Context.MODE_PRIVATE)
            .edit().putString("wallpaper_key", key).apply()
    }

    fun getCloudWidgetBgKeySync(): String =
        context.getSharedPreferences("hieuly_cloud_keys", Context.MODE_PRIVATE)
            .getString("widget_bg_key", "").orEmpty()

    fun setCloudWidgetBgKeySync(key: String) {
        context.getSharedPreferences("hieuly_cloud_keys", Context.MODE_PRIVATE)
            .edit().putString("widget_bg_key", key).apply()
    }
}
