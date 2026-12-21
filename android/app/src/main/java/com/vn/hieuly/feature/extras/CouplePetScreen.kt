package com.vn.hieuly.feature.extras

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CouplePet
import com.vn.hieuly.core.model.PetLog
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CouplePetScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)
    val timeFmt = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }

    var pet by remember { mutableStateOf(CouplePet()) }
    var logs by remember { mutableStateOf<List<PetLog>>(emptyList()) }
    var bounce by remember { mutableStateOf(false) }
    var floatingEmoji by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var showGallery by remember { mutableStateOf(false) }
    var showWardrobe by remember { mutableStateOf(false) }

    val scale by animateFloatAsState(
        targetValue = if (bounce) 1.14f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "petBounce"
    )
    val infinite = rememberInfiniteTransition(label = "petIdle")
    val idlePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "petPhase"
    )

    val species = remember(pet.petType) { PetSpecies.fromKey(pet.petType) }
    val evolutionTitle = when {
        pet.level >= 10 -> "Hoàng gia 👑"
        pet.level >= 6 -> "Trưởng thành ✨"
        pet.level >= 3 -> "Bé con năng động"
        else -> "Mầm non dễ thương"
    }

    fun refresh() {
        scope.launch {
            container.api.getPet().onSuccess { resp ->
                pet = resp.pet
                logs = resp.logs
            }
        }
    }

    fun doAction(action: String, emoji: String, msg: String) {
        scope.launch {
            bounce = true
            floatingEmoji = emoji
            container.api.interactPet(action)
                .onSuccess { resp ->
                    pet = resp.pet
                    logs = resp.logs
                    status = msg
                }
                .onFailure { status = it.message }
            delay(360)
            bounce = false
            delay(450)
            floatingEmoji = null
        }
    }

    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "pet_updated") refresh()
        }
    }

    val xpInLevel = pet.xp % 100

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
            title = "Thú cưng của hai đứa",
            onBack = onBack,
            actions = {
                GlassCircleIconButton(onClick = { showWardrobe = true }) {
                    Icon(Icons.Rounded.Checkroom, contentDescription = "Tủ đồ & Phòng", tint = Color(0xFFEC4899), modifier = Modifier.size(19.dp))
                }
                GlassCircleIconButton(onClick = { showGallery = true }) {
                    Icon(Icons.Rounded.Pets, contentDescription = "Đổi mẫu thú cưng", tint = palette.accent, modifier = Modifier.size(19.dp))
                }
            }
        )

        // Hero Interactive Pet Stage
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 28.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(pet.petName, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = palette.textPrimary)
                        Text("${species.labelVi} • $evolutionTitle", fontSize = 12.sp, color = palette.textSecondary)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PetBadge("Lv.${pet.level}", palette.accent)
                        PetBadge("🪙 ${pet.coins}", Color(0xFFD97706))
                        PetBadge("🔥 ${pet.streakDays}", Color(0xFFF97316))
                    }
                }

                // Cozy Room + Live Animated Pet Canvas
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(235.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable {
                            doAction("pet", "❤️", "${pet.petName} thích được vuốt ve lắm! (+12 XP, +6 xu)")
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawPetRoomBackground(pet.roomTheme, idlePhase)
                    }
                    Canvas(
                        modifier = Modifier
                            .size(190.dp)
                            .scale(scale)
                    ) {
                        val bob = sin(idlePhase * 6.283f) * 8f
                        drawKawaiiPet(
                            species = species,
                            accessoryKey = pet.accessory,
                            level = pet.level,
                            happy = pet.happiness >= 40,
                            bobOffset = bob
                        )
                    }
                    floatingEmoji?.let { em ->
                        Text(
                            text = em,
                            fontSize = 36.sp,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .offset(y = 18.dp)
                                .alpha(0.95f)
                        )
                    }
                    Text(
                        text = "Chạm vào bé để vuốt ve",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (pet.roomTheme == "starry") Color.White.copy(alpha = 0.85f) else Color(0xFF3E3550).copy(alpha = 0.72f),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                    )
                }

                if (status != null) {
                    Text(status!!, fontSize = 12.5.sp, color = palette.accent, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                }

                // 4 Live Status Bars
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    PetMeter("Kinh nghiệm (XP)", "$xpInLevel/100", xpInLevel / 100f, palette.accent)
                    PetMeter("No bụng", "${pet.hunger}%", pet.hunger / 100f, Color(0xFFF59E0B))
                    PetMeter("Vui vẻ", "${pet.happiness}%", pet.happiness / 100f, Color(0xFFEC4899))
                    PetMeter("Năng lượng", "${pet.energy}%", pet.energy / 100f, Color(0xFF10B981))
                }
            }
        }

        // 6 Care Action Grid (2x3)
        val actions = listOf(
            Triple("feed", "🍎", "Cho ăn" to "+22 XP • +10 xu"),
            Triple("bath", "🛁", "Tắm rửa" to "+18 XP • +8 xu"),
            Triple("play", "🎾", "Chơi đùa" to "+25 XP • +12 xu"),
            Triple("sleep", "😴", "Ru ngủ" to "+30 năng lượng"),
            Triple("pet", "🤗", "Vuốt ve" to "+12 XP • +6 xu"),
            Triple("treat", "🍬", "Kẹo đặc biệt" to "-25 xu • +45 XP"),
        )
        actions.chunked(2).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { (key, emoji, labels) ->
                    val (title, sub) = labels
                    LiquidGlassCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 20.dp,
                        onClick = {
                            val msg = when (key) {
                                "feed" -> "${pet.petName} ăn ngon quá! (+22 XP, +10 xu)"
                                "bath" -> "${pet.petName} thơm tho sạch sẽ rồi! (+18 XP)"
                                "play" -> "${pet.petName} vui hết nấc! (+25 XP, +12 xu)"
                                "sleep" -> "${pet.petName} đang ngủ say sưa... (+30 năng lượng)"
                                "treat" -> "Măm măm! ${pet.petName} mê kẹo lắm! (+45 XP)"
                                else -> "${pet.petName} cọ đầu vào tay bạn! (+12 XP)"
                            }
                            doAction(key, emoji, msg)
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(emoji, fontSize = 22.sp)
                            Column {
                                Text(title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = palette.textPrimary)
                                Text(sub, fontSize = 10.5.sp, color = palette.textSecondary)
                            }
                        }
                    }
                }
            }
        }

        // Quick Gallery & Wardrobe Buttons
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                onClick = { showGallery = true }
            ) { Text("🐾 Đổi 8 mẫu bé") }
            OutlinedButton(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(20.dp),
                onClick = { showWardrobe = true }
            ) { Text("🎀 Tủ đồ & Phòng") }
        }

        // Recent Care Activity Log
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 24.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Nhật ký chăm sóc chung", fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = palette.textPrimary)
                if (logs.isEmpty()) {
                    Text("Chưa có hoạt động nào. Hai bạn hãy chăm bé ngay nhé!", fontSize = 12.5.sp, color = palette.textSecondary)
                } else {
                    logs.take(10).forEach { log ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "• ${log.userName} ${log.detail}",
                                fontSize = 12.sp,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            )
                            Text(
                                text = if (log.createdAt > 0L) timeFmt.format(Date(log.createdAt)) else "",
                                fontSize = 11.sp,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }

    // Visual Pet Gallery Dialog (All 8 cute illustrated pets!)
    if (showGallery) {
        var nameDraft by remember { mutableStateOf(pet.petName) }
        var pickedSpecies by remember { mutableStateOf(species) }

        AlertDialog(
            onDismissRequest = { showGallery = false },
            title = { Text("Chọn mẫu thú cưng (8 mẫu)", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = nameDraft,
                        onValueChange = { nameDraft = it },
                        label = { Text("Đặt tên cho bé") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    PetSpecies.entries.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { sp ->
                                val selected = pickedSpecies == sp
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(
                                            if (selected) palette.accent.copy(alpha = 0.16f) else Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.55f),
                                            RoundedCornerShape(16.dp)
                                        )
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) palette.accent else palette.stroke,
                                            shape = RoundedCornerShape(16.dp)
                                        )
                                        .clickable { pickedSpecies = sp }
                                        .padding(8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Canvas(modifier = Modifier.size(64.dp)) {
                                        drawKawaiiPet(sp, pet.accessory, level = 1, happy = true, scaleFactor = 1.08f)
                                    }
                                    Text(sp.labelVi, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary, textAlign = TextAlign.Center)
                                    Text(sp.subtitleVi, fontSize = 10.sp, color = palette.textSecondary, textAlign = TextAlign.Center, lineHeight = 12.sp)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        container.api.interactPet(
                            action = "rename",
                            petName = nameDraft.trim().ifBlank { "Mochi" },
                            petType = pickedSpecies.key
                        ).onSuccess { resp ->
                            pet = resp.pet
                            logs = resp.logs
                            showGallery = false
                            status = "Đã chào đón bé ${resp.pet.petName} (${pickedSpecies.labelVi})!"
                        }
                    }
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { showGallery = false }) { Text("Hủy") } }
        )
    }

    // Wardrobe & Room Theme Shop Dialog
    if (showWardrobe) {
        AlertDialog(
            onDismissRequest = { showWardrobe = false },
            title = { Text("Tủ đồ & Phòng (🪙 ${pet.coins} xu)", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 440.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Phụ kiện cho bé", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = palette.accent)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PetAccessory.entries.forEach { acc ->
                            val owned = acc.price == 0 || acc.key in pet.unlockedItems
                            val equipped = pet.accessory == acc.key
                            OutlinedButton(
                                shape = RoundedCornerShape(16.dp),
                                onClick = {
                                    scope.launch {
                                        container.api.interactPet("equip", accessory = acc.key)
                                            .onSuccess { resp ->
                                                pet = resp.pet
                                                logs = resp.logs
                                                status = "Đã đeo ${acc.labelVi}!"
                                            }
                                            .onFailure { status = it.message }
                                    }
                                }
                            ) {
                                Text(
                                    text = when {
                                        equipped -> "${acc.emoji} ${acc.labelVi} ✓"
                                        owned -> "${acc.emoji} ${acc.labelVi}"
                                        else -> "${acc.emoji} ${acc.labelVi} (${acc.price} xu)"
                                    },
                                    fontSize = 11.5.sp,
                                    fontWeight = if (equipped) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))
                    Text("Chủ đề phòng", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = palette.accent)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PetRoomTheme.entries.forEach { room ->
                            val owned = room.price == 0 || room.key in pet.unlockedItems
                            val equipped = pet.roomTheme == room.key
                            OutlinedButton(
                                shape = RoundedCornerShape(16.dp),
                                onClick = {
                                    scope.launch {
                                        container.api.interactPet("equip", roomTheme = room.key)
                                            .onSuccess { resp ->
                                                pet = resp.pet
                                                logs = resp.logs
                                                status = "Đã đổi sang ${room.labelVi}!"
                                            }
                                            .onFailure { status = it.message }
                                    }
                                }
                            ) {
                                Text(
                                    text = when {
                                        equipped -> "${room.emoji} ${room.labelVi} ✓"
                                        owned -> "${room.emoji} ${room.labelVi}"
                                        else -> "${room.emoji} ${room.labelVi} (${room.price} xu)"
                                    },
                                    fontSize = 11.5.sp,
                                    fontWeight = if (equipped) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showWardrobe = false }) { Text("Xong") }
            }
        )
    }
}

@Composable
private fun PetBadge(text: String, color: Color) {
    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = color)
    }
}

@Composable
private fun PetMeter(label: String, valueText: String, progress: Float, color: Color) {
    val palette = LocalHlyPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 11.5.sp, color = palette.textSecondary)
            Text(valueText, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = color)
        }
        LinearProgressIndicator(
            progress = { progress.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(7.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.16f)
        )
    }
}
