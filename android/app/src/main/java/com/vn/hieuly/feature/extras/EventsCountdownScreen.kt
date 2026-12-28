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
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CoupleEvent
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EventsCountdownScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()
    val today = remember { LocalDate.now() }

    var items by remember { mutableStateOf(container.cachedEvents ?: emptyList()) }
    var loading by remember { mutableStateOf(container.cachedEvents == null) }
    var showAdd by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            container.api.getEvents().onSuccess {
                items = it
                container.cachedEvents = it
                loading = false
            }.onFailure {
                loading = false
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "event_updated") refresh()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(bottom = 96.dp)
    ) {
        HieulyTopBar(
            title = "Lịch hẹn & Đếm ngược",
            onBack = onBack,
            actions = {
                GlassCircleIconButton(onClick = { showAdd = true }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Thêm sự kiện", tint = palette.accent, modifier = Modifier.size(20.dp))
                }
            }
        )

        if (loading && items.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accent, strokeWidth = 3.dp)
            }
        } else if (items.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                Text("Chưa có sự kiện nào. Nhấn dấu + để thêm sinh nhật, kỷ niệm hoặc chuyến đi!", color = palette.textSecondary, fontSize = 13.5.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(items, key = { it.id }) { ev ->
                    val target = runCatching { LocalDate.parse(ev.eventDate.take(10)) }.getOrNull()
                    val diff = target?.let { ChronoUnit.DAYS.between(today, it) } ?: 0L
                    val badgeText = when {
                        diff > 0 -> "Còn $diff ngày"
                        diff == 0L -> "Hôm nay! 🎉"
                        else -> "Đã qua ${-diff} ngày"
                    }
                    val badgeColor = when {
                        diff == 0L -> Color(0xFFF43F5E)
                        diff > 0 -> palette.accent
                        else -> palette.textSecondary
                    }
                    val typeEmoji = when (ev.eventType) {
                        "birthday" -> "🎂"
                        "anniversary" -> "💖"
                        "trip" -> "✈️"
                        else -> "📅"
                    }
                    LiquidGlassCard(cornerRadius = 22.dp, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(typeEmoji, fontSize = 26.sp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ev.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = palette.textPrimary)
                                Text(ev.eventDate, fontSize = 12.sp, color = palette.textSecondary)
                                if (ev.note.isNotBlank()) Text(ev.note, fontSize = 12.sp, color = palette.textSecondary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Box(
                                    modifier = Modifier
                                        .background(badgeColor.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(badgeText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = badgeColor)
                                }
                                IconButton(onClick = {
                                    val prev = items
                                    val optimistic = items.filterNot { it.id == ev.id }
                                    items = optimistic
                                    container.cachedEvents = optimistic
                                    scope.launch {
                                        container.api.deleteEvent(ev.id).onFailure {
                                            items = prev
                                            container.cachedEvents = prev
                                        }
                                    }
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
        var date by remember { mutableStateOf(today.plusDays(7).toString()) }
        var type by remember { mutableStateOf("date") }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Thêm sự kiện / lịch hẹn", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên sự kiện") }, singleLine = true)
                    OutlinedTextField(value = date, onValueChange = { date = it }, label = { Text("Ngày (YYYY-MM-DD)") }, singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("date" to "Hẹn hò", "anniversary" to "Kỷ niệm", "birthday" to "Sinh nhật", "trip" to "Chuyến đi").forEach { (k, lbl) ->
                            FilterChip(selected = type == k, onClick = { type = k }, label = { Text(lbl, fontSize = 11.sp) })
                        }
                    }
                    OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Ghi chú") })
                }
            },
            confirmButton = {
                TextButton(enabled = title.isNotBlank(), onClick = {
                    scope.launch {
                        container.api.addEvent(title.trim(), date.trim(), type, note.trim())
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
