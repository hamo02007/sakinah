package com.sakina.app.widget

import android.app.WallpaperManager
import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import com.sakina.app.data.Day
import com.sakina.app.data.KhatmaStore
import com.sakina.app.data.KhatmaType
import com.sakina.app.data.Quran
import com.sakina.app.data.SettingsStore
import com.sakina.app.data.ThemeMode
import com.sakina.app.data.ayahMark
import kotlin.random.Random

/** إعدادات الويدجتس — أقل فترة تغيير 15 دقيقة (حد WorkManager في أندرويد). */
object WidgetPrefs {
    val intervals = listOf(15, 30, 60, 120)
    const val MIN_INTERVAL = 15
    enum class Source(val label: String) { Sakina("آيات السكينة"), Wird("ورد اليوم"), Surah("سورة معينة"), Random("عشوائي من المصحف") }
    enum class Look(val label: String) { Auto("تلقائي"), Dark("داكن"), Light("فاتح") }

    fun interval(ctx: Context) = SettingsStore.get(ctx).getInt("w_ayah_interval", 60).coerceAtLeast(MIN_INTERVAL)
    fun setInterval(ctx: Context, m: Int) = SettingsStore.get(ctx).putInt("w_ayah_interval", m.coerceAtLeast(MIN_INTERVAL))
    fun source(ctx: Context) = runCatching { Source.valueOf(SettingsStore.get(ctx).getString("w_ayah_src", "Sakina")!!) }.getOrDefault(Source.Sakina)
    fun setSource(ctx: Context, s: Source) = SettingsStore.get(ctx).putString("w_ayah_src", s.name)
    fun surah(ctx: Context) = SettingsStore.get(ctx).getInt("w_ayah_surah", 18)
    fun setSurah(ctx: Context, n: Int) = SettingsStore.get(ctx).putInt("w_ayah_surah", n)
    fun ordered(ctx: Context) = SettingsStore.get(ctx).getBool("w_ayah_order", true)
    fun setOrdered(ctx: Context, b: Boolean) = SettingsStore.get(ctx).putBool("w_ayah_order", b)
    fun opacity(ctx: Context) = SettingsStore.get(ctx).getInt("w_opacity", 62).coerceIn(30, 95)
    fun setOpacity(ctx: Context, v: Int) = SettingsStore.get(ctx).putInt("w_opacity", v)
    fun fontSize(ctx: Context) = SettingsStore.get(ctx).getInt("w_font", 20).coerceIn(16, 26)
    fun setFontSize(ctx: Context, v: Int) = SettingsStore.get(ctx).putInt("w_font", v)
    fun look(ctx: Context) = runCatching { Look.valueOf(SettingsStore.get(ctx).getString("w_look", "Auto")!!) }.getOrDefault(Look.Auto)
    fun setLook(ctx: Context, l: Look) = SettingsStore.get(ctx).putString("w_look", l.name)
    fun dhikrIndex(ctx: Context) = SettingsStore.get(ctx).getInt("w_dhikr_idx", 0)
    fun setDhikrIndex(ctx: Context, i: Int) = SettingsStore.get(ctx).putInt("w_dhikr_idx", i)
    fun dhikrTarget(ctx: Context) = SettingsStore.get(ctx).getInt("w_dhikr_target", 33)
    fun setDhikrTarget(ctx: Context, t: Int) = SettingsStore.get(ctx).putInt("w_dhikr_target", t)
    fun dhikrCount(ctx: Context) = SettingsStore.get(ctx).getInt("w_dhikr_count", 0)
    fun setDhikrCount(ctx: Context, c: Int) = SettingsStore.get(ctx).putInt("w_dhikr_count", c)
    fun wirdKhatma(ctx: Context) = SettingsStore.get(ctx).getLong("w_wird_khatma", -1L)
    fun setWirdKhatma(ctx: Context, id: Long) = SettingsStore.get(ctx).putLong("w_wird_khatma", id)

    fun intervalLabel(m: Int) = when (m) { 15 -> "15 د"; 30 -> "30 د"; 60 -> "ساعة"; 120 -> "ساعتين"; else -> if (m % 60 == 0) "${m / 60} س" else "$m د" }

    /** الوضع الداكن/الفاتح للويدجت: تلقائي حسب ورق الحائط (API 31+) وإلا حسب مظهر التطبيق. */
    fun isDark(ctx: Context): Boolean = when (look(ctx)) {
        Look.Dark -> true
        Look.Light -> false
        Look.Auto -> {
            val byWallpaper = if (Build.VERSION.SDK_INT >= 31) runCatching {
                val colors = WallpaperManager.getInstance(ctx).getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                colors?.let { (it.colorHints and android.app.WallpaperColors.HINT_SUPPORTS_DARK_TEXT) == 0 }
            }.getOrNull() else null
            byWallpaper ?: when (SettingsStore.get(ctx).value.theme) {
                ThemeMode.Dark -> true
                ThemeMode.Light -> false
                ThemeMode.System -> (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
            }
        }
    }
}

data class WidgetAyah(val surah: Int, val ayah: Int, val text: String, val surahName: String)

object AyahRotation {
    /** بيرجّع الآية الحالية، وبيغيّرها لو عدّت الفترة المختارة. */
    suspend fun current(ctx: Context, forceNext: Boolean = false): WidgetAyah? {
        val d = Quran.load(ctx) ?: return null
        val store = SettingsStore.get(ctx)
        val now = System.currentTimeMillis()
        val last = store.getLong("w_ayah_at")
        var idx = store.getInt("w_ayah_idx", -1)
        val due = forceNext || idx < 0 || now - last >= WidgetPrefs.interval(ctx) * 60_000L - 30_000L
        if (due) {
            idx = when (WidgetPrefs.source(ctx)) {
                WidgetPrefs.Source.Sakina -> {
                    val refs = Quran.sakinaRefs
                    val pos = if (WidgetPrefs.ordered(ctx)) (store.getInt("w_sakina_pos", -1) + 1) % refs.size else Random.nextInt(refs.size)
                    store.putInt("w_sakina_pos", pos)
                    d.indexOf(refs[pos].first, refs[pos].second)
                }
                WidgetPrefs.Source.Wird -> {
                    val k = KhatmaStore.get(ctx).active(KhatmaType.Reading)
                    val page = k?.let { (it.current + 1).coerceIn(1, 604) } ?: store.value.lastPage
                    val range = d.pageRange(page)
                    if (WidgetPrefs.ordered(ctx) && idx in range && idx + 1 in range) idx + 1 else range.first
                }
                WidgetPrefs.Source.Surah -> {
                    val sn = WidgetPrefs.surah(ctx)
                    val start = d.indexOf(sn, 1); val end = d.indexOf(sn, d.surah(sn).ayahCount)
                    if (WidgetPrefs.ordered(ctx)) (if (idx in start until end) idx + 1 else start) else Random.nextInt(start, end + 1)
                }
                WidgetPrefs.Source.Random -> if (WidgetPrefs.ordered(ctx) && idx in 0 until d.ayahCount - 1) idx + 1 else Random.nextInt(d.ayahCount)
            }
            store.putInt("w_ayah_idx", idx); store.putLong("w_ayah_at", now)
        }
        val a = d.ayahAt(idx.coerceIn(0, d.ayahCount - 1))
        return WidgetAyah(a.surah, a.ayah, a.text, d.surah(a.surah).name)
    }
}

/** رسم نص المصحف بخط Amiri Quran كصورة — لأن ويدجتس أندرويد ما بتدعمش خطوط مخصصة. */
object WidgetRender {
    fun ayahBitmap(ctx: Context, text: String, ayah: Int, widthPx: Int, heightPx: Int, sizeSp: Int, dark: Boolean): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx.coerceAtLeast(10), heightPx.coerceAtLeast(10), Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val density = ctx.resources.displayMetrics.scaledDensity
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (dark) 0xEBFFFFFF.toInt() else 0xFF111114.toInt()
            textSize = sizeSp * density
            typeface = com.sakina.app.ui.theme.Fonts.quranTypeface ?: runCatching {
                android.graphics.Typeface.createFromAsset(ctx.assets, "fonts/AmiriQuran-Regular.ttf")
            }.getOrNull()
        }
        val full = "$text\u00A0${ayahMark(ayah)}"
        var layout = build(full, paint, widthPx)
        while (layout.height > heightPx && paint.textSize > 12 * density) {
            paint.textSize = paint.textSize - density
            layout = build(full, paint, widthPx)
        }
        if (layout.height > heightPx) {
            layout = StaticLayout.Builder.obtain(full, 0, full.length, paint, widthPx)
                .setAlignment(Layout.Alignment.ALIGN_CENTER).setTextDirection(TextDirectionHeuristics.RTL)
                .setLineSpacing(0f, 1.15f).setMaxLines((heightPx / (paint.fontSpacing * 1.15f)).toInt().coerceAtLeast(1))
                .setEllipsize(TextUtils.TruncateAt.END).build()
        }
        cv.save()
        cv.translate(0f, ((heightPx - layout.height) / 2f).coerceAtLeast(0f))
        layout.draw(cv)
        cv.restore()
        return bmp
    }

    private fun build(t: String, p: TextPaint, w: Int): StaticLayout =
        StaticLayout.Builder.obtain(t, 0, t.length, p, w)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(0f, 1.15f)
            .build()

    fun ringsBitmap(ctx: Context, readP: Float, hifzP: Float, dark: Boolean): Bitmap {
        val d = ctx.resources.displayMetrics.density
        val size = (64 * d).toInt()
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val cv = Canvas(bmp)
        val track = if (dark) 0x1FFFFFFF else 0x1F3C3C43
        fun ring(inset: Float, p: Float, color: Int) {
            val sw = 7 * d
            val r = RectF(inset + sw / 2, inset + sw / 2, size - inset - sw / 2, size - inset - sw / 2)
            val pt = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = sw; strokeCap = Paint.Cap.ROUND }
            pt.color = track; cv.drawArc(r, 0f, 360f, false, pt)
            pt.color = color; if (p > 0f) cv.drawArc(r, -90f, 360f * p.coerceIn(0f, 1f), false, pt)
        }
        ring(0f, readP, if (dark) 0xFFD4AF37.toInt() else 0xFF8E6E14.toInt())
        ring(10 * d, hifzP, if (dark) 0xFF40C8E0.toInt() else 0xFF00829A.toInt())
        return bmp
    }
}

object WirdSnapshot {
    data class S(val readDone: Int, val readPer: Int, val hifzDone: Int, val hifzPer: Int, val hasAny: Boolean)
    fun get(ctx: Context): S {
        val ks = KhatmaStore.get(ctx)
        val today = Day.today()
        val r = ks.active(KhatmaType.Reading); val h = ks.active(KhatmaType.Hifz)
        return S(r?.todayDone(today) ?: 0, r?.perDay ?: 0, h?.todayDone(today) ?: 0, h?.perDay ?: 0, r != null || h != null)
    }
}
