package com.vn.hieuly.feature.extras

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.appwidget.updateAll
import coil.compose.AsyncImage
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.LocketPhoto
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.feature.screennote.ScreenNoteWidget
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.bitmapToJpegBase64
import com.vn.hieuly.ui.decodeBitmapFromUri
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LocketScreen(
    user: UserProfile,
    couple: CoupleInfo,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()
    val partnerNick = couple.partnerCoupleNickname(user.id)
    val timeFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }

    var photos by remember { mutableStateOf<List<LocketPhoto>>(emptyList()) }
    var caption by remember { mutableStateOf("") }
    var selectedB64 by remember { mutableStateOf<String?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var sending by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            selectedUri = uri
            scope.launch {
                val bmp = decodeBitmapFromUri(context, uri, 1080)
                if (bmp != null) {
                    selectedB64 = bitmapToJpegBase64(bmp, 82)
                    status = "Ảnh đã sẵn sàng để gửi!"
                } else {
                    status = "Không đọc được ảnh đã chọn"
                }
            }
        }
    }

    fun refresh() {
        scope.launch {
            container.api.getLocketPhotos().onSuccess { photos = it }
        }
    }

    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "locket_photo" || env.type == "locket_reaction") refresh()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(bottom = 96.dp)
    ) {
        HieulyTopBar(title = "Locket ảnh nhanh", onBack = onBack)

        // Composer card
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            cornerRadius = 24.dp
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(if (selectedB64 == null) "Chọn ảnh" else "Đổi ảnh")
                    }
                    if (selectedUri != null) {
                        AsyncImage(
                            model = selectedUri,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    placeholder = { Text("Thêm lời nhắn ngắn...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    enabled = !sending && selectedB64 != null,
                    onClick = {
                        val b64 = selectedB64 ?: return@Button
                        scope.launch {
                            sending = true
                            container.api.postLocketPhoto(b64, caption.trim())
                                .onSuccess {
                                    caption = ""
                                    selectedB64 = null
                                    selectedUri = null
                                    status = "Đã gửi Locket cho $partnerNick! 📸"
                                    refresh()
                                }
                                .onFailure { status = it.message }
                            sending = false
                        }
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (sending) {
                        CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Gửi ảnh Locket", fontWeight = FontWeight.Bold)
                    }
                }
                if (status != null) {
                    Text(status!!, fontSize = 12.sp, color = palette.accent)
                }
            }
        }

        // History feed
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(photos, key = { it.id }) { p ->
                val author = if (p.senderId == user.id) "Mình" else partnerNick
                val url = container.api.mediaUrl(p.imageKey)
                LiquidGlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(author, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = palette.accent)
                            Text(timeFmt.format(Date(p.createdAt)), fontSize = 11.sp, color = palette.textSecondary)
                        }
                        AsyncImage(
                            model = url,
                            contentDescription = p.caption,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(18.dp))
                        )
                        if (p.caption.isNotBlank()) {
                            Text(p.caption, fontSize = 13.5.sp, color = palette.textPrimary)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("❤️", "😍", "🥺", "🔥").forEach { em ->
                                    val selected = p.reactions[user.id] == em
                                    val count = p.reactions.values.count { it == em }
                                    Box(
                                        modifier = Modifier
                                            .background(
                                                if (selected) palette.accent.copy(alpha = 0.25f) else Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.35f),
                                                RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                scope.launch {
                                                    container.api.reactLocketPhoto(p.id, em).onSuccess { refresh() }
                                                }
                                            }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(if (count > 0) "$em $count" else em, fontSize = 13.sp)
                                    }
                                }
                            }
                            OutlinedButton(
                                shape = RoundedCornerShape(14.dp),
                                onClick = {
                                    scope.launch {
                                        val bytes = container.api.downloadBytes(url).getOrNull() ?: return@launch
                                        val dir = File(context.filesDir, "screen_notes").apply { mkdirs() }
                                        val file = File(dir, "latest_note.png")
                                        file.writeBytes(bytes)
                                        container.sessionStore.saveLatestScreenNote(file.absolutePath, p.caption.ifBlank { "Locket từ $author" }, author, p.createdAt)
                                        runCatching { ScreenNoteWidget().updateAll(context) }
                                        status = "Đã cập nhật lên Widget màn hình chính!"
                                    }
                                }
                            ) {
                                Icon(Icons.Rounded.Widgets, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.size(4.dp))
                                Text("Widget", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}
