package com.vn.hieuly.feature.settings

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.BuildConfig
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.update.AppUpdateInfo
import com.vn.hieuly.core.update.AppUpdater
import com.vn.hieuly.ui.AppUpdateDialog
import com.vn.hieuly.core.data.AppearanceSettings
import com.vn.hieuly.core.data.ThemeMode
import com.vn.hieuly.core.data.WallpaperStore
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.theme.LocalGlassConfig
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.core.theme.ThemePalettes
import com.vn.hieuly.ui.AvatarBadge
import com.vn.hieuly.ui.AvatarCropDialog
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass
import com.vn.hieuly.ui.WallpaperCropDialog
import com.vn.hieuly.ui.bitmapToJpegBase64
import com.vn.hieuly.ui.decodeBitmapFromUri
import com.vn.hieuly.ui.glass.LiquidGlassSwitch
import com.vn.hieuly.ui.renderCroppedAvatarBitmap
import com.vn.hieuly.ui.renderCroppedWallpaperBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    appearance: AppearanceSettings,
    user: UserProfile,
    couple: CoupleInfo?,
    onBack: () -> Unit,
    onUpdated: (UserProfile, CoupleInfo?) -> Unit,
    onSignOut: () -> Unit,
    onOpenWidgetStudio: () -> Unit = {},
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()

    var fullName by remember(user) { mutableStateOf(user.fullName) }
    var nickname by remember(user) { mutableStateOf(user.nickname) }
    var gender by remember(user) { mutableStateOf(user.gender) }
    var avatarUrl by remember(user) { mutableStateOf(user.avatarUrl) }
    var croppedPreview by remember { mutableStateOf<ImageBitmap?>(null) }
    var avatarStatus by remember { mutableStateOf<String?>(null) }
    var uploadingAvatar by remember { mutableStateOf(false) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var pendingWallpaperBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isEditingProfile by remember { mutableStateOf(false) }
    var savingProfile by remember { mutableStateOf(false) }
    var profileBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }
    var nick1 by remember(couple) { mutableStateOf(couple?.nicknameForUser1.orEmpty()) }
    var nick2 by remember(couple) { mutableStateOf(couple?.nicknameForUser2.orEmpty()) }
    var loveDate by remember(couple) { mutableStateOf(couple?.loveStartDate.orEmpty()) }
    var serverUrl by remember(appearance.serverUrl) { mutableStateOf(appearance.serverUrl) }
    var msg by remember { mutableStateOf<String?>(null) }
    var checkingUpdate by remember { mutableStateOf(false) }
    var updateInfo by remember { mutableStateOf<AppUpdateInfo?>(null) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.Default) {
                    decodeBitmapFromUri(context, uri, 1600)
                }
                if (bmp != null) {
                    pendingCropBitmap = bmp
                } else {
                    msg = "Không đọc được ảnh đã chọn"
                }
            }
        }
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.Default) {
                    decodeBitmapFromUri(context, uri, 2200)
                }
                if (bmp != null) {
                    pendingWallpaperBitmap = bmp
                } else {
                    msg = "Không đọc được ảnh nền đã chọn"
                }
            }
        }
    }

    val glass = LocalGlassConfig.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)
    var showAppearanceGroup by remember { mutableStateOf(false) }

    BackHandler(enabled = showAppearanceGroup) {
        showAppearanceGroup = false
    }

    val pm = remember { context.getSystemService(Context.POWER_SERVICE) as? PowerManager }
    var ignoringBatteryOpt by remember {
        mutableStateOf(pm?.isIgnoringBatteryOptimizations(context.packageName) == true)
    }
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                ignoringBatteryOpt = pm?.isIgnoringBatteryOptimizations(context.packageName) == true
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    if (showAppearanceGroup) {
        val appearanceScroll = rememberScrollState()
        ObserveScrollForGlass(appearanceScroll)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(appearanceScroll)
                .padding(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HieulyTopBar(
                title = "Giao diện, Hình nền & Widget",
                onBack = { showAppearanceGroup = false }
            )

            // 1. Giao diện & Hiệu ứng Kính lỏng
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                cornerRadius = 24.dp,
                tintAlpha = 0.72f
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Giao diện & Hiệu ứng Kính lỏng", fontWeight = FontWeight.Bold, color = palette.textPrimary)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(ThemeMode.LIGHT to "Sáng", ThemeMode.DARK to "Tối", ThemeMode.SYSTEM to "Hệ thống").forEach { (m, label) ->
                            FilterChip(
                                selected = appearance.themeMode == m,
                                onClick = { scope.launch { container.settings.setThemeMode(m) } },
                                label = { Text(label) }
                            )
                        }
                    }

                    Text("Bảng màu", fontSize = 13.sp, color = palette.textSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ThemePalettes.allThemes.forEach { def ->
                            val active = appearance.themeId == def.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable { scope.launch { container.settings.setThemeId(def.id) } }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(Brush.linearGradient(listOf(def.light.bgTop, def.light.orbPrimary, def.light.accent)))
                                        .border(
                                            if (active) 3.dp else 1.dp,
                                            if (active) palette.textPrimary else Color(0xFFCBD5E1),
                                            CircleShape
                                        )
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(def.nameVi.split(" ").take(2).joinToString(" "), fontSize = 10.sp, color = palette.textSecondary)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Bật kính lỏng (AGSL Shader)", color = palette.textPrimary, fontSize = 14.sp)
                        LiquidGlassSwitch(
                            checked = appearance.glassEnabled,
                            onCheckedChange = { scope.launch { container.settings.setGlassEnabled(it) } },
                            palette = palette,
                            glassEnabled = appearance.glassEnabled,
                            backdrop = glass.cardBackdrop ?: glass.ambientBackdrop
                        )
                    }

                    SliderRow("Độ phủ màu kính (${(appearance.glassOpacity * 100).toInt()}% • 0% = trong suốt hoàn toàn)", appearance.glassOpacity, 0f..0.75f) {
                        scope.launch { container.settings.setGlassOpacity(it) }
                    }
                    SliderRow("Độ mờ kính (${appearance.glassBlurDp.toInt()} dp • 0 = trong vắt)", appearance.glassBlurDp, 0f..16f) {
                        scope.launch { container.settings.setGlassBlurDp(it) }
                    }
                    SliderRow("Khúc xạ quang học (${"%.2f".format(appearance.glassRefraction)})", appearance.glassRefraction, 0.4f..2.2f) {
                        scope.launch { container.settings.setGlassRefraction(it) }
                    }
                    SliderRow("Tán sắc cầu vồng (${"%.2f".format(appearance.glassDispersion)})", appearance.glassDispersion, 0f..2.6f) {
                        scope.launch { container.settings.setGlassDispersion(it) }
                    }
                }
            }

            // 2. Tinh chỉnh hình nền
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                cornerRadius = 24.dp,
                tintAlpha = 0.72f
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tinh chỉnh hình nền", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                            modifier = Modifier.weight(1f)
                        ) { Text("Chọn ảnh nền") }
                        OutlinedButton(
                            onClick = {
                                WallpaperStore.clearWallpaper(context, appearance.wallpaperPath)
                                scope.launch {
                                    container.settings.setWallpaperPath("")
                                    container.clearCloudWallpaper()
                                }
                                msg = "Đã đặt lại nền mây tím mặc định"
                            },
                            shape = RoundedCornerShape(20.dp)
                        ) { Text("Mặc định") }
                    }
                    SliderRow("Độ làm dịu nền (${(appearance.wallpaperDimAlpha * 100).toInt()}%)", appearance.wallpaperDimAlpha, 0f..0.70f) {
                        scope.launch { container.settings.setWallpaperDimAlpha(it) }
                    }
                }
            }

            // 3. Widget màn hình chính
            LiquidGlassCard(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                cornerRadius = 24.dp,
                tintAlpha = 0.72f
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text("Widget màn hình chính", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                        Text(
                            "Đổi & cắt hình nền widget, xem trước avata hai đứa và ghim ra màn hình chính.",
                            fontSize = 12.sp,
                            color = palette.textSecondary
                        )
                    }
                    OutlinedButton(
                        shape = RoundedCornerShape(18.dp),
                        onClick = onOpenWidgetStudio
                    ) {
                        Text("Tùy chỉnh", fontSize = 12.5.sp, maxLines = 1, softWrap = false)
                    }
                }
            }

            if (msg != null) {
                Text(msg!!, color = palette.accent, fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
            }
        }
    } else {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            HieulyTopBar(title = "Cài đặt", onBack = onBack)

        // Profile & Couple Info
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 24.dp,
            tintAlpha = 0.72f
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "Hồ sơ & Biệt danh cặp đôi",
                        fontWeight = FontWeight.Bold,
                        color = palette.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    if (!isEditingProfile) {
                        OutlinedButton(
                            shape = RoundedCornerShape(18.dp),
                            onClick = {
                                profileBanner = null
                                isEditingProfile = true
                            }
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Chỉnh sửa", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Prominent inline save status banner
                profileBanner?.let { (isOk, text) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isOk) Color(0xFF10B981).copy(alpha = 0.16f) else palette.danger.copy(alpha = 0.14f),
                                RoundedCornerShape(14.dp)
                            )
                            .border(
                                1.dp,
                                if (isOk) Color(0xFF10B981).copy(alpha = 0.48f) else palette.danger.copy(alpha = 0.45f),
                                RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isOk) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = if (isOk) Color(0xFF0E9F6E) else palette.danger,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = text,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isOk) Color(0xFF0E9F6E) else palette.danger
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    AvatarBadge(
                        name = nickname.ifBlank { fullName },
                        size = 76.dp,
                        bgColor = palette.accent,
                        avatarUrl = avatarUrl,
                        localBitmap = croppedPreview
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (isEditingProfile) {
                            OutlinedButton(
                                enabled = !uploadingAvatar && !savingProfile,
                                shape = RoundedCornerShape(20.dp),
                                onClick = {
                                    avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                }
                            ) {
                                Text(if (uploadingAvatar) "Đang tải ảnh..." else "Đổi ảnh đại diện")
                            }
                            if (avatarStatus != null) {
                                Text(avatarStatus!!, fontSize = 11.5.sp, color = palette.accent)
                            }
                        } else {
                            Text(
                                "Bấm \"Chỉnh sửa\" để đổi ảnh & thông tin",
                                fontSize = 12.sp,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                if (!isEditingProfile) {
                    // Read-only view — tapping cannot accidentally edit fields
                    val genderLabel = when (gender) {
                        "female" -> "Nữ"
                        "male" -> "Nam"
                        else -> "Chưa chọn"
                    }
                    ProfileInfoRow("Họ và tên", fullName.ifBlank { "Chưa nhập" })
                    ProfileInfoRow("Biệt danh cá nhân", nickname.ifBlank { "Chưa có" })
                    ProfileInfoRow("Giới tính", genderLabel)
                    if (couple != null) {
                        ProfileInfoRow("Biệt danh người 1", nick1.ifBlank { "Chưa đặt" })
                        ProfileInfoRow("Biệt danh người 2", nick2.ifBlank { "Chưa đặt" })
                        ProfileInfoRow("Ngày bắt đầu yêu", loveDate.ifBlank { "Chưa đặt" })
                        ProfileInfoRow(
                            "Mã liên kết riêng",
                            "${couple.inviteCode} (${if (couple.isLocked) "Đã khóa 2 người" else "Đang mở"})",
                            valueColor = palette.accent
                        )
                    }
                } else {
                    // Explicit edit mode
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Họ và tên") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = nickname, onValueChange = { nickname = it }, label = { Text("Biệt danh cá nhân") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Giới tính (chỉ bạn nữ nhập ngày đến tháng & triệu chứng)", fontSize = 12.sp, color = palette.textSecondary)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = gender == "female",
                                onClick = { gender = "female" },
                                label = { Text("Nữ") }
                            )
                            FilterChip(
                                selected = gender == "male",
                                onClick = { gender = "male" },
                                label = { Text("Nam") }
                            )
                        }
                    }
                    if (couple != null) {
                        OutlinedTextField(value = nick1, onValueChange = { nick1 = it }, label = { Text("Biệt danh người 1 (2 người cùng thấy)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = nick2, onValueChange = { nick2 = it }, label = { Text("Biệt danh người 2 (2 người cùng thấy)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = loveDate, onValueChange = { loveDate = it }, label = { Text("Ngày bắt đầu yêu (YYYY-MM-DD)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        Text("Mã liên kết riêng: ${couple.inviteCode} (${if (couple.isLocked) "Đã khóa 2 người" else "Đang mở"})", fontSize = 12.sp, color = palette.accent, fontWeight = FontWeight.SemiBold)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            modifier = Modifier.weight(1f),
                            enabled = !savingProfile && !uploadingAvatar,
                            onClick = {
                                fullName = user.fullName
                                nickname = user.nickname
                                gender = user.gender
                                avatarUrl = user.avatarUrl
                                croppedPreview = null
                                avatarStatus = null
                                nick1 = couple?.nicknameForUser1.orEmpty()
                                nick2 = couple?.nicknameForUser2.orEmpty()
                                loveDate = couple?.loveStartDate.orEmpty()
                                profileBanner = null
                                isEditingProfile = false
                            }
                        ) {
                            Text("Hủy", color = palette.textSecondary, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            modifier = Modifier.weight(2f).height(46.dp),
                            enabled = !savingProfile && !uploadingAvatar && fullName.isNotBlank(),
                            onClick = {
                                val trimmedDate = loveDate.trim()
                                if (couple != null && trimmedDate.isNotEmpty() && !Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(trimmedDate)) {
                                    profileBanner = false to "Ngày bắt đầu yêu phải đúng định dạng YYYY-MM-DD"
                                    return@Button
                                }
                                scope.launch {
                                    savingProfile = true
                                    profileBanner = null
                                    var err: String? = null
                                    var u = user
                                    container.api.updateMe(
                                        fullName = fullName.trim(),
                                        nickname = nickname.trim(),
                                        gender = gender,
                                        avatarUrl = avatarUrl.ifBlank { null }
                                    )
                                        .onSuccess {
                                            u = it
                                            avatarUrl = it.avatarUrl
                                            container.sessionStore.saveUser(it)
                                        }
                                        .onFailure { err = it.message ?: "Không lưu được hồ sơ cá nhân" }
                                    var c = couple
                                    if (err == null && couple != null) {
                                        container.api.updateCouple(
                                            loveStartDate = trimmedDate.ifBlank { null },
                                            nicknameForUser1 = nick1.trim(),
                                            nicknameForUser2 = nick2.trim()
                                        ).onSuccess { updatedC ->
                                            c = updatedC
                                            container.sessionStore.saveCouple(updatedC)
                                        }.onFailure { err = it.message ?: "Không lưu được thông tin cặp đôi" }
                                    }
                                    savingProfile = false
                                    if (err == null) {
                                        avatarStatus = null
                                        onUpdated(u, c)
                                        isEditingProfile = false
                                        profileBanner = true to "Lưu thông tin thành công!"
                                        Toast.makeText(context, "Lưu thông tin thành công!", Toast.LENGTH_SHORT).show()
                                    } else {
                                        profileBanner = false to "Lưu thất bại: $err"
                                    }
                                }
                            },
                            shape = RoundedCornerShape(23.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                        ) {
                            if (savingProfile) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                            } else {
                                Text("Lưu thông tin", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Grouped Entry: Giao diện kính lỏng, Hình nền & Widget màn hình chính
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 24.dp,
            tintAlpha = 0.72f,
            onClick = { showAppearanceGroup = true }
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(palette.accent.copy(alpha = 0.16f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Giao diện, Hình nền & Widget", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = palette.textPrimary)
                    Text(
                        "Hiệu ứng kính lỏng, tinh chỉnh hình nền, widget màn hình chính",
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )
                }
                Icon(
                    Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = null,
                    tint = palette.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }

        // Realtime 24/7 Background Notification Reliability Card
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 24.dp,
            tintAlpha = 0.72f
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(
                            (if (ignoringBatteryOpt) Color(0xFF10B981) else Color(0xFFF59E0B)).copy(alpha = 0.16f),
                            RoundedCornerShape(14.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = if (ignoringBatteryOpt) Color(0xFF10B981) else Color(0xFFF59E0B),
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Thông báo tức thì 24/7", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.textPrimary)
                    Text(
                        if (ignoringBatteryOpt) "Đã bật chạy nền không giới hạn pin — không trễ thông báo khi khóa máy."
                        else "Cho phép không tối ưu pin để nhận Note & thông báo ngay cả khi tắt app/khóa màn hình.",
                        fontSize = 11.5.sp,
                        color = palette.textSecondary
                    )
                }
                if (!ignoringBatteryOpt) {
                    OutlinedButton(
                        shape = RoundedCornerShape(16.dp),
                        onClick = {
                            runCatching {
                                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            }.onFailure {
                                runCatching {
                                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                                }
                            }
                            ignoringBatteryOpt = pm?.isIgnoringBatteryOptimizations(context.packageName) == true
                        }
                    ) {
                        Text("Bật ngay", fontSize = 12.sp, maxLines = 1, softWrap = false)
                    }
                }
            }
        }

        // Backend server URL
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 24.dp,
            tintAlpha = 0.72f
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Máy chủ", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("Cloudflare Worker URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            container.settings.setServerUrl(serverUrl)
                            msg = "Đã cập nhật địa chỉ máy chủ!"
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Lưu URL máy chủ") }
            }
        }

        // App Version & In-App Self-Update
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 24.dp,
            tintAlpha = 0.72f
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Phiên bản & Cập nhật", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                    Text(
                        "Đang dùng: v${BuildConfig.VERSION_NAME}",
                        fontSize = 12.sp,
                        color = palette.textSecondary
                    )
                }
                OutlinedButton(
                    enabled = !checkingUpdate,
                    shape = RoundedCornerShape(18.dp),
                    onClick = {
                        scope.launch {
                            checkingUpdate = true
                            msg = null
                            AppUpdater.checkForUpdate(
                                okHttp = container.api.okHttp,
                                baseUrl = container.cachedBaseUrl,
                                currentVersion = BuildConfig.VERSION_NAME
                            ).onSuccess { info ->
                                if (info != null) {
                                    updateInfo = info
                                } else {
                                    msg = "Bạn đang dùng phiên bản mới nhất (v${BuildConfig.VERSION_NAME})!"
                                }
                            }.onFailure {
                                msg = "Không kiểm tra được cập nhật lúc này."
                            }
                            checkingUpdate = false
                        }
                    }
                ) {
                    Text(if (checkingUpdate) "Đang kiểm tra..." else "Kiểm tra cập nhật", fontSize = 12.5.sp)
                }
            }
        }

        if (msg != null) {
            Text(msg!!, color = palette.accent, fontSize = 13.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }

        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
        ) {
            Text("Đăng xuất tài khoản", color = palette.danger)
        }
        }
    }

    updateInfo?.let { info ->
        AppUpdateDialog(
            update = info,
            onDismiss = { updateInfo = null }
        )
    }

    pendingWallpaperBitmap?.let { wpSrc ->
        WallpaperCropDialog(
            sourceBitmap = wpSrc,
            palette = palette,
            onDismiss = { pendingWallpaperBitmap = null },
            onConfirm = { croppedSource, zoom, panX, panY, boxW, boxH, targetAspect ->
                pendingWallpaperBitmap = null
                scope.launch {
                    msg = "Đang cắt & lưu hình nền..."
                    val path = withContext(Dispatchers.Default) {
                        val cropped = renderCroppedWallpaperBitmap(
                            source = croppedSource,
                            zoom = zoom,
                            panX = panX,
                            panY = panY,
                            boxW = boxW,
                            boxH = boxH,
                            targetAspect = targetAspect
                        )
                        val savedPath = WallpaperStore.saveWallpaperBitmap(context, cropped)
                        cropped.recycle()
                        savedPath
                    }
                    if (path != null) {
                        container.settings.setWallpaperPath(path)
                        msg = "Đã cập nhật hình nền!"
                        container.appScope.launch { container.uploadAndSyncWallpaper(path) }
                    } else {
                        msg = "Không lưu được hình nền đã cắt"
                    }
                }
            }
        )
    }

    pendingCropBitmap?.let { cropSrc ->
        AvatarCropDialog(
            sourceBitmap = cropSrc,
            palette = palette,
            onDismiss = {
                pendingCropBitmap = null
            },
            onConfirm = { croppedSource, zoom, panX, panY, cropBoxPx ->
                pendingCropBitmap = null
                scope.launch {
                    uploadingAvatar = true
                    avatarStatus = "Đang cắt & tải ảnh lên..."
                    val (previewBmp, b64) = withContext(Dispatchers.Default) {
                        val croppedBmp = renderCroppedAvatarBitmap(croppedSource, zoom, panX, panY, cropBoxPx, 480)
                        croppedBmp.asImageBitmap() to bitmapToJpegBase64(croppedBmp, 82)
                    }
                    // Immediately show the cropped avatar in the circle!
                    croppedPreview = previewBmp
                    container.api.uploadMediaBase64(b64, "image/jpeg", "avatar")
                        .onSuccess { res ->
                            avatarUrl = res.key
                            avatarStatus = "Ảnh đã sẵn sàng — bấm \"Lưu thông tin\" để áp dụng ✓"
                        }
                        .onFailure {
                            croppedPreview = null
                            avatarStatus = "Lỗi tải ảnh: ${it.message}"
                        }
                    uploadingAvatar = false
                }
            }
        )
    }
}

@Composable
private fun ProfileInfoRow(
    label: String,
    value: String,
    valueColor: Color = LocalHlyPalette.current.textPrimary,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, fontSize = 12.5.sp, color = LocalHlyPalette.current.textSecondary)
        Text(value, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = valueColor)
    }
}

@Composable
private fun SliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    var dragging by remember { mutableStateOf(false) }
    var localValue by remember { mutableFloatStateOf(value) }
    if (!dragging) {
        localValue = value
    }
    LaunchedEffect(localValue, dragging) {
        if (dragging) {
            delay(50L)
            onChange(localValue)
        }
    }
    Column {
        Text(label, fontSize = 12.sp, color = LocalHlyPalette.current.textSecondary)
        Slider(
            value = localValue,
            onValueChange = {
                dragging = true
                localValue = it
            },
            onValueChangeFinished = {
                dragging = false
                onChange(localValue)
            },
            valueRange = range
        )
    }
}
