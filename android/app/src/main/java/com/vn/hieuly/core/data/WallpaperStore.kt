package com.vn.hieuly.core.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object WallpaperStore {
    private const val FILE_PREFIX = "custom_wallpaper_"
    private const val MAX_SHORT_EDGE = 1440f
    private const val MAX_LONG_EDGE = 2400f

    suspend fun saveWallpaperBitmap(context: Context, bitmap: Bitmap): String? = withContext(Dispatchers.IO) {
        runCatching {
            val outFile = File(context.filesDir, "${FILE_PREFIX}${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            context.filesDir.listFiles()?.forEach { file ->
                if (file.name.startsWith(FILE_PREFIX) && file.name != outFile.name) {
                    file.delete()
                }
            }
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun saveWallpaperFromUri(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decodeDownscaled(context, uri) ?: return@runCatching null
            val outFile = File(context.filesDir, "${FILE_PREFIX}${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                bitmap.compress(Bitmap.CompressFormat.JPEG, 90, fos)
            }
            bitmap.recycle()

            context.filesDir.listFiles()?.forEach { file ->
                if (file.name.startsWith(FILE_PREFIX) && file.name != outFile.name) {
                    file.delete()
                }
            }
            outFile.absolutePath
        }.getOrNull()
    }

    suspend fun loadWallpaperBitmap(path: String, context: Context? = null): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isNotBlank()) {
            val direct = File(path)
            if (direct.exists() && direct.isFile) {
                runCatching { BitmapFactory.decodeFile(direct.absolutePath) }.getOrNull()?.let { return@withContext it }
            }
            if (context != null) {
                val byName = File(context.filesDir, direct.name)
                if (byName.exists() && byName.isFile) {
                    runCatching { BitmapFactory.decodeFile(byName.absolutePath) }.getOrNull()?.let { return@withContext it }
                }
            }
        }
        // Fallback: load the most recent custom_wallpaper_*.jpg in app filesDir if path changed after restore
        if (context != null) {
            val latest = context.filesDir.listFiles()
                ?.filter { it.isFile && it.name.startsWith(FILE_PREFIX) && it.name.endsWith(".jpg") }
                ?.maxByOrNull { it.lastModified() }
            if (latest != null) {
                return@withContext runCatching { BitmapFactory.decodeFile(latest.absolutePath) }.getOrNull()
            }
        }
        null
    }

    fun clearWallpaper(context: Context, currentPath: String) {
        runCatching {
            if (currentPath.isNotBlank()) {
                File(currentPath).delete()
            }
            context.filesDir.listFiles()?.forEach { file ->
                if (file.name.startsWith(FILE_PREFIX)) {
                    file.delete()
                }
            }
        }
    }

    private fun decodeDownscaled(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(resolver, uri)
            return ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                if (w > 0 && h > 0) {
                    val shortEdge = minOf(w, h).toFloat()
                    val longEdge = maxOf(w, h).toFloat()
                    val ratio = minOf(1f, MAX_SHORT_EDGE / shortEdge, MAX_LONG_EDGE / longEdge)
                    if (ratio < 0.99f) {
                        decoder.setTargetSize(
                            (w * ratio).toInt().coerceAtLeast(1),
                            (h * ratio).toInt().coerceAtLeast(1)
                        )
                    }
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }

        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, bounds)
        }
        val w = bounds.outWidth
        val h = bounds.outHeight
        var sample = 1
        if (w > 0 && h > 0) {
            while (maxOf(w / sample, h / sample) > MAX_LONG_EDGE.toInt()) {
                sample *= 2
            }
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return resolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        }
    }
}

