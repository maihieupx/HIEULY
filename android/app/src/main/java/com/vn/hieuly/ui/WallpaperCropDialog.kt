package com.vn.hieuly.ui

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Matrix
import android.graphics.Paint
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vn.hieuly.core.theme.HlyPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun WallpaperCropDialog(
    sourceBitmap: Bitmap,
    palette: HlyPalette,
    onDismiss: () -> Unit,
    overrideAspect: Float? = null,
    titleText: String = "Cắt & căn chỉnh hình nền",
    onConfirm: (workingBitmap: Bitmap, zoom: Float, panX: Float, panY: Float, boxW: Float, boxH: Float, aspect: Float) -> Unit,
) {
    val context = LocalContext.current
    val targetAspect = remember(overrideAspect) {
        if (overrideAspect != null && overrideAspect > 0f) {
            overrideAspect
        } else {
            val dm = context.resources.displayMetrics
            if (dm.widthPixels > 0 && dm.heightPixels > 0) {
                (dm.widthPixels.toFloat() / dm.heightPixels.toFloat()).coerceIn(0.42f, 0.72f)
            } else {
                9f / 19.5f
            }
        }
    }

    var workingBitmap by remember(sourceBitmap) { mutableStateOf(sourceBitmap) }
    val workingImageBitmap: ImageBitmap = remember(workingBitmap) { workingBitmap.asImageBitmap() }

    var zoom by remember(sourceBitmap) { mutableFloatStateOf(1f) }
    var panX by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var panY by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var boxW by remember { mutableFloatStateOf(0f) }
    var boxH by remember { mutableFloatStateOf(0f) }

    fun clampPan(
        z: Float,
        px: Float,
        py: Float,
        bmp: Bitmap = workingBitmap,
        w: Float = boxW,
        h: Float = boxH,
    ): Pair<Float, Float> {
        if (w <= 1f || h <= 1f || bmp.width <= 0 || bmp.height <= 0) return 0f to 0f
        val srcW = bmp.width.toFloat()
        val srcH = bmp.height.toFloat()
        // Cover-fit (maxOf) so the wallpaper fills the entire phone screen with no black bars
        val baseScale = maxOf(w / srcW, h / srcH)
        val dispW = srcW * baseScale * z
        val dispH = srcH * baseScale * z
        val maxX = maxOf(0f, (dispW - w) * 0.5f)
        val maxY = maxOf(0f, (dispH - h) * 0.5f)
        return px.coerceIn(-maxX, maxX) to py.coerceIn(-maxY, maxY)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.surface.copy(alpha = 0.97f),
            border = BorderStroke(1.dp, palette.stroke),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = titleText,
                        color = palette.textPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Kéo để di chuyển • Chụm hoặc trượt thanh để phóng to theo đúng tỷ lệ màn hình",
                        color = palette.textSecondary,
                        fontSize = 11.5.sp
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Interactive phone-aspect crop frame
                Box(
                    modifier = Modifier
                        .heightIn(max = 420.dp)
                        .aspectRatio(targetAspect)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF0E0C14))
                        .onSizeChanged { sz ->
                            boxW = sz.width.toFloat()
                            boxH = sz.height.toFloat()
                            val (cx, cy) = clampPan(zoom, panX, panY, workingBitmap, boxW, boxH)
                            panX = cx
                            panY = cy
                        }
                        .pointerInput(workingBitmap, boxW, boxH) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                val newZoom = (zoom * gestureZoom).coerceIn(1f, 5f)
                                val (cx, cy) = clampPan(newZoom, panX + pan.x, panY + pan.y)
                                zoom = newZoom
                                panX = cx
                                panY = cy
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val srcW = workingImageBitmap.width.toFloat().coerceAtLeast(1f)
                        val srcH = workingImageBitmap.height.toFloat().coerceAtLeast(1f)
                        val baseScale = maxOf(w / srcW, h / srcH)
                        val drawW = srcW * baseScale * zoom
                        val drawH = srcH * baseScale * zoom
                        val left = (w - drawW) * 0.5f + panX
                        val top = (h - drawH) * 0.5f + panY

                        drawImage(
                            image = workingImageBitmap,
                            dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                            dstSize = IntSize(
                                drawW.roundToInt().coerceAtLeast(1),
                                drawH.roundToInt().coerceAtLeast(1)
                            )
                        )

                        // Subtle 3x3 alignment grid
                        val gridColor = Color.White.copy(alpha = 0.32f)
                        val thin = 1.dp.toPx()
                        for (i in 1..2) {
                            val gx = w * (i / 3f)
                            val gy = h * (i / 3f)
                            drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = thin)
                            drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = thin)
                        }

                        // Crisp screen border
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.9f),
                            topLeft = Offset(1.dp.toPx(), 1.dp.toPx()),
                            size = Size(w - 2.dp.toPx(), h - 2.dp.toPx()),
                            cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                            style = Stroke(width = 2.dp.toPx())
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Phóng to",
                        color = palette.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${String.format(Locale.US, "%.2f", zoom)}×",
                        color = palette.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Slider(
                    value = zoom,
                    onValueChange = { z ->
                        val newZ = z.coerceIn(1f, 5f)
                        val (cx, cy) = clampPan(newZ, panX, panY)
                        zoom = newZ
                        panX = cx
                        panY = cy
                    },
                    valueRange = 1f..5f,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent,
                        inactiveTrackColor = palette.stroke
                    )
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        onClick = {
                            val matrix = Matrix().apply { postRotate(90f) }
                            val rotated = Bitmap.createBitmap(
                                workingBitmap, 0, 0, workingBitmap.width, workingBitmap.height, matrix, true
                            )
                            workingBitmap = rotated
                            zoom = 1f
                            panX = 0f
                            panY = 0f
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Xoay 90°", fontSize = 12.5.sp)
                    }
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                        onClick = {
                            zoom = 1f
                            panX = 0f
                            panY = 0f
                        }
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Đặt lại", fontSize = 12.5.sp)
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss
                    ) {
                        Text("Hủy", color = palette.textSecondary, fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        modifier = Modifier.weight(2f).height(46.dp),
                        shape = RoundedCornerShape(23.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent),
                        onClick = {
                            onConfirm(workingBitmap, zoom, panX, panY, boxW, boxH, targetAspect)
                        }
                    ) {
                        Text("Đặt làm nền", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

suspend fun renderCroppedWallpaperBitmap(
    source: Bitmap,
    zoom: Float,
    panX: Float,
    panY: Float,
    boxW: Float,
    boxH: Float,
    targetAspect: Float,
    outWidth: Int = 1080,
): Bitmap = withContext(Dispatchers.IO) {
    val safeAspect = targetAspect.coerceIn(0.42f, 0.72f)
    val outW = outWidth.coerceAtLeast(720)
    val outH = (outW / safeAspect).roundToInt().coerceIn(1280, 2400)

    val srcW = source.width.toFloat().coerceAtLeast(1f)
    val srcH = source.height.toFloat().coerceAtLeast(1f)
    val safeBoxW = if (boxW > 1f) boxW else outW.toFloat()
    val safeBoxH = if (boxH > 1f) boxH else outH.toFloat()

    // Exact match with the Canvas cover-fit (maxOf) preview above
    val baseScale = maxOf(safeBoxW / srcW, safeBoxH / srcH)
    val totalScale = baseScale * zoom
    val scaleOutX = outW.toFloat() / safeBoxW
    val scaleOutY = outH.toFloat() / safeBoxH
    val scaleOut = (scaleOutX + scaleOutY) * 0.5f

    val outBitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(outBitmap)
    canvas.drawColor(android.graphics.Color.rgb(14, 12, 20))

    val matrix = Matrix().apply {
        postTranslate(-srcW * 0.5f, -srcH * 0.5f)
        postScale(totalScale * scaleOut, totalScale * scaleOut)
        postTranslate(outW * 0.5f + panX * scaleOutX, outH * 0.5f + panY * scaleOutY)
    }
    canvas.drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    outBitmap
}
