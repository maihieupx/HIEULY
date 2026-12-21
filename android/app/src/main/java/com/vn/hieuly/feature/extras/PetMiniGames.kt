package com.vn.hieuly.feature.extras

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.LiquidGlassCard
import kotlinx.coroutines.delay
import kotlin.math.roundToInt
import kotlin.random.Random

enum class PetMiniGame(
    val key: String,
    val title: String,
    val emoji: String,
    val desc: String,
    val color: Color,
) {
    FISH_CATCH("fish", "Bắt cá", "🐟", "Hứng cá & sao vàng, né xương cá", Color(0xFF0EA5E9)),
    BUBBLE_POP("bubble", "Nổ bóng", "🫧", "Chạm vỡ thật nhiều bong bóng trong 20s", Color(0xFF8B5CF6)),
    MEMORY("memory", "Ghép hình", "🧠", "Lật thẻ tìm 6 cặp món yêu thích", Color(0xFFEC4899)),
    WHACK_MOUSE("mouse", "Bắt chuột", "🐭", "Đập nhanh chuột trồi lên, né bom 💣", Color(0xFFF59E0B)),
}

@Composable
fun PetGameHubPanel(
    energy: Int,
    onSelectGame: (PetMiniGame) -> Unit,
) {
    val palette = LocalHlyPalette.current
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (energy < 15) {
            Text(
                text = "⚠️ Tom hơi mệt (${energy}%). Cho bé ngủ chút ở phòng Ngủ trước khi chơi nhé!",
                fontSize = 11.5.sp,
                color = Color(0xFFF59E0B),
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
        PetMiniGame.entries.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { game ->
                    LiquidGlassCard(
                        modifier = Modifier.weight(1f),
                        cornerRadius = 20.dp,
                        onClick = { onSelectGame(game) }
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .background(game.color.copy(alpha = 0.20f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(game.emoji, fontSize = 16.sp)
                                }
                                Text(
                                    text = game.title,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Text(
                                text = game.desc,
                                fontSize = 10.5.sp,
                                color = palette.textSecondary,
                                lineHeight = 13.sp,
                                maxLines = 2
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PetMiniGameStage(
    game: PetMiniGame,
    onClose: () -> Unit,
    onFinished: (score: Int, gameTitle: String) -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    when (game) {
                        PetMiniGame.FISH_CATCH -> listOf(Color(0xFF0C4A6E), Color(0xFF0369A1))
                        PetMiniGame.BUBBLE_POP -> listOf(Color(0xFF312E81), Color(0xFF5B21B6))
                        PetMiniGame.MEMORY -> listOf(Color(0xFF4A1D42), Color(0xFF831843))
                        PetMiniGame.WHACK_MOUSE -> listOf(Color(0xFF422006), Color(0xFF713F12))
                    }
                )
            )
    ) {
        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .size(30.dp)
                .background(Color.Black.copy(alpha = 0.35f), CircleShape)
        ) {
            Icon(Icons.Rounded.Close, contentDescription = "Thoát", tint = Color.White, modifier = Modifier.size(16.dp))
        }

        when (game) {
            PetMiniGame.FISH_CATCH -> FishCatchGame { score -> onFinished(score, game.title) }
            PetMiniGame.BUBBLE_POP -> BubblePopGame { score -> onFinished(score, game.title) }
            PetMiniGame.MEMORY -> MemoryMatchGame { score -> onFinished(score, game.title) }
            PetMiniGame.WHACK_MOUSE -> WhackMouseGame { score -> onFinished(score, game.title) }
        }
    }
}

@Composable
private fun GameHud(score: Int, info: String, extra: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 44.dp, end = 10.dp, top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (extra != null) HudChip(extra, Color(0xFFEF4444))
        HudChip("🎯 $score", Color(0xFF10B981))
        HudChip(info, Color(0xFFF59E0B))
    }
}

@Composable
private fun HudChip(text: String, bg: Color) {
    Box(
        modifier = Modifier
            .background(bg.copy(alpha = 0.85f), RoundedCornerShape(12.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, softWrap = false)
    }
}

// ---------- Game 1: Fish Catch ----------
private data class FallingItem(val id: Int, val x: Float, val y: Float, val emoji: String, val speed: Float)

@Composable
private fun FishCatchGame(onFinish: (Int) -> Unit) {
    val items = remember { mutableStateListOf<FallingItem>() }
    var score by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var timeLeft by remember { mutableIntStateOf(20) }
    var nextId by remember { mutableIntStateOf(1) }
    var done by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val endMs = System.currentTimeMillis() + 20_000L
        var lastSpawn = 0L
        while (!done && lives > 0 && System.currentTimeMillis() < endMs) {
            val now = System.currentTimeMillis()
            timeLeft = (((endMs - now) / 1000L) + 1L).toInt().coerceIn(0, 20)
            if (now - lastSpawn > 540L && items.size < 6) {
                lastSpawn = now
                val roll = Random.nextFloat()
                val em = when {
                    roll < 0.16f -> "☠️"
                    roll < 0.34f -> "⭐"
                    roll < 0.65f -> "🐠"
                    else -> "🐟"
                }
                items.add(FallingItem(nextId++, Random.nextFloat() * 0.78f + 0.06f, 0.08f, em, 0.032f + Random.nextFloat() * 0.022f))
            }
            for (i in items.indices.reversed()) {
                val it = items[i]
                val ny = it.y + it.speed
                if (ny > 0.90f) items.removeAt(i) else items[i] = it.copy(y = ny)
            }
            delay(50)
        }
        done = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        GameHud(score = score, info = "⏱️ ${timeLeft}s", extra = "❤️".repeat(lives.coerceAtLeast(0)))

        if (!done) {
            items.toList().forEach { item ->
                Text(
                    text = item.emoji,
                    fontSize = 32.sp,
                    modifier = Modifier
                        .offset { IntOffset((item.x * wPx * 0.85f).roundToInt(), (item.y * hPx * 0.85f).roundToInt()) }
                        .clickable {
                            if (items.removeAll { it.id == item.id }) {
                                when (item.emoji) {
                                    "☠️" -> lives = (lives - 1).coerceAtLeast(0)
                                    "⭐" -> score += 3
                                    "🐠" -> score += 2
                                    else -> score += 1
                                }
                            }
                        }
                )
            }
        } else {
            GameOverOverlay(score = score, subtitle = "Đã bắt cá xong!", onClaim = { onFinish(score) })
        }
    }
}

// ---------- Game 2: Bubble Pop ----------
private data class PopBubble(val id: Int, val x: Float, val y: Float, val sizeDp: Int, val speed: Float)

@Composable
private fun BubblePopGame(onFinish: (Int) -> Unit) {
    val bubbles = remember { mutableStateListOf<PopBubble>() }
    var score by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(20) }
    var nextId by remember { mutableIntStateOf(1) }
    var done by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val endMs = System.currentTimeMillis() + 20_000L
        var lastSpawn = 0L
        while (!done && System.currentTimeMillis() < endMs) {
            val now = System.currentTimeMillis()
            timeLeft = (((endMs - now) / 1000L) + 1L).toInt().coerceIn(0, 20)
            if (now - lastSpawn > 420L && bubbles.size < 8) {
                lastSpawn = now
                bubbles.add(
                    PopBubble(
                        id = nextId++,
                        x = Random.nextFloat() * 0.78f + 0.06f,
                        y = 0.86f,
                        sizeDp = Random.nextInt(38, 56),
                        speed = 0.020f + Random.nextFloat() * 0.018f
                    )
                )
            }
            for (i in bubbles.indices.reversed()) {
                val b = bubbles[i]
                val ny = b.y - b.speed
                if (ny < 0.08f) bubbles.removeAt(i) else bubbles[i] = b.copy(y = ny)
            }
            delay(50)
        }
        done = true
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        GameHud(score = score, info = "⏱️ ${timeLeft}s")

        if (!done) {
            bubbles.toList().forEach { b ->
                Box(
                    modifier = Modifier
                        .offset { IntOffset((b.x * wPx * 0.84f).roundToInt(), (b.y * hPx * 0.84f).roundToInt()) }
                        .size(b.sizeDp.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(Color.White.copy(alpha = 0.45f), Color(0xFFBAE6FD).copy(alpha = 0.35f), Color(0xFFC4B5FD).copy(alpha = 0.55f))
                            )
                        )
                        .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
                        .clickable {
                            if (bubbles.removeAll { it.id == b.id }) {
                                score += if (b.sizeDp < 44) 2 else 1
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("✨", fontSize = 14.sp)
                }
            }
        } else {
            GameOverOverlay(score = score, subtitle = "Nổ bong bóng siêu đỉnh!", onClaim = { onFinish(score) })
        }
    }
}

// ---------- Game 3: Memory Match (6 pairs) ----------
private data class MemoryCard(val id: Int, val emoji: String, val flipped: Boolean = false, val matched: Boolean = false)

@Composable
private fun MemoryMatchGame(onFinish: (Int) -> Unit) {
    val cards = remember {
        val symbols = listOf("🐟", "🥛", "🍓", "🎂", "🧶", "🐭")
        mutableStateListOf<MemoryCard>().apply {
            (symbols + symbols).shuffled().forEachIndexed { idx, em -> add(MemoryCard(idx, em)) }
        }
    }
    var firstIdx by remember { mutableStateOf<Int?>(null) }
    var secondIdx by remember { mutableStateOf<Int?>(null) }
    var moves by remember { mutableIntStateOf(0) }
    var locked by remember { mutableStateOf(false) }
    val matchedPairs = cards.count { it.matched } / 2
    val won = matchedPairs == 6

    LaunchedEffect(secondIdx) {
        val a = firstIdx
        val b = secondIdx
        if (a != null && b != null) {
            locked = true
            delay(520)
            if (cards[a].emoji == cards[b].emoji) {
                cards[a] = cards[a].copy(matched = true)
                cards[b] = cards[b].copy(matched = true)
            } else {
                cards[a] = cards[a].copy(flipped = false)
                cards[b] = cards[b].copy(flipped = false)
            }
            firstIdx = null
            secondIdx = null
            locked = false
        }
    }

    val finalScore = (30 - (moves - 6).coerceAtLeast(0) * 2).coerceIn(10, 30)

    Column(modifier = Modifier.fillMaxSize()) {
        GameHud(score = matchedPairs, info = "Lượt: $moves")
        if (!won) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)
            ) {
                cards.indices.chunked(4).forEach { rowIndices ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowIndices.forEach { idx ->
                            val c = cards[idx]
                            val revealed = c.flipped || c.matched
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        when {
                                            c.matched -> Color(0xFF10B981).copy(alpha = 0.45f)
                                            revealed -> Color.White.copy(alpha = 0.90f)
                                            else -> Color.White.copy(alpha = 0.22f)
                                        }
                                    )
                                    .border(1.2.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                                    .clickable(enabled = !locked && !revealed) {
                                        cards[idx] = c.copy(flipped = true)
                                        if (firstIdx == null) {
                                            firstIdx = idx
                                        } else {
                                            secondIdx = idx
                                            moves += 1
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (revealed) c.emoji else "🐾", fontSize = 24.sp)
                            }
                        }
                    }
                }
            }
        } else {
            GameOverOverlay(score = finalScore, subtitle = "Hoàn thành trong $moves lượt!", onClaim = { onFinish(finalScore) })
        }
    }
}

// ---------- Game 4: Whack-a-Mouse ----------
@Composable
private fun WhackMouseGame(onFinish: (Int) -> Unit) {
    val holes = remember { List(6) { it } }
    var activeHole by remember { mutableIntStateOf(-1) }
    var activeEmoji by remember { mutableStateOf("🐭") }
    var score by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableIntStateOf(20) }
    var done by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        val endMs = System.currentTimeMillis() + 20_000L
        while (!done && System.currentTimeMillis() < endMs) {
            timeLeft = (((endMs - System.currentTimeMillis()) / 1000L) + 1L).toInt().coerceIn(0, 20)
            activeHole = Random.nextInt(6)
            activeEmoji = if (Random.nextFloat() < 0.20f) "💣" else "🐭"
            delay(Random.nextLong(560L, 880L))
        }
        activeHole = -1
        done = true
    }

    Column(modifier = Modifier.fillMaxSize()) {
        GameHud(score = score, info = "⏱️ ${timeLeft}s")
        if (!done) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
            ) {
                holes.chunked(3).forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEach { hole ->
                            val hasTarget = activeHole == hole
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1.1f)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color.Black.copy(alpha = 0.45f))
                                    .border(2.dp, Color(0xFFD97706).copy(alpha = 0.55f), RoundedCornerShape(50))
                                    .clickable(enabled = hasTarget) {
                                        if (activeEmoji == "💣") {
                                            score = (score - 3).coerceAtLeast(0)
                                        } else {
                                            score += 2
                                        }
                                        activeHole = -1
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (hasTarget) {
                                    Text(activeEmoji, fontSize = 36.sp)
                                }
                            }
                        }
                    }
                }
            }
        } else {
            GameOverOverlay(score = score, subtitle = "Bắt chuột quá đỉnh!", onClaim = { onFinish(score) })
        }
    }
}

@Composable
private fun GameOverOverlay(score: Int, subtitle: String, onClaim: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text("🏆", fontSize = 42.sp)
        Text("$score điểm", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
        Text(subtitle, fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Button(
            onClick = onClaim,
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF10B981))
        ) {
            Text("Nhận xu & XP!", fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        }
    }
}
