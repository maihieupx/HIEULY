package com.vn.hieuly.feature.wishlist

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.model.WishlistItem
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
fun WishlistScreen(
    user: UserProfile,
    couple: CoupleInfo,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()

    var viewingPartner by remember { mutableStateOf(true) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Thích (like), 1 = Chu trình (cycle)
    var searchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var items by remember { mutableStateOf(container.cachedWishlist ?: emptyList()) }
    var isLoading by remember { mutableStateOf(container.cachedWishlist == null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var previewImageUrl by remember { mutableStateOf<String?>(null) }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }

    val partnerNick = couple.partnerCoupleNickname(user.id)
    val ownerName = if (viewingPartner) partnerNick else "Mình"

    fun refresh() {
        scope.launch {
            container.api.getWishlist().onSuccess {
                items = it
                container.cachedWishlist = it
                isLoading = false
            }.onFailure {
                isLoading = false
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "wishlist_updated") refresh()
        }
    }

    val ownerItems = remember(items, viewingPartner, user.id) {
        if (viewingPartner) items.filter { it.ownerId != user.id } else items.filter { it.ownerId == user.id }
    }
    val likeCount = ownerItems.count { it.tabType == "like" }
    val cycleCount = ownerItems.count { it.tabType == "cycle" }
    val filtered = remember(ownerItems, selectedTab, searchQuery) {
        val tabKey = if (selectedTab == 0) "like" else "cycle"
        ownerItems.filter {
            it.tabType == tabKey && (
                searchQuery.isBlank() ||
                    it.title.contains(searchQuery, ignoreCase = true) ||
                    it.note.contains(searchQuery, ignoreCase = true)
                )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(bottom = 100.dp)
        ) {
            HieulyTopBar(
                title = "Wishlist của $ownerName",
                onBack = onBack,
                actions = {
                    GlassCircleIconButton(onClick = { searchOpen = !searchOpen }) {
                        Icon(Icons.Default.Search, contentDescription = "Tìm kiếm", tint = palette.accent, modifier = Modifier.size(20.dp))
                    }
                }
            )

            // Partner / Self Liquid Glass switcher pill
            LiquidGlassCard(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                cornerRadius = 22.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { viewingPartner = true }) {
                        Text(
                            partnerNick,
                            fontWeight = if (viewingPartner) FontWeight.Bold else FontWeight.Normal,
                            color = if (viewingPartner) palette.accent else palette.textSecondary
                        )
                    }
                    Text("•", color = palette.textSecondary)
                    TextButton(onClick = { viewingPartner = false }) {
                        Text(
                            "Của mình",
                            fontWeight = if (!viewingPartner) FontWeight.Bold else FontWeight.Normal,
                            color = if (!viewingPartner) palette.accent else palette.textSecondary
                        )
                    }
                }
            }

            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Tìm chủ đề hoặc ghi chú...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            // Segmented Liquid Glass Pill Tabs ("Thích N" | "Đồ dùng định kỳ N")
            LiquidGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(46.dp),
                cornerRadius = 23.dp
            ) {
                Row(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                    SegmentTab(
                        modifier = Modifier.weight(1f),
                        label = "Thích  $likeCount",
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 }
                    )
                    SegmentTab(
                        modifier = Modifier.weight(1f),
                        label = "Đồ dùng định kỳ  $cycleCount",
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 }
                    )
                }
            }

            if (selectedTab == 1) {
                Text(
                    text = "Đồ dùng mua lặp lại hằng tháng (mỹ phẩm, chăm sóc, đồ ăn vặt...)",
                    fontSize = 11.5.sp,
                    color = palette.textSecondary,
                    modifier = Modifier
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 4.dp)
                )
            }

            Spacer(Modifier.height(6.dp))

            if (isLoading) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = palette.accent, strokeWidth = 3.5.dp, modifier = Modifier.size(36.dp))
                }
            } else if (filtered.isEmpty()) {
                LiquidGlassCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    cornerRadius = 26.dp
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(Color.White.copy(alpha = if (palette.isDark) 0.16f else 0.42f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.FavoriteBorder,
                                    contentDescription = null,
                                    tint = Color(0xFFEA8AA9),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = "$ownerName chưa thích món nào",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = palette.textPrimary
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = if (viewingPartner) "Nhắc người ấy lưu chủ đề & ảnh mong muốn" else "Bấm dấu + để thêm chủ đề, ảnh và ghi chú",
                                    fontSize = 13.sp,
                                    color = palette.textSecondary
                                )
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = {
                                if (viewingPartner) {
                                    scope.launch {
                                        container.api.sendWishlistReminder("Lưu món đồ bạn thích vào Wishlist để mình mua tặng nha ❤️")
                                            .onSuccess { feedbackMsg = "Đã gửi lời nhắc tới $partnerNick!" }
                                            .onFailure { feedbackMsg = it.message }
                                    }
                                } else {
                                    showAddDialog = true
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                        ) {
                            Text(
                                text = if (viewingPartner) "Gửi lời nhắc" else "Thêm mong muốn mới",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            } else {
                // Clean row-by-row layout: Photo thumbnail | Chủ đề + Ghi chú | Actions
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val imageFullUrl = remember(item.imageUrl) { container.api.mediaUrl(item.imageUrl) }
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // 1. Ảnh mong muốn
                                if (imageFullUrl.isNotBlank()) {
                                    AsyncImage(
                                        model = imageFullUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable { previewImageUrl = imageFullUrl }
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(76.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(palette.accentSoft.copy(alpha = 0.65f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.FavoriteBorder,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(26.dp)
                                        )
                                    }
                                }

                                // 2. Chủ đề & Ghi chú
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = item.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        textDecoration = if (item.isFulfilled) TextDecoration.LineThrough else TextDecoration.None,
                                        color = palette.textPrimary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.note.isNotBlank()) {
                                        Text(
                                            text = item.note,
                                            fontSize = 12.5.sp,
                                            color = palette.textSecondary,
                                            maxLines = 3,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // 3. Hành động
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    IconButton(
                                        modifier = Modifier.size(34.dp),
                                        onClick = {
                                            val newFulfilled = !item.isFulfilled
                                            val prev = items
                                            val optimistic = items.map { if (it.id == item.id) it.copy(isFulfilled = newFulfilled) else it }
                                            items = optimistic
                                            container.cachedWishlist = optimistic
                                            scope.launch {
                                                container.api.toggleWishlistFulfilled(item.id, newFulfilled)
                                                    .onFailure {
                                                        items = prev
                                                        container.cachedWishlist = prev
                                                    }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.CheckCircle,
                                            contentDescription = "Đã thực hiện",
                                            tint = if (item.isFulfilled) Color(0xFF10B981) else palette.textSecondary.copy(alpha = 0.45f),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        modifier = Modifier.size(34.dp),
                                        onClick = {
                                            val prev = items
                                            val optimistic = items.filterNot { it.id == item.id }
                                            items = optimistic
                                            container.cachedWishlist = optimistic
                                            scope.launch {
                                                container.api.deleteWishlistItem(item.id)
                                                    .onFailure {
                                                        items = prev
                                                        container.cachedWishlist = prev
                                                    }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            Icons.Default.Delete,
                                            contentDescription = "Xóa",
                                            tint = palette.danger.copy(alpha = 0.78f),
                                            modifier = Modifier.size(19.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (feedbackMsg != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    feedbackMsg!!,
                    color = palette.accent,
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
        }

        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = palette.accent,
            contentColor = Color.White,
            shape = CircleShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 20.dp, bottom = 110.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Thêm wishlist")
        }
    }

    // Add dialog: ONLY Chủ đề, Ảnh mong muốn, Ghi chú
    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }
        var selectedUri by remember { mutableStateOf<Uri?>(null) }
        var saving by remember { mutableStateOf(false) }
        var errMsg by remember { mutableStateOf<String?>(null) }

        val photoPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri -> if (uri != null) selectedUri = uri }

        AlertDialog(
            onDismissRequest = { if (!saving) showAddDialog = false },
            title = { Text("Thêm Wishlist (${if (selectedTab == 0) "Thích" else "Chu trình"})", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // 1. Chủ đề
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Chủ đề *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    // 2. Ảnh mong muốn
                    if (selectedUri != null) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            AsyncImage(
                                model = selectedUri,
                                contentDescription = "Ảnh đã chọn",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(140.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                            )
                            IconButton(
                                onClick = { selectedUri = null },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(6.dp)
                                    .size(28.dp)
                                    .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Bỏ ảnh", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Chọn ảnh mong muốn")
                        }
                    }

                    // 3. Ghi chú
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Ghi chú") },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (errMsg != null) {
                        Text(errMsg!!, color = palette.danger, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.isNotBlank() && !saving,
                    onClick = {
                        scope.launch {
                            saving = true
                            errMsg = null
                            var uploadedKey = ""
                            if (selectedUri != null) {
                                val b64 = encodeUriToJpegBase64(context, selectedUri!!, 720)
                                if (b64 != null) {
                                    container.api.uploadMediaBase64(b64, "image/jpeg", "wishlist")
                                        .onSuccess { uploadedKey = it.key }
                                        .onFailure { errMsg = it.message }
                                }
                            }
                            if (errMsg == null) {
                                container.api.addWishlistItem(
                                    tabType = if (selectedTab == 0) "like" else "cycle",
                                    title = title.trim(),
                                    imageUrl = uploadedKey,
                                    note = note.trim()
                                ).onSuccess {
                                    viewingPartner = false
                                    showAddDialog = false
                                    refresh()
                                }.onFailure { errMsg = it.message }
                            }
                            saving = false
                        }
                    }
                ) {
                    if (saving) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                    } else {
                        Text("Lưu", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(enabled = !saving, onClick = { showAddDialog = false }) { Text("Hủy") }
            }
        )
    }

    // Full-screen image preview when tapping a wishlist row thumbnail
    previewImageUrl?.let { url ->
        Dialog(onDismissRequest = { previewImageUrl = null }) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color.Black)
                    .clickable { previewImageUrl = null }
            ) {
                AsyncImage(
                    model = url,
                    contentDescription = "Xem ảnh mong muốn",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().padding(8.dp)
                )
            }
        }
    }
}

private suspend fun encodeUriToJpegBase64(context: Context, uri: Uri, maxEdge: Int): String? =
    withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    val w = info.size.width
                    val h = info.size.height
                    val longest = maxOf(w, h)
                    if (longest > maxEdge) {
                        val ratio = maxEdge.toFloat() / longest
                        decoder.setTargetSize(
                            (w * ratio).toInt().coerceAtLeast(1),
                            (h * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
            } ?: return@runCatching null

            val out = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
            bitmap.recycle()
            Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
        }.getOrNull()
    }

@Composable
private fun SegmentTab(
    modifier: Modifier = Modifier,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val palette = LocalHlyPalette.current
    val bg = when {
        selected && palette.isDark -> palette.accent
        selected -> Color.White.copy(alpha = 0.72f)
        else -> Color.Transparent
    }
    val fg = when {
        selected && palette.isDark -> Color.White
        selected -> Color(0xFF1F1635)
        palette.isDark -> Color(0xFFCBD5E1)
        else -> Color(0xFF564F6B)
    }
    Box(
        modifier = modifier
            .height(40.dp)
            .background(bg, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = fg
        )
    }
}
