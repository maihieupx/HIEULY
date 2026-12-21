package com.vn.hieuly.feature.extras

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.LoveCoupon
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LoveCouponsScreen(
    user: UserProfile,
    couple: CoupleInfo,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()
    val partnerNick = couple.partnerCoupleNickname(user.id)

    var coupons by remember { mutableStateOf<List<LoveCoupon>>(emptyList()) }
    var showAdd by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch { container.api.getCoupons().onSuccess { coupons = it } }
    }

    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "coupon_updated") refresh()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(bottom = 96.dp)
    ) {
        HieulyTopBar(
            title = "Phiếu yêu thương",
            onBack = onBack,
            actions = {
                GlassCircleIconButton(onClick = { showAdd = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Tặng phiếu mới", tint = palette.accent, modifier = Modifier.size(20.dp))
                }
            }
        )

        if (coupons.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("Chưa có phiếu yêu thương nào. Nhấn dấu + để tặng đặc quyền ngọt ngào cho $partnerNick!", color = palette.textSecondary, fontSize = 13.5.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(coupons, key = { it.id }) { cp ->
                    val fromMe = cp.creatorId == user.id
                    LiquidGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(cp.emoji, fontSize = 30.sp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = cp.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (cp.isRedeemed) palette.textSecondary else palette.textPrimary,
                                    textDecoration = if (cp.isRedeemed) TextDecoration.LineThrough else TextDecoration.None
                                )
                                if (cp.description.isNotBlank()) {
                                    Text(cp.description, fontSize = 12.sp, color = palette.textSecondary)
                                }
                                Text(
                                    text = if (fromMe) "Bạn tặng $partnerNick" else "$partnerNick tặng bạn",
                                    fontSize = 11.sp,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                if (cp.isRedeemed) {
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFF10B981).copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                    ) {
                                        Text("Đã dùng ✓", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0E9F6E))
                                    }
                                } else {
                                    Button(
                                        shape = RoundedCornerShape(16.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                                        onClick = {
                                            scope.launch { container.api.redeemCoupon(cp.id).onSuccess { refresh() } }
                                        }
                                    ) { Text("Đổi phiếu", fontSize = 11.5.sp) }
                                }
                                IconButton(onClick = {
                                    scope.launch { container.api.deleteCoupon(cp.id).onSuccess { refresh() } }
                                }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Xóa", tint = palette.danger, modifier = Modifier.size(16.dp))
                                }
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
        var desc by remember { mutableStateOf("") }
        var emoji by remember { mutableStateOf("🧋") }
        val presets = listOf(
            "🧋" to "Phiếu trà sữa",
            "💆" to "Mát-xa 15 phút",
            "🕊️" to "Miễn giận 1 lần",
            "🎬" to "Chọn phim tối nay",
            "🍜" to "Nấu món em thích",
            "🤗" to "Ôm thật lâu"
        )

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Tặng Phiếu yêu thương", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Chọn nhanh:", fontSize = 12.sp, color = palette.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        presets.forEach { (em, t) ->
                            FilterChip(
                                selected = title == t,
                                onClick = { emoji = em; title = t },
                                label = { Text("$em $t", fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên phiếu") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Điều kiện / lời nhắn") })
                }
            },
            confirmButton = {
                TextButton(enabled = title.isNotBlank(), onClick = {
                    scope.launch {
                        container.api.createCoupon(title.trim(), desc.trim(), emoji)
                            .onSuccess {
                                showAdd = false
                                refresh()
                            }
                    }
                }) { Text("Tặng") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Hủy") } }
        )
    }
}
