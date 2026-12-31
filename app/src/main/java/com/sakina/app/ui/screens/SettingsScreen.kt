package com.sakina.app.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakina.app.BuildConfig
import com.sakina.app.alarm.AdhanScheduler
import com.sakina.app.data.AdhanLibrary
import com.sakina.app.data.CalcMethod
import com.sakina.app.data.KhatmaStore
import com.sakina.app.data.PageTheme
import com.sakina.app.data.PerfMode
import com.sakina.app.data.PrayerNames
import com.sakina.app.data.Reciters
import com.sakina.app.data.SettingsStore
import com.sakina.app.data.ThemeMode
import com.sakina.app.ui.LocalApp
import com.sakina.app.ui.LocalBottomPad
import com.sakina.app.ui.Route
import com.sakina.app.ui.components.*
import com.sakina.app.ui.theme.Perf
import com.sakina.app.ui.theme.Sk
import com.sakina.app.ui.theme.Tier
import com.sakina.app.widget.Widgets
import com.sakina.app.widget.WidgetPrefs
import java.io.File
import java.util.Locale

@Composable
fun SettingsScreen() {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val c = Sk.c
    val scope = rememberCoroutineScope()
    val store = SettingsStore.get(ctx)
    val s by store.state.collectAsStateWithLifecycle()
    var methodOpen by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var version by remember { mutableStateOf(0) }
    val notif = rememberNotifPermission()

    fun recalc() { AdhanScheduler.scheduleAll(ctx); Widgets.refreshAll(ctx); app.toast.show(scope, "اتحدّثت المواعيد") }

    Column(Modifier.fillMaxSize()) {
        NavBar("الإعدادات", onBack = { app.pop() })
        LazyColumn(contentPadding = PaddingValues(bottom = LocalBottomPad.current)) {
            // 1) المصحف والورد
            item {
                SectionTitle("المصحف والورد")
                Group {
                    Row56("شكل الصفحة", trailing = {
                        Row { listOf(PageTheme.Night to "ليلي", PageTheme.Paper to "ورقي", PageTheme.White to "أبيض").forEach { (v, l) -> Chip(l, s.pageTheme == v) { store.update { it.copy(pageTheme = v) } } } }
                    })
                    Divider()
                    Row56("حجم خط المصحف", trailing = { Stepper(s.quranSize, 20..34, "حجم الخط") { v -> store.update { it.copy(quranSize = v) } } })
                    Divider()
                    Row56("قارئ التلاوة في المصحف", value = Reciters.ayahReciters.firstOrNull { it.id == s.reciterAyah }?.name, onClick = {
                        val i = Reciters.ayahReciters.indexOfFirst { it.id == s.reciterAyah }
                        val n = Reciters.ayahReciters[(i + 1) % Reciters.ayahReciters.size]
                        store.update { it.copy(reciterAyah = n.id) }
                    })
                    Divider()
                    Row56("الختمات", chevron = true, onClick = { app.mushafSeg = 2; app.selectTab(1) })
                }
            }
            // 2) الصلاة
            item {
                SectionTitle("الصلاة")
                Group {
                    Row56("الموقع", icon = "pin", value = s.cityName.ifBlank { "مش محدد" }, chevron = true, onClick = { app.push(Route.CityPicker) })
                    Divider(60.dp)
                    Row56("طريقة الحساب", value = s.method.label, chevron = true, onClick = { methodOpen = true })
                    Divider(60.dp)
                    Row56("المذهب في العصر", trailing = {
                        Row { Chip("الجمهور", !s.hanafiAsr) { store.update { it.copy(hanafiAsr = false) }; recalc() }; Chip("الحنفي", s.hanafiAsr) { store.update { it.copy(hanafiAsr = true) }; recalc() } }
                    })
                }
                SectionTitle("تعديل الدقايق")
                Group {
                    PrayerNames.all.forEachIndexed { i, n ->
                        Row56(n, trailing = {
                            Stepper(s.offsets[i], -5..5, "تعديل $n", format = { if (it > 0) "+$it" else "$it" }) { v ->
                                store.update { st -> st.copy(offsets = st.offsets.toMutableList().also { it[i] = v }) }; recalc()
                            }
                        })
                        if (i < 5) Divider()
                    }
                }
            }
            // 3) المظهر والأداء
            item {
                SectionTitle("المظهر والأداء")
                Group {
                    Row56("المظهر", trailing = {
                        Row { listOf(ThemeMode.Dark to "داكن", ThemeMode.Light to "فاتح", ThemeMode.System to "النظام").forEach { (v, l) -> Chip(l, s.theme == v) { store.update { it.copy(theme = v) } } } }
                    })
                    Divider()
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Txt("الأداء", Sk.t.body, c.t1)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf(PerfMode.Auto to "تلقائي", PerfMode.High to "High", PerfMode.Balanced to "Balanced", PerfMode.Lite to "Lite").forEach { (v, l) -> Chip(l, s.perf == v) { store.update { it.copy(perf = v) } } }
                        }
                        val resolved = Perf.resolve(ctx, s.perf)
                        Txt("الوضع الحالي: ${when (resolved) { Tier.High -> "High"; Tier.Balanced -> "Balanced"; Tier.Lite -> "Lite" }}" + if (s.perf == PerfMode.Auto) " (حسب إمكانيات جهازك)" else "", Sk.t.caption, c.t2)
                    }
                    Divider()
                    Row56("تقليل الحركة", trailing = { Toggle(s.reducedMotion, "تقليل الحركة") { v -> store.update { it.copy(reducedMotion = v) } } })
                    Divider()
                    Row56("الويدجتس", icon = "widget", chevron = true, onClick = { app.push(Route.WidgetSettings) })
                }
            }
            // 4) الإشعارات والأذونات
            item {
                SectionTitle("الإشعارات والأذونات")
                Group {
                    Row56("الإشعارات", subtitle = "للأذان والتذكير والورد", chevron = true, onClick = {
                        notif()
                        runCatching { ctx.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)) }
                    })
                    Divider()
                    Row56("المنبّه الدقيق", value = if (AdhanScheduler.canExact(ctx)) "مفعّل" else "مقفول", chevron = Build.VERSION.SDK_INT >= 31, onClick = {
                        if (Build.VERSION.SDK_INT >= 31) runCatching { ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))) }
                    })
                    Divider()
                    Row56("التشغيل في الخلفية", subtitle = "استثني سكينة من توفير البطارية عشان الأذان ما يتأخرش", chevron = true, onClick = {
                        runCatching { ctx.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) }
                    })
                }
            }
            // 5) البيانات
            item {
                SectionTitle("البيانات")
                val adhanBytes = remember(version) { File(ctx.filesDir, "adhan").listFiles()?.sumOf { it.length() } ?: 0L }
                val recBytes = remember(version) { File(ctx.filesDir, "recitations").walkTopDown().filter { it.isFile }.sumOf { it.length() } }
                Group {
                    Row56("أصوات الأذان المحمّلة", value = iso(mb(adhanBytes)), onClick = { app.push(Route.AdhanLibrary(0)) }, chevron = true)
                    Divider()
                    Row56("التلاوات المحمّلة", value = iso(mb(recBytes)), trailing = {
                        if (recBytes > 0) GhostButton("مسح", color = c.destructive) {
                            File(ctx.filesDir, "recitations").deleteRecursively(); version++
                            app.toast.show(scope, "اتمسحت التلاوات المحمّلة")
                        }
                    })
                }
            }
            // 6) عن التطبيق
            item {
                SectionTitle("عن التطبيق")
                Group {
                    Row56("سَكينة", subtitle = "الإصدار ${BuildConfig.VERSION_NAME} · من غير حساب ولا تسجيل دخول — كل بياناتك على جهازك")
                    Divider()
                    Row56("المصادر", subtitle = "نص المصحف: Tanzil عبر AlQuran Cloud · الخط: Amiri Quran · التلاوات: EveryAyah وMP3Quran · المواقيت محسوبة على الجهاز")
                }
            }
            // 7) منطقة الخطر
            item {
                SectionTitle("منطقة الخطر")
                Group { Row56("مسح تقدّم الختمات", icon = "trash", iconTint = c.destructive, onClick = { confirmClear = true }) }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    Sheet(methodOpen, { methodOpen = false }, large = false, title = "طريقة الحساب") {
        Column(Modifier.padding(bottom = 16.dp)) {
            CalcMethod.entries.forEach { m ->
                Row56(m.label, selected = s.method == m, onClick = { store.update { it.copy(method = m) }; methodOpen = false; recalc() },
                    trailing = { if (s.method == m) SkIcon("check", c.accentText, size = 18.dp) })
                Divider()
            }
        }
    }
    if (confirmClear) ConfirmDialog("مسح تقدّم الختمات؟", "كل الختمات هترجع من الأول. الخطوة دي مش ممكن ترجع فيها.", "مسح", destructive = true,
        onConfirm = { KhatmaStore.get(ctx).clearProgress(); confirmClear = false; app.toast.show(scope, "اتمسح التقدّم") },
        onDismiss = { confirmClear = false })
}

private fun mb(b: Long) = String.format(Locale.US, "%.1f MB", b / 1_048_576f)

// ───────── الويدجتس (S12 + الورد + الذكر) ─────────
@Composable
fun WidgetSettingsScreen(onDone: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    Column(Modifier.fillMaxSize()) {
        NavBar("إعداد الويدجتس", onBack = { onDone?.invoke() ?: app.pop() })
        WidgetSettingsBody(onDone)
    }
}

@Composable
fun WidgetSettingsBody(onDone: (() -> Unit)?) {
    val ctx = LocalContext.current
    val c = Sk.c
    val d = rememberQuran()
    var tick by remember { mutableStateOf(0) }
    fun changed() { tick++; Widgets.refreshAll(ctx) }
    val interval = remember(tick) { WidgetPrefs.interval(ctx) }
    val source = remember(tick) { WidgetPrefs.source(ctx) }
    val look = remember(tick) { WidgetPrefs.look(ctx) }
    val opacity = remember(tick) { WidgetPrefs.opacity(ctx) }
    val font = remember(tick) { WidgetPrefs.fontSize(ctx) }
    val ordered = remember(tick) { WidgetPrefs.ordered(ctx) }
    val surah = remember(tick) { WidgetPrefs.surah(ctx) }
    val custom = interval !in WidgetPrefs.intervals
    val previewDark = when (look) { WidgetPrefs.Look.Dark -> true; WidgetPrefs.Look.Light -> false; WidgetPrefs.Look.Auto -> c.dark }

    LazyColumn(contentPadding = PaddingValues(bottom = LocalBottomPad.current)) {
        item {
            // معاينة فوق خلفية شبه ورق الحائط
            Box(
                Modifier.padding(16.dp).fillMaxWidth().height(200.dp).clip(RoundedCornerShape(24.dp))
                    .background(androidx.compose.ui.graphics.Brush.linearGradient(if (c.dark) listOf(androidx.compose.ui.graphics.Color(0xFF0F2A26), androidx.compose.ui.graphics.Color(0xFF1C1A2E), androidx.compose.ui.graphics.Color(0xFF2A1E10)) else listOf(androidx.compose.ui.graphics.Color(0xFFDCEDE6), androidx.compose.ui.graphics.Color(0xFFE8E4F2), androidx.compose.ui.graphics.Color(0xFFF3E7D2)))),
                contentAlignment = Alignment.Center
            ) {
                val bg = if (previewDark) androidx.compose.ui.graphics.Color(20, 20, 24, opacity * 255 / 100) else androidx.compose.ui.graphics.Color(255, 255, 255, (opacity + 8).coerceAtMost(100) * 255 / 100)
                val ref = com.sakina.app.data.Quran.sakinaRefs.first()
                Column(
                    Modifier.padding(20.dp).widthIn(max = 360.dp).fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(bg)
                        .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(androidx.compose.ui.graphics.Color.White.copy(alpha = .08f), androidx.compose.ui.graphics.Color.Transparent)))
                        .padding(16.dp)
                ) {
                    val text = d?.ayah(ref.first, ref.second)?.text ?: ""
                    Txt(text + "\u00A0" + com.sakina.app.data.ayahMark(ref.second), Sk.t.body.copy(fontFamily = com.sakina.app.ui.theme.Fonts.quran, fontSize = androidx.compose.ui.unit.TextUnit(font.toFloat(), androidx.compose.ui.unit.TextUnitType.Sp), lineHeight = androidx.compose.ui.unit.TextUnit(font * 1.9f, androidx.compose.ui.unit.TextUnitType.Sp)),
                        if (previewDark) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color(0xFF111114), align = TextAlign.Center, modifier = Modifier.fillMaxWidth(), maxLines = 3)
                    Row {
                        Txt("${d?.surah(ref.first)?.name ?: ""} · ${ref.second}", Sk.t.caption, if (previewDark) androidx.compose.ui.graphics.Color(0xFFE3C152) else androidx.compose.ui.graphics.Color(0xFF7E610E), Modifier.weight(1f))
                        Txt("بتتغيّر كل ${WidgetPrefs.intervalLabel(interval)}", Sk.t.caption2, if (previewDark) androidx.compose.ui.graphics.Color.White.copy(alpha = .86f) else androidx.compose.ui.graphics.Color(60, 60, 67, 219))
                    }
                }
            }
        }
        item {
            SectionTitle("ويدجت الآية · تتغيّر كل")
            FlowRow(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                WidgetPrefs.intervals.forEach { m -> Chip(WidgetPrefs.intervalLabel(m), interval == m) { WidgetPrefs.setInterval(ctx, m); changed() } }
                Chip("مخصّص", custom) { if (!custom) { WidgetPrefs.setInterval(ctx, 45); changed() } }
            }
            if (custom) Group {
                Row56("كل (دقيقة)", subtitle = "أقل مدة 15 دقيقة", trailing = {
                    Stepper(interval / 5, 3..288, "الدقائق", format = { "${it * 5}" }) { v -> WidgetPrefs.setInterval(ctx, v * 5); changed() }
                })
            }
            Txt("أندرويد بيحدّث الويدجتس كل 15 دقيقة على الأقل، والتوقيت ممكن يتأخر شوية لتوفير البطارية.", Sk.t.caption, c.t3, Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
        }
        item {
            SectionTitle("المصدر")
            Group {
                WidgetPrefs.Source.entries.forEachIndexed { i, src ->
                    Row56(src.label, selected = source == src, onClick = { WidgetPrefs.setSource(ctx, src); changed(); Widgets.nextAyahNow(ctx) },
                        trailing = { if (source == src) SkIcon("check", c.accentText, size = 18.dp) })
                    if (src == WidgetPrefs.Source.Surah && source == src && d != null) Row56("السورة: ${d.surah(surah).name}", trailing = {
                        Stepper(surah, 1..114, "رقم السورة") { v -> WidgetPrefs.setSurah(ctx, v); changed() }
                    })
                    if (i < WidgetPrefs.Source.entries.lastIndex) Divider()
                }
                Divider()
                Row56("تظهر بالترتيب", trailing = { Toggle(ordered, "تظهر بالترتيب") { v -> WidgetPrefs.setOrdered(ctx, v); changed() } })
            }
        }
        item {
            SectionTitle("الشكل")
            Group {
                Row56("الشفافية", trailing = { Stepper(opacity / 5, 6..19, "الشفافية", format = { "${it * 5}%" }) { v -> WidgetPrefs.setOpacity(ctx, v * 5); changed() } })
                Divider()
                Row56("حجم الخط", trailing = { Stepper(font, 16..26, "حجم خط الويدجت") { v -> WidgetPrefs.setFontSize(ctx, v); changed() } })
                Divider()
                Row56("المظهر", trailing = {
                    Row { WidgetPrefs.Look.entries.forEach { l -> Chip(l.label, look == l) { WidgetPrefs.setLook(ctx, l); changed() } } }
                })
            }
        }
        item {
            SectionTitle("ويدجت الذكر")
            val idx = remember(tick) { WidgetPrefs.dhikrIndex(ctx) }
            val target = remember(tick) { WidgetPrefs.dhikrTarget(ctx) }
            FlowRow(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                com.sakina.app.data.Adhkar.tasbeehChips.forEachIndexed { i, t -> Chip(t, idx == i) { WidgetPrefs.setDhikrIndex(ctx, i); WidgetPrefs.setDhikrCount(ctx, 0); changed() } }
            }
            Group {
                Row56("العدد", trailing = { Row { listOf(33, 100, 1000).forEach { t -> Chip(t.toString(), target == t) { WidgetPrefs.setDhikrTarget(ctx, t); changed() } } } })
            }
        }
        item {
            SectionTitle("ويدجت الورد")
            val ks by KhatmaStore.get(ctx).list.collectAsStateWithLifecycle()
            Group {
                if (ks.isEmpty()) Row56("مفيش ختمات لسه", subtitle = "الويدجت بيعرض ختمة القراءة والحفظ الشغّالين")
                else ks.filter { !it.finished }.forEach { k -> Row56(k.title, subtitle = "بتظهر في الويدجت") }
            }
            if (onDone != null) {
                Spacer(Modifier.height(16.dp))
                PrimaryButton("تم", Modifier.padding(horizontal = 16.dp).fillMaxWidth()) { onDone() }
            }
        }
    }
}
