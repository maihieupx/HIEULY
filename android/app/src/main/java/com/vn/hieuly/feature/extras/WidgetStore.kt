package com.vn.hieuly.feature.extras

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import androidx.glance.appwidget.updateAll
import com.vn.hieuly.core.cycle.CycleCalculator
import com.vn.hieuly.core.cycle.CycleDayKind
import com.vn.hieuly.core.model.CycleProfile
import com.vn.hieuly.core.model.MoodEntry
import com.vn.hieuly.core.model.MoodType
import com.vn.hieuly.feature.screennote.ScreenNoteWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import java.time.YearMonth

object WidgetStore {
    private const val PREFS = "hieuly_widget_prefs"
    private const val KEY_BG_DIM = "love_days_bg_dim"
    private const val KEY_PET_NAME = "pet_name"
    private const val KEY_PET_AGE = "pet_age"
    private const val KEY_PET_STAGE = "pet_stage"
    private const val KEY_PET_STREAK = "pet_streak"
    private const val KEY_CYCLE_TITLE = "cycle_title"
    private const val KEY_CYCLE_SUB = "cycle_sub"
    private const val KEY_TODAY_MOODS = "today_moods_json"
    private const val KEY_TODAY_MOODS_DATE = "today_moods_date"
    private const val KEY_MONTH_MOODS = "month_moods_json"
    private const val KEY_MONTH_MOODS_KEY = "month_moods_key"
    private val jsonCodec = Json { ignoreUnknownKeys = true }
    private const val BG_FILE = "widget_bg_love_days.jpg"
    private const val AVATAR_ME_FILE = "widget_avatar_me.png"
    private const val AVATAR_PARTNER_FILE = "widget_avatar_partner.png"

    fun bgFile(context: Context): File = File(context.filesDir, BG_FILE)
    fun avatarMeFile(context: Context): File = File(context.filesDir, AVATAR_ME_FILE)
    fun avatarPartnerFile(context: Context): File = File(context.filesDir, AVATAR_PARTNER_FILE)

    fun loadBgBitmap(context: Context): Bitmap? {
        val f = bgFile(context)
        if (!f.exists()) return null
        return runCatching { BitmapFactory.decodeFile(f.absolutePath) }.getOrNull()
    }

    fun saveBgBitmap(context: Context, bitmap: Bitmap) {
        val f = bgFile(context)
        FileOutputStream(f).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
    }

    fun clearBg(context: Context) {
        bgFile(context).delete()
    }

    fun getBgDim(context: Context): Float =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getFloat(KEY_BG_DIM, 0.30f).coerceIn(0f, 0.65f)

    fun setBgDim(context: Context, alpha: Float) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putFloat(KEY_BG_DIM, alpha.coerceIn(0f, 0.65f)).apply()
    }

    fun savePetSummary(context: Context, name: String, age: Int, stage: String, streak: Int) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_PET_NAME, name)
            .putInt(KEY_PET_AGE, age)
            .putString(KEY_PET_STAGE, stage)
            .putInt(KEY_PET_STREAK, streak)
            .apply()
    }

    fun getPetSummary(context: Context): Quadruple<String, Int, String, Int> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Quadruple(
            p.getString(KEY_PET_NAME, "Tom") ?: "Tom",
            p.getInt(KEY_PET_AGE, 0),
            p.getString(KEY_PET_STAGE, "Sơ sinh") ?: "Sơ sinh",
            p.getInt(KEY_PET_STREAK, 1),
        )
    }

    fun saveCycleSummary(context: Context, title: String, subtitle: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_CYCLE_TITLE, title)
            .putString(KEY_CYCLE_SUB, subtitle)
            .apply()
    }

    fun getCycleSummary(context: Context): Pair<String, String> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return (p.getString(KEY_CYCLE_TITLE, "Chu kỳ yêu thương") ?: "Chu kỳ yêu thương") to
            (p.getString(KEY_CYCLE_SUB, "Mở app để xem chi tiết") ?: "Mở app để xem chi tiết")
    }

    fun loadCircularAvatar(file: File): Bitmap? {
        if (!file.exists()) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    private fun cropCircularWithBorder(src: Bitmap, sizePx: Int = 180): Bitmap {
        val minDim = minOf(src.width, src.height)
        val xOff = (src.width - minDim) / 2
        val yOff = (src.height - minDim) / 2
        val square = Bitmap.createBitmap(src, xOff, yOff, minDim, minDim)
        val scaled = Bitmap.createScaledBitmap(square, sizePx, sizePx, true)
        val out = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val r = sizePx / 2f
        val border = 6f

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        canvas.drawCircle(r, r, r - border, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(scaled, 0f, 0f, paint)
        paint.xfermode = null

        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = border
        }
        canvas.drawCircle(r, r, r - border / 2f, ring)
        return out
    }

    suspend fun cacheAvatarFromUrl(url: String, destFile: File) = withContext(Dispatchers.IO) {
        if (url.isBlank()) return@withContext
        runCatching {
            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000
                readTimeout = 10000
                useCaches = false
            }
            conn.inputStream.use { stream ->
                val raw = BitmapFactory.decodeStream(stream) ?: return@runCatching
                val circle = cropCircularWithBorder(raw, 200)
                FileOutputStream(destFile).use { out ->
                    circle.compress(Bitmap.CompressFormat.PNG, 95, out)
                }
            }
            conn.disconnect()
        }
    }

    suspend fun syncAvatarsIfChanged(
        context: Context,
        myAvatarUrl: String,
        partnerAvatarUrl: String,
        force: Boolean = false,
    ) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val prevMe = prefs.getString("last_me_avatar", "") ?: ""
        val prevPartner = prefs.getString("last_partner_avatar", "") ?: ""

        var changed = false
        if (myAvatarUrl.isNotBlank() && (force || prevMe != myAvatarUrl || !avatarMeFile(context).exists())) {
            cacheAvatarFromUrl(myAvatarUrl, avatarMeFile(context))
            prefs.edit().putString("last_me_avatar", myAvatarUrl).apply()
            changed = true
        }
        if (partnerAvatarUrl.isNotBlank() && (force || prevPartner != partnerAvatarUrl || !avatarPartnerFile(context).exists())) {
            cacheAvatarFromUrl(partnerAvatarUrl, avatarPartnerFile(context))
            prefs.edit().putString("last_partner_avatar", partnerAvatarUrl).apply()
            changed = true
        }
        if (changed || force) {
            refreshAllWidgets(context)
        }
    }

    fun saveTodayMoods(context: Context, dateIso: String, entries: List<MoodEntry>) {
        val clean = entries.filter { it.entryDate == dateIso }
        val monthKey = dateIso.take(7)
        val monthClean = entries.filter { it.entryDate.startsWith(monthKey) }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TODAY_MOODS_DATE, dateIso)
            .putString(KEY_TODAY_MOODS, jsonCodec.encodeToString(clean))
            .putString(KEY_MONTH_MOODS_KEY, monthKey)
            .putString(KEY_MONTH_MOODS, jsonCodec.encodeToString(monthClean))
            .apply()
    }

    fun getTodayMoods(context: Context, dateIso: String = LocalDate.now().toString()): List<MoodEntry> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (p.getString(KEY_TODAY_MOODS_DATE, "") != dateIso) return emptyList()
        val raw = p.getString(KEY_TODAY_MOODS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching { jsonCodec.decodeFromString<List<MoodEntry>>(raw) }.getOrDefault(emptyList())
    }

    fun getMonthMoods(context: Context, monthKey: String = YearMonth.now().toString()): List<MoodEntry> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (p.getString(KEY_MONTH_MOODS_KEY, "") != monthKey) return emptyList()
        val raw = p.getString(KEY_MONTH_MOODS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return runCatching { jsonCodec.decodeFromString<List<MoodEntry>>(raw) }.getOrDefault(emptyList())
    }

    private fun drawMoodBlob(canvas: Canvas, cx: Float, cy: Float, r: Float, mood: MoodType) {
        val blobPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(62, 50, 82)
            style = Paint.Style.STROKE
            strokeWidth = (r * 0.13f).coerceAtLeast(1.8f)
            strokeCap = Paint.Cap.ROUND
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(62, 50, 82)
        }
        blobPaint.color = when (mood) {
            MoodType.KISS -> Color.rgb(249, 198, 212)
            MoodType.GREAT -> Color.rgb(251, 200, 234)
            MoodType.NORMAL -> Color.rgb(245, 222, 168)
            MoodType.TIRED -> Color.rgb(145, 212, 250)
            MoodType.ANGRY -> Color.rgb(248, 160, 174)
        }
        canvas.drawCircle(cx, cy, r, blobPaint)
        val eyeR = (r * 0.11f).coerceAtLeast(1.5f)
        canvas.drawCircle(cx - r * 0.30f, cy - r * 0.14f, eyeR, dotPaint)
        canvas.drawCircle(cx + r * 0.30f, cy - r * 0.14f, eyeR, dotPaint)
        val mouthY = cy + r * 0.22f
        when (mood) {
            MoodType.GREAT, MoodType.KISS -> {
                val mRect = RectF(cx - r * 0.28f, cy, cx + r * 0.28f, cy + r * 0.38f)
                canvas.drawArc(mRect, 15f, 150f, false, facePaint)
            }
            MoodType.NORMAL -> canvas.drawLine(cx - r * 0.24f, mouthY, cx + r * 0.24f, mouthY, facePaint)
            MoodType.TIRED, MoodType.ANGRY -> {
                val mRect = RectF(cx - r * 0.26f, cy + r * 0.16f, cx + r * 0.26f, cy + r * 0.50f)
                canvas.drawArc(mRect, 200f, 140f, false, facePaint)
            }
        }
    }

    /** Renders the 3 Sáng/Trưa/Tối mood slot icons centered cleanly inside a compact bar. */
    fun renderMoodSlotRowBitmap(
        entries: List<MoodEntry>,
        hasBg: Boolean,
        outW: Int = 220,
        outH: Int = 60,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val r = outH * 0.34f
        val gap = r * 2.55f
        val startX = outW / 2f - gap
        val cy = outH / 2f
        val emptyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (hasBg) Color.argb(115, 255, 255, 255) else Color.argb(140, 160, 145, 200)
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
        }
        com.vn.hieuly.core.model.MoodSlot.entries.forEachIndexed { idx, slot ->
            val cx = startX + idx * gap
            val entry = entries.firstOrNull { com.vn.hieuly.core.model.MoodSlot.fromKey(it.slot) == slot }
            if (entry != null) {
                drawMoodBlob(canvas, cx, cy, r, MoodType.fromKey(entry.moodType))
            } else {
                canvas.drawCircle(cx, cy, r * 0.85f, emptyPaint)
            }
        }
        return bmp
    }

    /** Renders a bigger translucent glass jar containing mood blobs (supports bounce animation offsets!). */
    fun renderMoodJarBitmap(
        entries: List<MoodEntry>,
        hasBg: Boolean,
        isMonthMode: Boolean = false,
        bounceSeed: Int = 0,
        outW: Int = 240,
        outH: Int = 220,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val jarLeft = outW * 0.08f
        val jarRight = outW * 0.92f
        val jarTop = outH * 0.16f
        val jarBottom = outH * 0.94f
        val jarRect = RectF(jarLeft, jarTop, jarRight, jarBottom)

        // Jar body fill (frosted glass)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (hasBg) Color.argb(72, 255, 255, 255) else Color.argb(185, 255, 255, 255)
        }
        canvas.drawRoundRect(jarRect, 36f, 36f, fillPaint)

        // Clip blobs inside the jar body
        canvas.save()
        val clipPath = android.graphics.Path().apply { addRoundRect(jarRect, 34f, 34f, android.graphics.Path.Direction.CW) }
        canvas.clipPath(clipPath)

        val rng = java.util.Random((bounceSeed * 9973 + 42).toLong())
        val isBouncing = bounceSeed > 0
        if (!isMonthMode) {
            val blobPositions = listOf(
                Pair(0.32f, 0.78f),
                Pair(0.68f, 0.78f),
                Pair(0.50f, 0.61f),
                Pair(0.30f, 0.48f),
                Pair(0.70f, 0.48f),
                Pair(0.50f, 0.34f),
            )
            val blobR = outW * 0.12f
            entries.take(6).forEachIndexed { idx, entry ->
                val (px, py) = blobPositions[idx]
                val jitterX = if (isBouncing) (rng.nextFloat() - 0.5f) * outW * 0.16f else 0f
                val jumpY = if (isBouncing) -outH * (0.06f + rng.nextFloat() * 0.18f) else 0f
                val cx = (outW * px + jitterX).coerceIn(jarLeft + blobR + 6f, jarRight - blobR - 6f)
                val cy = (outH * py + jumpY).coerceIn(jarTop + blobR + 6f, jarBottom - blobR - 6f)
                drawMoodBlob(canvas, cx, cy, blobR, MoodType.fromKey(entry.moodType))
            }
        } else {
            val blobR = (outW * 0.065f).coerceAtLeast(11f)
            val usableW = (jarRight - jarLeft) - blobR * 2f - 12f
            val stepX = blobR * 2.08f
            val cols = (usableW / stepX).toInt().coerceAtLeast(4)
            entries.take(42).forEachIndexed { idx, entry ->
                val row = idx / cols
                val col = idx % cols
                val stagger = if (row % 2 == 1) blobR * 0.65f else 0f
                val jitterX = if (isBouncing) (rng.nextFloat() - 0.5f) * blobR * 1.4f else 0f
                val jumpY = if (isBouncing) -blobR * (0.6f + rng.nextFloat() * 1.8f) else 0f
                val cx = (jarLeft + blobR + 8f + col * stepX + stagger + jitterX)
                    .coerceIn(jarLeft + blobR + 4f, jarRight - blobR - 4f)
                val cy = (jarBottom - blobR - 8f - row * blobR * 1.9f + jumpY)
                    .coerceIn(jarTop + blobR + 4f, jarBottom - blobR - 4f)
                drawMoodBlob(canvas, cx, cy, blobR, MoodType.fromKey(entry.moodType))
            }
        }
        canvas.restore()

        // Jar specular rim & lid
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            color = if (hasBg) Color.argb(200, 255, 255, 255) else Color.argb(185, 150, 130, 210)
        }
        canvas.drawRoundRect(jarRect, 36f, 36f, rimPaint)
        val lidRect = RectF(outW * 0.18f, outH * 0.07f, outW * 0.82f, outH * 0.17f)
        val lidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(236, 152, 174)
        }
        canvas.drawRoundRect(lidRect, 12f, 12f, lidPaint)
        val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(outW * 0.50f, outH * 0.06f, 9f, knobPaint)
        return bmp
    }

    suspend fun refreshAllWidgets(context: Context) {
        runCatching { LoveDaysWidget().updateAll(context) }
        runCatching { CycleSummaryWidget().updateAll(context) }
        runCatching { PetStatusWidget().updateAll(context) }
        runCatching { ScreenNoteWidget().updateAll(context) }
        runCatching { MoodJarWidget().updateAll(context) }
    }

    /**
     * Renders a Liquid Glass frosted + blurred + specular-bordered widget background bitmap
     * directly from the user's custom widget wallpaper and live AppearanceSettings.
     */
    fun loadLiquidGlassBgBitmap(
        context: Context,
        glassEnabled: Boolean,
        glassBlurDp: Float,
        glassOpacity: Float,
        dimAlpha: Float,
        outW: Int = 640,
        outH: Int = 360,
        cornerRadiusPx: Float = 44f,
    ): Bitmap? {
        val raw = loadBgBitmap(context) ?: return null
        return runCatching {
            val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(out)

            // Center-crop raw image to target aspect ratio
            val srcRatio = raw.width.toFloat() / raw.height.toFloat().coerceAtLeast(1f)
            val dstRatio = outW.toFloat() / outH.toFloat()
            val cropRect = if (srcRatio > dstRatio) {
                val cw = (raw.height * dstRatio).toInt().coerceIn(1, raw.width)
                val x = (raw.width - cw) / 2
                android.graphics.Rect(x, 0, x + cw, raw.height)
            } else {
                val ch = (raw.width / dstRatio).toInt().coerceIn(1, raw.height)
                val y = (raw.height - ch) / 2
                android.graphics.Rect(0, y, raw.width, y + ch)
            }

            // Fast optical frosted blur via downscale + upscale when Liquid Glass is enabled
            val effectiveBlur = if (glassEnabled) glassBlurDp.coerceIn(0f, 16f) else 0f
            val baseScaled = if (effectiveBlur > 0.5f) {
                val factor = (1f + effectiveBlur * 0.75f).coerceIn(1.5f, 10f)
                val tinyW = (outW / factor).toInt().coerceAtLeast(24)
                val tinyH = (outH / factor).toInt().coerceAtLeast(16)
                val cropped = Bitmap.createBitmap(raw, cropRect.left, cropRect.top, cropRect.width(), cropRect.height())
                val tiny = Bitmap.createScaledBitmap(cropped, tinyW, tinyH, true)
                val blurred = Bitmap.createScaledBitmap(tiny, outW, outH, true)
                if (cropped !== raw) cropped.recycle()
                tiny.recycle()
                blurred
            } else {
                val cropped = Bitmap.createBitmap(raw, cropRect.left, cropRect.top, cropRect.width(), cropRect.height())
                val scaled = Bitmap.createScaledBitmap(cropped, outW, outH, true)
                if (cropped !== raw) cropped.recycle()
                scaled
            }

            // Full-bleed frosted Liquid Glass bitmap (let Glance's native cornerRadius clip smoothly on every launcher!)
            val dstRect = RectF(0f, 0f, outW.toFloat(), outH.toFloat())
            canvas.drawBitmap(baseScaled, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG))
            baseScaled.recycle()

            // Dark scrim for text readability
            val scrimAlpha = (dimAlpha.coerceIn(0f, 0.70f) * 255f).toInt()
            if (scrimAlpha > 0) {
                val scrimPaint = Paint().apply {
                    color = Color.argb(scrimAlpha, 12, 8, 24)
                }
                canvas.drawRect(dstRect, scrimPaint)
            }

            if (glassEnabled) {
                // Soft diagonal Liquid Glass sheen matching user's opacity slider
                val frostAlpha = (glassOpacity.coerceIn(0f, 0.45f) * 0.55f * 255f).toInt().coerceIn(14, 64)
                val sheenPaint = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, outW.toFloat(), outH.toFloat(),
                        intArrayOf(
                            Color.argb((frostAlpha + 26).coerceAtMost(105), 255, 255, 255),
                            Color.argb(frostAlpha / 2, 232, 224, 255),
                            Color.argb(frostAlpha / 3, 255, 235, 248),
                            Color.argb((frostAlpha + 10).coerceAtMost(85), 255, 255, 255),
                        ),
                        floatArrayOf(0f, 0.35f, 0.70f, 1f),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRect(dstRect, sheenPaint)
            }
            out
        }.getOrNull()
    }

    /** Renders a crisp Monday-first monthly cycle calendar bitmap for CycleSummaryWidget. */
    fun renderCycleCalendarBitmap(
        profile: CycleProfile?,
        yearMonth: YearMonth = YearMonth.now(),
        hasBg: Boolean = true,
        outW: Int = 360,
        outH: Int = 256,
        showHeader: Boolean = false,
    ): Bitmap {
        val bmp = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(2f, 2f, outW - 2f, outH - 2f)

        // Subtle frosted Liquid Glass card surface behind the calendar grid
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (hasBg) Color.argb(66, 255, 255, 255) else Color.argb(175, 255, 255, 255)
        }
        canvas.drawRoundRect(rect, 26f, 26f, bgPaint)
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = if (hasBg) Color.argb(120, 255, 255, 255) else Color.argb(90, 190, 120, 155)
        }
        canvas.drawRoundRect(rect, 26f, 26f, rimPaint)

        val primaryText = if (hasBg) Color.WHITE else Color.rgb(43, 34, 66)
        val subText = if (hasBg) Color.argb(220, 245, 238, 255) else Color.rgb(95, 78, 120)

        val topOffset = if (showHeader) {
            val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryText
                textSize = 22f
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("Tháng ${yearMonth.monthValue}, ${yearMonth.year}", outW / 2f, 30f, headerPaint)
            34f
        } else {
            6f
        }

        // Weekday labels (Monday first: T2..CN)
        val daysHeader = arrayOf("T2", "T3", "T4", "T5", "T6", "T7", "CN")
        val padX = 16f
        val cellW = (outW - padX * 2f) / 7f
        val wdPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = subText
            textSize = 16.5f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        daysHeader.forEachIndexed { i, label ->
            canvas.drawText(label, padX + cellW * i + cellW / 2f, topOffset + 22f, wdPaint)
        }

        // Day grid
        val today = LocalDate.now()
        val firstDay = yearMonth.atDay(1)
        val startOffset = firstDay.dayOfWeek.value - 1 // Monday=0 .. Sunday=6
        val daysInMonth = yearMonth.lengthOfMonth()
        val totalRows = ((startOffset + daysInMonth + 6) / 7).coerceAtLeast(5)
        val gridTop = topOffset + 32f
        val gridBottom = outH - 34f
        val cellH = (gridBottom - gridTop) / totalRows.toFloat()
        val radius = minOf(cellW, cellH) * 0.44f

        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = if (hasBg) Color.WHITE else Color.rgb(31, 22, 53)
        }
        val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 17.5f
            textAlign = Paint.Align.CENTER
        }
        val fm = numPaint.fontMetrics
        val textCenterOffset = -(fm.ascent + fm.descent) / 2f

        for (day in 1..daysInMonth) {
            val slot = startOffset + day - 1
            val col = slot % 7
            val row = slot / 7
            val cx = padX + cellW * col + cellW / 2f
            val cy = gridTop + cellH * row + cellH / 2f
            val date = yearMonth.atDay(day)
            val kind = profile?.let { CycleCalculator.dayKind(date, it) } ?: CycleDayKind.NORMAL
            val isToday = date == today

            when (kind) {
                CycleDayKind.ACTUAL_PERIOD, CycleDayKind.PREDICTED_PERIOD -> {
                    circlePaint.color = Color.rgb(244, 63, 94)
                    canvas.drawCircle(cx, cy, radius, circlePaint)
                    numPaint.color = Color.WHITE
                    numPaint.isFakeBoldText = true
                }
                CycleDayKind.OVULATION -> {
                    circlePaint.color = Color.rgb(6, 182, 212)
                    canvas.drawCircle(cx, cy, radius, circlePaint)
                    numPaint.color = Color.WHITE
                    numPaint.isFakeBoldText = true
                }
                CycleDayKind.FERTILE -> {
                    circlePaint.color = if (hasBg) Color.argb(145, 16, 185, 129) else Color.argb(105, 16, 185, 129)
                    canvas.drawCircle(cx, cy, radius, circlePaint)
                    numPaint.color = if (hasBg) Color.WHITE else Color.rgb(18, 66, 49)
                    numPaint.isFakeBoldText = true
                }
                CycleDayKind.NORMAL -> {
                    numPaint.color = primaryText
                    numPaint.isFakeBoldText = isToday
                }
            }

            if (isToday) {
                canvas.drawCircle(cx, cy, radius, ringPaint)
            }
            canvas.drawText(day.toString(), cx, cy + textCenterOffset, numPaint)
        }

        // Mathematically centered legend at the bottom
        val legendY = outH - 13f
        val dotR = 5f
        val dotTextGap = 5f
        val itemGap = 18f
        val legPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = subText
            textSize = 13.5f
            textAlign = Paint.Align.LEFT
        }
        val legendEntries = listOf(
            Color.rgb(244, 63, 94) to "Kỳ kinh",
            Color.rgb(16, 185, 129) to "Dễ thụ thai",
            Color.rgb(6, 182, 212) to "Rụng trứng",
        )
        val entryWidths = legendEntries.map { (_, text) ->
            dotR * 2f + dotTextGap + legPaint.measureText(text)
        }
        val totalLegendW = entryWidths.sum() + itemGap * (legendEntries.size - 1)
        var curX = (outW - totalLegendW) / 2f
        legendEntries.forEachIndexed { idx, (col, text) ->
            circlePaint.color = col
            canvas.drawCircle(curX + dotR, legendY - 4f, dotR, circlePaint)
            canvas.drawText(text, curX + dotR * 2f + dotTextGap, legendY, legPaint)
            curX += entryWidths[idx] + itemGap
        }
        return bmp
    }
}

data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
