package com.vn.hieuly.feature.wishlist

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.model.WishlistItem
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import kotlinx.coroutines.launch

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
    var items by remember { mutableStateOf<List<WishlistItem>>(emptyList()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var feedbackMsg by remember { mutableStateOf<String?>(null) }

    val partnerNick = couple.partnerCoupleNickname(user.id)
    val ownerName = if (viewingPartner) partnerNick else "Mình"

    fun refresh() {
        scope.launch {
            container.api.getWishlist().onSuccess { items = it }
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
            it.tabType == tabKey && (searchQuery.isBlank() || it.title.contains(searchQuery, ignoreCase = true))
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 96.dp)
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

            // Quick toggle between partner's and own wishlist
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                TextButton(onClick = { viewingPartner = true }) {
                    Text(
                        partnerNick,
                        fontWeight = if (viewingPartner) FontWeight.Bold else FontWeight.Normal,
                        color = if (viewingPartner) palette.accent else palette.textSecondary
                    )
                }
                Text(" • ", color = palette.textSecondary, modifier = Modifier.align(Alignment.CenterVertically))
                TextButton(onClick = { viewingPartner = false }) {
                    Text(
                        "Của mình",
                        fontWeight = if (!viewingPartner) FontWeight.Bold else FontWeight.Normal,
                        color = if (!viewingPartner) palette.accent else palette.textSecondary
                    )
                }
            }

            if (searchOpen) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Tìm món đồ trong wishlist...") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            // Segmented Pill Tabs matching Screenshot 2 ("Thích 0" | "Chu trình 0")
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .height(46.dp),
                shape = RoundedCornerShape(23.dp),
                color = Color(0xFFDFD9F2).copy(alpha = 0.72f)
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
                        label = "Chu trình  $cycleCount",
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 }
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            if (filtered.isEmpty()) {
                // Exact empty state card inspired by Screenshot 2
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(26.dp),
                    color = Color.White.copy(alpha = 0.88f),
                    border = BorderStroke(1.2.dp, Color(0xFFF6D5E0)),
                    shadowElevation = 2.dp
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(Color(0xFFFDF2F6), CircleShape),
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
                                    text = if (viewingPartner) "Nhắc người ấy lưu sản phẩm họ thích" else "Bấm dấu + để thêm món đồ bạn thích nhé",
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
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7B6CCB))
                        ) {
                            Text(
                                text = if (viewingPartner) "Gửi lời nhắc" else "Thêm món đồ mới",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        LiquidGlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 20.dp, tintAlpha = 0.78f) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = {
                                    scope.launch {
                                        container.api.toggleWishlistFulfilled(item.id, !item.isFulfilled)
                                        refresh()
                                    }
                                }) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = "Đã mua",
                                        tint = if (item.isFulfilled) Color(0xFF10B981) else palette.textSecondary.copy(alpha = 0.4f)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        textDecoration = if (item.isFulfilled) TextDecoration.LineThrough else TextDecoration.None,
                                        color = palette.textPrimary
                                    )
                                    if (item.priceText.isNotBlank()) {
                                        Text(item.priceText, color = palette.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                    if (item.note.isNotBlank()) {
                                        Text(item.note, color = palette.textSecondary, fontSize = 12.sp)
                                    }
                                }
                                IconButton(onClick = {
                                    scope.launch {
                                        container.api.deleteWishlistItem(item.id)
                                        refresh()
                                    }
                                }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Xóa", tint = palette.danger.copy(alpha = 0.75f))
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

    if (showAddDialog) {
        var title by remember { mutableStateOf("") }
        var price by remember { mutableStateOf("") }
        var link by remember { mutableStateOf("") }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Thêm vào Wishlist (${if (selectedTab == 0) "Thích" else "Chu trình"})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên món đồ *") }, singleLine = true)
                    OutlinedTextField(value = price, onValueChange = { price = it }, label = { Text("Giá dự kiến") }, singleLine = true)
                    OutlinedTextField(value = link, onValueChange = { link = it }, label = { Text("Link sản phẩm (tùy chọn)") }, singleLine = true)
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Ghi chú (màu, size...)") })
                }
            },
            confirmButton = {
                TextButton(
                    enabled = title.isNotBlank(),
                    onClick = {
                        scope.launch {
                            container.api.addWishlistItem(
                                tabType = if (selectedTab == 0) "like" else "cycle",
                                title = title,
                                priceText = price,
                                productUrl = link,
                                note = note
                            ).onSuccess {
                                viewingPartner = false
                                showAddDialog = false
                                refresh()
                            }
                        }
                    }
                ) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text("Hủy") }
            }
        )
    }
}

@Composable
private fun SegmentTab(
    modifier: Modifier = Modifier,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(40.dp)
            .background(if (selected) Color.White else Color.Transparent, RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color(0xFF1F1635) else Color(0xFF6B6580)
        )
    }
}
