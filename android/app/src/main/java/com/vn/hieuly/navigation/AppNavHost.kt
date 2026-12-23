package com.vn.hieuly.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mood
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vn.hieuly.BuildConfig
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.data.AppearanceSettings
import com.vn.hieuly.core.data.CachedSession
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.core.update.AppUpdateInfo
import com.vn.hieuly.core.update.AppUpdater
import com.vn.hieuly.ui.AppUpdateDialog
import com.vn.hieuly.feature.auth.AuthScreen
import com.vn.hieuly.feature.auth.CouplePairingScreen
import com.vn.hieuly.feature.chat.ChatScreen
import com.vn.hieuly.feature.cycle.CycleScreen
import com.vn.hieuly.feature.extras.CoupleHubScreen
import com.vn.hieuly.feature.extras.CouplePetScreen
import com.vn.hieuly.feature.extras.DailyQuestionScreen
import com.vn.hieuly.feature.extras.EventsCountdownScreen
import com.vn.hieuly.feature.extras.LocketScreen
import com.vn.hieuly.feature.extras.LoveCouponsScreen
import com.vn.hieuly.feature.extras.MemoryAlbumScreen
import com.vn.hieuly.feature.extras.SpinWheelScreen
import com.vn.hieuly.feature.extras.WellnessScreen
import com.vn.hieuly.feature.extras.WidgetStudioScreen
import com.vn.hieuly.feature.home.HomeScreen
import com.vn.hieuly.feature.mood.MoodJarScreen
import com.vn.hieuly.feature.screennote.ScreenNoteScreen
import com.vn.hieuly.feature.settings.SettingsScreen
import com.vn.hieuly.feature.wishlist.WishlistScreen
import com.vn.hieuly.ui.LiquidGlassBackdropCanvas
import com.vn.hieuly.ui.glass.DockTabItem
import com.vn.hieuly.ui.glass.LiquidBackdropState
import com.vn.hieuly.ui.glass.LiquidGlassBottomDock
import com.vn.hieuly.ui.glass.recordLiquidBackdrop
import kotlinx.coroutines.launch

private data class NavTab(val route: String, val label: String, val icon: ImageVector)

private val bottomTabs = listOf(
    NavTab("home", "Trang chủ", Icons.Rounded.Home),
    NavTab("mood", "Tâm trạng", Icons.Rounded.Mood),
    NavTab("extras", "Tiện ích", Icons.Rounded.AutoAwesome),
    NavTab("pet", "Thú cưng", Icons.Rounded.Pets),
    NavTab("cycle", "Chu kỳ", Icons.Rounded.CalendarMonth),
)

@Composable
fun AppNavHost(
    appearance: AppearanceSettings,
    wallpaperBitmap: ImageBitmap?,
    ambientBackdrop: LiquidBackdropState,
    cardGlassBackdrop: LiquidBackdropState,
    contentBackdrop: LiquidBackdropState,
    staticBackdropTrigger: () -> Float,
    scrollTrigger: () -> Float,
    initialRoute: String = "home",
    pendingRoute: String? = null,
    onRouteConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()

    val session by container.sessionStore.session.collectAsStateWithLifecycle(initialValue = CachedSession())
    var currentRoute by remember(initialRoute) { mutableStateOf(initialRoute) }
    var availableUpdate by remember { mutableStateOf<AppUpdateInfo?>(null) }

    // Keep home-screen widgets synced with latest couple avatars & love days on launch / profile change!
    LaunchedEffect(session.user?.avatarUrl, session.couple?.user1?.avatarUrl, session.couple?.user2?.avatarUrl, session.couple?.loveStartDate) {
        val u = session.user
        val c = session.couple
        if (u != null && c != null) {
            val myUrl = if (u.avatarUrl.isNotBlank()) container.api.mediaUrl(u.avatarUrl) else ""
            val partnerUrl = c.partnerUser(u.id)?.avatarUrl?.let { if (it.isNotBlank()) container.api.mediaUrl(it) else "" } ?: ""
            com.vn.hieuly.feature.extras.WidgetStore.syncAvatarsIfChanged(context, myUrl, partnerUrl)
        }
    }

    LaunchedEffect(pendingRoute) {
        if (!pendingRoute.isNullOrBlank()) {
            currentRoute = pendingRoute
            onRouteConsumed()
        }
    }

    LaunchedEffect(currentRoute) {
        if (currentRoute != "home") {
            com.vn.hieuly.core.notifications.UnreadActivityStore.dismissByRoute(context, currentRoute)
        }
    }

    LaunchedEffect(Unit) {
        AppUpdater.checkForUpdate(
            okHttp = container.api.okHttp,
            baseUrl = container.cachedBaseUrl,
            currentVersion = BuildConfig.VERSION_NAME
        ).onSuccess { info ->
            if (info != null) availableUpdate = info
        }
    }

    val user = session.user
    val couple = session.couple

    LaunchedEffect(session.token) {
        if (session.token.isNotBlank()) {
            container.restoreSettingsFromCloud(session.token)
            container.api.getMe().onSuccess { resp ->
                container.sessionStore.saveUser(resp.user)
                container.sessionStore.saveCouple(resp.couple)
            }
            container.syncPartnerScreenNotesForWidget()
            container.syncTodayMoodsForWidget()
        }
    }

    val signOutAction: () -> Unit = {
        scope.launch {
            container.realtime.disconnect()
            container.sessionStore.clear()
            currentRoute = "home"
        }
    }

    val dockTabs = remember { bottomTabs.map { DockTabItem(it.icon, it.label) } }
    val selectedTabIndex = bottomTabs.indexOfFirst { it.route == currentRoute }.coerceAtLeast(0)

    Box(modifier = Modifier.fillMaxSize()) {
        // Layer 1: Toàn bộ nền cực quang/hình nền + màn hình nội dung được ghi lại để thanh dock kính lỏng khúc xạ trực tiếp
        Box(
            modifier = Modifier
                .fillMaxSize()
                .recordLiquidBackdrop(
                    state = contentBackdrop,
                    invalidationTrigger = scrollTrigger,
                )
        ) {
            // Layer nền riêng (pre-blurred copy 120Hz cho card/button kính lỏng — không bao giờ gây vòng lặp RenderNode)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .recordLiquidBackdrop(
                        state = ambientBackdrop,
                        invalidationTrigger = staticBackdropTrigger,
                        blurredCopy = cardGlassBackdrop,
                        blurRadius = (appearance.glassBlurDp * 0.50f).coerceAtLeast(0f).dp,
                    )
            ) {
                LiquidGlassBackdropCanvas(
                    palette = palette,
                    scrollOffsetProvider = staticBackdropTrigger,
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
                        "extras" -> CoupleHubScreen(
                            onBack = { currentRoute = "home" },
                            onNavigate = { currentRoute = it }
                        )
                        "daily_question" -> DailyQuestionScreen(
                            user = user,
                            couple = couple,
                            onBack = { currentRoute = "extras" }
                        )
                        "locket" -> LocketScreen(
                            user = user,
                            couple = couple,
                            onBack = { currentRoute = "extras" }
                        )
                        "memories" -> MemoryAlbumScreen(
                            onBack = { currentRoute = "extras" }
                        )
                        "events" -> EventsCountdownScreen(
                            onBack = { currentRoute = "extras" }
                        )
                        "wheel" -> SpinWheelScreen(
                            onBack = { currentRoute = "extras" }
                        )
                        "pet" -> CouplePetScreen(
                            onBack = { currentRoute = "home" }
                        )
                        "coupons" -> LoveCouponsScreen(
                            user = user,
                            couple = couple,
                            onBack = { currentRoute = "extras" }
                        )
                        "wellness" -> WellnessScreen(
                            user = user,
                            couple = couple,
                            onBack = { currentRoute = "extras" }
                        )
                        "widgets" -> WidgetStudioScreen(
                            user = user,
                            couple = couple,
                            onBack = { currentRoute = "extras" }
                        )
                        "settings" -> SettingsScreen(
                            appearance = appearance,
                            user = user,
                            couple = couple,
                            onBack = { currentRoute = "home" },
                            onUpdated = { _, _ -> },
                            onSignOut = signOutAction,
                            onOpenWidgetStudio = { currentRoute = "widgets" }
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

        // Layer 2: Draggable Jelly Liquid Glass Bottom Dock (chuẩn KKOPhim 100%)
        if (user != null && session.token.isNotBlank() && couple != null) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                LiquidGlassBottomDock(
                    tabs = dockTabs,
                    selectedIndex = selectedTabIndex,
                    onSelectTab = { index ->
                        bottomTabs.getOrNull(index)?.let { currentRoute = it.route }
                    },
                    backdrop = contentBackdrop,
                    palette = palette,
                    glassEnabled = appearance.glassEnabled,
                    refractionScale = appearance.glassRefraction,
                    dispersionScale = appearance.glassDispersion,
                    blurDp = appearance.glassBlurDp,
                    scrollTrigger = scrollTrigger,
                )
            }
        }

        availableUpdate?.let { info ->
            AppUpdateDialog(
                update = info,
                onDismiss = { availableUpdate = null }
            )
        }
    }
}
