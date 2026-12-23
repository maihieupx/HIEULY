package com.vn.hieuly.feature.screennote

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vn.hieuly.appContainer
import com.vn.hieuly.core.model.CoupleInfo
import com.vn.hieuly.core.model.UserProfile
import com.vn.hieuly.core.theme.LocalHlyPalette
import com.vn.hieuly.ui.GlassCircleIconButton
import com.vn.hieuly.ui.HieulyTopBar
import com.vn.hieuly.ui.LiquidGlassCard
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream

private data class NoteStroke(val points: List<Offset>, val color: Color, val width: Float)

@Composable
fun ScreenNoteScreen(
    user: UserProfile,
    couple: CoupleInfo,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val container = context.appContainer
    val palette = LocalHlyPalette.current
    val scope = rememberCoroutineScope()

    val strokes = remember { mutableStateListOf<NoteStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var activeColor by remember { mutableStateOf(Color(0xFF7B6CCB)) }
    var brushSize by remember { mutableFloatStateOf(12f) }
    var bgColor by remember { mutableStateOf(Color(0xFFF5F0FF)) }
    var bgStyle by remember { mutableStateOf("lavender") }
    var caption by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val partnerNick = couple.partnerCoupleNickname(user.id)
    val inkColors = listOf(Color(0xFF7B6CCB), Color(0xFFEC4899), Color(0xFFF43F5E), Color(0xFF10B981), Color(0xFF2563EB), Color(0xFFF59E0B), Color(0xFF1F1635), Color.White)
    val bgPresets = listOf(
        "lavender" to Color(0xFFF5F0FF),
        "pink" to Color(0xFFFFEFF6),
        "cream" to Color(0xFFFFF8EC),
        "midnight" to Color(0xFF18122B)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(bottom = 100.dp)
    ) {
        HieulyTopBar(
            title = "Vẽ lên màn hình $partnerNick",
            onBack = onBack,
            actions = {
                GlassCircleIconButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }) {
                    Icon(Icons.Default.Undo, contentDescription = "Hoàn tác", tint = palette.textPrimary, modifier = Modifier.size(20.dp))
                }
                GlassCircleIconButton(onClick = { strokes.clear() }) {
                    Icon(Icons.Default.Clear, contentDescription = "Xóa hết", tint = palette.danger, modifier = Modifier.size(20.dp))
                }
            }
        )

        // Canvas area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clip(RoundedCornerShape(28.dp))
                .background(bgColor)
                .border(1.5.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(28.dp))
                .pointerInput(activeColor, brushSize) {
                    detectDragGestures(
                        onDragStart = { offset -> activePoints = listOf(offset) },
                        onDrag = { change, _ ->
                            change.consume()
                            activePoints = activePoints + change.position
                        },
                        onDragEnd = {
                            if (activePoints.size > 1) {
                                strokes.add(NoteStroke(activePoints, activeColor, brushSize))
                            }
                            activePoints = emptyList()
                        }
                    )
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                strokes.forEach { s ->
                    val path = Path().apply {
                        s.points.firstOrNull()?.let { moveTo(it.x, it.y) }
                        s.points.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(path, s.color, style = Stroke(s.width, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                if (activePoints.size > 1) {
                    val path = Path().apply {
                        moveTo(activePoints.first().x, activePoints.first().y)
                        activePoints.drop(1).forEach { lineTo(it.x, it.y) }
                    }
                    drawPath(path, activeColor, style = Stroke(brushSize, cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
            if (strokes.isEmpty() && activePoints.isEmpty()) {
                Text(
                    text = "Vẽ lời nhắn dễ thương để hiện realtime trên màn hình khóa $partnerNick ❤️",
                    color = if (bgStyle == "midnight") Color.White.copy(alpha = 0.6f) else Color(0xFF7C7394),
                    fontSize = 13.sp,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp)
                )
            }
        }

        LiquidGlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            cornerRadius = 26.dp
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Color palette + Background presets
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    inkColors.forEach { c ->
                        Box(
                            modifier = Modifier
                                .size(if (activeColor == c) 32.dp else 25.dp)
                                .background(c, CircleShape)
                                .border(1.5.dp, if (activeColor == c) palette.accent else Color.Gray.copy(alpha = 0.3f), CircleShape)
                                .clickable { activeColor = c }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Nền:", fontSize = 12.sp, color = palette.textSecondary)
                    bgPresets.forEach { (key, col) ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .background(col, RoundedCornerShape(8.dp))
                                .border(2.dp, if (bgStyle == key) palette.accent else Color.Gray.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                .clickable { bgStyle = key; bgColor = col }
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("Nét", fontSize = 12.sp, color = palette.textSecondary)
                    Slider(
                        value = brushSize,
                        onValueChange = { brushSize = it },
                        valueRange = 4f..32f,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(100) },
                    placeholder = { Text("Lời nhắc ngắn (ví dụ: Nhớ uống nước nha!)") },
                    singleLine = true,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        scope.launch {
                            sending = true
                            statusMsg = null
                            val b64 = renderNoteBitmapBase64(strokes, bgColor, 960, 540)
                            container.api.sendScreenNote(b64, caption, bgStyle)
                                .onSuccess {
                                    statusMsg = "Đã gửi realtime lên màn hình $partnerNick! ❤️"
                                }
                                .onFailure { statusMsg = it.message }
                            sending = false
                        }
                    },
                    enabled = !sending && (strokes.isNotEmpty() || caption.isNotBlank()),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(25.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent)
                ) {
                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (sending) "Đang gửi..." else "Gửi lên màn hình $partnerNick", fontWeight = FontWeight.Bold)
                }
                if (statusMsg != null) {
                    Text(statusMsg!!, fontSize = 12.sp, color = palette.accent, modifier = Modifier.align(Alignment.CenterHorizontally))
                }
            }
        }
    }
}

private fun renderNoteBitmapBase64(strokes: List<NoteStroke>, bgColor: Color, w: Int, h: Int): String {
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bmp)
    c.drawColor(bgColor.toArgb())

    val allPts = strokes.flatMap { it.points }
    if (allPts.isNotEmpty()) {
        val minX = allPts.minOf { it.x }
        val maxX = allPts.maxOf { it.x }
        val minY = allPts.minOf { it.y }
        val maxY = allPts.maxOf { it.y }
        val contentW = (maxX - minX).coerceAtLeast(1f)
        val contentH = (maxY - minY).coerceAtLeast(1f)
        val pad = 56f
        val scale = minOf((w - pad * 2f) / contentW, (h - pad * 2f) / contentH, 2.0f)
        val offsetX = (w - contentW * scale) / 2f - minX * scale
        val offsetY = (h - contentH * scale) / 2f - minY * scale

        strokes.forEach { s ->
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = s.color.toArgb()
                style = Paint.Style.STROKE
                strokeWidth = (s.width * scale).coerceAtLeast(6f)
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            val path = AndroidPath()
            s.points.firstOrNull()?.let { path.moveTo(offsetX + it.x * scale, offsetY + it.y * scale) }
            s.points.drop(1).forEach { path.lineTo(offsetX + it.x * scale, offsetY + it.y * scale) }
            c.drawPath(path, p)
        }
    }
    val out = ByteArrayOutputStream()
    bmp.compress(Bitmap.CompressFormat.PNG, 92, out)
    return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}
