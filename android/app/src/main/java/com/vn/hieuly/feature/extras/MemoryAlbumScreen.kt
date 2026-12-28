package com.vn.hieuly.feature.extras

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.MemoryItem
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.bitmapToJpegBase64
import com.vn.hieuly.ui.decodeBitmapFromUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun MemoryAlbumScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()

    var items by remember { mutableStateOf(container.cachedMemories ?: emptyList()) }
    var loading by remember { mutableStateOf(container.cachedMemories == null) }
    var showAdd by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            container.api.getMemories().onSuccess {
                items = it
                container.cachedMemories = it
                loading = false
            }.onFailure {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "memory_updated") refresh()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(bottom = 96.dp)
    ) {
        HieulyTopBar(
            title = "Album kỷ niệm",
            onBack = onBack,
            actions = {
                GlassCircleIconButton(onClick = { showAdd = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Thêm kỷ niệm", tint = palette.accent, modifier = Modifier.size(20.dp))
                }
            }
        )

        if (loading && items.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accent, strokeWidth = 3.dp)
            }
        } else if (items.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("Chưa có kỷ niệm nào. Nhấn dấu + để lưu khoảnh khắc đầu tiên!", color = palette.textSecondary, fontSize = 13.5.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(items, key = { it.id }) { m ->
                    LiquidGlassCard(cornerRadius = 24.dp, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(m.memoryDate, fontSize = 11.5.sp, color = palette.accent, fontWeight = FontWeight.Bold)
                                    Text(m.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                }
                                IconButton(onClick = {
                                    val prev = items
                                    val optimistic = items.filterNot { it.id == m.id }
                                    items = optimistic
                                    container.cachedMemories = optimistic
                                    scope.launch {
                                        container.api.deleteMemory(m.id).onFailure {
                                            items = prev
                                            container.cachedMemories = prev
                                        }
                                    }
                                }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Xóa", tint = palette.danger, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (m.imageKey.isNotBlank()) {
                                AsyncImage(
                                    model = container.api.mediaUrl(m.imageKey),
                                    contentDescription = m.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1.35f)
                                        .clip(RoundedCornerShape(16.dp))
                                )
                            }
                            if (m.note.isNotBlank()) {
                                Text(m.note, fontSize = 13.sp, color = palette.textSecondary)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.height(12.dp)) }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(LocalDate.now().toString()) }
        var note by remember { mutableStateOf("") }
        var imgB64 by remember { mutableStateOf<String?>(null) }
        var imgUri by remember { mutableStateOf<Uri?>(null) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                imgUri = uri
                scope.launch {
                    imgB64 = withContext(Dispatchers.Default) {
                        val bmp = decodeBitmapFromUri(context, uri, 1080)
                        if (bmp != null) bitmapToJpegBase64(bmp, 82) else null
                    }
                }
            }
        }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Thêm kỷ niệm mới", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tiêu đề") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Ngày (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Câu chuyện / ghi chú") }, minLines = 2)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(if (imgB64 == null) "Chọn ảnh" else "Đổi ảnh")
                        }
                        if (imgUri != null) {
                            AsyncImage(model = imgUri, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(44.dp).clip(RoundedCornerShape(10.dp)))
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(enabled = title.isNotBlank(), onClick = {
                    scope.launch {
                        container.api.addMemory(title.trim(), date.trim(), note.trim(), imgB64)
                            .onSuccess {
                                showAdd = false
                                refresh()
                            }
                    }
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Hủy") } }
        )
    }
}
