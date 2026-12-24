package com.vn.hieuly.feature.extras

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.automirrored.rounded.AddToHomeScreen
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.feature.screennote.ScreenNoteWidgetReceiver
import com.vn.hieuly.ui.AvatarBadge
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass
import com.vn.hieuly.ui.WallpaperCropDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Composable
fun WidgetStudioScreen(
    user: UserProfile,
    couple: CoupleInfo,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)

    var bgBitmap by remember { mutableStateOf(WidgetStore.loadBgBitmap(context)) }
    var bgDim by remember { mutableFloatStateOf(WidgetStore.getBgDim(context)) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var status by remember { mutableStateOf<String?>(null) }

    val myName = couple.myCoupleNickname(user.id)
    val partnerUser = couple.partnerUser(user.id)
    val partnerName = couple.partnerCoupleNickname(user.id)
    val days = remember(couple.loveStartDate) {
        runCatching {
            val s = LocalDate.parse(couple.loveStartDate.take(10))
            (ChronoUnit.DAYS.between(s, LocalDate.now()) + 1L).coerceAtLeast(1L)
        }.getOrDefault(1L)
    }

    // Cache both partners' avatars for offline widget rendering!
    LaunchedEffect(user.avatarUrl, partnerUser?.avatarUrl) {
        if (user.avatarUrl.isNotBlank()) {
            WidgetStore.cacheAvatarFromUrl(container.api.mediaUrl(user.avatarUrl), WidgetStore.avatarMeFile(context))
        }
        if (!partnerUser?.avatarUrl.isNullOrBlank()) {
            WidgetStore.cacheAvatarFromUrl(container.api.mediaUrl(partnerUser!!.avatarUrl), WidgetStore.avatarPartnerFile(context))
        }
        WidgetStore.refreshAllWidgets(context)
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val bmp = withContext(Dispatchers.IO) {
                    runCatching {
                        context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                    }.getOrNull()
                }
                if (bmp != null) pendingCropBitmap = bmp else status = "Không thể mở ảnh đã chọn."
            }
        }
    }

    fun pinWidget(receiverClass: Class<*>, label: String) {
        val mgr = AppWidgetManager.getInstance(context)
        if (mgr.isRequestPinAppWidgetSupported) {
            val ok = mgr.requestPinAppWidget(ComponentName(context, receiverClass), null, null)
            status = if (ok) "Đã gửi yêu cầu ghim $label ra màn hình chính!" else "Nhấn giữ màn hình chính → Tiện ích → HIEULY để thêm $label."
        } else {
            status = "Nhấn giữ màn hình chính → Tiện ích → HIEULY để thêm $label."
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HieulyTopBar(title = "Widget màn hình chính", onBack = onBack)

        // Live Love Days Widget Preview
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 26.dp
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Xem trước Widget Ngày bên nhau", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.textPrimary)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(155.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF4C1D95), Color(0xFF9D174D)))),
                    contentAlignment = Alignment.Center
                ) {
                    bgBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Nền widget",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = bgDim)))
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(modifier = Modifier.size(50.dp).border(2.dp, Color.White, CircleShape).clip(CircleShape)) {
                                AvatarBadge(name = myName, size = 50.dp, avatarUrl = user.avatarUrl)
                            }
                            Text("❤️", fontSize = 20.sp)
                            Box(modifier = Modifier.size(50.dp).border(2.dp, Color.White, CircleShape).clip(CircleShape)) {
                                AvatarBadge(name = partnerName, size = 50.dp, avatarUrl = partnerUser?.avatarUrl ?: "")
                            }
                        }
                        Text("$days ngày", fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        Text("$myName  •  $partnerName", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFF3E8FF))
                    }
                }

                // Crop & Customize Background Controls
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                    ) {
                        Icon(Icons.Rounded.Crop, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Chọn & cắt nền", maxLines = 1, softWrap = false, fontSize = 12.5.sp)
                    }
                    if (bgBitmap != null) {
                        OutlinedButton(
                            shape = RoundedCornerShape(14.dp),
                            onClick = {
                                WidgetStore.clearBg(context)
                                bgBitmap = null
                                scope.launch {
                                    WidgetStore.refreshAllWidgets(context)
                                    container.clearCloudWidgetBg()
                                }
                                status = "Đã xóa ảnh nền widget."
                            }
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                if (bgBitmap != null) {
                    Column {
                        Text("Độ tối lớp phủ nền: ${(bgDim * 100).toInt()}%", fontSize = 11.5.sp, color = palette.textSecondary)
                        Slider(
                            value = bgDim,
                            onValueChange = { bgDim = it },
                            valueRange = 0f..0.65f,
                            onValueChangeFinished = {
                                WidgetStore.setBgDim(context, bgDim)
                                scope.launch {
                                    WidgetStore.refreshAllWidgets(context)
                                    container.pushSettingsToCloudNow()
                                }
                            }
                        )
                    }
                }

                if (status != null) {
                    Text(status!!, fontSize = 12.sp, color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        // 4 Home-Screen Widgets Pin List
        WidgetPinCard(
            emoji = "💞",
            title = "Ngày bên nhau (Avata & Nền tùy chỉnh)",
            desc = "Số ngày yêu, ảnh đại diện hai đứa và hình nền đã cắt.",
            onPin = { pinWidget(LoveDaysWidgetReceiver::class.java, "Ngày bên nhau") }
        )
        WidgetPinCard(
            emoji = "🎨",
            title = "Lời nhắc vẽ màn hình",
            desc = "Hiển thị nét vẽ và lời nhắn mới nhất từ người yêu.",
            onPin = { pinWidget(ScreenNoteWidgetReceiver::class.java, "Lời nhắc vẽ") }
        )
        WidgetPinCard(
            emoji = "🌸",
            title = "Chu kỳ yêu thương",
            desc = "Theo dõi nhanh giai đoạn và đếm ngược ngày dự kiến.",
            onPin = { pinWidget(CycleSummaryWidgetReceiver::class.java, "Chu kỳ yêu thương") }
        )
        WidgetPinCard(
            emoji = "🐱",
            title = "Mèo Tom",
            desc = "Xem tuổi và chuỗi ngày chăm sóc Mèo Tom.",
            onPin = { pinWidget(PetStatusWidgetReceiver::class.java, "Mèo Tom") }
        )
        WidgetPinCard(
            emoji = "🫙",
            title = "Hũ tâm trạng chung",
            desc = "Xem nhanh tâm trạng Sáng / Trưa / Tối của hai đứa.",
            onPin = { pinWidget(MoodJarWidgetReceiver::class.java, "Hũ tâm trạng") }
        )
    }

    pendingCropBitmap?.let { src ->
        WallpaperCropDialog(
            sourceBitmap = src,
            palette = palette,
            overrideAspect = 2.0f,
            titleText = "Cắt & căn chỉnh nền Widget",
            onDismiss = { pendingCropBitmap = null },
            onConfirm = { workingBmp, zoom, panX, panY, boxW, boxH, aspect ->
                pendingCropBitmap = null
                scope.launch {
                    val cropped = withContext(Dispatchers.IO) {
                        val outW = 1000
                        val outH = (outW / aspect).toInt().coerceAtLeast(300)
                        val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
                        val canvas = AndroidCanvas(result)
                        val srcW = workingBmp.width.toFloat()
                        val srcH = workingBmp.height.toFloat()
                        val baseScale = maxOf(boxW / srcW, boxH / srcH)
                        val scale = baseScale * zoom
                        val ratio = outW / boxW.coerceAtLeast(1f)
                        val matrix = Matrix().apply {
                            postTranslate(-srcW / 2f, -srcH / 2f)
                            postScale(scale * ratio, scale * ratio)
                            postTranslate(outW / 2f + panX * ratio, outH / 2f + panY * ratio)
                        }
                        canvas.drawBitmap(workingBmp, matrix, Paint(Paint.FILTER_BITMAP_FLAG))
                        WidgetStore.saveBgBitmap(context, result)
                        result
                    }
                    bgBitmap = cropped
                    WidgetStore.refreshAllWidgets(context)
                    status = "Đã cập nhật ảnh nền Widget thành công!"
                    container.appScope.launch { container.uploadAndSyncWidgetBg() }
                }
            }
        )
    }
}

@Composable
private fun WidgetPinCard(
    emoji: String,
    title: String,
    desc: String,
    onPin: () -> Unit,
) {
    val palette = LocalHlyPalette.current
    LiquidGlassCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        cornerRadius = 22.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(emoji, fontSize = 26.sp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = palette.textPrimary)
                Text(desc, fontSize = 11.5.sp, color = palette.textSecondary)
            }
            OutlinedButton(
                shape = RoundedCornerShape(14.dp),
                onClick = onPin
            ) {
                Icon(Icons.AutoMirrored.Rounded.AddToHomeScreen, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Ghim", fontSize = 11.5.sp, maxLines = 1, softWrap = false)
            }
        }
    }
}
