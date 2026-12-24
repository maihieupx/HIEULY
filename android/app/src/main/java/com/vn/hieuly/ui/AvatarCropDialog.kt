package com.vn.hieuly.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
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
import java.io.ByteArrayOutputStream
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AvatarCropDialog(
    sourceBitmap: Bitmap,
    palette: HlyPalette,
    onDismiss: () -> Unit,
    onConfirm: (croppedBitmap: Bitmap, zoom: Float, panX: Float, panY: Float, cropBoxPx: Float) -> Unit,
) {
    var workingBitmap by remember(sourceBitmap) { mutableStateOf(sourceBitmap) }
    val workingImageBitmap: ImageBitmap = remember(workingBitmap) { workingBitmap.asImageBitmap() }

    var zoom by remember(sourceBitmap) { mutableFloatStateOf(1f) }
    var panX by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var panY by remember(sourceBitmap) { mutableFloatStateOf(0f) }
    var cropBoxPx by remember { mutableFloatStateOf(0f) }

    fun clampPan(
        z: Float,
        px: Float,
        py: Float,
        bmp: Bitmap = workingBitmap,
        boxPx: Float = cropBoxPx,
    ): Pair<Float, Float> {
        if (boxPx <= 1f || bmp.width <= 0 || bmp.height <= 0) return 0f to 0f
        val srcW = bmp.width.toFloat()
        val srcH = bmp.height.toFloat()
        // Fit FULL photo inside the square at zoom = 1.0x
        val baseScale = minOf(boxPx / srcW, boxPx / srcH)
        val dispW = srcW * baseScale * z
        val dispH = srcH * baseScale * z
        val maxX = maxOf(boxPx * 0.45f, (dispW - boxPx) * 0.5f)
        val maxY = maxOf(boxPx * 0.45f, (dispH - boxPx) * 0.5f)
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
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                        Text(
                            text = "Cắt ảnh đại diện",
                            color = palette.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Hiển thị toàn bộ ảnh • Kéo/phóng to để căn vùng tròn",
                            color = palette.textSecondary,
                            fontSize = 11.5.sp
                        )
                    }

                    // Live circular preview matching exact crop math
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(Color.Black)
                            .border(2.dp, palette.accent, CircleShape)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val pSize = size.minDimension
                            val box = if (cropBoxPx > 1f) cropBoxPx else pSize
                            val ratio = pSize / box
                            val srcW = workingImageBitmap.width.toFloat().coerceAtLeast(1f)
                            val srcH = workingImageBitmap.height.toFloat().coerceAtLeast(1f)
                            val baseScale = minOf(box / srcW, box / srcH)
                            val drawW = srcW * baseScale * zoom * ratio
                            val drawH = srcH * baseScale * zoom * ratio
                            val left = (pSize - drawW) * 0.5f + panX * ratio
                            val top = (pSize - drawH) * 0.5f + panY * ratio
                            drawImage(
                                image = workingImageBitmap,
                                dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                                dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1))
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Interactive full-photo crop canvas (minOf scale ensures 100% of photo is visible!)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF121018))
                        .onSizeChanged { size ->
                            cropBoxPx = size.width.toFloat()
                            val (cx, cy) = clampPan(zoom, panX, panY, workingBitmap, cropBoxPx)
                            panX = cx
                            panY = cy
                        }
                        .pointerInput(workingBitmap, cropBoxPx) {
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
                        val baseScale = minOf(w / srcW, h / srcH)
                        val drawW = srcW * baseScale * zoom
                        val drawH = srcH * baseScale * zoom
                        val left = (w - drawW) * 0.5f + panX
                        val top = (h - drawH) * 0.5f + panY

                        withTransform({}) {
                            drawImage(
                                image = workingImageBitmap,
                                dstOffset = IntOffset(left.roundToInt(), top.roundToInt()),
                                dstSize = IntSize(drawW.roundToInt().coerceAtLeast(1), drawH.roundToInt().coerceAtLeast(1))
                            )
                        }

                        val circlePath = Path().apply {
                            addOval(Rect(0f, 0f, w, h))
                        }

                        // Dim corners outside circular frame
                        clipPath(circlePath, clipOp = ClipOp.Difference) {
                            drawRect(Color.Black.copy(alpha = 0.56f))
                        }

                        // Subtle 3x3 grid inside circle
                        clipPath(circlePath) {
                            val gridColor = Color.White.copy(alpha = 0.35f)
                            val thin = 1.dp.toPx()
                            for (i in 1..2) {
                                val pos = w * (i / 3f)
                                drawLine(gridColor, Offset(pos, 0f), Offset(pos, h), strokeWidth = thin)
                                drawLine(gridColor, Offset(0f, pos), Offset(w, pos), strokeWidth = thin)
                            }
                        }

                        // Crisp white circle rim
                        drawCircle(
                            color = Color.White.copy(alpha = 0.92f),
                            radius = (w / 2f) - 1.dp.toPx(),
                            center = Offset(w / 2f, h / 2f),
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
                            onConfirm(workingBitmap, zoom, panX, panY, cropBoxPx)
                        }
                    ) {
                        Text("Lưu ảnh đại diện", fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

suspend fun decodeBitmapFromUri(context: Context, uri: Uri, maxEdge: Int = 1600): Bitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    val w = info.size.width
                    val h = info.size.height
                    val longest = maxOf(w, h)
                    if (longest > maxEdge) {
                        val ratio = maxEdge.toFloat() / longest
                        decoder.setTargetSize(
                            (w * ratio).toInt().coerceAtLeast(1),
                            (h * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                var sample = 1
                while (maxOf(opts.outWidth / sample, opts.outHeight / sample) > maxEdge) {
                    sample *= 2
                }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
                }
            }
        }.getOrNull()
    }

suspend fun renderCroppedAvatarBitmap(
    source: Bitmap,
    zoom: Float,
    panX: Float,
    panY: Float,
    cropBoxPx: Float,
    outSize: Int = 480,
): Bitmap = withContext(Dispatchers.IO) {
    val srcW = source.width.toFloat().coerceAtLeast(1f)
    val srcH = source.height.toFloat().coerceAtLeast(1f)
    val box = if (cropBoxPx > 1f) cropBoxPx else outSize.toFloat()

    // Exact match with the Canvas preview above (minOf full-fit baseScale)
    val baseScale = minOf(box / srcW, box / srcH)
    val totalScale = baseScale * zoom
    val scaleOut = outSize.toFloat() / box

    val outBitmap = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(outBitmap)
    canvas.drawColor(android.graphics.Color.rgb(18, 16, 24))

    val matrix = Matrix().apply {
        postTranslate(-srcW * 0.5f, -srcH * 0.5f)
        postScale(totalScale * scaleOut, totalScale * scaleOut)
        postTranslate(outSize * 0.5f + panX * scaleOut, outSize * 0.5f + panY * scaleOut)
    }
    canvas.drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    outBitmap
}

suspend fun bitmapToJpegBase64(bitmap: Bitmap, quality: Int = 82): String = withContext(Dispatchers.IO) {
    val out = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out)
    Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}
