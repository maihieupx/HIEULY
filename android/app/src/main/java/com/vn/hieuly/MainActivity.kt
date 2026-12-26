package com.vn.hieuly

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vn.hieuly.core.data.AppearanceSettings
import com.vn.hieuly.core.data.ThemeMode
import com.vn.hieuly.core.data.WallpaperStore
import com.vn.hieuly.core.theme.GlassConfig
import com.vn.hieuly.core.theme.HieulyTheme
import com.vn.hieuly.core.theme.ThemePalettes
import com.vn.hieuly.navigation.AppNavHost
import com.vn.hieuly.ui.glass.rememberLiquidBackdropState
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val notificationPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    private val pendingRoute = mutableStateOf<String?>(null)

    private val powerSaveReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == PowerManager.ACTION_POWER_SAVE_MODE_CHANGED) {
                applyPreferredRefreshRate()
            }
        }
    }

    private fun applyPreferredRefreshRate() {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        val powerSave = pm?.isPowerSaveMode == true
        val currentDisplay: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        }
        val activeMode = currentDisplay?.mode ?: return
        val sameResModes = currentDisplay.supportedModes.filter {
            it.physicalWidth == activeMode.physicalWidth &&
                it.physicalHeight == activeMode.physicalHeight
        }
        val chosenMode = if (powerSave) {
            sameResModes
                .filter { it.refreshRate <= 61.5f }
                .maxByOrNull { it.refreshRate }
                ?: sameResModes.minByOrNull { kotlin.math.abs(it.refreshRate - 60f) }
        } else {
            sameResModes
                .filter { it.refreshRate >= 119f }
                .minByOrNull { it.refreshRate }
                ?: sameResModes.maxByOrNull { it.refreshRate }
        }
        val lp = window.attributes
        val targetRate = if (powerSave) 60f else (chosenMode?.refreshRate ?: 120f)
        val targetModeId = chosenMode?.modeId ?: 0
        if (lp.preferredDisplayModeId != targetModeId || lp.preferredRefreshRate != targetRate) {
            lp.preferredDisplayModeId = targetModeId
            lp.preferredRefreshRate = targetRate
            window.attributes = lp
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra("open_route")?.takeIf { it.isNotBlank() }?.let {
            pendingRoute.value = it
        }
    }

    override fun onResume() {
        super.onResume()
        applyPreferredRefreshRate()
        if (appContainer.cachedToken.isNotBlank()) {
            appContainer.realtime.connect()
            appContainer.appScope.launch {
                appContainer.syncPartnerScreenNotesForWidget()
            }
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(powerSaveReceiver) }
        super.onDestroy()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        applyPreferredRefreshRate()
        ContextCompat.registerReceiver(
            this,
            powerSaveReceiver,
            IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        val initialRoute = intent?.getStringExtra("open_route")?.takeIf { it.isNotBlank() } ?: "home"
        val container = appContainer

        setContent {
            val appearance by container.settings.appearance.collectAsStateWithLifecycle(
                initialValue = AppearanceSettings()
            )
            val systemDark = isSystemInDarkTheme()
            val dark = when (appearance.themeMode) {
                ThemeMode.SYSTEM -> systemDark
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            val palette = ThemePalettes.resolve(appearance.themeId, dark)

            DisposableEffect(dark) {
                val style = if (dark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose { }
            }

            var cachedWallpaper by remember { mutableStateOf<ImageBitmap?>(null) }
            val wallpaperBitmap by produceState<ImageBitmap?>(
                initialValue = cachedWallpaper,
                key1 = appearance.wallpaperPath,
            ) {
                val loaded = WallpaperStore.loadWallpaperBitmap(appearance.wallpaperPath, this@MainActivity)?.asImageBitmap()
                if (appearance.wallpaperPath.isBlank()) {
                    cachedWallpaper = null
                    value = null
                } else if (loaded != null) {
                    cachedWallpaper = loaded
                    value = loaded
                }
            }

            val ambientBackdrop = rememberLiquidBackdropState()
            val cardGlassBackdrop = rememberLiquidBackdropState()
            val contentBackdrop = rememberLiquidBackdropState()
            val scrollTick = remember { mutableFloatStateOf(0f) }

            val wallpaperStamp = System.identityHashCode(wallpaperBitmap)
            val staticBase = remember(
                appearance.wallpaperPath,
                wallpaperStamp,
                appearance.wallpaperDimAlpha,
                appearance.glassOpacity,
                appearance.glassBlurDp,
                appearance.themeId,
                dark
            ) {
                (appearance.wallpaperPath.hashCode() and 0xFFFF) * 0.01f +
                    (wallpaperStamp and 0xFFFF) * 0.0001f +
                    appearance.wallpaperDimAlpha * 10f +
                    appearance.glassOpacity * 50f +
                    appearance.glassBlurDp * 3f +
                    (appearance.themeId.hashCode() and 0xFF) * 0.001f +
                    (if (dark) 0.5f else 0.25f)
            }
            val staticBackdropTrigger: () -> Float = remember(staticBase) {
                { staticBase }
            }
            val appearanceTrigger: () -> Float = remember(staticBase) {
                { scrollTick.floatValue + staticBase }
            }

            val glassConfig = remember(
                appearance.glassEnabled,
                appearance.glassBlurDp,
                appearance.glassOpacity,
                appearance.glassRefraction,
                appearance.glassDispersion,
                ambientBackdrop,
                cardGlassBackdrop,
                contentBackdrop,
                staticBackdropTrigger,
                appearanceTrigger,
            ) {
                GlassConfig(
                    enabled = appearance.glassEnabled,
                    blurDp = appearance.glassBlurDp,
                    opacity = appearance.glassOpacity,
                    refraction = appearance.glassRefraction,
                    dispersion = appearance.glassDispersion,
                    ambientBackdrop = ambientBackdrop,
                    cardBackdrop = cardGlassBackdrop,
                    backdrop = contentBackdrop,
                    scrollTrigger = appearanceTrigger,
                    staticTrigger = staticBackdropTrigger,
                    notifyScrollDelta = { delta ->
                        if (kotlin.math.abs(delta - scrollTick.floatValue) >= 10f) {
                            scrollTick.floatValue = delta
                        }
                    },
                )
            }

            HieulyTheme(palette = palette, glassConfig = glassConfig) {
                Surface(Modifier.fillMaxSize(), color = ComposeColor.Transparent) {
                    AppNavHost(
                        appearance = appearance,
                        wallpaperBitmap = wallpaperBitmap,
                        ambientBackdrop = ambientBackdrop,
                        cardGlassBackdrop = cardGlassBackdrop,
                        contentBackdrop = contentBackdrop,
                        staticBackdropTrigger = staticBackdropTrigger,
                        scrollTrigger = appearanceTrigger,
                        initialRoute = initialRoute,
                        pendingRoute = pendingRoute.value,
                        onRouteConsumed = { pendingRoute.value = null },
                    )
                }
            }
        }
    }
}
