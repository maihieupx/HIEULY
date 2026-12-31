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
import com.vn.hieuly.core.model.CyclePeriod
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

    @Volatile
    private var cachedGlassBgKey: String = ""
    @Volatile
    private var cachedGlassBgBitmap: Bitmap? = null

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
        cachedGlassBgKey = ""
        cachedGlassBgBitmap = null
    }

    fun clearBg(context: Context) {
        bgFile(context).delete()
        cachedGlassBgKey = ""
        cachedGlassBgBitmap = null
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

    /** Exact pixel-matched port of MoodJarScreen's drawMoodBlob (5 untouched originals + 11 kawaii mochi moods). */
    internal fun drawMoodBlob(canvas: Canvas, cx: Float, cy: Float, r: Float, mood: MoodType, angleDeg: Float = 0f) {
        canvas.save()
        canvas.translate(cx, cy)
        if (angleDeg != 0f) canvas.rotate(angleDeg)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mood.colorHex.toInt()
            style = Paint.Style.FILL
        }

        // Top leaf sprout behind head for CHILL matcha mochi
        if (mood == MoodType.CHILL) {
            val stemPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(67, 160, 71)
                style = Paint.Style.STROKE
                strokeWidth = (r * 0.10f).coerceAtLeast(1.3f)
                strokeCap = Paint.Cap.ROUND
            }
            canvas.drawLine(0f, -r * 0.84f, r * 0.06f, -r * 0.98f, stemPaint)
            val leafPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.rgb(102, 187, 106)
                style = Paint.Style.FILL
            }
            canvas.save()
            canvas.translate(r * 0.18f, -r * 0.96f)
            canvas.rotate(-22f)
            canvas.drawOval(RectF(-r * 0.15f, -r * 0.08f, r * 0.15f, r * 0.08f), leafPaint)
            canvas.restore()
        }

        when (mood) {
            MoodType.KISS -> {
                val p = android.graphics.Path().apply {
                    moveTo(0f, r * 0.78f)
                    cubicTo(-r * 1.15f, r * 0.10f, -r * 1.05f, -r * 0.85f, 0f, -r * 0.30f)
                    cubicTo(r * 1.05f, -r * 0.85f, r * 1.15f, r * 0.10f, 0f, r * 0.78f)
                    close()
                }
                canvas.drawPath(p, fillPaint)
            }
            MoodType.NORMAL, MoodType.LOVING, MoodType.CHILL, MoodType.WORRIED -> {
                val rr = RectF(-r * 0.92f, -r * 0.88f, r * 0.92f, r * 0.88f)
                val cr = if (mood == MoodType.LOVING) r * 0.65f else r * 0.62f
                canvas.drawRoundRect(rr, cr, cr, fillPaint)
            }
            else -> canvas.drawCircle(0f, 0f, r, fillPaint)
        }

        // Rosy cheeks (extra rosy on SHY & SULKY)
        val cheekAlpha = when (mood) {
            MoodType.SHY -> 166
            MoodType.SULKY -> 148
            else -> 115
        }
        val cheekR = when (mood) {
            MoodType.SHY -> r * 0.21f
            MoodType.SULKY -> r * 0.19f
            else -> r * 0.16f
        }
        val cheekPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(cheekAlpha, 255, 139, 167) // #FF8BA7
        }
        canvas.drawCircle(-r * 0.46f, r * 0.14f, cheekR, cheekPaint)
        canvas.drawCircle(r * 0.46f, r * 0.14f, cheekR, cheekPaint)

        // Exact facial ink strokes (scale floor gracefully for tiny full-month 186-icon widget blobs)
        val inkColor = Color.rgb(62, 53, 80) // #3E3550
        val minStroke = if (r < 9f) 0.95f else 1.6f
        val strokeW = (r * 0.13f).coerceAtLeast(minStroke)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            style = Paint.Style.FILL
        }

        when (mood) {
            // --- 5 ORIGINAL MOODS (100% UNCHANGED) ---
            MoodType.GREAT -> {
                canvas.drawLine(-r * 0.42f, -r * 0.16f, -r * 0.22f, -r * 0.04f, strokePaint)
                canvas.drawLine(-r * 0.42f, r * 0.08f, -r * 0.22f, -r * 0.04f, strokePaint)
                canvas.drawLine(r * 0.42f, -r * 0.16f, r * 0.22f, -r * 0.04f, strokePaint)
                canvas.drawLine(r * 0.42f, r * 0.08f, r * 0.22f, -r * 0.04f, strokePaint)
                val m = android.graphics.Path().apply {
                    moveTo(-r * 0.20f, r * 0.20f)
                    quadTo(0f, r * 0.48f, r * 0.20f, r * 0.20f)
                }
                canvas.drawPath(m, strokePaint)
            }
            MoodType.KISS -> {
                canvas.drawCircle(-r * 0.28f, -r * 0.10f, r * 0.09f, dotPaint)
                canvas.drawCircle(r * 0.28f, -r * 0.10f, r * 0.09f, dotPaint)
                val m = android.graphics.Path().apply {
                    moveTo(0f, r * 0.08f)
                    quadTo(r * 0.20f, r * 0.16f, 0f, r * 0.24f)
                    quadTo(r * 0.20f, r * 0.32f, 0f, r * 0.40f)
                }
                canvas.drawPath(m, strokePaint)
            }
            MoodType.NORMAL -> {
                canvas.drawCircle(-r * 0.26f, -r * 0.08f, r * 0.085f, dotPaint)
                canvas.drawCircle(r * 0.26f, -r * 0.08f, r * 0.085f, dotPaint)
                canvas.drawLine(-r * 0.12f, r * 0.24f, r * 0.12f, r * 0.24f, strokePaint)
            }
            MoodType.TIRED -> {
                canvas.drawLine(-r * 0.42f, -r * 0.06f, -r * 0.18f, -r * 0.14f, strokePaint)
                canvas.drawLine(r * 0.18f, -r * 0.14f, r * 0.42f, -r * 0.06f, strokePaint)
                val m = android.graphics.Path().apply {
                    moveTo(-r * 0.20f, r * 0.34f)
                    quadTo(0f, r * 0.12f, r * 0.20f, r * 0.34f)
                }
                canvas.drawPath(m, strokePaint)
            }
            MoodType.ANGRY -> {
                canvas.drawLine(-r * 0.44f, -r * 0.20f, -r * 0.16f, -r * 0.02f, strokePaint)
                canvas.drawLine(r * 0.44f, -r * 0.20f, r * 0.16f, -r * 0.02f, strokePaint)
                val m = android.graphics.Path().apply {
                    moveTo(-r * 0.18f, r * 0.34f)
                    quadTo(0f, r * 0.16f, r * 0.18f, r * 0.34f)
                }
                canvas.drawPath(m, strokePaint)
            }

            // --- 11 NEW KAWAII PASTEL MOCHI MOODS ---
            MoodType.HAPPY -> {
                val eyes = android.graphics.Path().apply {
                    moveTo(-r * 0.40f, -r * 0.05f)
                    quadTo(-r * 0.28f, -r * 0.24f, -r * 0.16f, -r * 0.05f)
                    moveTo(r * 0.16f, -r * 0.05f)
                    quadTo(r * 0.28f, -r * 0.24f, r * 0.40f, -r * 0.05f)
                }
                canvas.drawPath(eyes, strokePaint)
                val m = android.graphics.Path().apply {
                    moveTo(-r * 0.22f, r * 0.18f)
                    quadTo(0f, r * 0.45f, r * 0.22f, r * 0.18f)
                }
                canvas.drawPath(m, strokePaint)
            }
            MoodType.LOVING -> {
                val heartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(230, 57, 115) // #E63973
                    style = Paint.Style.FILL
                }
                val hr = r * 0.21f
                for (hx in floatArrayOf(-r * 0.29f, r * 0.29f)) {
                    val hy = -r * 0.11f
                    val hp = android.graphics.Path().apply {
                        moveTo(hx, hy + hr * 0.80f)
                        cubicTo(hx - hr * 1.18f, hy + hr * 0.08f, hx - hr * 1.05f, hy - hr * 0.88f, hx, hy - hr * 0.28f)
                        cubicTo(hx + hr * 1.05f, hy - hr * 0.88f, hx + hr * 1.18f, hy + hr * 0.08f, hx, hy + hr * 0.80f)
                        close()
                    }
                    canvas.drawPath(hp, heartPaint)
                }
                val m = android.graphics.Path().apply {
                    moveTo(-r * 0.19f, r * 0.20f)
                    quadTo(0f, r * 0.43f, r * 0.19f, r * 0.20f)
                }
                canvas.drawPath(m, strokePaint)
            }
            MoodType.EXCITED -> {
                val sr = r * 0.21f
                val si = r * 0.068f
                val twinklePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = Paint.Style.FILL
                }
                for (sx in floatArrayOf(-r * 0.29f, r * 0.29f)) {
                    val sy = -r * 0.11f
                    val sp = android.graphics.Path().apply {
                        moveTo(sx, sy - sr)
                        lineTo(sx + si, sy - si)
                        lineTo(sx + sr, sy)
                        lineTo(sx + si, sy + si)
                        lineTo(sx, sy + sr)
                        lineTo(sx - si, sy + si)
                        lineTo(sx - sr, sy)
                        lineTo(sx - si, sy - si)
                        close()
                    }
                    canvas.drawPath(sp, dotPaint)
                    canvas.drawCircle(sx, sy, r * 0.038f, twinklePaint)
                }
                val mouthFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(240, 98, 146) // #F06292
                    style = Paint.Style.FILL
                }
                val mp = android.graphics.Path().apply {
                    moveTo(-r * 0.22f, r * 0.18f)
                    lineTo(r * 0.22f, r * 0.18f)
                    quadTo(0f, r * 0.54f, -r * 0.22f, r * 0.18f)
                    close()
                }
                canvas.drawPath(mp, mouthFill)
                val thinStroke = Paint(strokePaint).apply { strokeWidth = strokeW * 0.85f }
                canvas.drawPath(mp, thinStroke)
            }
            MoodType.SHY -> {
                val blushTickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(232, 93, 136)
                    style = Paint.Style.STROKE
                    strokeWidth = (strokeW * 0.65f).coerceAtLeast(1.1f)
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(-r * 0.52f, r * 0.19f, -r * 0.45f, r * 0.09f, blushTickPaint)
                canvas.drawLine(-r * 0.43f, r * 0.19f, -r * 0.36f, r * 0.09f, blushTickPaint)
                canvas.drawLine(r * 0.36f, r * 0.19f, r * 0.43f, r * 0.09f, blushTickPaint)
                canvas.drawLine(r * 0.45f, r * 0.19f, r * 0.52f, r * 0.09f, blushTickPaint)

                canvas.drawCircle(-r * 0.24f, -r * 0.08f, r * 0.088f, dotPaint)
                canvas.drawCircle(r * 0.24f, -r * 0.08f, r * 0.088f, dotPaint)
                val browPaint = Paint(strokePaint).apply { strokeWidth = strokeW * 0.80f }
                canvas.drawLine(-r * 0.36f, -r * 0.22f, -r * 0.20f, -r * 0.27f, browPaint)
                canvas.drawLine(r * 0.20f, -r * 0.27f, r * 0.36f, -r * 0.22f, browPaint)

                val m = android.graphics.Path().apply {
                    moveTo(-r * 0.20f, r * 0.22f)
                    quadTo(-r * 0.10f, r * 0.36f, 0f, r * 0.23f)
                    quadTo(r * 0.10f, r * 0.36f, r * 0.20f, r * 0.22f)
                }
                canvas.drawPath(m, strokePaint)
            }
            MoodType.CHILL -> {
                val eyes = android.graphics.Path().apply {
                    moveTo(-r * 0.40f, -r * 0.12f)
                    quadTo(-r * 0.28f, r * 0.04f, -r * 0.16f, -r * 0.12f)
                    moveTo(r * 0.16f, -r * 0.12f)
                    quadTo(r * 0.28f, r * 0.04f, r * 0.40f, -r * 0.12f)
                }
                canvas.drawPath(eyes, strokePaint)
                val m = android.graphics.Path().apply {
                    moveTo(-r * 0.16f, r * 0.22f)
                    quadTo(0f, r * 0.36f, r * 0.16f, r * 0.22f)
                }
                canvas.drawPath(m, strokePaint)
            }
            MoodType.MISSING -> {
                val whitePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(-r * 0.27f, -r * 0.08f, r * 0.145f, dotPaint)
                canvas.drawCircle(r * 0.27f, -r * 0.08f, r * 0.145f, dotPaint)
                canvas.drawCircle(-r * 0.31f, -r * 0.12f, r * 0.055f, whitePaint)
                canvas.drawCircle(r * 0.23f, -r * 0.12f, r * 0.055f, whitePaint)

                val browPaint = Paint(strokePaint).apply { strokeWidth = strokeW * 0.80f }
                canvas.drawLine(-r * 0.39f, -r * 0.24f, -r * 0.20f, -r * 0.30f, browPaint)
                canvas.drawLine(r * 0.20f, -r * 0.30f, r * 0.39f, -r * 0.24f, browPaint)

                val m = android.graphics.Path().apply {
                    moveTo(-r * 0.13f, r * 0.30f)
                    quadTo(0f, r * 0.20f, r * 0.13f, r * 0.30f)
                }
                canvas.drawPath(m, strokePaint)

                val miniHeartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(244, 91, 154) // #F45B9A
                    style = Paint.Style.FILL
                }
                val hx = r * 0.54f
                val hy = -r * 0.44f
                val hr = r * 0.16f
                val hp = android.graphics.Path().apply {
                    moveTo(hx, hy + hr * 0.80f)
                    cubicTo(hx - hr * 1.18f, hy + hr * 0.08f, hx - hr * 1.05f, hy - hr * 0.88f, hx, hy - hr * 0.28f)
                    cubicTo(hx + hr * 1.05f, hy - hr * 0.88f, hx + hr * 1.18f, hy + hr * 0.08f, hx, hy + hr * 0.80f)
                    close()
                }
                canvas.drawPath(hp, miniHeartPaint)
            }
            MoodType.SAD -> {
                val tearPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(56, 189, 248) // #38BDF8
                    style = Paint.Style.STROKE
                    strokeWidth = (strokeW * 1.18f).coerceAtLeast(1.8f)
                    strokeCap = Paint.Cap.ROUND
                }
                canvas.drawLine(-r * 0.29f, -r * 0.01f, -r * 0.29f, r * 0.34f, tearPaint)
                canvas.drawLine(r * 0.29f, -r * 0.01f, r * 0.29f, r * 0.34f, tearPaint)

                val eyes = android.graphics.Path().apply {
                    moveTo(-r * 0.41f, -r * 0.04f)
                    quadTo(-r * 0.28f, -r * 0.18f, -r * 0.16f, -r * 0.08f)
                    moveTo(r * 0.16f, -r * 0.08f)
                    quadTo(r * 0.28f, -r * 0.18f, r * 0.41f, -r * 0.04f)
                }
                canvas.drawPath(eyes, strokePaint)
                val m = android.graphics.Path().apply {
                    moveTo(-r * 0.18f, r * 0.36f)
                    quadTo(0f, r * 0.18f, r * 0.18f, r * 0.36f)
                }
                canvas.drawPath(m, strokePaint)
            }
            MoodType.WORRIED -> {
                canvas.drawCircle(-r * 0.26f, -r * 0.04f, r * 0.085f, dotPaint)
                canvas.drawCircle(r * 0.26f, -r * 0.04f, r * 0.085f, dotPaint)
                val browPaint = Paint(strokePaint).apply { strokeWidth = strokeW * 0.85f }
                canvas.drawLine(-r * 0.40f, -r * 0.17f, -r * 0.18f, -r * 0.26f, browPaint)
                canvas.drawLine(r * 0.18f, -r * 0.26f, r * 0.40f, -r * 0.17f, browPaint)

                val m = android.graphics.Path().apply {
                    moveTo(-r * 0.24f, r * 0.28f)
                    quadTo(-r * 0.12f, r * 0.17f, 0f, r * 0.28f)
                    quadTo(r * 0.12f, r * 0.39f, r * 0.24f, r * 0.28f)
                }
                canvas.drawPath(m, strokePaint)

                val sweatPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(41, 182, 246) // #29B6F6
                    style = Paint.Style.FILL
                }
                val sp = android.graphics.Path().apply {
                    moveTo(r * 0.56f, -r * 0.54f)
                    cubicTo(r * 0.42f, -r * 0.34f, r * 0.44f, -r * 0.18f, r * 0.56f, -r * 0.18f)
                    cubicTo(r * 0.68f, -r * 0.18f, r * 0.70f, -r * 0.34f, r * 0.56f, -r * 0.54f)
                    close()
                }
                canvas.drawPath(sp, sweatPaint)
            }
            MoodType.SLEEPY -> {
                val eyes = android.graphics.Path().apply {
                    moveTo(-r * 0.40f, -r * 0.10f)
                    quadTo(-r * 0.28f, r * 0.04f, -r * 0.16f, -r * 0.10f)
                    moveTo(r * 0.16f, -r * 0.10f)
                    quadTo(r * 0.28f, r * 0.04f, r * 0.40f, -r * 0.10f)
                }
                canvas.drawPath(eyes, strokePaint)
                val yawnFill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(229, 115, 153)
                    style = Paint.Style.FILL
                }
                canvas.drawCircle(0f, r * 0.26f, r * 0.115f, yawnFill)
                val thinStroke = Paint(strokePaint).apply { strokeWidth = strokeW * 0.85f }
                canvas.drawCircle(0f, r * 0.26f, r * 0.115f, thinStroke)

                val zPaint = Paint(strokePaint).apply {
                    color = Color.rgb(91, 80, 122)
                    strokeWidth = (strokeW * 0.78f).coerceAtLeast(1.2f)
                }
                val zp = android.graphics.Path().apply {
                    moveTo(r * 0.38f, -r * 0.54f)
                    lineTo(r * 0.58f, -r * 0.54f)
                    lineTo(r * 0.38f, -r * 0.34f)
                    lineTo(r * 0.58f, -r * 0.34f)
                }
                canvas.drawPath(zp, zPaint)
            }
            MoodType.HUNGRY -> {
                canvas.drawCircle(-r * 0.27f, -r * 0.10f, r * 0.095f, dotPaint)
                canvas.drawCircle(r * 0.27f, -r * 0.10f, r * 0.095f, dotPaint)
                val tonguePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.rgb(251, 113, 133) // #FB7185
                    style = Paint.Style.FILL
                }
                val tp = android.graphics.Path().apply {
                    moveTo(r * 0.02f, r * 0.26f)
                    cubicTo(r * 0.04f, r * 0.50f, r * 0.26f, r * 0.46f, r * 0.22f, r * 0.21f)
                    close()
                }
                canvas.drawPath(tp, tonguePaint)
                val m = android.graphics.Path().apply {
                    moveTo(-r * 0.24f, r * 0.18f)
                    quadTo(0f, r * 0.40f, r * 0.24f, r * 0.18f)
                }
                canvas.drawPath(m, strokePaint)
            }
            MoodType.SULKY -> {
                canvas.drawCircle(-r * 0.22f, -r * 0.05f, r * 0.088f, dotPaint)
                canvas.drawCircle(r * 0.32f, -r * 0.05f, r * 0.088f, dotPaint)
                val browPaint = Paint(strokePaint).apply { strokeWidth = strokeW * 0.85f }
                canvas.drawLine(-r * 0.38f, -r * 0.20f, -r * 0.17f, -r * 0.15f, browPaint)
                canvas.drawLine(r * 0.21f, -r * 0.15f, r * 0.42f, -r * 0.20f, browPaint)

                val m = android.graphics.Path().apply {
                    moveTo(-r * 0.15f, r * 0.31f)
                    quadTo(0f, r * 0.16f, r * 0.15f, r * 0.31f)
                }
                canvas.drawPath(m, strokePaint)
                val puff = android.graphics.Path().apply {
                    moveTo(-r * 0.22f, r * 0.20f)
                    quadTo(-r * 0.30f, r * 0.27f, -r * 0.22f, r * 0.34f)
                }
                canvas.drawPath(puff, browPaint)
            }
        }
        canvas.restore()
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

    /**
     * Renders a bigger translucent glass jar containing smaller exact in-app mood blobs.
     * bounceFrame: 0 = resting, 1..6 = animated gravity parabola (launch up -> peak -> fall -> mini rebound -> settle).
     * shuffleSeed: changes on each tap so the blobs truly reshuffle into a new pile & rotations when landing!
     */
    fun renderMoodJarBitmap(
        entries: List<MoodEntry>,
        hasBg: Boolean,
        isMonthMode: Boolean = false,
        bounceFrame: Int = 0,
        shuffleSeed: Int = 0,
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

        // Smooth continuous multi-bounce damped physics curve (frame 0 = rest, 1..17 = ~28 FPS arc, 18 -> 0 rest)
        val totalFrames = 18f
        val t = (bounceFrame.coerceIn(0, 18)) / totalFrames
        val heightCurve = when {
            bounceFrame <= 0 || bounceFrame >= 18 -> 0f
            t < 0.56f -> {
                val u = t / 0.56f
                kotlin.math.sin(u * Math.PI).toFloat()
            }
            t < 0.83f -> {
                val u = (t - 0.56f) / 0.27f
                0.38f * kotlin.math.sin(u * Math.PI).toFloat()
            }
            else -> {
                val u = (t - 0.83f) / 0.17f
                0.12f * kotlin.math.sin(u * Math.PI).toFloat()
            }
        }

        // Clip blobs inside the jar body
        canvas.save()
        val clipPath = android.graphics.Path().apply { addRoundRect(jarRect, 34f, 34f, android.graphics.Path.Direction.CW) }
        canvas.clipPath(clipPath)

        // Reshuffle order deterministically from shuffleSeed so each tap produces a genuinely new pile!
        val shuffleRng = java.util.Random((shuffleSeed * 7919 + 1337).toLong())
        val orderedEntries = if (shuffleSeed > 0 && entries.size > 1) {
            entries.shuffled(shuffleRng)
        } else {
            entries
        }

        val maxLift = (jarBottom - jarTop) * 0.54f
        if (!isMonthMode) {
            // Hũ ngày (up to 6 entries): bigger, expressive blobs!
            val blobR = outW * 0.114f
            val usableW = (jarRight - jarLeft) - blobR * 2f - 10f
            val stepX = blobR * 2.08f
            val cols = (usableW / stepX).toInt().coerceAtLeast(3)
            orderedEntries.take(6).forEachIndexed { idx, entry ->
                val row = idx / cols
                val col = idx % cols
                val stagger = if (row % 2 == 1) blobR * 0.45f else 0f
                val baseX = jarLeft + blobR + 8f + col * stepX + stagger
                val baseY = jarBottom - blobR - 8f - row * blobR * 1.90f
                val restJitterX = if (shuffleSeed > 0) (shuffleRng.nextFloat() - 0.5f) * blobR * 0.85f else 0f
                val restAngle = if (shuffleSeed > 0) (shuffleRng.nextFloat() - 0.5f) * 32f else 0f

                val factor = 0.74f + (idx % 3) * 0.18f
                val swayX = if (heightCurve > 0f) kotlin.math.sin(t * 10.0 + idx * 2.1 + shuffleSeed).toFloat() * 18f * heightCurve else 0f
                val liftY = -maxLift * heightCurve * factor
                val angle = restAngle + (if (heightCurve > 0f) (if (idx % 2 == 0) 1f else -1f) * 38f * heightCurve else 0f)

                val cx = (baseX + restJitterX + swayX).coerceIn(jarLeft + blobR + 4f, jarRight - blobR - 4f)
                val cy = (baseY + liftY).coerceIn(jarTop + blobR + 4f, jarBottom - blobR - 4f)
                drawMoodBlob(canvas, cx, cy, blobR, MoodType.fromKey(entry.moodType), angleDeg = angle)
            }
        } else {
            // Hũ tháng: adaptive icon radius — big & plump when few icons, shrinking smoothly so ALL 186 (31d × 2p × 3) fit ~82% full!
            val monthEntries = orderedEntries.take(186)
            val wallPad = 4f
            val innerLeft = jarLeft + wallPad
            val innerTop = jarTop + wallPad
            val innerW = (jarRight - jarLeft) - wallPad * 2f
            val innerH = (jarBottom - jarTop) - wallPad * 2f
            val innerCornerR = 32f
            val maxMonthR = minOf(innerW * 0.155f, innerH * 0.160f)
            val blobR = MoodJarPacker.computeMonthRadius(
                itemCount = monthEntries.size,
                innerW = innerW,
                innerH = innerH,
                cornerR = innerCornerR,
                maxR = maxMonthR,
                targetFillFrac = 0.82f,
                stepXFactor = 2.02f,
                rowStepYFactor = 1.76f,
                wallPad = 1.0f,
            )
            val slots = MoodJarPacker.computeHexSlots(
                r = blobR,
                itemCount = monthEntries.size,
                left = innerLeft,
                top = innerTop,
                width = innerW,
                height = innerH,
                cornerR = innerCornerR,
                stepXFactor = 2.02f,
                rowStepYFactor = 1.76f,
                wallPad = 1.0f,
            )
            val swayAmp = (blobR * 0.72f).coerceIn(6f, 15f)
            val jitterAmp = blobR * 0.34f
            val bounceScale = if (monthEntries.size <= 16) 0.56f else 0.48f
            monthEntries.forEachIndexed { idx, entry ->
                val slot = slots.getOrNull(idx) ?: return@forEachIndexed
                val restJitterX = if (shuffleSeed > 0) (shuffleRng.nextFloat() - 0.5f) * jitterAmp else 0f
                val restAngle = if (shuffleSeed > 0) (shuffleRng.nextFloat() - 0.5f) * 26f else 0f

                val factor = 0.65f + (idx % 4) * 0.13f
                val swayX = if (heightCurve > 0f) kotlin.math.sin(t * 9.0 + idx * 1.7 + shuffleSeed).toFloat() * swayAmp * heightCurve else 0f
                val liftY = -maxLift * bounceScale * heightCurve * factor
                val angle = restAngle + (if (heightCurve > 0f) (if (idx % 2 == 0) 1f else -1f) * 26f * heightCurve else 0f)
                val cx = (slot.x + restJitterX + swayX).coerceIn(innerLeft + blobR + 1f, innerLeft + innerW - blobR - 1f)
                val cy = (slot.y + liftY).coerceIn(innerTop + blobR + 1f, innerTop + innerH - blobR - 1f)
                drawMoodBlob(canvas, cx, cy, blobR, MoodType.fromKey(entry.moodType), angleDeg = angle)
            }
        }
        canvas.restore()

        // Jar specular rim & distinct lid color (Rose-Pink for Hũ ngày vs Lavender for Hũ tháng)
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
            color = if (hasBg) Color.argb(200, 255, 255, 255) else Color.argb(185, 150, 130, 210)
        }
        canvas.drawRoundRect(jarRect, 36f, 36f, rimPaint)
        val lidRect = RectF(outW * 0.17f, outH * 0.07f, outW * 0.83f, outH * 0.17f)
        val lidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isMonthMode) Color.rgb(182, 140, 232) else Color.rgb(236, 152, 174)
        }
        canvas.drawRoundRect(lidRect, 12f, 12f, lidPaint)
        val knobPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(outW * 0.50f, outH * 0.06f, 9f, knobPaint)
        return bmp
    }

    suspend fun refreshMoodWidgetOnly(context: Context) {
        runCatching { MoodJarWidget().updateAll(context) }
    }

    suspend fun refreshPetWidgetOnly(context: Context) {
        runCatching { PetStatusWidget().updateAll(context) }
    }

    suspend fun refreshCycleWidgetOnly(context: Context) {
        runCatching { CycleSummaryWidget().updateAll(context) }
    }

    suspend fun refreshAllWidgets(context: Context) {
        runCatching { LoveDaysWidget().updateAll(context) }
        runCatching { CycleSummaryWidget().updateAll(context) }
        runCatching { PetStatusWidget().updateAll(context) }
        runCatching { ScreenNoteWidget.refreshAll(context, resetToNewest = false) }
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
        val f = bgFile(context)
        if (!f.exists()) return null
        val cacheKey = "${f.lastModified()}_${f.length()}_${glassEnabled}_${"%.1f".format(glassBlurDp)}_${"%.2f".format(glassOpacity)}_${"%.2f".format(dimAlpha)}_${outW}x${outH}"
        val existing = cachedGlassBgBitmap
        if (existing != null && !existing.isRecycled && cachedGlassBgKey == cacheKey) {
            return existing
        }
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
            cachedGlassBgKey = cacheKey
            cachedGlassBgBitmap = out
            out
        }.getOrNull()
    }

    /** Renders a crisp Monday-first monthly cycle calendar bitmap for CycleSummaryWidget. */
    fun renderCycleCalendarBitmap(
        profile: CycleProfile?,
        periods: List<CyclePeriod> = emptyList(),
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

        val predictedRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            color = Color.rgb(244, 63, 94)
        }

        for (day in 1..daysInMonth) {
            val slot = startOffset + day - 1
            val col = slot % 7
            val row = slot / 7
            val cx = padX + cellW * col + cellW / 2f
            val cy = gridTop + cellH * row + cellH / 2f
            val date = yearMonth.atDay(day)
            val kind = profile?.let { CycleCalculator.dayKind(date, it, periods = periods, today = today) }
                ?: CycleDayKind.NORMAL
            val isToday = date == today

            when (kind) {
                CycleDayKind.ACTUAL_PERIOD -> {
                    circlePaint.color = Color.rgb(244, 63, 94)
                    canvas.drawCircle(cx, cy, radius, circlePaint)
                    numPaint.color = Color.WHITE
                    numPaint.isFakeBoldText = true
                }
                CycleDayKind.PREDICTED_PERIOD -> {
                    circlePaint.color = if (hasBg) Color.argb(85, 244, 63, 94) else Color.argb(55, 244, 63, 94)
                    canvas.drawCircle(cx, cy, radius, circlePaint)
                    canvas.drawCircle(cx, cy, radius - 1.2f, predictedRingPaint)
                    numPaint.color = if (hasBg) Color.WHITE else Color.rgb(190, 24, 93)
                    numPaint.isFakeBoldText = true
                }
                CycleDayKind.SPOTTING -> {
                    circlePaint.color = Color.argb(95, 251, 113, 133)
                    canvas.drawCircle(cx, cy, radius, circlePaint)
                    numPaint.color = if (hasBg) Color.WHITE else Color.rgb(190, 24, 93)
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
                CycleDayKind.PMS -> {
                    circlePaint.color = if (hasBg) Color.argb(120, 245, 158, 11) else Color.argb(85, 245, 158, 11)
                    canvas.drawCircle(cx, cy, radius, circlePaint)
                    numPaint.color = if (hasBg) Color.WHITE else Color.rgb(120, 53, 15)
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

internal data class PackedJarSlot(val x: Float, val y: Float)

/**
 * Shared corner-aware lattice hexagonal packer for the Monthly Mood Jar (in-app, share bitmap & widget).
 * Binary-searches the largest radius that fills [targetFillFrac] of the jar's rounded interior height
 * with zero overlap (minDist / 2r > 1.0) and strictly monotonic shrinking as item count grows (1..186+).
 */
internal object MoodJarPacker {

    fun computeMonthRadius(
        itemCount: Int,
        innerW: Float,
        innerH: Float,
        cornerR: Float,
        maxR: Float,
        targetFillFrac: Float = 0.80f,
        stepXFactor: Float = 2.04f,
        rowStepYFactor: Float = 1.78f,
        wallPad: Float = 2.0f,
        bottomPad: Float = 2.0f,
    ): Float {
        if (itemCount <= 0 || innerW <= 4f || innerH <= 4f) return maxR.coerceAtLeast(1f)
        if (packedFillFraction(maxR, itemCount, innerW, innerH, cornerR, stepXFactor, rowStepYFactor, wallPad, bottomPad) <= targetFillFrac) {
            return maxR
        }
        var lo = 1f
        var hi = maxR.coerceAtLeast(1f)
        repeat(26) {
            val mid = (lo + hi) * 0.5f
            val fill = packedFillFraction(mid, itemCount, innerW, innerH, cornerR, stepXFactor, rowStepYFactor, wallPad, bottomPad)
            if (fill <= targetFillFrac) {
                lo = mid
            } else {
                hi = mid
            }
        }
        return lo
    }

    private fun packedFillFraction(
        r: Float,
        itemCount: Int,
        innerW: Float,
        innerH: Float,
        cornerR: Float,
        stepXFactor: Float,
        rowStepYFactor: Float,
        wallPad: Float,
        bottomPad: Float,
    ): Float {
        if (itemCount <= 0) return 0f
        if (r <= 0.5f) return 0f
        val stepX = r * stepXFactor
        val rowStepY = r * rowStepYFactor
        val lcY = innerH - cornerR
        var curRow = 0
        var placed = 0
        var topY = innerH
        while (placed < itemCount) {
            val y = innerH - r - bottomPad - curRow * rowStepY
            if (y < r) return 2f
            val inset = rowInset(y, lcY, cornerR, r, wallPad)
            val halfSpan = (innerW * 0.5f - inset).coerceAtLeast(-1f)
            if (halfSpan < 0f) {
                curRow++
                if (curRow > 400) return 2f
                continue
            }
            val countInRow = rowSlotCount(curRow, halfSpan, stepX)
            if (countInRow == 0) {
                if (curRow == 0) {
                    placed += 1
                    topY = y - r
                    curRow++
                    continue
                }
                curRow++
                if (curRow > 400) return 2f
                continue
            }
            placed += countInRow
            topY = y - r
            curRow++
        }
        return (innerH - topY) / innerH
    }

    fun computeHexSlots(
        r: Float,
        itemCount: Int,
        left: Float,
        top: Float,
        width: Float,
        height: Float,
        cornerR: Float,
        stepXFactor: Float = 2.04f,
        rowStepYFactor: Float = 1.78f,
        wallPad: Float = 2.0f,
        bottomPad: Float = 2.0f,
    ): List<PackedJarSlot> {
        if (itemCount <= 0) return emptyList()
        val out = ArrayList<PackedJarSlot>(itemCount)
        val stepX = r * stepXFactor
        val rowStepY = r * rowStepYFactor
        val lcY = height - cornerR
        val centerLocalX = width * 0.5f
        var curRow = 0
        var placed = 0

        while (placed < itemCount) {
            val localY = (height - r - bottomPad - curRow * rowStepY).coerceAtLeast(r)
            val inset = rowInset(localY, lcY, cornerR, r, wallPad)
            val halfSpan = (centerLocalX - inset).coerceAtLeast(0f)

            val rowXs = buildRowXs(curRow, centerLocalX, halfSpan, stepX)
            if (rowXs.isEmpty()) {
                if (curRow == 0) {
                    out.add(PackedJarSlot(left + centerLocalX, top + localY))
                    placed++
                }
                curRow++
                if (curRow > 400) break
                continue
            }

            val take = minOf(rowXs.size, itemCount - placed)
            val chosenXs = when {
                take == rowXs.size -> rowXs
                // Perfectly center 2 icons on the bottom row instead of nudging off-center
                curRow == 0 && take == 2 && halfSpan >= stepX * 0.5f ->
                    listOf(centerLocalX - stepX * 0.5f, centerLocalX + stepX * 0.5f)
                else -> rowXs.sortedBy { kotlin.math.abs(it - centerLocalX) }.take(take).sorted()
            }

            for (lx in chosenXs) {
                out.add(PackedJarSlot(left + lx, top + localY))
            }
            placed += chosenXs.size
            curRow++
            if (curRow > 400) break
        }
        return out
    }

    private fun rowInset(localY: Float, lcY: Float, cornerR: Float, r: Float, wallPad: Float): Float {
        return if (localY > lcY) {
            val dy = (localY - lcY).coerceAtLeast(0f)
            val maxCornerR = (cornerR - r).coerceAtLeast(1f)
            val sq = (maxCornerR * maxCornerR - (dy * dy).coerceAtMost(maxCornerR * maxCornerR)).coerceAtLeast(0f)
            val horiz = kotlin.math.sqrt(sq)
            (cornerR - horiz).coerceAtLeast(r)
        } else {
            r + wallPad
        }
    }

    private fun rowSlotCount(curRow: Int, halfSpan: Float, stepX: Float): Int {
        if (stepX <= 0.1f) return 1
        return if (curRow % 2 == 0) {
            val maxK = ((halfSpan + 1e-4f) / stepX).toInt()
            maxK * 2 + 1
        } else {
            if (halfSpan + 1e-4f < stepX * 0.5f) 0
            else {
                val maxK = ((halfSpan + 1e-4f) / stepX - 0.5f).toInt()
                (maxK + 1) * 2
            }
        }
    }

    private fun buildRowXs(curRow: Int, centerX: Float, halfSpan: Float, stepX: Float): List<Float> {
        if (stepX <= 0.1f) return listOf(centerX)
        return if (curRow % 2 == 0) {
            val maxK = ((halfSpan + 1e-4f) / stepX).toInt()
            (-maxK..maxK).map { k -> centerX + k * stepX }
        } else {
            if (halfSpan + 1e-4f < stepX * 0.5f) emptyList()
            else {
                val maxK = ((halfSpan + 1e-4f) / stepX - 0.5f).toInt()
                ((-maxK - 1)..maxK).map { k -> centerX + (k + 0.5f) * stepX }
            }
        }
    }
}
