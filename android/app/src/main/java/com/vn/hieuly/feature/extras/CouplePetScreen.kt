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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CouplePet
import com.vn.hieuly.core.model.PetLog
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.HieulyProgressBar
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
    val timeFmt = remember { SimpleDateFormat("HH:mm dd/MM", Locale.getDefault()) }

    var petState by remember { mutableStateOf(container.cachedPet) }
    var petLoading by remember { mutableStateOf(container.cachedPet == null) }
    var logs by remember { mutableStateOf(container.cachedPetLogs) }
    var activeRoom by remember { mutableStateOf(TomRoom.LIVING) }
    var activeMiniGame by remember { mutableStateOf<PetMiniGame?>(null) }

    var tempMood by remember { mutableStateOf<TomMood?>(null) }
    var floatingEmoji by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var bathBubbles by remember { mutableStateOf(false) }

    // Live interactive physics targets (read inside Canvas draw phase -> 0 recomposition lag!)
    var lookTargetX by remember { mutableFloatStateOf(0f) }
    var lookTargetY by remember { mutableFloatStateOf(0f) }
    var tiltTargetDeg by remember { mutableFloatStateOf(0f) }
    var squashTargetX by remember { mutableFloatStateOf(1f) }
    var squashTargetY by remember { mutableFloatStateOf(1f) }
    var bounce by remember { mutableStateOf(false) }

    var showLogDialog by remember { mutableStateOf(false) }
    var showWardrobe by remember { mutableStateOf(false) }
    var showBirthdays by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var sleepBlockedRoom by remember { mutableStateOf<TomRoom?>(null) }

    val petScaleState = animateFloatAsState(
        targetValue = if (bounce) 1.08f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "tomBounce"
    )
    val tiltState = animateFloatAsState(
        targetValue = tiltTargetDeg,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "tomTilt"
    )
    val squashXState = animateFloatAsState(
        targetValue = squashTargetX,
        animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium),
        label = "tomSqX"
    )
    val squashYState = animateFloatAsState(
        targetValue = squashTargetY,
        animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMedium),
        label = "tomSqY"
    )
    val lookXState = animateFloatAsState(targetValue = lookTargetX, animationSpec = spring(stiffness = Spring.StiffnessMedium), label = "lookX")
    val lookYState = animateFloatAsState(targetValue = lookTargetY, animationSpec = spring(stiffness = Spring.StiffnessMedium), label = "lookY")

    val infinite = rememberInfiniteTransition(label = "tomIdle")
    val idlePhaseState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3600, easing = LinearEasing), RepeatMode.Restart),
        label = "tomPhase"
    )
    var lastLocalActionMs by remember { mutableStateOf(0L) }

    fun refresh() {
        scope.launch {
            container.api.getPet().onSuccess { resp ->
                petState = resp.pet
                logs = resp.logs
                container.cachedPet = resp.pet
                container.cachedPetLogs = resp.logs
                petLoading = false
                WidgetStore.savePetSummary(context, resp.pet.petName, resp.pet.age, resp.pet.ageStage, resp.pet.streakDays)
                container.appScope.launch { WidgetStore.refreshPetWidgetOnly(context) }
            }.onFailure {
                petLoading = false
            }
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

    if (petState == null && petLoading) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .padding(bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            HieulyTopBar(title = "Thú cưng", onBack = onBack)
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = palette.accent, strokeWidth = 3.5.dp, modifier = Modifier.size(40.dp))
            }
        }
        return
    }

    val pet = petState ?: CouplePet()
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

    LaunchedEffect(pet.isSleeping) {
        if (pet.isSleeping) {
            activeRoom = TomRoom.BEDROOM
            activeMiniGame = null
        }
    }

    fun triggerSpring(tilt: Float, sx: Float, sy: Float, hop: Boolean = false) {
        scope.launch {
            tiltTargetDeg = tilt
            squashTargetX = sx
            squashTargetY = sy
            if (hop) bounce = true
            delay(280)
            tiltTargetDeg = 0f
            squashTargetX = 1f
            squashTargetY = 1f
            bounce = false
        }
    }

    fun performAction(
        action: String,
        emoji: String? = null,
        mood: TomMood? = null,
        itemKey: String? = null,
        score: Int? = null,
        successMsg: String? = null,
        tilt: Float = 0f,
        sx: Float = 1.06f,
        sy: Float = 0.94f,
    ) {
        scope.launch {
            lastLocalActionMs = System.currentTimeMillis()
            if (emoji != null) floatingEmoji = emoji
            if (mood != null) tempMood = mood
            if (action == "bath") bathBubbles = true
            triggerSpring(tilt, sx, sy, hop = action == "pet" || action == "tickle")
            container.api.interactPet(action = action, itemKey = itemKey, score = score)
                .onSuccess { resp ->
                    val grewUp = resp.pet.age > pet.age
                    petState = resp.pet
                    logs = resp.logs
                    container.cachedPet = resp.pet
                    container.cachedPetLogs = resp.logs
                    status = if (grewUp) {
                        "🎉 Chúc mừng sinh nhật! ${resp.pet.petName} đã lên ${resp.pet.age} tuổi (${resp.pet.ageStage})!"
                    } else {
                        successMsg
                    }
                    if (grewUp) floatingEmoji = "🎂"
                }
                .onFailure { status = it.message }
            delay(850)
            if (action == "bath") {
                delay(1000)
                bathBubbles = false
            }
            floatingEmoji = null
            tempMood = null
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
                    CompactStatPill(Modifier.weight(1f), "🎂 ${pet.age} tuổi", Color(0xFFEC4899))
                    CompactStatPill(Modifier.weight(1f), "🪙 ${pet.coins} xu", Color(0xFFD97706))
                    CompactStatPill(Modifier.weight(1f), "🔥 ${pet.streakDays} ngày", Color(0xFFF97316))
                }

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
                    HieulyProgressBar(
                        progress = ageProgress,
                        color = palette.accent,
                        height = 6.dp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val hungerCol = if (palette.isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
                    val hygieneCol = if (palette.isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
                    val happyCol = if (palette.isDark) Color(0xFFF472B6) else Color(0xFFDB2777)
                    val energyCol = if (palette.isDark) Color(0xFF34D399) else Color(0xFF059669)
                    MiniVitalMeter(Modifier.weight(1f), "No bụng", pet.hunger, hungerCol)
                    MiniVitalMeter(Modifier.weight(1f), "Sạch sẽ", pet.hygiene, hygieneCol)
                    MiniVitalMeter(Modifier.weight(1f), "Vui vẻ", pet.happiness, happyCol)
                    MiniVitalMeter(Modifier.weight(1f), "Năng lượng", pet.energy, energyCol)
                }
            }
        }

        // Big Interactive Stage (Tom Room OR Active Mini-Game!)
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 28.dp
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(23.dp))
            ) {
                val game = activeMiniGame
                if (game != null) {
                    PetMiniGameStage(
                        game = game,
                        onClose = { activeMiniGame = null },
                        onFinished = { score, title ->
                            activeMiniGame = null
                            performAction(
                                action = "minigame_reward",
                                emoji = "🏆",
                                mood = TomMood.HAPPY,
                                score = score,
                                successMsg = "$title đạt $score điểm! Đã cộng xu & XP."
                            )
                        }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(activeRoom, pet.isSleeping) {
                                detectDragGestures(
                                    onDragEnd = {
                                        lookTargetX = 0f
                                        lookTargetY = 0f
                                    },
                                    onDragCancel = {
                                        lookTargetX = 0f
                                        lookTargetY = 0f
                                    }
                                ) { change, _ ->
                                    val nx = ((change.position.x / size.width.toFloat()) - 0.5f) * 2.2f
                                    val ny = ((change.position.y / size.height.toFloat()) - 0.42f) * 2.2f
                                    lookTargetX = nx.coerceIn(-1f, 1f)
                                    lookTargetY = ny.coerceIn(-1f, 1f)
                                }
                            }
                            .pointerInput(activeRoom, pet.isSleeping) {
                                detectTapGestures { offset ->
                                    val yF = offset.y / size.height.toFloat()
                                    val xF = offset.x / size.width.toFloat()
                                    // Brief eye glance toward tap
                                    lookTargetX = ((xF - 0.5f) * 2f).coerceIn(-1f, 1f)
                                    lookTargetY = ((yF - 0.4f) * 2f).coerceIn(-1f, 1f)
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
                                            successMsg = "${pet.petName} đang tắm bọt thích mê!",
                                            tilt = -5f
                                        )
                                        else -> when {
                                            yF < 0.36f -> performAction(
                                                action = "pet",
                                                emoji = "❤️",
                                                mood = TomMood.HAPPY,
                                                successMsg = "Xoa đầu ${pet.petName} thích lắm! (+6 XP, +3 xu)",
                                                tilt = if (xF < 0.5f) -10f else 10f,
                                                sx = 1.04f,
                                                sy = 0.96f
                                            )
                                            yF < 0.56f -> performAction(
                                                action = "pet",
                                                emoji = "😺",
                                                mood = TomMood.HAPPY,
                                                successMsg = "Boop mũi ${pet.petName}! Meow~",
                                                tilt = if (xF < 0.5f) 8f else -8f,
                                                sx = 0.95f,
                                                sy = 1.06f
                                            )
                                            yF < 0.80f -> performAction(
                                                action = "tickle",
                                                emoji = "😂",
                                                mood = TomMood.LAUGH,
                                                successMsg = "Haha! Cù lét bụng ${pet.petName} cười nắc nẻ!",
                                                tilt = 5f,
                                                sx = 1.12f,
                                                sy = 0.88f
                                            )
                                            else -> performAction(
                                                action = "pet",
                                                emoji = "🐾",
                                                mood = TomMood.HAPPY,
                                                successMsg = "Chạm chân ${pet.petName} nhảy cẫng lên!",
                                                tilt = -4f,
                                                sx = 0.92f,
                                                sy = 1.10f
                                            )
                                        }
                                    }
                                }
                            }
                    ) {
                        AnimatedContent(
                            targetState = activeRoom,
                            transitionSpec = { fadeIn(tween(240)) togetherWith fadeOut(tween(180)) },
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

                        // Articulated Realistic Talking Tom (read all animated states ONLY inside draw phase!)
                        Canvas(modifier = Modifier.fillMaxSize().scale(petScaleState.value)) {
                            val phase = idlePhaseState.value
                            val bob = if (pet.isSleeping) sin(phase * 6.283f) * 3f else sin(phase * 6.283f) * 6.5f
                            drawTalkingTom(
                                fur = fur,
                                eye = eye,
                                accessoryKey = pet.accessory,
                                outfitKey = pet.outfit,
                                age = pet.age,
                                mood = effectiveMood,
                                phase = phase,
                                bobOffset = bob,
                                lookX = lookXState.value,
                                lookY = lookYState.value,
                                headTiltDeg = tiltState.value,
                                squashX = squashXState.value,
                                squashY = squashYState.value
                            )
                        }

                        // Floating room badge
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .background(Color.Black.copy(alpha = 0.32f), RoundedCornerShape(14.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "${activeRoom.emoji} ${if (activeRoom == TomRoom.GAME) "Khu Game" else "Phòng ${activeRoom.labelVi}"}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        if (pet.isSleeping && activeRoom == TomRoom.BEDROOM) {
                            Text(
                                text = "Zzz...",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFFFEF08A),
                                modifier = Modifier.align(Alignment.TopEnd).padding(end = 26.dp, top = 34.dp)
                            )
                        }

                        floatingEmoji?.let { em ->
                            Text(
                                text = em,
                                fontSize = 40.sp,
                                modifier = Modifier.align(Alignment.TopCenter).padding(top = 14.dp).alpha(0.96f)
                            )
                        }

                        val hint = when (activeRoom) {
                            TomRoom.LIVING -> "Rê tay để Tom nhìn theo • Chạm đầu / mũi / bụng / chân"
                            TomRoom.KITCHEN -> "Chọn món ở tủ lạnh bên dưới để cho ăn"
                            TomRoom.BATHROOM -> "Chạm Tom để tắm bọt sạch sẽ"
                            TomRoom.BEDROOM -> if (pet.isSleeping) "Đang ngủ hồi năng lượng..." else "Chạm để tắt đèn đi ngủ"
                            TomRoom.GAME -> "Chọn 1 trò chơi bên dưới để kiếm xu & XP!"
                        }
                        Text(
                            text = hint,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                                .background(Color.Black.copy(alpha = 0.34f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        )
                    }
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

        // Liquid Glass 5-Room Switcher (Khách | Ăn | Tắm | Ngủ | Game)
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 22.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                TomRoom.entries.forEach { room ->
                    val selected = activeRoom == room
                    val lockedBySleep = pet.isSleeping && room != TomRoom.BEDROOM
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (lockedBySleep) 0.45f else 1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (selected) palette.accent else Color.Transparent)
                            .clickable {
                                if (lockedBySleep) {
                                    sleepBlockedRoom = room
                                    status = "${pet.petName} đang ngủ! Hãy bật đèn gọi bé dậy trước nhé."
                                } else {
                                    activeRoom = room
                                    activeMiniGame = null
                                }
                            }
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(room.emoji, fontSize = 14.sp)
                            Text(
                                text = room.labelVi,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else palette.textPrimary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }

        // Room-Specific Controls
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
                        onClick = { activeRoom = TomRoom.GAME }
                    ) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Khu 4 Game", maxLines = 1, softWrap = false, fontSize = 12.5.sp)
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
                                        .background(Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.72f))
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
                    Icon(if (pet.isSleeping) Icons.Rounded.Lightbulb else Icons.Rounded.NightlightRound, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (pet.isSleeping) "Bật đèn gọi Tom dậy" else "Tắt đèn cho Tom đi ngủ", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }

            TomRoom.GAME -> {
                PetGameHubPanel(
                    energy = pet.energy,
                    onSelectGame = { selected ->
                        if (pet.energy < 15) {
                            status = "${pet.petName} đang mệt (${pet.energy}%), cho bé đi ngủ chút nhé!"
                        } else if (pet.hunger < 12) {
                            status = "${pet.petName} đói quá, sang Phòng Ăn cho bé ăn trước nhé!"
                        } else {
                            activeMiniGame = selected
                        }
                    }
                )
            }
        }
    }

    // Sleep Lock Reminder Dialog (shown when user tries to leave Bedroom while light is OFF!)
    sleepBlockedRoom?.let { targetRoom ->
        AlertDialog(
            onDismissRequest = { sleepBlockedRoom = null },
            title = { Text("${pet.petName} đang ngủ say 😴", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "Đèn phòng ngủ đang tắt nên bạn chưa thể chuyển sang ${if (targetRoom == TomRoom.GAME) "Khu Game" else "Phòng ${targetRoom.labelVi}"}.\n\nHãy bật lại đèn để gọi ${pet.petName} dậy trước nhé!",
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B)),
                    onClick = {
                        sleepBlockedRoom = null
                        activeRoom = targetRoom
                        activeMiniGame = null
                        performAction(
                            action = "sleep_toggle",
                            emoji = "☀️",
                            successMsg = "Đã bật đèn gọi ${pet.petName} dậy và chuyển phòng!"
                        )
                    }
                ) { Text("Bật đèn gọi dậy") }
            },
            dismissButton = {
                TextButton(onClick = { sleepBlockedRoom = null }) { Text("Để bé ngủ") }
            }
        )
    }

    // Care Log Dialog (top-right corner icon button)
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
                                Text("• ${log.userName} ${log.detail}", fontSize = 12.5.sp, color = palette.textPrimary, modifier = Modifier.weight(1f).padding(end = 8.dp))
                                Text(if (log.createdAt > 0L) timeFmt.format(Date(log.createdAt)) else "", fontSize = 10.5.sp, color = palette.textSecondary, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showLogDialog = false }) { Text("Đóng") } }
        )
    }

    // Rename Dialog
    if (showRenameDialog) {
        var nameDraft by remember { mutableStateOf(pet.petName) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Đặt tên cho Mèo Tom", fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(value = nameDraft, onValueChange = { nameDraft = it }, label = { Text("Tên bé mèo") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        container.api.interactPet(action = "rename", petName = nameDraft.trim().ifBlank { "Tom" })
                            .onSuccess { petState = it.pet; logs = it.logs; container.cachedPet = it.pet; container.cachedPetLogs = it.logs; showRenameDialog = false }
                    }
                }) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { showRenameDialog = false }) { Text("Hủy") } }
        )
    }

    // Birthday Milestones Dialog
    if (showBirthdays) {
        AlertDialog(
            onDismissRequest = { showBirthdays = false },
            title = { Text("Mốc sinh nhật của ${pet.petName}", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    modifier = Modifier.heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Hiện tại: ${pet.age} tuổi (${pet.ageStage}) • Ngày thứ ${pet.ageDays}", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = palette.accent)
                    TOM_BIRTHDAY_MILESTONES.forEach { m ->
                        val claimed = m.key in pet.claimedBirthdays
                        val unlocked = if (m.kind == "age") pet.age >= m.target else pet.streakDays >= m.target
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.65f), RoundedCornerShape(14.dp))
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
                                    onClick = { performAction("claim_birthday", "🎂", TomMood.HAPPY, itemKey = m.key, successMsg = "Nhận quà ${m.label} (+${m.rewardCoins} xu)!") },
                                    shape = RoundedCornerShape(12.dp)
                                ) { Text("Nhận", fontSize = 11.sp, maxLines = 1) }
                                else -> Text("Chưa mở", fontSize = 11.sp, color = palette.textSecondary, maxLines = 1)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBirthdays = false }) { Text("Đóng") } }
        )
    }

    // Wardrobe Modal (Live Preview + 5 Categories)
    if (showWardrobe) {
        var tab by remember { mutableIntStateOf(0) }
        val tabs = listOf("Lông", "Mắt", "Mũ/Kính", "Đồ", "Phòng")
        AlertDialog(
            onDismissRequest = { showWardrobe = false },
            title = {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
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
                    Box(modifier = Modifier.fillMaxWidth().height(125.dp).clip(RoundedCornerShape(18.dp))) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawTomRoom(TomRoom.LIVING, pet.roomTheme, idlePhaseState.value, isNight = false)
                        }
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawTalkingTom(fur, eye, pet.accessory, pet.outfit, pet.age, TomMood.NORMAL, idlePhaseState.value, scaleMultiplier = 0.85f)
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        tabs.forEachIndexed { idx, label ->
                            val sel = tab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (sel) palette.accent else palette.accent.copy(alpha = 0.14f))
                                    .clickable { tab = idx }
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else palette.textPrimary, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    Column(modifier = Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState())) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            when (tab) {
                                0 -> TomFur.entries.forEach { item ->
                                    WardrobeChip(item.labelVi, pet.furColor == item.key, item.price == 0 || item.key in pet.unlockedItems, item.price, dotColor = item.primary) {
                                        scope.launch { container.api.interactPet("equip", furColor = item.key).onSuccess { petState = it.pet; logs = it.logs; container.cachedPet = it.pet; container.cachedPetLogs = it.logs; status = "Đã đổi lông ${item.labelVi}!" }.onFailure { status = it.message } }
                                    }
                                }
                                1 -> TomEye.entries.forEach { item ->
                                    WardrobeChip(item.labelVi, pet.eyeColor == item.key, item.price == 0 || item.key in pet.unlockedItems, item.price, dotColor = item.irisLight) {
                                        scope.launch { container.api.interactPet("equip", eyeColor = item.key).onSuccess { petState = it.pet; logs = it.logs; container.cachedPet = it.pet; container.cachedPetLogs = it.logs; status = "Đã đổi mắt ${item.labelVi}!" }.onFailure { status = it.message } }
                                    }
                                }
                                2 -> TomAccessory.entries.forEach { item ->
                                    WardrobeChip("${item.emoji} ${item.labelVi}", pet.accessory == item.key, item.price == 0 || item.key in pet.unlockedItems, item.price) {
                                        scope.launch { container.api.interactPet("equip", accessory = item.key).onSuccess { petState = it.pet; logs = it.logs; container.cachedPet = it.pet; container.cachedPetLogs = it.logs; status = "Đã đội ${item.labelVi}!" }.onFailure { status = it.message } }
                                    }
                                }
                                3 -> TomOutfit.entries.forEach { item ->
                                    WardrobeChip("${item.emoji} ${item.labelVi}", pet.outfit == item.key, item.price == 0 || item.key in pet.unlockedItems, item.price) {
                                        scope.launch { container.api.interactPet("equip", outfit = item.key).onSuccess { petState = it.pet; logs = it.logs; container.cachedPet = it.pet; container.cachedPetLogs = it.logs; status = "Đã mặc ${item.labelVi}!" }.onFailure { status = it.message } }
                                    }
                                }
                                4 -> PetRoomTheme.entries.forEach { item ->
                                    WardrobeChip("${item.emoji} ${item.labelVi}", pet.roomTheme == item.key, item.price == 0 || item.key in pet.unlockedItems, item.price) {
                                        scope.launch { container.api.interactPet("equip", roomTheme = item.key).onSuccess { petState = it.pet; logs = it.logs; container.cachedPet = it.pet; container.cachedPetLogs = it.logs; status = "Đã đổi phòng ${item.labelVi}!" }.onFailure { status = it.message } }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showWardrobe = false }) { Text("Xong") } }
        )
    }
}

@Composable
private fun CompactStatPill(modifier: Modifier = Modifier, text: String, color: Color) {
    Box(
        modifier = modifier
            .background(color.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1, softWrap = false, textAlign = TextAlign.Center)
    }
}

@Composable
private fun MiniVitalMeter(modifier: Modifier, label: String, value: Int, color: Color) {
    val palette = LocalHlyPalette.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(label, fontSize = 10.sp, color = palette.textSecondary, maxLines = 1, softWrap = false)
        HieulyProgressBar(
            progress = (value / 100f).coerceIn(0f, 1f),
            color = color,
            height = 5.5.dp,
            trackColor = color.copy(alpha = 0.18f)
        )
        Text("$value%", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = color, maxLines = 1, softWrap = false)
    }
}

@Composable
private fun WardrobeChip(label: String, equipped: Boolean, owned: Boolean, price: Int, dotColor: Color? = null, onClick: () -> Unit) {
    val palette = LocalHlyPalette.current
    val borderCol = if (equipped) palette.accent else palette.stroke
    val bgCol = if (equipped) palette.accent.copy(alpha = 0.16f) else Color.White.copy(alpha = if (palette.isDark) 0.08f else 0.65f)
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
        Text("$label$suffix", fontSize = 11.sp, fontWeight = if (equipped) FontWeight.Bold else FontWeight.Medium, color = palette.textPrimary, maxLines = 1, softWrap = false)
    }
}
