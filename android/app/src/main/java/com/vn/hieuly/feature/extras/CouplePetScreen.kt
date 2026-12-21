package com.vn.hieuly.feature.extras

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CouplePet
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CouplePetScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)

    var pet by remember { mutableStateOf(CouplePet()) }
    var bounce by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var showRename by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (bounce) 1.15f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "petBounce"
    )

    fun refresh() {
        scope.launch { container.api.getPet().onSuccess { pet = it } }
    }

    fun doAction(action: String, msg: String) {
        scope.launch {
            bounce = true
            container.api.interactPet(action)
                .onSuccess {
                    pet = it
                    status = msg
                }
                .onFailure { status = it.message }
            delay(260)
            bounce = false
        }
    }

    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "pet_updated") refresh()
        }
    }

    val xpInLevel = pet.xp % 100
    val petLabel = when (pet.petType) {
        "dog" -> "Cún con"
        "chick" -> "Gà con"
        "plant" -> "Cây hoa"
        else -> "Mèo Mochi"
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HieulyTopBar(
            title = "Thú cưng / Cây chung",
            onBack = onBack,
            actions = {
                GlassCircleIconButton(onClick = { showRename = true }) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Đổi tên", tint = palette.accent, modifier = Modifier.size(18.dp))
                }
            }
        )

        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 28.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("${pet.petName} • $petLabel", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier
                            .background(palette.accent.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("Cấp ${pet.level}", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = palette.accent)
                    }
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFF97316).copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text("🔥 Chuỗi ${pet.streakDays} ngày", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = Color(0xFFF97316))
                    }
                }

                Spacer(Modifier.height(6.dp))
                Canvas(modifier = Modifier.size(165.dp).scale(scale)) {
                    val c = center
                    val r = size.minDimension * 0.36f
                    val bodyColor = when (pet.petType) {
                        "dog" -> Color(0xFFFCD34D)
                        "chick" -> Color(0xFFFEF08A)
                        "plant" -> Color(0xFF4ADE80)
                        else -> Color(0xFFFBCFE8)
                    }
                    if (pet.petType == "plant") {
                        drawRect(Color(0xFFD97706), topLeft = Offset(c.x - r * 0.6f, c.y + r * 0.3f), size = androidx.compose.ui.geometry.Size(r * 1.2f, r * 0.8f))
                        drawCircle(bodyColor, radius = r * 0.65f, center = Offset(c.x, c.y - r * 0.1f))
                        drawCircle(Color(0xFFF43F5E), radius = r * 0.25f, center = Offset(c.x, c.y - r * 0.65f))
                    } else {
                        if (pet.petType == "cat" || pet.petType == "dog") {
                            val earL = Path().apply {
                                moveTo(c.x - r * 0.72f, c.y - r * 0.25f)
                                lineTo(c.x - r * 0.82f, c.y - r * 1.05f)
                                lineTo(c.x - r * 0.18f, c.y - r * 0.78f)
                                close()
                            }
                            val earR = Path().apply {
                                moveTo(c.x + r * 0.72f, c.y - r * 0.25f)
                                lineTo(c.x + r * 0.82f, c.y - r * 1.05f)
                                lineTo(c.x + r * 0.18f, c.y - r * 0.78f)
                                close()
                            }
                            drawPath(earL, bodyColor)
                            drawPath(earR, bodyColor)
                        }
                        drawCircle(bodyColor, radius = r, center = c)
                        drawCircle(Color(0xFF3E3550), radius = r * 0.10f, center = Offset(c.x - r * 0.32f, c.y - r * 0.12f))
                        drawCircle(Color(0xFF3E3550), radius = r * 0.10f, center = Offset(c.x + r * 0.32f, c.y - r * 0.12f))
                        drawCircle(Color(0xFFFF8BA7).copy(alpha = 0.55f), radius = r * 0.16f, center = Offset(c.x - r * 0.54f, c.y + r * 0.14f))
                        drawCircle(Color(0xFFFF8BA7).copy(alpha = 0.55f), radius = r * 0.16f, center = Offset(c.x + r * 0.54f, c.y + r * 0.14f))
                    }
                }

                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Kinh nghiệm (XP)", fontSize = 12.sp, color = palette.textSecondary)
                        Text("$xpInLevel / 100", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.accent)
                    }
                    LinearProgressIndicator(
                        progress = { xpInLevel / 100f },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
                        color = palette.accent,
                        trackColor = palette.accent.copy(alpha = 0.18f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Độ vui vẻ", fontSize = 12.sp, color = palette.textSecondary)
                        Text("${pet.happiness}%", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                    }
                    LinearProgressIndicator(
                        progress = { (pet.happiness / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(8.dp)),
                        color = Color(0xFF10B981),
                        trackColor = Color(0xFF10B981).copy(alpha = 0.18f)
                    )
                }

                if (status != null) {
                    Text(status!!, fontSize = 12.5.sp, color = palette.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                onClick = { doAction("feed", "${pet.petName} ăn ngon quá! +25 XP 🍎") }
            ) { Text("🍎 Cho ăn") }
            Button(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF06B6D4)),
                onClick = { doAction("water", "${pet.petName} đã mát mẻ! +18 XP 💧") }
            ) { Text("💧 Tưới nước") }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                onClick = { doAction("pet", "${pet.petName} thích được vuốt ve lắm! +15 XP ❤️") }
            ) { Text("🤗 Vuốt ve") }
            OutlinedButton(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                onClick = { doAction("play", "${pet.petName} vui hết nấc! +20 XP 🎾") }
            ) { Text("🎾 Chơi cùng") }
        }
    }

    if (showRename) {
        var nameDraft by remember { mutableStateOf(pet.petName) }
        var typeDraft by remember { mutableStateOf(pet.petType) }
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Tùy chỉnh bé cưng / cây chung", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = nameDraft, onValueChange = { nameDraft = it }, label = { Text("Tên gọi") }, singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("cat" to "Mèo", "dog" to "Cún", "chick" to "Gà con", "plant" to "Cây hoa").forEach { (k, lbl) ->
                            FilterChip(selected = typeDraft == k, onClick = { typeDraft = k }, label = { Text(lbl) })
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        container.api.interactPet("rename", nameDraft.trim(), typeDraft)
                            .onSuccess {
                                pet = it
                                showRename = false
                            }
                    }
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { showRename = false }) { Text("Hủy") } }
        )
    }
}
