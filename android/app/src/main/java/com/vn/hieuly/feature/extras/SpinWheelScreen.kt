package com.vn.hieuly.feature.extras

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import com.vn.hieuly.ui.ObserveScrollForGlass
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private val wheelPresets = linkedMapOf(
    "Ăn gì?" to listOf("Phở", "Bún chả", "Lẩu nướng", "Sushi", "Pizza", "Cơm tấm", "Mì cay", "Trà sữa"),
    "Đi đâu?" to listOf("Xem phim", "Cà phê view đẹp", "Dạo hồ", "Đi siêu thị", "Ăn vặt đêm", "Ở nhà ôm nhau"),
    "Thử thách" to listOf("Hôn má 5 cái", "Khen 3 điều", "Gửi ảnh dễ thương", "Bao trà sữa", "Mát-xa vai 5 phút", "Hát 1 bài")
)

private val sliceColors = listOf(
    Color(0xFFF472B6), Color(0xFF818CF8), Color(0xFF34D399), Color(0xFFFBBF24),
    Color(0xFF60A5FA), Color(0xFFFB7185), Color(0xFFA78BFA), Color(0xFF2DD4BF)
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SpinWheelScreen(onBack: () -> Unit) {
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    ObserveScrollForGlass(scrollState)

    var activePreset by remember { mutableStateOf("Ăn gì?") }
    val options = remember { mutableStateListOf<String>().apply { addAll(wheelPresets["Ăn gì?"]!!) } }
    var newOption by remember { mutableStateOf("") }
    val rotation = remember { Animatable(0f) }
    var spinning by remember { mutableStateOf(false) }
    var resultText by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .verticalScroll(scrollState)
            .padding(bottom = 104.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        HieulyTopBar(title = "Vòng quay quyết định", onBack = onBack)

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 16.dp)
        ) {
            wheelPresets.keys.forEach { preset ->
                FilterChip(
                    selected = activePreset == preset,
                    onClick = {
                        activePreset = preset
                        options.clear()
                        options.addAll(wheelPresets[preset]!!)
                        resultText = null
                    },
                    label = { Text(preset, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        // Wheel Canvas
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 28.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(0.84f).aspectRatio(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val n = options.size.coerceAtLeast(1)
                        val sweep = 360f / n
                        val diameter = size.minDimension
                        val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                        val r = diameter / 2f

                        rotate(degrees = rotation.value, pivot = center) {
                            for (i in 0 until n) {
                                val start = i * sweep - 90f
                                drawArc(
                                    color = sliceColors[i % sliceColors.size],
                                    startAngle = start,
                                    sweepAngle = sweep,
                                    useCenter = true,
                                    topLeft = topLeft,
                                    size = Size(diameter, diameter)
                                )
                                val midRad = Math.toRadians((start + sweep / 2f).toDouble())
                                val tx = center.x + (r * 0.58f) * cos(midRad).toFloat()
                                val ty = center.y + (r * 0.58f) * sin(midRad).toFloat()
                                val textPaint = android.graphics.Paint().apply {
                                    color = android.graphics.Color.WHITE
                                    textSize = (r * 0.13f).coerceIn(24f, 38f)
                                    textAlign = android.graphics.Paint.Align.CENTER
                                    isFakeBoldText = true
                                    isAntiAlias = true
                                }
                                drawContext.canvas.nativeCanvas.save()
                                drawContext.canvas.nativeCanvas.rotate((start + sweep / 2f), tx, ty)
                                drawContext.canvas.nativeCanvas.drawText(
                                    options[i].take(10),
                                    tx,
                                    ty + 10f,
                                    textPaint
                                )
                                drawContext.canvas.nativeCanvas.restore()
                            }
                        }

                        // Center hub
                        drawCircle(Color.White, radius = r * 0.14f, center = center)
                        drawCircle(Color(0xFFF43F5E), radius = r * 0.08f, center = center)

                        // Pointer triangle at top
                        val ptr = Path().apply {
                            moveTo(center.x, topLeft.y + 22.dp.toPx())
                            lineTo(center.x - 14.dp.toPx(), topLeft.y - 4.dp.toPx())
                            lineTo(center.x + 14.dp.toPx(), topLeft.y - 4.dp.toPx())
                            close()
                        }
                        drawPath(ptr, Color(0xFFF43F5E))
                    }
                }

                Spacer(Modifier.height(14.dp))
                if (resultText != null) {
                    Box(
                        modifier = Modifier
                            .background(palette.accent.copy(alpha = 0.16f), RoundedCornerShape(18.dp))
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Kết quả: $resultText 🎉",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = palette.accent,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                Button(
                    enabled = !spinning && options.size >= 2,
                    onClick = {
                        scope.launch {
                            spinning = true
                            resultText = null
                            val extra = 1440f + Random.nextFloat() * 1080f
                            val target = rotation.value + extra
                            rotation.animateTo(
                                targetValue = target,
                                animationSpec = tween(durationMillis = 3200, easing = FastOutSlowInEasing)
                            )
                            val n = options.size
                            val sweep = 360f / n
                            val normalized = ((360f - (target % 360f)) % 360f + 360f) % 360f
                            val idx = (normalized / sweep).toInt().coerceIn(0, n - 1)
                            resultText = options[idx]
                            spinning = false
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(if (spinning) "Đang quay..." else "Quay ngay!", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                }
            }
        }

        // Custom options editor
        LiquidGlassCard(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            cornerRadius = 24.dp
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Tùy chỉnh lựa chọn (${options.size})", fontWeight = FontWeight.Bold, color = palette.textPrimary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newOption,
                        onValueChange = { newOption = it },
                        placeholder = { Text("Thêm món / địa điểm...") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = {
                        val cleaned = newOption.trim()
                        if (cleaned.isNotEmpty()) {
                            options.add(cleaned)
                            newOption = ""
                        }
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Thêm", tint = palette.accent)
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    options.forEachIndexed { idx, opt ->
                        Row(
                            modifier = Modifier
                                .background(Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.45f), RoundedCornerShape(14.dp))
                                .padding(start = 10.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(opt, fontSize = 12.sp, color = palette.textPrimary)
                            if (options.size > 2) {
                                IconButton(modifier = Modifier.size(20.dp), onClick = { options.removeAt(idx) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Xóa", modifier = Modifier.size(14.dp), tint = palette.textSecondary)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
