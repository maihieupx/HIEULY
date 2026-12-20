package com.vn.hieuly.feature.chat

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.util.Base64
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.data.AppearanceSettings
import com.vn.hieuly.core.model.ChatMessage
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.theme.LocalGlassConfig
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.AvatarBadge
import com.vn.hieuly.ui.glass.liquidGlassSurface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val chatThemes = linkedMapOf(
    "lotus_pink" to (Color(0xFFF43F8E) to Color(0xFFFFF0F7)),
    "lavender_cloud" to (Color(0xFF7B6CCB) to Color(0xFFF3EEFF)),
    "rose_quartz" to (Color(0xFFEC4899) to Color(0xFFFFF1F6)),
    "basic_red" to (Color(0xFFEF4444) to Color(0xFFFEF2F2)),
    "sunset_peach" to (Color(0xFFEA580C) to Color(0xFFFFF7ED)),
    "basic_yellow" to (Color(0xFFCA8A04) to Color(0xFFFEFCE8)),
    "aurora_mint" to (Color(0xFF0E9F6E) to Color(0xFFECFDF5)),
    "basic_teal" to (Color(0xFF0D9488) to Color(0xFFF0FDFA)),
    "ocean_breeze" to (Color(0xFF2563EB) to Color(0xFFEFF6FF)),
    "basic_purple" to (Color(0xFF9333EA) to Color(0xFFFAF5FF)),
    "basic_brown" to (Color(0xFF92400E) to Color(0xFFFEF3C7)),
    "basic_black" to (Color(0xFF334155) to Color(0xFFF3F4F6)),
)

private val borderEffects = listOf(
    "neon_glow" to "Viền Neon Antigravity",
    "aurora_sweep" to "Viền Cầu Vồng Chuyển Động",
    "pulse_pink" to "Viền Hồng Cánh Sen Nhịp Thở",
    "cyber_dash" to "Viền Công Nghệ Nét Đứt",
    "none" to "Kính Lỏng Tối Giản",
)

/** Animated Antigravity-style glowing border drawn around chat bubbles & composer. */
private fun Modifier.antigravityChatBorder(
    effect: String,
    cornerRadius: Dp,
    accentColor: Color,
    phaseProvider: () -> Float,
    strokeWidth: Dp = 1.7.dp,
): Modifier {
    if (effect == "none") return this
    return this.drawWithContent {
        drawContent()
        val w = size.width
        val h = size.height
        if (w <= 1f || h <= 1f) return@drawWithContent
        val r = cornerRadius.toPx().coerceAtMost(minOf(w, h) * 0.5f)
        val sw = strokeWidth.toPx()
        val angleRad = phaseProvider() * 2f * PI.toFloat()
        val sx = w * 0.5f + cos(angleRad) * w * 0.6f
        val sy = h * 0.5f + sin(angleRad) * h * 0.6f
        val ex = w * 0.5f - cos(angleRad) * w * 0.6f
        val ey = h * 0.5f - sin(angleRad) * h * 0.6f

        when (effect) {
            "neon_glow" -> {
                val brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFF472B6),
                        Color(0xFFA78BFA),
                        Color(0xFF38BDF8),
                        Color(0xFFF43F8E),
                    ),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey)
                )
                // Soft outer neon halo
                drawRoundRect(
                    brush = brush,
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = sw * 2.6f),
                    alpha = 0.28f
                )
                // Crisp inner glowing line
                drawRoundRect(
                    brush = brush,
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = sw)
                )
            }
            "aurora_sweep" -> {
                val brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFF5CA8),
                        Color(0xFFFBBF24),
                        Color(0xFF34D399),
                        Color(0xFF60A5FA),
                        Color(0xFFC084FC),
                        Color(0xFFFF5CA8),
                    ),
                    start = Offset(sx, sy),
                    end = Offset(ex, ey)
                )
                drawRoundRect(
                    brush = brush,
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = sw * 1.15f)
                )
            }
            "pulse_pink" -> {
                val pulse = 0.50f + 0.50f * sin(angleRad)
                drawRoundRect(
                    color = Color(0xFFF43F8E).copy(alpha = 0.16f + 0.22f * pulse),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = sw * (2.0f + 1.4f * pulse))
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFFF43F8E), Color(0xFFF9A8D4), accentColor),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    ),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = sw)
                )
            }
            "cyber_dash" -> {
                val dashLen = 14.dp.toPx()
                val gapLen = 8.dp.toPx()
                val pathEffect = PathEffect.dashPathEffect(
                    floatArrayOf(dashLen, gapLen),
                    phaseProvider() * (dashLen + gapLen) * 2f
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color(0xFF38BDF8), Color(0xFFC084FC), Color(0xFFF43F8E)),
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    ),
                    cornerRadius = CornerRadius(r, r),
                    style = Stroke(width = sw * 1.05f, pathEffect = pathEffect, cap = StrokeCap.Round)
                )
            }
        }
    }
}

@Composable
fun ChatScreen(
    user: UserProfile,
    couple: CoupleInfo,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val glass = LocalGlassConfig.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val json = remember { Json { ignoreUnknownKeys = true } }

    val appearance by container.settings.appearance.collectAsStateWithLifecycle(
        initialValue = AppearanceSettings()
    )
    val borderEffect = appearance.chatBorderEffect

    // Single shared infinite animation phase read only in draw phase (ZERO recompositions per frame!)
    val infiniteTransition = rememberInfiniteTransition(label = "chatBorder")
    val borderPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "borderPhase"
    )
    val borderPhaseProvider: () -> Float = remember(borderPhaseState) { { borderPhaseState.value } }

    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    val localStickers = remember { mutableStateMapOf<String, ImageBitmap>() }
    var draft by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var vanishMode by remember { mutableStateOf(couple.vanishMode) }
    var currentTheme by remember { mutableStateOf(couple.chatTheme) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showBorderDialog by remember { mutableStateOf(false) }
    var showDrawDialog by remember { mutableStateOf(false) }
    var partnerTyping by remember { mutableStateOf(false) }
    var sendingSticker by remember { mutableStateOf(false) }
    var chatStatusMsg by remember { mutableStateOf<String?>(null) }

    val isDarkUi = palette.isDark || vanishMode
    val primaryText = if (isDarkUi) Color(0xFFF8FAFC) else Color(0xFF1F1635)
    val secondaryText = if (isDarkUi) Color(0xFFCBD5E1) else Color(0xFF564F6B)
    val partnerNick = couple.partnerCoupleNickname(user.id)
    val accentColor = if (vanishMode) {
        Color(0xFFA78BFA)
    } else {
        (chatThemes[currentTheme] ?: (Color(0xFF7B6CCB) to Color(0xFFF3EEFF))).first
    }

    fun loadMessages() {
        scope.launch {
            container.api.getChatMessages().onSuccess { list ->
                messages = list
                container.api.markChatSeen()
            }
        }
    }

    LaunchedEffect(Unit) { loadMessages() }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            when (env.type) {
                "chat_message" -> {
                    val m = env.payload?.let { runCatching { json.decodeFromJsonElement<ChatMessage>(it) }.getOrNull() }
                    if (m != null && messages.none { it.id == m.id }) {
                        messages = messages + m
                        if (m.senderId != user.id) container.api.markChatSeen()
                    }
                }
                "chat_reaction", "chat_edit", "chat_unsend", "chat_pin", "vanish_cleared", "chat_seen" -> loadMessages()
                "vanish_mode" -> {
                    val en = env.payload?.get("enabled")?.toString()?.toBooleanStrictOrNull()
                    if (en != null) vanishMode = en
                }
                "chat_typing" -> {
                    if (env.senderId != user.id) {
                        partnerTyping = true
                        scope.launch {
                            delay(2500)
                            partnerTyping = false
                        }
                    }
                }
            }
        }
    }

    val pinnedMsg = remember(messages) { messages.lastOrNull { it.isPinned && !it.isUnsent } }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .then(if (vanishMode) Modifier.background(Color(0xCC0E0B1A)) else Modifier)
            .navigationBarsPadding()
            .imePadding()
            .padding(bottom = 102.dp)
    ) {
        // Floating Liquid Glass Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .liquidGlassSurface(
                    backdrop = glass.cardBackdrop ?: glass.ambientBackdrop,
                    enabled = glass.enabled,
                    cornerRadius = 26.dp,
                    tintColor = if (vanishMode) Color(0x661A1430) else if (isDarkUi) Color(0xFF0E1420).copy(alpha = glass.opacity) else Color.White.copy(alpha = (glass.opacity * 1.15f).coerceAtMost(0.45f)),
                    matteColor = palette.surface,
                    matteBorderColor = palette.stroke,
                    blurRadius = 0.dp,
                    refractionHeight = (16f * glass.refraction).dp,
                    refractionAmount = (22f * glass.refraction).dp,
                    chromaticAberration = 1.45f * glass.dispersion,
                    vibrancyBoost = 1.48f,
                    isDark = isDarkUi,
                    highlightAlpha = 0.88f,
                    invalidationTrigger = glass.staticTrigger
                )
                .antigravityChatBorder(borderEffect, 26.dp, accentColor, borderPhaseProvider, 1.3.dp)
                .padding(horizontal = 6.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Quay lại", tint = primaryText)
            }
            AvatarBadge(
                name = partnerNick,
                size = 36.dp,
                bgColor = accentColor,
                avatarUrl = couple.partnerUser(user.id)?.avatarUrl.orEmpty()
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(partnerNick, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = primaryText, maxLines = 1)
                Text(
                    text = when {
                        partnerTyping -> "Đang soạn tin nhắn..."
                        vanishMode -> "Chế độ tự hủy đang bật"
                        else -> "Đang hoạt động"
                    },
                    fontSize = 11.sp,
                    color = if (vanishMode) Color(0xFFC4B5FD) else secondaryText
                )
            }
            IconButton(onClick = { showBorderDialog = true }) {
                Icon(Icons.Default.AutoAwesome, contentDescription = "Hiệu ứng viền chat", tint = accentColor)
            }
            IconButton(onClick = { showThemeDialog = true }) {
                Icon(Icons.Default.ColorLens, contentDescription = "Màu chủ đề chat", tint = accentColor)
            }
            IconButton(onClick = {
                val next = !vanishMode
                vanishMode = next
                scope.launch {
                    container.api.updateCouple(vanishMode = next)
                    if (!next) {
                        container.api.clearVanishMessages()
                        loadMessages()
                    }
                }
            }) {
                Icon(
                    Icons.Default.VisibilityOff,
                    contentDescription = "Chế độ tự hủy",
                    tint = if (vanishMode) Color(0xFFF472B6) else secondaryText
                )
            }
        }

        // Pinned message banner
        if (pinnedMsg != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 2.dp)
                    .liquidGlassSurface(
                        backdrop = glass.cardBackdrop ?: glass.ambientBackdrop,
                        enabled = glass.enabled,
                        cornerRadius = 16.dp,
                        tintColor = accentColor.copy(alpha = 0.16f),
                        matteColor = palette.surface,
                        matteBorderColor = palette.stroke,
                        blurRadius = 0.dp,
                        refractionHeight = (12f * glass.refraction).dp,
                        refractionAmount = (16f * glass.refraction).dp,
                        chromaticAberration = 1.40f * glass.dispersion,
                        isDark = isDarkUi,
                        highlightAlpha = 0.80f,
                        invalidationTrigger = glass.scrollTrigger
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.PushPin, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                Text(
                    text = if (pinnedMsg.msgType == "drawing") "Sticker vẽ đã ghim" else pinnedMsg.content,
                    fontSize = 12.sp,
                    color = primaryText,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Status / Error strip (e.g. while uploading sticker or if network fails)
        if (sendingSticker || chatStatusMsg != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (sendingSticker) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(14.dp), color = accentColor)
                }
                Text(
                    text = if (sendingSticker) "Đang gửi sticker nét vẽ..." else chatStatusMsg.orEmpty(),
                    fontSize = 12.sp,
                    color = if (chatStatusMsg?.startsWith("Lỗi") == true) palette.danger else accentColor,
                    modifier = Modifier.weight(1f)
                )
                if (!sendingSticker && chatStatusMsg != null) {
                    IconButton(onClick = { chatStatusMsg = null }, modifier = Modifier.size(22.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Đóng", tint = secondaryText, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == user.id
                val replied = msg.replyToId?.let { rid -> messages.firstOrNull { it.id == rid } }
                val timeStr = remember(msg.createdAt) {
                    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.createdAt))
                }
                val isSticker = msg.msgType == "drawing" && !msg.isUnsent && (msg.mediaKey.isNotBlank() || localStickers.containsKey(msg.id))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                ) {
                    if (replied != null) {
                        Text(
                            text = "Trả lời: ${if (replied.msgType == "drawing") "Sticker vẽ" else replied.content.take(36)}",
                            fontSize = 11.sp,
                            color = secondaryText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }

                    if (isSticker) {
                        // Floating transparent die-cut sticker (explicit 180.dp size fixes collapse bug!)
                        val localBmp = localStickers[msg.id]
                        Box(
                            modifier = Modifier
                                .size(180.dp)
                                .pointerInput(msg.id) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            scope.launch {
                                                container.api.reactMessage(msg.id, "❤️")
                                                loadMessages()
                                            }
                                        },
                                        onLongPress = { selectedMsg = msg }
                                    )
                                },
                            contentAlignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart
                        ) {
                            if (localBmp != null) {
                                Image(
                                    bitmap = localBmp,
                                    contentDescription = "Sticker vẽ",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                AsyncImage(
                                    model = container.api.mediaUrl(msg.mediaKey),
                                    contentDescription = "Sticker vẽ",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    } else {
                        val bubbleCorner = 20.dp
                        Box(
                            modifier = Modifier
                                .widthIn(max = 275.dp)
                                .then(
                                    if (!isMine && !msg.isUnsent && glass.enabled) {
                                        Modifier.liquidGlassSurface(
                                            backdrop = glass.cardBackdrop ?: glass.ambientBackdrop,
                                            enabled = true,
                                            cornerRadius = bubbleCorner,
                                            tintColor = if (vanishMode) Color(0x66282144) else if (isDarkUi) Color(0xFF141C2B).copy(alpha = (glass.opacity + 0.14f).coerceAtMost(0.55f)) else Color.White.copy(alpha = (glass.opacity + 0.18f).coerceAtMost(0.58f)),
                                            matteColor = palette.surface,
                                            matteBorderColor = palette.stroke,
                                            blurRadius = 0.dp,
                                            refractionHeight = (12f * glass.refraction).dp,
                                            refractionAmount = (16f * glass.refraction).dp,
                                            depthEffect = 0.30f,
                                            chromaticAberration = 1.45f * glass.dispersion,
                                            vibrancyBoost = 1.48f,
                                            isDark = isDarkUi,
                                            highlightAlpha = 0.80f,
                                            invalidationTrigger = glass.staticTrigger
                                        )
                                    } else {
                                        Modifier
                                            .clip(
                                                RoundedCornerShape(
                                                    topStart = bubbleCorner,
                                                    topEnd = bubbleCorner,
                                                    bottomStart = if (isMine) bubbleCorner else 6.dp,
                                                    bottomEnd = if (isMine) 6.dp else bubbleCorner
                                                )
                                            )
                                            .background(
                                                when {
                                                    msg.isUnsent -> Color.Gray.copy(alpha = 0.22f)
                                                    isMine -> accentColor.copy(alpha = 0.88f)
                                                    isDarkUi -> Color(0xFF1E2438).copy(alpha = 0.72f)
                                                    else -> Color.White.copy(alpha = 0.52f)
                                                }
                                            )
                                    }
                                )
                                .then(
                                    if (!msg.isUnsent) {
                                        Modifier.antigravityChatBorder(borderEffect, bubbleCorner, accentColor, borderPhaseProvider, 1.5.dp)
                                    } else Modifier
                                )
                                .pointerInput(msg.id) {
                                    detectTapGestures(
                                        onDoubleTap = {
                                            if (!msg.isUnsent) {
                                                scope.launch {
                                                    container.api.reactMessage(msg.id, "❤️")
                                                    loadMessages()
                                                }
                                            }
                                        },
                                        onLongPress = {
                                            if (!msg.isUnsent) selectedMsg = msg
                                        }
                                    )
                                }
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            if (msg.isUnsent) {
                                Text(
                                    "Tin nhắn đã thu hồi",
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 13.sp,
                                    color = secondaryText
                                )
                            } else {
                                Text(
                                    text = msg.content,
                                    fontSize = 14.sp,
                                    color = if (isMine) Color.White else primaryText
                                )
                            }
                        }
                    }

                    // Reactions & timestamp row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        if (msg.reactions.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDarkUi) Color(0xFF282144) else Color.White,
                                shadowElevation = 1.dp
                            ) {
                                Text(
                                    text = msg.reactions.values.joinToString(" "),
                                    fontSize = 12.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        if (msg.isEdited) {
                            Text("Đã sửa", fontSize = 10.sp, color = secondaryText)
                        }
                        Text(
                            text = if (isMine && msg.seenAt != null) "$timeStr • Đã xem" else timeStr,
                            fontSize = 10.sp,
                            color = secondaryText
                        )
                    }
                }
            }
        }

        // Reply / Edit preview strip
        if (replyTo != null || editingMsg != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(if (isDarkUi) Color(0xCC1B1630) else Color.White.copy(alpha = 0.78f))
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingMsg != null) "Đang sửa: ${editingMsg!!.content}" else "Đang trả lời: ${replyTo!!.content.ifBlank { "Sticker vẽ" }}",
                    fontSize = 12.sp,
                    color = primaryText,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { replyTo = null; editingMsg = null; draft = "" }) {
                    Icon(Icons.Default.Close, contentDescription = "Hủy", tint = secondaryText, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Liquid Glass Input Composer with Antigravity animated border
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .liquidGlassSurface(
                    backdrop = glass.cardBackdrop ?: glass.ambientBackdrop,
                    enabled = glass.enabled,
                    cornerRadius = 30.dp,
                    tintColor = if (vanishMode) Color(0x661A1430) else if (isDarkUi) Color(0xFF0E1420).copy(alpha = glass.opacity) else Color.White.copy(alpha = (glass.opacity * 1.15f).coerceAtMost(0.45f)),
                    matteColor = palette.surface,
                    matteBorderColor = palette.stroke,
                    blurRadius = 0.dp,
                    refractionHeight = (16f * glass.refraction).dp,
                    refractionAmount = (22f * glass.refraction).dp,
                    chromaticAberration = 1.45f * glass.dispersion,
                    vibrancyBoost = 1.48f,
                    isDark = isDarkUi,
                    highlightAlpha = 0.88f,
                    invalidationTrigger = glass.staticTrigger
                )
                .antigravityChatBorder(borderEffect, 30.dp, accentColor, borderPhaseProvider, 1.8.dp)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(accentColor, CircleShape)
                    .clickable { showDrawDialog = true },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Brush, contentDescription = "Vẽ sticker", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            OutlinedTextField(
                value = draft,
                onValueChange = {
                    draft = it
                    container.realtime.sendTyping(it.isNotEmpty())
                },
                placeholder = {
                    Text(
                        if (vanishMode) "Nhắn tin tự hủy..." else "Nhắn tin...",
                        color = secondaryText
                    )
                },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = if (isDarkUi) Color(0x661A1630) else Color.White.copy(alpha = 0.72f),
                    unfocusedContainerColor = if (isDarkUi) Color(0x441A1630) else Color.White.copy(alpha = 0.56f),
                    focusedTextColor = primaryText,
                    unfocusedTextColor = primaryText,
                    cursorColor = accentColor,
                    focusedBorderColor = accentColor.copy(alpha = 0.75f),
                    unfocusedBorderColor = Color.Transparent
                ),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(if (draft.isNotBlank()) accentColor else accentColor.copy(alpha = 0.4f), CircleShape)
                    .clickable(enabled = draft.isNotBlank()) {
                        val text = draft.trim()
                        draft = ""
                        scope.launch {
                            if (editingMsg != null) {
                                container.api.editMessage(editingMsg!!.id, text)
                                editingMsg = null
                                loadMessages()
                            } else {
                                container.api.sendChatMessage(
                                    msgType = "text",
                                    content = text,
                                    replyToId = replyTo?.id,
                                    isVanish = vanishMode
                                ).onSuccess { m ->
                                    messages = messages + m
                                    replyTo = null
                                }.onFailure { err ->
                                    chatStatusMsg = "Lỗi gửi tin: ${err.message}"
                                }
                            }
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Gửi", tint = Color.White, modifier = Modifier.size(20.dp))
            }
        }
    }

    // Long-press message menu
    selectedMsg?.let { msg ->
        val isMine = msg.senderId == user.id
        AlertDialog(
            onDismissRequest = { selectedMsg = null },
            title = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    listOf("❤️", "😂", "😮", "😢", "😡", "👍").forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 24.sp,
                            modifier = Modifier.clickable {
                                selectedMsg = null
                                scope.launch {
                                    container.api.reactMessage(msg.id, emoji)
                                    loadMessages()
                                }
                            }
                        )
                    }
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MenuAction("Trả lời", Icons.AutoMirrored.Filled.Reply) { replyTo = msg; selectedMsg = null }
                    MenuAction(if (msg.isPinned) "Bỏ ghim" else "Ghim tin nhắn", Icons.Default.PushPin) {
                        selectedMsg = null
                        scope.launch { container.api.pinMessage(msg.id); loadMessages() }
                    }
                    if (isMine && msg.msgType == "text") {
                        MenuAction("Chỉnh sửa", Icons.Default.Edit) {
                            editingMsg = msg; draft = msg.content; selectedMsg = null
                        }
                    }
                    if (isMine) {
                        MenuAction("Thu hồi tin nhắn", Icons.Default.Delete) {
                            selectedMsg = null
                            scope.launch { container.api.unsendMessage(msg.id); loadMessages() }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedMsg = null }) { Text("Đóng") } }
        )
    }

    // Antigravity border effect picker dialog
    if (showBorderDialog) {
        AlertDialog(
            onDismissRequest = { showBorderDialog = false },
            title = { Text("Hiệu ứng khung viền Chat", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    borderEffects.forEach { (key, label) ->
                        val active = borderEffect == key
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isDarkUi) Color(0xFF1F1936) else Color(0xFFF5F0FF))
                                .antigravityChatBorder(key, 14.dp, accentColor, borderPhaseProvider, if (active) 2.2.dp else 1.2.dp)
                                .clickable {
                                    scope.launch { container.settings.setChatBorderEffect(key) }
                                    showBorderDialog = false
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(label, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, color = primaryText, fontSize = 13.5.sp)
                            if (active) {
                                Text("✓", color = accentColor, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBorderDialog = false }) { Text("Xong") } }
        )
    }

    // Theme picker dialog (with Hồng Cánh Sen & basic colors)
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Chọn chủ đề Box Chat", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 380.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    chatThemes.forEach { (key, colors) ->
                        val label = when (key) {
                            "lotus_pink" -> "Hồng Cánh Sen"
                            "lavender_cloud" -> "Mây Tím HIEULY"
                            "rose_quartz" -> "Hồng Thạch Anh"
                            "basic_red" -> "Đỏ Cơ Bản"
                            "sunset_peach" -> "Cam Hoàng Hôn"
                            "basic_yellow" -> "Vàng Nắng"
                            "aurora_mint" -> "Xanh Lá Ngọc"
                            "basic_teal" -> "Xanh Ngọc Bích"
                            "ocean_breeze" -> "Xanh Dương"
                            "basic_purple" -> "Tím Mộng Mơ"
                            "basic_brown" -> "Nâu Ấm"
                            else -> "Đen Tối Giản"
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.second)
                                .border(
                                    width = if (currentTheme == key) 2.dp else 0.dp,
                                    color = if (currentTheme == key) colors.first else Color.Transparent,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    currentTheme = key
                                    showThemeDialog = false
                                    scope.launch { container.api.updateCouple(chatTheme = key) }
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(Modifier.size(24.dp).background(colors.first, CircleShape))
                            Text(label, fontWeight = FontWeight.SemiBold, color = Color(0xFF1F1635))
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showThemeDialog = false }) { Text("Xong") } }
        )
    }

    // Drawing → Transparent Die-Cut Sticker Dialog
    if (showDrawDialog) {
        ChatDrawDialog(
            accentColor = accentColor,
            isDark = isDarkUi,
            onDismiss = { showDrawDialog = false },
            onSendSticker = { stickerBmp, base64 ->
                showDrawDialog = false
                scope.launch {
                    sendingSticker = true
                    chatStatusMsg = null
                    val tempId = "temp_sticker_${System.nanoTime()}"
                    localStickers[tempId] = stickerBmp.asImageBitmap()
                    val tempMsg = ChatMessage(
                        id = tempId,
                        coupleId = couple.id,
                        senderId = user.id,
                        msgType = "drawing",
                        content = "",
                        mediaKey = "",
                        isVanish = vanishMode,
                        createdAt = System.currentTimeMillis()
                    )
                    messages = messages + tempMsg

                    val upload = container.api.uploadMediaBase64(base64, "image/png", "sticker")
                    upload.onSuccess { res ->
                        container.api.sendChatMessage(
                            msgType = "drawing",
                            content = "",
                            mediaKey = res.key,
                            isVanish = vanishMode
                        ).onSuccess { serverMsg ->
                            localStickers[serverMsg.id] = stickerBmp.asImageBitmap()
                            localStickers.remove(tempId)
                            messages = messages.map { if (it.id == tempId) serverMsg else it }
                        }.onFailure { err ->
                            localStickers.remove(tempId)
                            messages = messages.filterNot { it.id == tempId }
                            chatStatusMsg = "Lỗi gửi sticker: ${err.message}"
                        }
                    }.onFailure { err ->
                        localStickers.remove(tempId)
                        messages = messages.filterNot { it.id == tempId }
                        chatStatusMsg = "Lỗi tải ảnh sticker: ${err.message}"
                    }
                    sendingSticker = false
                }
            }
        )
    }
}

@Composable
private fun MenuAction(label: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Text(label, fontSize = 15.sp)
    }
}

private data class DrawStroke(val points: List<Offset>, val color: Color, val width: Float)

@Composable
private fun ChatDrawDialog(
    accentColor: Color,
    isDark: Boolean,
    onDismiss: () -> Unit,
    onSendSticker: (Bitmap, String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var activeColor by remember { mutableStateOf(Color(0xFFF43F8E)) }
    var brushWidth by remember { mutableFloatStateOf(12f) }
    var rendering by remember { mutableStateOf(false) }

    val colors = listOf(
        Color(0xFFF43F8E), // Hồng cánh sen
        Color(0xFFEC4899), // Hồng
        Color(0xFFEF4444), // Đỏ
        Color(0xFFEA580C), // Cam
        Color(0xFFEAB308), // Vàng
        Color(0xFF10B981), // Xanh lá
        Color(0xFF0D9488), // Xanh ngọc
        Color(0xFF2563EB), // Xanh dương
        Color(0xFF7B6CCB), // Tím HIEULY
        Color(0xFF9333EA), // Tím đậm
        Color(0xFF92400E), // Nâu
        Color(0xFF1F1635), // Đen
    )

    val bgColors = if (isDark) listOf(Color(0xFF1A1230), Color(0xFF0E0B1A)) else listOf(Color(0xFFF5F0FF), Color(0xFFFFF1F6))
    val textColor = if (isDark) Color.White else Color(0xFF1F1635)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(bgColors))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Đóng", tint = textColor) }
                Text("Vẽ Sticker gửi vào Chat", fontWeight = FontWeight.Bold, fontSize = 17.sp, color = textColor)
                IconButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = "Hoàn tác", tint = textColor)
                }
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (isDark) Color(0xFF252038) else Color.White)
                    .border(1.5.dp, Color.White.copy(alpha = if (isDark) 0.25f else 0.9f), RoundedCornerShape(24.dp))
                    .pointerInput(activeColor, brushWidth) {
                        detectDragGestures(
                            onDragStart = { offset -> activePoints = listOf(offset) },
                            onDrag = { change, _ ->
                                change.consume()
                                activePoints = activePoints + change.position
                            },
                            onDragEnd = {
                                if (activePoints.size > 1) {
                                    strokes.add(DrawStroke(activePoints, activeColor, brushWidth))
                                }
                                activePoints = emptyList()
                            }
                        )
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Subtle checkerboard cue showing transparent sticker canvas
                    strokes.forEach { s ->
                        val p = Path().apply {
                            s.points.firstOrNull()?.let { moveTo(it.x, it.y) }
                            s.points.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(p, Color.White, style = Stroke(s.width + 10f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawPath(p, s.color, style = Stroke(s.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    if (activePoints.size > 1) {
                        val p = Path().apply {
                            moveTo(activePoints.first().x, activePoints.first().y)
                            activePoints.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(p, Color.White, style = Stroke(brushWidth + 10f, cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawPath(p, activeColor, style = Stroke(brushWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                }
                if (strokes.isEmpty() && activePoints.isEmpty()) {
                    Text(
                        "Vẽ hình của bạn — sẽ tự tách nền thành Sticker viền trắng ✨",
                        fontSize = 12.5.sp,
                        color = if (isDark) Color(0xFFCBD5E1) else Color(0xFF6B6580),
                        modifier = Modifier.align(Alignment.Center).padding(24.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                colors.forEach { c ->
                    Box(
                        modifier = Modifier
                            .size(if (activeColor == c) 36.dp else 28.dp)
                            .background(c, CircleShape)
                            .border(
                                if (activeColor == c) 2.5.dp else 1.dp,
                                if (activeColor == c) Color.White else Color.Gray.copy(alpha = 0.35f),
                                CircleShape
                            )
                            .clickable { activeColor = c }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    scope.launch {
                        rendering = true
                        val (bmp, b64) = renderStickerBitmapAndBase64(strokes.toList(), 512)
                        rendering = false
                        onSendSticker(bmp, b64)
                    }
                },
                enabled = strokes.isNotEmpty() && !rendering,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(25.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
            ) {
                Text(if (rendering) "Đang tạo sticker..." else "Gửi Sticker vào chat", fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
    }
}

/** Renders freehand strokes as a transparent die-cut PNG sticker with a crisp white border halo! */
private suspend fun renderStickerBitmapAndBase64(strokes: List<DrawStroke>, outSize: Int): Pair<Bitmap, String> =
    withContext(Dispatchers.IO) {
        val allPts = strokes.flatMap { it.points }
        val minX = allPts.minOfOrNull { it.x } ?: 0f
        val maxX = allPts.maxOfOrNull { it.x } ?: 1f
        val minY = allPts.minOfOrNull { it.y } ?: 0f
        val maxY = allPts.maxOfOrNull { it.y } ?: 1f
        val spanW = (maxX - minX).coerceAtLeast(1f)
        val spanH = (maxY - minY).coerceAtLeast(1f)
        val pad = 44f
        val scale = minOf((outSize - pad * 2f) / spanW, (outSize - pad * 2f) / spanH, 1.8f)
        val drawW = spanW * scale
        val drawH = spanH * scale
        val offX = (outSize - drawW) * 0.5f - minX * scale
        val offY = (outSize - drawH) * 0.5f - minY * scale

        val bmp = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
        val canvas = AndroidCanvas(bmp)
        // Transparent background!

        val paths = strokes.map { s ->
            val p = AndroidPath()
            s.points.firstOrNull()?.let { p.moveTo(offX + it.x * scale, offY + it.y * scale) }
            s.points.drop(1).forEach { p.lineTo(offX + it.x * scale, offY + it.y * scale) }
            p to s
        }

        // Pass 1: White die-cut sticker halo behind every stroke
        paths.forEach { (path, s) ->
            val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                style = Paint.Style.STROKE
                strokeWidth = (s.width * scale).coerceAtLeast(5f) + 22f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(path, haloPaint)
        }

        // Pass 2: Actual colored strokes on top
        paths.forEach { (path, s) ->
            val inkPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = s.color.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = (s.width * scale).coerceAtLeast(5f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            canvas.drawPath(path, inkPaint)
        }

        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 95, out)
        bmp to Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
    }
