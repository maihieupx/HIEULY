package com.vn.hieuly.feature.extras

import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass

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
    val palette = LocalHlyPalette.current
    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)

    val tiles = listOf(
        HubTile("daily_question", "Câu hỏi mỗi ngày", "Cùng trả lời để mở khóa", Icons.Rounded.MarkEmailRead, Color(0xFFEC4899)),
        HubTile("locket", "Locket ảnh nhanh", "Gửi ảnh lên màn hình chính", Icons.Rounded.CameraAlt, Color(0xFFF59E0B)),
        HubTile("memories", "Album kỷ niệm", "Dòng thời gian của 2 đứa", Icons.Rounded.PhotoLibrary, Color(0xFF8B5CF6)),
        HubTile("events", "Lịch hẹn & Đếm ngược", "Kỷ niệm, sinh nhật, chuyến đi", Icons.Rounded.Event, Color(0xFF06B6D4)),
        HubTile("wheel", "Vòng quay quyết định", "Ăn gì, đi đâu, thử thách", Icons.Rounded.Casino, Color(0xFF10B981)),
        HubTile("chat", "Box Chat", "Nhắn tin & gửi sticker vẽ", Icons.Rounded.ChatBubble, Color(0xFFF43F5E)),
        HubTile("coupons", "Phiếu yêu thương", "Tặng & đổi đặc quyền ngọt ngào", Icons.Rounded.ConfirmationNumber, Color(0xFF7C3AED)),
        HubTile("screen_note", "Vẽ lên màn hình", "Lời nhắc nét vẽ realtime", Icons.Rounded.Brush, Color(0xFF2563EB)),
        HubTile("wellness", "Sức khỏe & Dùng máy", "Thời gian màn hình, bước, ngủ", Icons.Rounded.Favorite, Color(0xFF10B981)),
        HubTile("widgets", "Widget màn hình chính", "Ngày yêu, avata & nền tùy chỉnh", Icons.Rounded.Widgets, Color(0xFFEC4899)),
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HieulyTopBar(title = "Tiện ích cặp đôi", onBack = onBack)

        Text(
            text = "Khám phá thêm những góc nhỏ đáng yêu dành riêng cho hai bạn",
            fontSize = 13.sp,
            color = palette.textSecondary,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        tiles.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { tile ->
                    LiquidGlassCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 24.dp,
                        onClick = { onNavigate(tile.route) }
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .background(tile.tint.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(tile.icon, contentDescription = null, tint = tile.tint, modifier = Modifier.size(24.dp))
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(tile.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = palette.textPrimary)
                                Text(tile.subtitle, fontSize = 11.5.sp, color = palette.textSecondary, lineHeight = 15.sp)
                            }
                        }
                    }
                }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}
