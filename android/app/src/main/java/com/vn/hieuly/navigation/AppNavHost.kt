package com.vn.hieuly.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.data.AppearanceSettings
import com.vn.hieuly.core.data.CachedSession
import com.vn.hieuly.core.theme.LocalGlassConfig
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.feature.auth.AuthScreen
import com.vn.hieuly.feature.auth.CouplePairingScreen
import com.vn.hieuly.feature.chat.ChatScreen
import com.vn.hieuly.feature.cycle.CycleScreen
import com.vn.hieuly.feature.home.HomeScreen
import com.vn.hieuly.feature.mood.MoodJarScreen
import com.vn.hieuly.feature.screennote.ScreenNoteScreen
import com.vn.hieuly.feature.settings.SettingsScreen
import com.vn.hieuly.feature.wishlist.WishlistScreen
import com.vn.hieuly.ui.LiquidGlassBackdropCanvas
import com.vn.hieuly.ui.glass.LiquidBackdropState
import com.vn.hieuly.ui.glass.liquidGlassSurface
import com.vn.hieuly.ui.glass.recordLiquidBackdrop
import kotlinx.coroutines.launch

private data class NavTab(val route: String, val label: String, val icon: ImageVector)

private val bottomTabs = listOf(
    NavTab("home", "Trang chủ", Icons.Default.Home),
    NavTab("mood", "Tâm trạng", Icons.Default.Mood),
    NavTab("chat", "Chat", Icons.Default.ChatBubble),
    NavTab("wishlist", "Wishlist", Icons.Default.CardGiftcard),
    NavTab("cycle", "Chu kỳ", Icons.Default.CalendarMonth),
)

@Composable
fun AppNavHost(
    appearance: AppearanceSettings,
    wallpaperBitmap: ImageBitmap?,
    ambientBackdrop: LiquidBackdropState,
    contentBackdrop: LiquidBackdropState,
    scrollTrigger: () -> Float,
    initialRoute: String = "home",
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()

    val session by container.sessionStore.session.collectAsStateWithLifecycle(initialValue = CachedSession())
    var currentRoute by remember(initialRoute) { mutableStateOf(initialRoute) }

    val user = session.user
    val couple = session.couple

    LaunchedEffect(session.token) {
        if (session.token.isNotBlank()) {
            container.api.getMe().onSuccess { resp ->
                container.sessionStore.saveUser(resp.user)
                container.sessionStore.saveCouple(resp.couple)
            }
        }
    }

    val signOutAction: () -> Unit = {
        scope.launch {
            container.realtime.disconnect()
            container.sessionStore.clear()
            currentRoute = "home"
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        // Outer content layer recorded for the floating bottom nav bar ONLY (sibling outside this box).
        Box(
            modifier = Modifier
                .fillMaxSize()
                .recordLiquidBackdrop(contentBackdrop, invalidationTrigger = scrollTrigger)
        ) {
            // Background-ONLY layer recorded into ambientBackdrop so cards/buttons inside screens
            // can refract it as siblings WITHOUT creating a RenderNode cycle.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .recordLiquidBackdrop(ambientBackdrop, invalidationTrigger = scrollTrigger)
            ) {
                LiquidGlassBackdropCanvas(
                    palette = palette,
                    scrollOffsetProvider = scrollTrigger,
                    glassEnabled = appearance.glassEnabled,
                    wallpaperBitmap = wallpaperBitmap,
                    wallpaperDimAlpha = appearance.wallpaperDimAlpha,
                )
            }

            when {
                user == null || session.token.isBlank() -> {
                    AuthScreen(
                        onAuthenticated = { _, _ ->
                            currentRoute = "home"
                        }
                    )
                }
                couple == null -> {
                    CouplePairingScreen(
                        user = user,
                        existingCouple = null,
                        onPaired = { _, _ -> currentRoute = "home" },
                        onSignOut = signOutAction
                    )
                }
                else -> {
                    when (currentRoute) {
                        "home" -> HomeScreen(
                            user = user,
                            couple = couple,
                            onNavigate = { currentRoute = it }
                        )
                        "mood" -> MoodJarScreen(
                            user = user,
                            couple = couple,
                            onBack = { currentRoute = "home" }
                        )
                        "wishlist" -> WishlistScreen(
                            user = user,
                            couple = couple,
                            onBack = { currentRoute = "home" }
                        )
                        "chat" -> ChatScreen(
                            user = user,
                            couple = couple,
                            onBack = { currentRoute = "home" }
                        )
                        "cycle" -> CycleScreen(
                            user = user,
                            couple = couple,
                            onBack = { currentRoute = "home" }
                        )
                        "screen_note" -> ScreenNoteScreen(
                            user = user,
                            couple = couple,
                            onBack = { currentRoute = "home" }
                        )
                        "settings" -> SettingsScreen(
                            appearance = appearance,
                            user = user,
                            couple = couple,
                            onBack = { currentRoute = "home" },
                            onUpdated = { _, _ -> },
                            onSignOut = signOutAction
                        )
                        else -> HomeScreen(
                            user = user,
                            couple = couple,
                            onNavigate = { currentRoute = it }
                        )
                    }
                }
            }
        }

        // Floating Liquid Glass bottom navigation dock (sibling OUTSIDE contentBackdrop — zero cycle)
        if (user != null && session.token.isNotBlank() && couple != null) {
            FloatingLiquidNavBar(
                currentRoute = currentRoute,
                onSelect = { currentRoute = it },
                backdrop = contentBackdrop,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun FloatingLiquidNavBar(
    currentRoute: String,
    onSelect: (String) -> Unit,
    backdrop: LiquidBackdropState,
    modifier: Modifier = Modifier,
) {
    val palette = LocalHlyPalette.current
    val glass = LocalGlassConfig.current
    val tint = if (palette.isDark) palette.surface.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.72f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .liquidGlassSurface(
                    backdrop = backdrop,
                    enabled = glass.enabled,
                    cornerRadius = 33.dp,
                    tintColor = tint,
                    matteColor = tint,
                    matteBorderColor = palette.stroke,
                    blurRadius = glass.blurDp.dp,
                    refractionHeight = 16.dp,
                    refractionAmount = (18f * glass.refraction).dp,
                    chromaticAberration = glass.dispersion,
                    isDark = palette.isDark,
                    invalidationTrigger = glass.scrollTrigger
                )
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            bottomTabs.forEach { tab ->
                val selected = currentRoute == tab.route
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp)
                        .background(
                            if (selected) palette.accent.copy(alpha = if (palette.isDark) 0.24f else 0.14f) else Color.Transparent,
                            RoundedCornerShape(27.dp)
                        )
                        .clickable { onSelect(tab.route) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = if (selected) palette.accent else palette.textSecondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = tab.label,
                        fontSize = 10.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) palette.accent else palette.textSecondary
                    )
                }
            }
        }
    }
}
