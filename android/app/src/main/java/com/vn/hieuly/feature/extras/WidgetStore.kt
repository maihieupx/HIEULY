package com.vn.hieuly.feature.extras

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.glance.appwidget.updateAll
import com.vn.hieuly.feature.screennote.ScreenNoteWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL

object WidgetStore {
    private const val PREFS = "hieuly_widget_prefs"
    private const val KEY_BG_DIM = "love_days_bg_dim"
    private const val KEY_PET_NAME = "pet_name"
    private const val KEY_PET_AGE = "pet_age"
    private const val KEY_PET_STAGE = "pet_stage"
    private const val KEY_PET_STREAK = "pet_streak"
    private const val KEY_CYCLE_TITLE = "cycle_title"
    private const val KEY_CYCLE_SUB = "cycle_sub"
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

    suspend fun refreshAllWidgets(context: Context) {
        runCatching { LoveDaysWidget().updateAll(context) }
        runCatching { CycleSummaryWidget().updateAll(context) }
        runCatching { PetStatusWidget().updateAll(context) }
        runCatching { ScreenNoteWidget().updateAll(context) }
    }
}

data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
