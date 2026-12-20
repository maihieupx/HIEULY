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
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.RotateRight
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.vn.hieuly.core.theme.HlyPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.Locale

@Composable
fun AvatarCropDialog(
    sourceBitmap: Bitmap,
    palette: HlyPalette,
    onDismiss: () -> Unit,
    onConfirm: (croppedBitmap: Bitmap, zoom: Float, panX: Float, panY: Float, cropBoxPx: Float) -> Unit,
) {
    var workingBitmap by remember(sourceBitmap) { mutableStateOf(sourceBitmap) }
    val workingImageBitmap = remember(workingBitmap) { workingBitmap.asImageBitmap() }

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
        val baseScale = maxOf(boxPx / srcW, boxPx / srcH)
        val dispW = srcW * baseScale * z
        val dispH = srcH * baseScale * z
        val maxX = ((dispW - boxPx) * 0.5f).coerceAtLeast(0f)
        val maxY = ((dispH - boxPx) * 0.5f).coerceAtLeast(0f)
        return px.coerceIn(-maxX, maxX) to py.coerceIn(-maxY, maxY)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.surface.copy(alpha = 0.96f),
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
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Cắt ảnh đại diện",
                            color = palette.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Kéo để di chuyển • Chụm/trượt để phóng to thu nhỏ",
                            color = palette.textSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.accentSoft
                    ) {
                        Text(
                            text = "1:1",
                            color = palette.accent,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Interactive crop square with circular mask overlay
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color.Black)
                        .onSizeChanged { size ->
                            cropBoxPx = size.width.toFloat()
                            val (cx, cy) = clampPan(zoom, panX, panY, workingBitmap, cropBoxPx)
                            panX = cx
                            panY = cy
                        }
                        .pointerInput(workingBitmap, cropBoxPx) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                val newZoom = (zoom * gestureZoom).coerceIn(1f, 4.5f)
                                val (cx, cy) = clampPan(newZoom, panX + pan.x, panY + pan.y)
                                zoom = newZoom
                                panX = cx
                                panY = cy
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = workingImageBitmap,
                        contentDescription = "Cắt ảnh đại diện",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = panX
                                translationY = panY
                            }
                    )

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val circlePath = Path().apply {
                            addOval(Rect(0f, 0f, w, h))
                        }

                        // Dim corners outside circular avatar frame
                        clipPath(circlePath, clipOp = ClipOp.Difference) {
                            drawRect(Color.Black.copy(alpha = 0.56f))
                        }

                        // Subtle rule-of-thirds grid inside circle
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
                            color = Color.White.copy(alpha = 0.90f),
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
                        val newZ = z.coerceIn(1f, 4.5f)
                        val (cx, cy) = clampPan(newZ, panX, panY)
                        zoom = newZ
                        panX = cx
                        panY = cy
                    },
                    valueRange = 1f..4.5f,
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
                        Icon(Icons.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(18.dp))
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

suspend fun renderCroppedAvatarBase64(
    source: Bitmap,
    zoom: Float,
    panX: Float,
    panY: Float,
    cropBoxPx: Float,
    outSize: Int = 512,
): String = withContext(Dispatchers.IO) {
    val srcW = source.width.toFloat().coerceAtLeast(1f)
    val srcH = source.height.toFloat().coerceAtLeast(1f)
    val box = if (cropBoxPx > 1f) cropBoxPx else outSize.toFloat()

    // Match ContentScale.Crop + graphicsLayer(scale = zoom, translation = panX/panY) exactly
    val baseScale = maxOf(box / srcW, box / srcH)
    val totalScale = baseScale * zoom
    val scaleOut = outSize.toFloat() / box

    val outBitmap = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(outBitmap)
    canvas.drawColor(android.graphics.Color.WHITE)

    val matrix = Matrix().apply {
        postTranslate(-srcW * 0.5f, -srcH * 0.5f)
        postScale(totalScale * scaleOut, totalScale * scaleOut)
        postTranslate(outSize * 0.5f + panX * scaleOut, outSize * 0.5f + panY * scaleOut)
    }
    canvas.drawBitmap(source, matrix, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))

    val out = ByteArrayOutputStream()
    outBitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
    outBitmap.recycle()
    Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
}
