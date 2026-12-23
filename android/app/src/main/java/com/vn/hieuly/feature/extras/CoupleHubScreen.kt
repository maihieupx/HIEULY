package com.vn.hieuly.feature.extras

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass

private enum class HubLayoutMode(val key: String, val label: String) {
    GRID("grid", "Lưới"),
    LIST("list", "Danh sách"),
    LARGE("large", "Khối to");

    fun next(): HubLayoutMode = when (this) {
        GRID -> LIST
        LIST -> LARGE
        LARGE -> GRID
    }

    companion object {
        fun fromKey(key: String?): HubLayoutMode =
            entries.firstOrNull { it.key == key } ?: GRID
    }
}

private data class HubTile(
    val route: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
)

@Composable
fun CoupleHubScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
) {
    val context = LocalContext.current
    val palette = LocalHlyPalette.current
    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)

    val prefs = remember { context.getSharedPreferences("hieuly_hub_prefs", Context.MODE_PRIVATE) }
    var layoutMode by remember {
        mutableStateOf(HubLayoutMode.fromKey(prefs.getString("layout_mode", HubLayoutMode.GRID.key)))
    }

    val cycleLayout: () -> Unit = {
        val next = layoutMode.next()
        layoutMode = next
        prefs.edit().putString("layout_mode", next.key).apply()
    }

    // 12 balanced items (6 symmetrical 2-column rows in GRID mode)
    val tiles = remember {
        listOf(
            HubTile("wishlist", "Wishlist", "Món đồ mong muốn của hai bạn", Icons.Rounded.CardGiftcard, Color(0xFFF43F5E)),
            HubTile("screen_note", "Vẽ lên màn hình", "Lời nhắc nét vẽ realtime", Icons.Rounded.Brush, Color(0xFF2563EB)),
            HubTile("chat", "Box Chat", "Nhắn tin & gửi sticker vẽ", Icons.Rounded.ChatBubble, Color(0xFFEC4899)),
            HubTile("daily_question", "Câu hỏi mỗi ngày", "Cùng trả lời để mở khóa", Icons.Rounded.MarkEmailRead, Color(0xFFDB2777)),
            HubTile("locket", "Locket ảnh nhanh", "Gửi ảnh lên màn hình chính", Icons.Rounded.CameraAlt, Color(0xFFF59E0B)),
            HubTile("memories", "Album kỷ niệm", "Dòng thời gian của 2 đứa", Icons.Rounded.PhotoLibrary, Color(0xFF8B5CF6)),
            HubTile("events", "Lịch hẹn & Đếm ngược", "Kỷ niệm, sinh nhật, chuyến đi", Icons.Rounded.Event, Color(0xFF06B6D4)),
            HubTile("wheel", "Vòng quay quyết định", "Ăn gì, đi đâu, thử thách", Icons.Rounded.Casino, Color(0xFF10B981)),
            HubTile("coupons", "Phiếu yêu thương", "Tặng & đổi đặc quyền ngọt ngào", Icons.Rounded.ConfirmationNumber, Color(0xFF7C3AED)),
            HubTile("wellness", "Sức khỏe & Dùng máy", "Thời gian màn hình, bước, ngủ", Icons.Rounded.Favorite, Color(0xFF059669)),
            HubTile("widgets", "Widget màn hình chính", "Ngày yêu, avata & nền tùy chỉnh", Icons.Rounded.Widgets, Color(0xFFE11D48)),
            HubTile("settings", "Cài đặt", "Hình nền, kính lỏng & hồ sơ", Icons.Rounded.Settings, Color(0xFF64748B)),
        )
    }

    val modeIcon = when (layoutMode) {
        HubLayoutMode.GRID -> Icons.Rounded.GridView
        HubLayoutMode.LIST -> Icons.AutoMirrored.Rounded.ViewList
        HubLayoutMode.LARGE -> Icons.Rounded.ViewAgenda
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HieulyTopBar(
            title = "Tiện ích cặp đôi",
            onBack = onBack,
            actions = {
                GlassCircleIconButton(onClick = cycleLayout) {
                    Icon(
                        imageVector = modeIcon,
                        contentDescription = "Đổi kiểu hiển thị (${layoutMode.label})",
                        tint = palette.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Góc nhỏ đáng yêu dành riêng cho hai bạn",
                fontSize = 12.5.sp,
                color = palette.textSecondary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .background(palette.accent.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = layoutMode.label,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent
                )
            }
        }

        when (layoutMode) {
            HubLayoutMode.GRID -> {
                tiles.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max)
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { tile ->
                            LiquidGlassCard(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                cornerRadius = 24.dp,
                                onClick = { onNavigate(tile.route) }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(16.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(tile.tint.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(tile.icon, contentDescription = null, tint = tile.tint, modifier = Modifier.size(24.dp))
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Text(
                                            text = tile.title,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = palette.textPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = tile.subtitle,
                                            fontSize = 11.5.sp,
                                            color = palette.textSecondary,
                                            lineHeight = 15.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }

            HubLayoutMode.LIST -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    tiles.forEach { tile ->
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 20.dp,
                            onClick = { onNavigate(tile.route) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(tile.tint.copy(alpha = 0.18f), RoundedCornerShape(13.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(tile.icon, contentDescription = null, tint = tile.tint, modifier = Modifier.size(22.dp))
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = tile.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tile.subtitle,
                                        fontSize = 11.5.sp,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                    contentDescription = null,
                                    tint = palette.textSecondary.copy(alpha = 0.7f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }

            HubLayoutMode.LARGE -> {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    tiles.forEach { tile ->
                        LiquidGlassCard(
                            modifier = Modifier.fillMaxWidth(),
                            cornerRadius = 26.dp,
                            onClick = { onNavigate(tile.route) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 18.dp, vertical = 20.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(58.dp)
                                        .background(tile.tint.copy(alpha = 0.20f), RoundedCornerShape(18.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(tile.icon, contentDescription = null, tint = tile.tint, modifier = Modifier.size(30.dp))
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = tile.title,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.5.sp,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = tile.subtitle,
                                        fontSize = 13.sp,
                                        color = palette.textSecondary,
                                        lineHeight = 17.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .background(tile.tint.copy(alpha = 0.14f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                                        contentDescription = null,
                                        tint = tile.tint,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
