package com.vn.hieuly.feature.chat

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Reply
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.ChatMessage
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.theme.LocalGlassConfig
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.AvatarBadge
import com.vn.hieuly.ui.glass.liquidGlassSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import java.io.ByteArrayOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    "basic_black" to (Color(0xFF1F2937) to Color(0xFFF3F4F6)),
)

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

    var messages by remember { mutableStateOf<List<ChatMessage>>(emptyList()) }
    var draft by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<ChatMessage?>(null) }
    var editingMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var selectedMsg by remember { mutableStateOf<ChatMessage?>(null) }
    var vanishMode by remember { mutableStateOf(couple.vanishMode) }
    var currentTheme by remember { mutableStateOf(couple.chatTheme) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showDrawDialog by remember { mutableStateOf(false) }
    var partnerTyping by remember { mutableStateOf(false) }

    val partnerNick = couple.partnerCoupleNickname(user.id)
    val (accentColor, softBg) = if (vanishMode) {
        Color(0xFFA78BFA) to Color(0xFF141122)
    } else {
        chatThemes[currentTheme] ?: (Color(0xFF7B6CCB) to Color(0xFFF3EEFF))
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
        // Floating Liquid Glass IG Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .liquidGlassSurface(
                    backdrop = glass.cardBackdrop ?: glass.ambientBackdrop,
                    enabled = glass.enabled,
                    cornerRadius = 26.dp,
                    tintColor = if (vanishMode) Color(0x661A1430) else if (palette.isDark) Color(0xFF10151E).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.34f),
                    matteColor = palette.surface,
                    matteBorderColor = palette.stroke,
                    blurRadius = 0.dp,
                    refractionHeight = (14f * glass.refraction).dp,
                    refractionAmount = (18f * glass.refraction).dp,
                    chromaticAberration = 1.15f * glass.dispersion,
                    vibrancyBoost = 1.38f,
                    isDark = palette.isDark || vanishMode,
                    highlightAlpha = 0.68f,
                    invalidationTrigger = glass.scrollTrigger
                )
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Quay lại",
                    tint = if (vanishMode) Color.White else palette.textPrimary
                )
            }
            AvatarBadge(
                name = partnerNick,
                size = 38.dp,
                bgColor = accentColor,
                avatarUrl = couple.partnerUser(user.id)?.avatarUrl.orEmpty()
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    partnerNick,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (vanishMode) Color.White else palette.textPrimary
                )
                Text(
                    text = when {
                        partnerTyping -> "Đang soạn tin nhắn..."
                        vanishMode -> "Chế độ tự hủy đang bật"
                        else -> "Đang hoạt động"
                    },
                    fontSize = 11.sp,
                    color = if (vanishMode) Color(0xFFC4B5FD) else palette.textSecondary
                )
            }
            IconButton(onClick = { showThemeDialog = true }) {
                Icon(Icons.Default.ColorLens, contentDescription = "Chủ đề chat", tint = accentColor)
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
                    tint = if (vanishMode) Color(0xFFF472B6) else palette.textSecondary
                )
            }
        }

        // Pinned message banner (Liquid Glass)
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
                        isDark = palette.isDark || vanishMode,
                        highlightAlpha = 0.80f,
                        invalidationTrigger = glass.scrollTrigger
                    )
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.PushPin, contentDescription = null, tint = accentColor, modifier = Modifier.size(16.dp))
                Text(
                    text = if (pinnedMsg.msgType == "drawing") "Nét vẽ đã ghim" else pinnedMsg.content,
                    fontSize = 12.sp,
                    color = if (vanishMode) Color.White else palette.textPrimary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Messages list
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { msg ->
                val isMine = msg.senderId == user.id
                val replied = msg.replyToId?.let { rid -> messages.firstOrNull { it.id == rid } }
                val timeStr = remember(msg.createdAt) {
                    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(msg.createdAt))
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isMine) Alignment.End else Alignment.Start
                ) {
                    if (replied != null) {
                        Text(
                            text = "Trả lời: ${if (replied.msgType == "drawing") "Nét vẽ" else replied.content.take(36)}",
                            fontSize = 11.sp,
                            color = if (vanishMode) Color(0xFFB5B0C9) else palette.textSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .widthIn(max = 275.dp)
                            .then(
                                if (!isMine && !msg.isUnsent && glass.enabled) {
                                    Modifier.liquidGlassSurface(
                                        backdrop = glass.cardBackdrop ?: glass.ambientBackdrop,
                                        enabled = true,
                                        cornerRadius = 20.dp,
                                        tintColor = if (vanishMode) Color(0x55282144) else if (palette.isDark) Color(0xFF141C2B).copy(alpha = 0.24f) else Color.White.copy(alpha = 0.24f),
                                        matteColor = palette.surface,
                                        matteBorderColor = palette.stroke,
                                        blurRadius = 0.dp,
                                        refractionHeight = (12f * glass.refraction).dp,
                                        refractionAmount = (16f * glass.refraction).dp,
                                        depthEffect = 0.30f,
                                        chromaticAberration = 1.45f * glass.dispersion,
                                        vibrancyBoost = 1.48f,
                                        isDark = palette.isDark || vanishMode,
                                        highlightAlpha = 0.82f,
                                        invalidationTrigger = glass.scrollTrigger
                                    )
                                } else {
                                    Modifier
                                        .clip(
                                            RoundedCornerShape(
                                                topStart = 20.dp,
                                                topEnd = 20.dp,
                                                bottomStart = if (isMine) 20.dp else 6.dp,
                                                bottomEnd = if (isMine) 6.dp else 20.dp
                                            )
                                        )
                                        .background(
                                            when {
                                                msg.isUnsent -> Color.Gray.copy(alpha = 0.2f)
                                                isMine -> accentColor.copy(alpha = 0.84f)
                                                vanishMode -> Color(0xAA282144)
                                                palette.isDark -> Color(0xFF1A2232).copy(alpha = 0.34f)
                                                else -> Color.White.copy(alpha = 0.34f)
                                            }
                                        )
                                }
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
                            .padding(if (msg.msgType == "drawing" && !msg.isUnsent) 4.dp else 12.dp)
                    ) {
                        when {
                            msg.isUnsent -> Text(
                                "Tin nhắn đã thu hồi",
                                fontStyle = FontStyle.Italic,
                                fontSize = 13.sp,
                                color = if (vanishMode) Color.LightGray else palette.textSecondary
                            )
                            msg.msgType == "drawing" && msg.mediaKey.isNotBlank() -> {
                                AsyncImage(
                                    model = container.api.mediaUrl(msg.mediaKey),
                                    contentDescription = "Nét vẽ",
                                    contentScale = ContentScale.FillWidth,
                                    modifier = Modifier
                                        .width(220.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            }
                            else -> Text(
                                text = msg.content,
                                fontSize = 14.sp,
                                color = if (isMine || vanishMode) Color.White else Color(0xFF1F1635)
                            )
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
                                color = if (vanishMode) Color(0xFF2F264F) else Color.White,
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
                            Text("Đã sửa", fontSize = 10.sp, color = palette.textSecondary)
                        }
                        Text(
                            text = if (isMine && msg.seenAt != null) "$timeStr • Đã xem" else timeStr,
                            fontSize = 10.sp,
                            color = if (vanishMode) Color(0xFF9F96BD) else palette.textSecondary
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
                    .background(Color.White.copy(alpha = if (vanishMode) 0.08f else 0.85f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingMsg != null) "Đang sửa: ${editingMsg!!.content}" else "Đang trả lời: ${replyTo!!.content.ifBlank { "Nét vẽ" }}",
                    fontSize = 12.sp,
                    color = if (vanishMode) Color.White else palette.textPrimary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { replyTo = null; editingMsg = null; draft = "" }) {
                    Icon(Icons.Default.Close, contentDescription = "Hủy", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Liquid Glass IG Input Composer with Draw button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .liquidGlassSurface(
                    backdrop = glass.cardBackdrop ?: glass.ambientBackdrop,
                    enabled = glass.enabled,
                    cornerRadius = 30.dp,
                    tintColor = if (vanishMode) Color(0x661A1430) else if (palette.isDark) Color(0xFF10151E).copy(alpha = 0.28f) else Color.White.copy(alpha = 0.34f),
                    matteColor = palette.surface,
                    matteBorderColor = palette.stroke,
                    blurRadius = 0.dp,
                    refractionHeight = (14f * glass.refraction).dp,
                    refractionAmount = (18f * glass.refraction).dp,
                    chromaticAberration = 1.15f * glass.dispersion,
                    vibrancyBoost = 1.38f,
                    isDark = palette.isDark || vanishMode,
                    highlightAlpha = 0.68f,
                    invalidationTrigger = glass.scrollTrigger
                )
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
                Icon(Icons.Default.Brush, contentDescription = "Vẽ hình", tint = Color.White, modifier = Modifier.size(20.dp))
            }
            OutlinedTextField(
                value = draft,
                onValueChange = {
                    draft = it
                    container.realtime.sendTyping(it.isNotEmpty())
                },
                placeholder = { Text(if (vanishMode) "Nhắn tin tự hủy..." else "Nhắn tin...") },
                singleLine = false,
                maxLines = 3,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = if (vanishMode) Color(0xFF1F1936) else Color.White.copy(alpha = 0.9f),
                    unfocusedContainerColor = if (vanishMode) Color(0xFF1F1936) else Color.White.copy(alpha = 0.9f),
                    focusedTextColor = if (vanishMode) Color.White else Color(0xFF1F1635),
                    unfocusedTextColor = if (vanishMode) Color.White else Color(0xFF1F1635),
                    focusedBorderColor = accentColor,
                    unfocusedBorderColor = accentColor.copy(alpha = 0.35f)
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

    // Long-press IG message menu
    selectedMsg?.let { msg ->
        val isMine = msg.senderId == user.id
        AlertDialog(
            onDismissRequest = { selectedMsg = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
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
                    MenuAction("Trả lời", Icons.Default.Reply) { replyTo = msg; selectedMsg = null }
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

    if (showDrawDialog) {
        ChatDrawDialog(
            accentColor = accentColor,
            onDismiss = { showDrawDialog = false },
            onSendDrawing = { base64 ->
                showDrawDialog = false
                scope.launch {
                    val upload = container.api.uploadMediaBase64(base64, "image/png", "chatdraw")
                    upload.onSuccess { res ->
                        container.api.sendChatMessage(
                            msgType = "drawing",
                            content = "",
                            mediaKey = res.key,
                            isVanish = vanishMode
                        ).onSuccess { m -> messages = messages + m }
                    }
                }
            }
        )
    }
}

@Composable
private fun MenuAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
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
    onDismiss: () -> Unit,
    onSendDrawing: (String) -> Unit,
) {
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var activeColor by remember { mutableStateOf(Color(0xFF7B6CCB)) }
    var brushWidth by remember { mutableFloatStateOf(10f) }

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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFFF5F0FF), Color(0xFFFFF1F6))))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().statusBarsPadding(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Đóng") }
                Text("Vẽ gửi vào Chat", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                IconButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }) {
                    Icon(Icons.Default.Undo, contentDescription = "Hoàn tác")
                }
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color.White)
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
                    strokes.forEach { s ->
                        val p = Path().apply {
                            s.points.firstOrNull()?.let { moveTo(it.x, it.y) }
                            s.points.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(p, s.color, style = Stroke(s.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    if (activePoints.size > 1) {
                        val p = Path().apply {
                            moveTo(activePoints.first().x, activePoints.first().y)
                            activePoints.drop(1).forEach { lineTo(it.x, it.y) }
                        }
                        drawPath(p, activeColor, style = Stroke(brushWidth, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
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
                            .clickable { activeColor = c }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Button(
                onClick = {
                    val b64 = renderStrokesToBase64(strokes, 640, 640)
                    onSendDrawing(b64)
                },
                enabled = strokes.isNotEmpty(),
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(25.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accentColor)
            ) {
                Text("Gửi nét vẽ vào chat", fontWeight = FontWeight.Bold)
            }
        }
    }
}

private fun renderStrokesToBase64(strokes: List<DrawStroke>, w: Int, h: Int): String {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    c.drawColor(android.graphics.Color.WHITE)
    val maxX = strokes.flatMap { it.points }.maxOfOrNull { it.x }?.coerceAtLeast(1f) ?: 1f
    val maxY = strokes.flatMap { it.points }.maxOfOrNull { it.y }?.coerceAtLeast(1f) ?: 1f
    val sx = (w - 40f) / maxX
    val sy = (h - 40f) / maxY
    val scale = minOf(sx, sy, 1f)

    strokes.forEach { s ->
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = s.color.toArgb()
            style = Paint.Style.STROKE
            strokeWidth = (s.width * scale).coerceAtLeast(4f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val path = AndroidPath()
        s.points.firstOrNull()?.let { path.moveTo(20f + it.x * scale, 20f + it.y * scale) }
        s.points.drop(1).forEach { path.lineTo(20f + it.x * scale, 20f + it.y * scale) }
        c.drawPath(path, p)
    }
    val out = ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}
