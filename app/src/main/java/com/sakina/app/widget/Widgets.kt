package com.sakina.app.widget

import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.ActionParameters
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sakina.app.MainActivity
import com.sakina.app.R
import com.sakina.app.data.Adhkar
import com.sakina.app.data.PrayerCalc
import com.sakina.app.data.PrayerNames
import com.sakina.app.data.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private class WColors(dark: Boolean, opacity: Int) {
    val bg = if (dark) Color(20, 20, 24, (opacity * 255 / 100)) else Color(255, 255, 255, ((opacity + 8).coerceAtMost(100) * 255 / 100))
    val t1 = if (dark) Color.White else Color(0xFF0A0A0D)
    val t2 = if (dark) Color(255, 255, 255, (0.86f * 255).toInt()) else Color(60, 60, 67, (0.86f * 255).toInt())
    val accent = if (dark) Color(0xFFE3C152) else Color(0xFF7E610E)
    val chip = if (dark) R.drawable.widget_chip_dark else R.drawable.widget_chip_light
    val drawable = if (dark) R.drawable.widget_bg_dark else R.drawable.widget_bg_light
}

private fun openIntent(ctx: Context, tab: Int, page: Int = 0) =
    Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        .putExtra("tab", tab).putExtra("page", page)

@Composable
private fun Shell(c: WColors, modifier: GlanceModifier, content: @Composable () -> Unit) {
    val base = if (Build.VERSION.SDK_INT >= 31) GlanceModifier.background(ColorProvider(c.bg)).cornerRadius(24.dp)
    else GlanceModifier.background(ImageProvider(c.drawable))
    Box(base.then(modifier).fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) { content() }
}

private fun ts(size: Int, color: Color, bold: Boolean = false, align: TextAlign = TextAlign.Center) =
    TextStyle(color = ColorProvider(color), fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, textAlign = align)

private fun hm(t: Long) = SimpleDateFormat("HH:mm", Locale.US).format(Date(t))
private fun remaining(ms: Long): String { val m = (ms / 60_000L).coerceAtLeast(0); return "%d:%02d".format(Locale.US, m / 60, m % 60) }

// ───────── آية 4×2 ─────────
class AyahWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val a = AyahRotation.current(context)
        val dark = WidgetPrefs.isDark(context)
        val c = WColors(dark, WidgetPrefs.opacity(context))
        val dm = context.resources.displayMetrics
        val bmp = a?.let { WidgetRender.ayahBitmap(context, it.text, it.ayah, (280 * dm.density).toInt(), (78 * dm.density).toInt(), WidgetPrefs.fontSize(context), dark) }
        val every = WidgetPrefs.intervalLabel(WidgetPrefs.interval(context))
        val page = a?.let { com.sakina.app.data.Quran.data?.pageOf(it.surah, it.ayah) } ?: 0
        provideContent {
            Shell(c, GlanceModifier.clickable(actionStartActivity(openIntent(context, 1, page)))) {
                if (a == null || bmp == null) {
                    Text("افتح التطبيق مرة عشان الويدجت يبدأ", style = ts(14, c.t2))
                } else Column(GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
                    Image(ImageProvider(bmp), contentDescription = "${a.text} — ${a.surahName} ${a.ayah}", modifier = GlanceModifier.fillMaxWidth().defaultWeight())
                    Spacer(GlanceModifier.height(6.dp))
                    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("${a.surahName} · ${a.ayah}", style = ts(12, c.accent, bold = true, align = TextAlign.Start), modifier = GlanceModifier.defaultWeight())
                        Text("بتتغيّر كل $every", style = ts(11, c.t2, align = TextAlign.End))
                    }
                }
            }
        }
    }
}

// ───────── الصلاة الجاية 2×2 ─────────
class NextPrayerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val s = SettingsStore.get(context).value
        val c = WColors(WidgetPrefs.isDark(context), WidgetPrefs.opacity(context))
        val next = if (s.hasLocation) PrayerCalc.next(s) else null
        provideContent {
            Shell(c, GlanceModifier.clickable(actionStartActivity(openIntent(context, 2)))) {
                if (next == null) Text("حدّد مدينتك من التطبيق", style = ts(13, c.t2))
                else Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.Start) {
                    Text("الصلاة الجاية", style = ts(11, c.t2, align = TextAlign.Start))
                    Text(PrayerNames.all[next.index] + if (next.tomorrow) " · بكرة" else "", style = ts(16, c.accent, bold = true, align = TextAlign.Start), maxLines = 1)
                    Text("\u2066${hm(next.at)}\u2069", style = ts(30, c.t1, bold = true, align = TextAlign.Start))
                    Text("باقي \u2066${remaining(next.at - System.currentTimeMillis())}\u2069", style = ts(12, c.t2, align = TextAlign.Start))
                }
            }
        }
    }
}

// ───────── الورد 2×2 ─────────
class WirdWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val dark = WidgetPrefs.isDark(context)
        val c = WColors(dark, WidgetPrefs.opacity(context))
        val w = WirdSnapshot.get(context)
        val rings = WidgetRender.ringsBitmap(
            context, if (w.readPer > 0) w.readDone.toFloat() / w.readPer else 0f, if (w.hifzPer > 0) w.hifzDone.toFloat() / w.hifzPer else 0f, dark
        )
        provideContent {
            Shell(c, GlanceModifier.clickable(actionStartActivity(openIntent(context, 1)))) {
                if (!w.hasAny) Text("ابدأ ختمتك الأولى", style = ts(13, c.t2))
                else Column(GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
                    Image(ImageProvider(rings), contentDescription = "تقدّم الورد", modifier = GlanceModifier.size(64.dp))
                    Spacer(GlanceModifier.height(6.dp))
                    Text("قراءة \u2066${w.readDone}/${w.readPer}\u2069", style = ts(12, c.accent, bold = true))
                    Text("حفظ \u2066${w.hifzDone}/${w.hifzPer}\u2069", style = ts(12, c.t2))
                }
            }
        }
    }
}

// ───────── الذكر 4×1 ─────────
class DhikrWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val c = WColors(WidgetPrefs.isDark(context), WidgetPrefs.opacity(context))
        val list = Adhkar.tasbeehChips
        val text = list[WidgetPrefs.dhikrIndex(context).coerceIn(0, list.size - 1)]
        val count = WidgetPrefs.dhikrCount(context); val target = WidgetPrefs.dhikrTarget(context)
        provideContent {
            Shell(c, GlanceModifier) {
                Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    Column(GlanceModifier.defaultWeight()) {
                        Text(text, style = ts(15, c.t1, bold = true, align = TextAlign.Start), maxLines = 1)
                        Text("\u2066$count / $target\u2069", style = ts(12, c.t2, align = TextAlign.Start))
                    }
                    Spacer(GlanceModifier.width(8.dp))
                    Box(
                        GlanceModifier.size(48.dp).background(ImageProvider(R.drawable.widget_count_btn)).clickable(actionRunCallback<CountAction>()),
                        contentAlignment = Alignment.Center
                    ) { Text("+1", style = ts(15, Color(0xFF0A0A0C), bold = true)) }
                }
            }
        }
    }
}

class CountAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val target = WidgetPrefs.dhikrTarget(context)
        val next = WidgetPrefs.dhikrCount(context) + 1
        WidgetPrefs.setDhikrCount(context, if (next > target) 1 else next)
        DhikrWidget().update(context, glanceId)
    }
}

// ───────── مواقيت اليوم 4×1 ─────────
class TimesWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val s = SettingsStore.get(context).value
        val c = WColors(WidgetPrefs.isDark(context), WidgetPrefs.opacity(context))
        val t = if (s.hasLocation) PrayerCalc.today(s) else null
        val next = if (s.hasLocation) PrayerCalc.next(s) else null
        provideContent {
            Shell(c, GlanceModifier.clickable(actionStartActivity(openIntent(context, 2)))) {
                if (t == null) Text("حدّد مدينتك من التطبيق", style = ts(13, c.t2))
                else Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                    PrayerNames.five.forEach { i ->
                        val on = next != null && !next.tomorrow && next.index == i || (next?.tomorrow == true && i == 0)
                        Column(
                            GlanceModifier.defaultWeight().then(if (on) GlanceModifier.background(ImageProvider(c.chip)) else GlanceModifier).padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(PrayerNames.all[i], style = ts(11, if (on) c.accent else c.t2, bold = on), maxLines = 1)
                            Text("\u2066${hm(t[i])}\u2069", style = ts(14, if (on) c.accent else c.t1, bold = true), maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}

class AyahWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = AyahWidget() }
class NextPrayerWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = NextPrayerWidget() }
class WirdWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = WirdWidget() }
class DhikrWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = DhikrWidget() }
class TimesWidgetReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = TimesWidget() }

/** تحديث دوري كل 15 دقيقة (أقل حد في أندرويد) — الآية بتتغيّر بس لما فترتها المختارة تعدّي. */
class WidgetWorker(ctx: Context, p: WorkerParameters) : CoroutineWorker(ctx, p) {
    override suspend fun doWork(): Result { Widgets.updateAllNow(applicationContext); return Result.success() }
}

object Widgets {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun schedule(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<WidgetWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("widgets", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    suspend fun updateAllNow(ctx: Context) {
        runCatching { AyahWidget().updateAll(ctx) }
        runCatching { NextPrayerWidget().updateAll(ctx) }
        runCatching { WirdWidget().updateAll(ctx) }
        runCatching { DhikrWidget().updateAll(ctx) }
        runCatching { TimesWidget().updateAll(ctx) }
    }

    fun refreshAll(ctx: Context) { scope.launch { updateAllNow(ctx.applicationContext) } }

    fun nextAyahNow(ctx: Context) {
        scope.launch { AyahRotation.current(ctx.applicationContext, forceNext = true); AyahWidget().updateAll(ctx.applicationContext) }
    }
}
