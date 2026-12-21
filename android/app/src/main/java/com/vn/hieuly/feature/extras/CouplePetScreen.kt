package com.vn.hieuly.feature.extras

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.NightlightRound
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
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
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private data class FallingFish(val id: Int, val xFrac: Float, val yFrac: Float, val emoji: String)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CouplePetScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)
    val timeFmt = remember { SimpleDateFormat("HH:mm dd/MM", Locale.getDefault()) }

    var pet by remember { mutableStateOf(CouplePet()) }
    var logs by remember { mutableStateOf<List<PetLog>>(emptyList()) }
    var activeRoom by remember { mutableStateOf(TomRoom.LIVING) }
    var tempMood by remember { mutableStateOf<TomMood?>(null) }
    var bounce by remember { mutableStateOf(false) }
    var floatingEmoji by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var bathBubbles by remember { mutableStateOf(false) }

    var showLogDialog by remember { mutableStateOf(false) }
    var showWardrobe by remember { mutableStateOf(false) }
    var showBirthdays by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }

    // Mini-game: Catch Fish in Living Room
    var miniGameActive by remember { mutableStateOf(false) }
    var miniGameScore by remember { mutableIntStateOf(0) }
    var miniGameTimeLeft by remember { mutableIntStateOf(15) }
    val fishes = remember { mutableStateListOf<FallingFish>() }
    var nextFishId by remember { mutableIntStateOf(1) }

    val petScale by animateFloatAsState(
        targetValue = if (bounce) 1.09f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tomBounce"
    )
    val infinite = rememberInfiniteTransition(label = "tomIdle")
    val idlePhaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "tomPhase"
    )
    var lastLocalActionMs by remember { mutableStateOf(0L) }

    val fur = remember(pet.furColor) { TomFur.fromKey(pet.furColor) }
    val eye = remember(pet.eyeColor) { TomEye.fromKey(pet.eyeColor) }
    val hasClaimableBirthday = remember(pet.age, pet.streakDays, pet.claimedBirthdays) {
        TOM_BIRTHDAY_MILESTONES.any { m ->
            val ok = if (m.kind == "age") pet.age >= m.target else pet.streakDays >= m.target
            ok && m.key !in pet.claimedBirthdays
        }
    }

    val effectiveMood = when {
        tempMood != null -> tempMood!!
        pet.isSleeping -> TomMood.SLEEPING
        activeRoom == TomRoom.BATHROOM && bathBubbles -> TomMood.BATHING
        pet.hunger < 30 -> TomMood.HUNGRY
        pet.hygiene < 30 -> TomMood.DIRTY
        else -> TomMood.NORMAL
    }

    fun refresh() {
        scope.launch {
            container.api.getPet().onSuccess { resp ->
                pet = resp.pet
                logs = resp.logs
            }
        }
    }

    fun performAction(
        action: String,
        emoji: String? = null,
        mood: TomMood? = null,
        itemKey: String? = null,
        score: Int? = null,
        successMsg: String? = null,
    ) {
        scope.launch {
            lastLocalActionMs = System.currentTimeMillis()
            bounce = true
            if (emoji != null) floatingEmoji = emoji
            if (mood != null) tempMood = mood
            if (action == "bath") bathBubbles = true
            container.api.interactPet(action = action, itemKey = itemKey, score = score)
                .onSuccess { resp ->
                    val grewUp = resp.pet.age > pet.age
                    pet = resp.pet
                    logs = resp.logs
                    status = if (grewUp) {
                        "🎉 Chúc mừng sinh nhật! ${resp.pet.petName} đã lên ${resp.pet.age} tuổi (${resp.pet.ageStage})!"
                    } else {
                        successMsg
                    }
                    if (grewUp) floatingEmoji = "🎂"
                }
                .onFailure { status = it.message }
            delay(420)
            bounce = false
            delay(650)
            if (action == "bath") {
                delay(1100)
                bathBubbles = false
            }
            floatingEmoji = null
            tempMood = null
        }
    }

    // Mini-game loop
    LaunchedEffect(miniGameActive) {
        if (!miniGameActive) return@LaunchedEffect
        miniGameScore = 0
        miniGameTimeLeft = 15
        fishes.clear()
        val endMs = System.currentTimeMillis() + 15_000L
        var lastSpawn = 0L
        while (miniGameActive && System.currentTimeMillis() < endMs) {
            val nowMs = System.currentTimeMillis()
            miniGameTimeLeft = (((endMs - nowMs) / 1000L) + 1L).toInt().coerceIn(0, 15)
            if (nowMs - lastSpawn > 650L && fishes.size < 5) {
                lastSpawn = nowMs
                val em = if (Random.nextFloat() < 0.25f) "⭐" else "🐟"
                fishes.add(FallingFish(nextFishId++, Random.nextFloat() * 0.78f + 0.08f, 0.05f, em))
            }
            for (i in fishes.indices.reversed()) {
                val f = fishes[i]
                val ny = f.yFrac + 0.045f
                if (ny > 0.90f) fishes.removeAt(i) else fishes[i] = f.copy(yFrac = ny)
            }
            delay(80)
        }
        fishes.clear()
        val finalScore = miniGameScore
        miniGameActive = false
        if (finalScore > 0) {
            performAction(
                action = "minigame_reward",
                emoji = "🏆",
                mood = TomMood.HAPPY,
                score = finalScore,
                successMsg = "Bắt cá đạt $finalScore điểm! Thưởng xu & XP đã cộng."
            )
        } else {
            status = "Hết giờ! Lần sau bắt cá nhanh hơn nhé."
        }
    }

    LaunchedEffect(Unit) { refresh() }
    LaunchedEffect(Unit) {
        container.realtime.events.collect { env ->
            if (env.type == "pet_updated" && System.currentTimeMillis() - lastLocalActionMs > 1800L) {
                refresh()
            }
        }
    }

    val ageProgress = if (pet.xpForNextAge > 0) (pet.xpInAge.toFloat() / pet.xpForNextAge.toFloat()).coerceIn(0f, 1f) else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Top bar with Care Log, Wardrobe, Birthday milestones in top-right!
        HieulyTopBar(
            title = pet.petName,
            onBack = onBack,
            actions = {
                Box {
                    GlassCircleIconButton(onClick = { showBirthdays = true }) {
                        Icon(Icons.Rounded.Cake, contentDescription = "Sinh nhật", tint = Color(0xFFEC4899), modifier = Modifier.size(19.dp))
                    }
                    if (hasClaimableBirthday) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(9.dp)
                                .background(Color(0xFFEF4444), CircleShape)
                                .border(1.dp, Color.White, CircleShape)
                        )
                    }
                }
                GlassCircleIconButton(onClick = { showWardrobe = true }) {
                    Icon(Icons.Rounded.Checkroom, contentDescription = "Tủ đồ", tint = palette.accent, modifier = Modifier.size(19.dp))
                }
                GlassCircleIconButton(onClick = { showLogDialog = true }) {
                    Icon(Icons.Rounded.History, contentDescription = "Nhật ký chăm sóc", tint = palette.textPrimary, modifier = Modifier.size(19.dp))
                }
            }
        )

        // Evenly aligned single-line header metrics (ZERO wrapping!)
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 22.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompactStatPill(
                        modifier = Modifier.weight(1f),
                        text = "🎂 ${pet.age} tuổi",
                        color = Color(0xFFEC4899)
                    )
                    CompactStatPill(
                        modifier = Modifier.weight(1f),
                        text = "🪙 ${pet.coins} xu",
                        color = Color(0xFFD97706)
                    )
                    CompactStatPill(
                        modifier = Modifier.weight(1f),
                        text = "🔥 ${pet.streakDays} ngày",
                        color = Color(0xFFF97316)
                    )
                }

                // Growth stage & XP bar
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${pet.ageStage} • Ngày thứ ${pet.ageDays}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable { showRenameDialog = true }
                        )
                        Text(
                            text = "${pet.xpInAge}/${pet.xpForNextAge} XP",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    LinearProgressIndicator(
                        progress = { ageProgress },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(6.dp)),
                        color = palette.accent,
                        trackColor = palette.accent.copy(alpha = 0.16f)
                    )
                }

                // 4-column evenly aligned vital meters
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniVitalMeter(Modifier.weight(1f), "No bụng", pet.hunger, Color(0xFFF59E0B))
                    MiniVitalMeter(Modifier.weight(1f), "Sạch sẽ", pet.hygiene, Color(0xFF06B6D4))
                    MiniVitalMeter(Modifier.weight(1f), "Vui vẻ", pet.happiness, Color(0xFFEC4899))
                    MiniVitalMeter(Modifier.weight(1f), "Năng lượng", pet.energy, Color(0xFF10B981))
                }
            }
        }

        // Big Interactive My Talking Tom Room Stage
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 28.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(295.dp)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(23.dp))
                    .clickable(enabled = !miniGameActive) {
                        when (activeRoom) {
                            TomRoom.BEDROOM -> performAction(
                                action = "sleep_toggle",
                                emoji = if (pet.isSleeping) "☀️" else "😴",
                                successMsg = if (pet.isSleeping) "Đã bật đèn gọi ${pet.petName} dậy!" else "Đã tắt đèn ru ${pet.petName} ngủ..."
                            )
                            TomRoom.BATHROOM -> performAction(
                                action = "bath",
                                emoji = "🫧",
                                mood = TomMood.BATHING,
                                successMsg = "${pet.petName} đang tắm bọt thích mê!"
                            )
                            else -> {
                                val tickle = Random.nextBoolean()
                                performAction(
                                    action = if (tickle) "tickle" else "pet",
                                    emoji = if (tickle) "😂" else "❤️",
                                    mood = if (tickle) TomMood.LAUGH else TomMood.HAPPY,
                                    successMsg = if (tickle) "Haha! ${pet.petName} bị cù lét cười nắc nẻ!" else "${pet.petName} rất thích được vuốt ve!"
                                )
                            }
                        }
                    }
            ) {
                AnimatedContent(
                    targetState = activeRoom,
                    transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
                    label = "roomTransition"
                ) { room ->
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawTomRoom(
                            room = room,
                            themeKey = pet.roomTheme,
                            phase = idlePhaseState.value,
                            isNight = pet.isSleeping && room == TomRoom.BEDROOM,
                            showBubbles = room == TomRoom.BATHROOM && (bathBubbles || pet.hygiene < 40)
                        )
                    }
                }

                // Talking Tom Character (scales up visually as age grows!)
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .scale(petScale)
                ) {
                    val phase = idlePhaseState.value
                    val bob = if (pet.isSleeping) sin(phase * 6.283f) * 3f else sin(phase * 6.283f) * 7f
                    drawTalkingTom(
                        fur = fur,
                        eye = eye,
                        accessoryKey = pet.accessory,
                        outfitKey = pet.outfit,
                        age = pet.age,
                        mood = effectiveMood,
                        phase = phase,
                        bobOffset = bob
                    )
                }

                // Floating room badge (top-left)
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(10.dp)
                        .background(Color.Black.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${activeRoom.emoji} Phòng ${activeRoom.labelVi}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                // Sleep Zzz floating indicator
                if (pet.isSleeping && activeRoom == TomRoom.BEDROOM) {
                    Text(
                        text = "Zzz...",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFFEF08A),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 26.dp, top = 34.dp)
                    )
                }

                // Mini-game overlay (Catch Falling Fish!)
                if (miniGameActive) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xFF0F172A).copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            CompactStatPill(text = "🎯 $miniGameScore", color = Color(0xFF10B981))
                            CompactStatPill(text = "⏱️ ${miniGameTimeLeft}s", color = Color(0xFFF59E0B))
                        }
                        fishes.toList().forEach { f ->
                            Text(
                                text = f.emoji,
                                fontSize = 30.sp,
                                modifier = Modifier
                                    .offset {
                                        IntOffset(
                                            (f.xFrac * 280.dp.toPx()).roundToInt(),
                                            (f.yFrac * 240.dp.toPx()).roundToInt()
                                        )
                                    }
                                    .clickable {
                                        if (fishes.removeAll { it.id == f.id }) {
                                            miniGameScore += if (f.emoji == "⭐") 3 else 1
                                        }
                                    }
                            )
                        }
                    }
                }

                // Floating reaction emoji
                floatingEmoji?.let { em ->
                    Text(
                        text = em,
                        fontSize = 40.sp,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp)
                            .alpha(0.96f)
                    )
                }

                // Compact room hint pill at bottom
                if (!miniGameActive) {
                    val hint = when (activeRoom) {
                        TomRoom.LIVING -> "Chạm Tom để vuốt ve hoặc cù lét"
                        TomRoom.KITCHEN -> "Chọn món ở tủ lạnh bên dưới để cho ăn"
                        TomRoom.BATHROOM -> "Chạm Tom để tắm bọt sạch sẽ"
                        TomRoom.BEDROOM -> if (pet.isSleeping) "Đang ngủ hồi năng lượng..." else "Chạm để tắt đèn đi ngủ"
                    }
                    Text(
                        text = hint,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 8.dp)
                            .background(Color.Black.copy(alpha = 0.30f), RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        }

        if (status != null) {
            Text(
                text = status!!,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = palette.accent,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
        }

        // Liquid Glass 4-Room Switcher (My Talking Tom style!)
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 22.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TomRoom.entries.forEach { room ->
                    val selected = activeRoom == room
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(17.dp))
                            .background(if (selected) palette.accent else Color.Transparent)
                            .clickable {
                                activeRoom = room
                                miniGameActive = false
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${room.emoji} ${room.labelVi}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else palette.textPrimary,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Room-Specific Action Deck
        when (activeRoom) {
            TomRoom.LIVING -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        onClick = {
                            if (pet.energy < 15) {
                                status = "${pet.petName} mệt rồi, sang Phòng ngủ tắt đèn cho bé nhé!"
                            } else {
                                miniGameActive = true
                            }
                        }
                    ) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Bắt cá kiếm xu", maxLines = 1, softWrap = false, fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        onClick = { showWardrobe = true }
                    ) {
                        Icon(Icons.Rounded.Checkroom, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Tủ đồ Tom", maxLines = 1, softWrap = false, fontSize = 12.5.sp)
                    }
                }
            }

            TomRoom.KITCHEN -> {
                LiquidGlassCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    cornerRadius = 22.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "Tủ lạnh & Bàn ăn (chạm để cho ăn / mua)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TomFood.entries.forEach { food ->
                                val qty = pet.pantry[food.key] ?: 0
                                Column(
                                    modifier = Modifier
                                        .width(86.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.65f))
                                        .border(1.dp, if (qty > 0) palette.accent.copy(alpha = 0.5f) else palette.stroke, RoundedCornerShape(16.dp))
                                        .clickable {
                                            performAction(
                                                action = "feed",
                                                emoji = food.emoji,
                                                mood = TomMood.EATING,
                                                itemKey = food.key,
                                                successMsg = "Măm măm ${food.labelVi}! (+${food.xp} XP, +${food.hunger} no)"
                                            )
                                        }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(food.emoji, fontSize = 24.sp)
                                    Text(food.labelVi, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary, maxLines = 1, softWrap = false)
                                    Text(
                                        text = if (qty > 0) "Có x$qty" else "🪙 ${food.price}",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (qty > 0) Color(0xFF10B981) else Color(0xFFD97706),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            }

            TomRoom.BATHROOM -> {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF06B6D4)),
                        onClick = {
                            performAction(
                                action = "bath",
                                emoji = "🫧",
                                mood = TomMood.BATHING,
                                successMsg = "${pet.petName} sạch bóng thơm tho! (+22 XP, +8 xu)"
                            )
                        }
                    ) { Text("🫧 Tắm bọt (+38)", maxLines = 1, softWrap = false, fontSize = 12.5.sp) }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        onClick = {
                            performAction(
                                action = "rinse",
                                emoji = "💧",
                                mood = TomMood.HAPPY,
                                successMsg = "Đã rửa mặt nhanh cho ${pet.petName}! (+10 XP)"
                            )
                        }
                    ) { Text("💧 Rửa mặt (+18)", maxLines = 1, softWrap = false, fontSize = 12.5.sp) }
                }
            }

            TomRoom.BEDROOM -> {
                Button(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(48.dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (pet.isSleeping) Color(0xFFF59E0B) else Color(0xFF312E81)
                    ),
                    onClick = {
                        performAction(
                            action = "sleep_toggle",
                            emoji = if (pet.isSleeping) "☀️" else "🌙",
                            successMsg = if (pet.isSleeping) "Đã bật đèn! ${pet.petName} tỉnh dậy rồi." else "Đã tắt đèn! ${pet.petName} đang ngủ hồi năng lượng..."
                        )
                    }
                ) {
                    Icon(
                        if (pet.isSleeping) Icons.Rounded.Lightbulb else Icons.Rounded.NightlightRound,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (pet.isSleeping) "Bật đèn gọi Tom dậy" else "Tắt đèn cho Tom đi ngủ",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }

    // 1. Care Log Modal (Moved to top-right corner icon button!)
    if (showLogDialog) {
        AlertDialog(
            onDismissRequest = { showLogDialog = false },
            title = { Text("Nhật ký chăm sóc", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (logs.isEmpty()) {
                        Text("Chưa có hoạt động nào. Hai bạn hãy chăm Tom nhé!", fontSize = 13.sp, color = palette.textSecondary)
                    } else {
                        logs.forEach { log ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "• ${log.userName} ${log.detail}",
                                    fontSize = 12.5.sp,
                                    color = palette.textPrimary,
                                    modifier = Modifier.weight(1f).padding(end = 8.dp)
                                )
                                Text(
                                    text = if (log.createdAt > 0L) timeFmt.format(Date(log.createdAt)) else "",
                                    fontSize = 10.5.sp,
                                    color = palette.textSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLogDialog = false }) { Text("Đóng") }
            }
        )
    }

    // 2. Rename Dialog
    if (showRenameDialog) {
        var nameDraft by remember { mutableStateOf(pet.petName) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Đặt tên cho Mèo Tom", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = nameDraft,
                    onValueChange = { nameDraft = it },
                    label = { Text("Tên bé mèo") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        container.api.interactPet(action = "rename", petName = nameDraft.trim().ifBlank { "Tom" })
                            .onSuccess {
                                pet = it.pet
                                logs = it.logs
                                showRenameDialog = false
                            }
                    }
                }) { Text("Lưu") }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Hủy") }
            }
        )
    }

    // 3. Birthday Milestones Dialog
    if (showBirthdays) {
        AlertDialog(
            onDismissRequest = { showBirthdays = false },
            title = { Text("Mốc sinh nhật của ${pet.petName}", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "Hiện tại: ${pet.age} tuổi (${pet.ageStage}) • Ngày thứ ${pet.ageDays}",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.accent
                    )
                    TOM_BIRTHDAY_MILESTONES.forEach { m ->
                        val claimed = m.key in pet.claimedBirthdays
                        val unlocked = if (m.kind == "age") pet.age >= m.target else pet.streakDays >= m.target
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.55f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("🎂 ${m.label}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = palette.textPrimary)
                                Text("${m.desc} • +${m.rewardCoins} xu", fontSize = 11.sp, color = palette.textSecondary)
                            }
                            when {
                                claimed -> Text("Đã nhận ✓", fontSize = 11.sp, color = Color(0xFF10B981), fontWeight = FontWeight.Bold, maxLines = 1)
                                unlocked -> Button(
                                    onClick = {
                                        performAction("claim_birthday", "🎂", TomMood.HAPPY, itemKey = m.key, successMsg = "Nhận quà ${m.label} (+${m.rewardCoins} xu)!")
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Nhận", fontSize = 11.sp, maxLines = 1) }
                                else -> Text("Chưa mở", fontSize = 11.sp, color = palette.textSecondary, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBirthdays = false }) { Text("Đóng") }
            }
        )
    }

    // 4. My Talking Tom Wardrobe Modal (Live Preview + 5 Categories!)
    if (showWardrobe) {
        var tab by remember { mutableIntStateOf(0) }
        val tabs = listOf("Lông", "Mắt", "Mũ/Kính", "Đồ", "Phòng")
        AlertDialog(
            onDismissRequest = { showWardrobe = false },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Tủ đồ Mèo Tom", fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    CompactStatPill(text = "🪙 ${pet.coins} xu", color = Color(0xFFD97706))
                }
            },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 460.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Live miniature preview
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(125.dp)
                            .clip(RoundedCornerShape(18.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawTomRoom(TomRoom.LIVING, pet.roomTheme, idlePhaseState.value, isNight = false)
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawTalkingTom(
                                fur = fur,
                                eye = eye,
                                accessoryKey = pet.accessory,
                                outfitKey = pet.outfit,
                                age = pet.age,
                                mood = TomMood.NORMAL,
                                phase = idlePhaseState.value,
                                scaleMultiplier = 0.85f
                            )
                        }
                    }

                    // Category tabs
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabs.forEachIndexed { idx, label ->
                            val sel = tab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) palette.accent else palette.accent.copy(alpha = 0.12f))
                                    .clickable { tab = idx }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    label,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (sel) Color.White else palette.textPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Category items
                    Column(
                        modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            when (tab) {
                                0 -> TomFur.entries.forEach { item ->
                                    val owned = item.price == 0 || item.key in pet.unlockedItems
                                    val eq = pet.furColor == item.key
                                    WardrobeChip(item.labelVi, eq, owned, item.price, dotColor = item.primary) {
                                        scope.launch {
                                            container.api.interactPet("equip", furColor = item.key)
                                                .onSuccess { pet = it.pet; logs = it.logs; status = "Đã đổi lông ${item.labelVi}!" }
                                                .onFailure { status = it.message }
                                        }
                                    }
                                }
                                1 -> TomEye.entries.forEach { item ->
                                    val owned = item.price == 0 || item.key in pet.unlockedItems
                                    val eq = pet.eyeColor == item.key
                                    WardrobeChip(item.labelVi, eq, owned, item.price, dotColor = item.irisLight) {
                                        scope.launch {
                                            container.api.interactPet("equip", eyeColor = item.key)
                                                .onSuccess { pet = it.pet; logs = it.logs; status = "Đã đổi mắt ${item.labelVi}!" }
                                                .onFailure { status = it.message }
                                        }
                                    }
                                }
                                2 -> TomAccessory.entries.forEach { item ->
                                    val owned = item.price == 0 || item.key in pet.unlockedItems
                                    val eq = pet.accessory == item.key
                                    WardrobeChip("${item.emoji} ${item.labelVi}", eq, owned, item.price) {
                                        scope.launch {
                                            container.api.interactPet("equip", accessory = item.key)
                                                .onSuccess { pet = it.pet; logs = it.logs; status = "Đã đội ${item.labelVi}!" }
                                                .onFailure { status = it.message }
                                        }
                                    }
                                }
                                3 -> TomOutfit.entries.forEach { item ->
                                    val owned = item.price == 0 || item.key in pet.unlockedItems
                                    val eq = pet.outfit == item.key
                                    WardrobeChip("${item.emoji} ${item.labelVi}", eq, owned, item.price) {
                                        scope.launch {
                                            container.api.interactPet("equip", outfit = item.key)
                                                .onSuccess { pet = it.pet; logs = it.logs; status = "Đã mặc ${item.labelVi}!" }
                                                .onFailure { status = it.message }
                                        }
                                    }
                                }
                                4 -> PetRoomTheme.entries.forEach { item ->
                                    val owned = item.price == 0 || item.key in pet.unlockedItems
                                    val eq = pet.roomTheme == item.key
                                    WardrobeChip("${item.emoji} ${item.labelVi}", eq, owned, item.price) {
                                        scope.launch {
                                            container.api.interactPet("equip", roomTheme = item.key)
                                                .onSuccess { pet = it.pet; logs = it.logs; status = "Đã đổi phòng ${item.labelVi}!" }
                                                .onFailure { status = it.message }
                                        }
                                    }
                                }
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
private fun CompactStatPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(color.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            softWrap = false,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun MiniVitalMeter(
    modifier: Modifier,
    label: String,
    value: Int,
    color: Color,
) {
    val palette = LocalHlyPalette.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = palette.textSecondary,
            maxLines = 1,
            softWrap = false
        )
        LinearProgressIndicator(
            progress = { (value / 100f).coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(5.5.dp).clip(RoundedCornerShape(6.dp)),
            color = color,
            trackColor = color.copy(alpha = 0.18f)
        )
        Text(
            text = "$value%",
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun WardrobeChip(
    label: String,
    equipped: Boolean,
    owned: Boolean,
    price: Int,
    dotColor: Color? = null,
    onClick: () -> Unit,
) {
    val palette = LocalHlyPalette.current
    val borderCol = if (equipped) palette.accent else palette.stroke
    val bgCol = if (equipped) palette.accent.copy(alpha = 0.16f) else Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.6f)
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgCol)
            .border(if (equipped) 1.5.dp else 1.dp, borderCol, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (dotColor != null) {
            Box(modifier = Modifier.size(12.dp).background(dotColor, CircleShape).border(1.dp, Color.White, CircleShape))
        }
        val suffix = when {
            equipped -> " ✓"
            owned -> ""
            else -> " ($price)"
        }
        Text(
            text = "$label$suffix",
            fontSize = 11.sp,
            fontWeight = if (equipped) FontWeight.Bold else FontWeight.Medium,
            color = palette.textPrimary,
            maxLines = 1,
            softWrap = false
        )
    }
}
