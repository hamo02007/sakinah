package com.sakina.app.ui.screens

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakina.app.alarm.AdhanScheduler
import com.sakina.app.data.AdhanLibrary
import com.sakina.app.data.AdhanSound
import com.sakina.app.data.Cities
import com.sakina.app.data.PrayerAlertPref
import com.sakina.app.data.PrayerCalc
import com.sakina.app.data.PrayerNames
import com.sakina.app.data.SettingsStore
import com.sakina.app.data.SoundMode
import com.sakina.app.data.SoundState
import com.sakina.app.ui.Dates
import com.sakina.app.ui.LocalApp
import com.sakina.app.ui.LocalBottomPad
import com.sakina.app.ui.Route
import com.sakina.app.ui.components.*
import com.sakina.app.ui.theme.Sk
import kotlinx.coroutines.launch
import java.util.Locale

private val prayerIcons = listOf("sunrise", "sunrise", "sun", "sun", "moon", "moon")

@Composable
fun PrayerScreen() {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val c = Sk.c
    val store = SettingsStore.get(ctx)
    val s by store.state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val notif = rememberNotifPermission()
    val bottom = LocalBottomPad.current

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottom)) {
        item(key = "h") { LargeHeader("الصلاة") { IconBtn("pin", "المدينة") { app.push(Route.CityPicker) } } ; Spacer(Modifier.height(12.dp)) }
        if (s.hasLocation && !AdhanScheduler.canExact(ctx)) item(key = "exact") {
            Banner("الأذان ممكن يتأخر — فعّل إذن «المنبّه الدقيق»", action = "فتح الإعدادات", onAction = {
                if (Build.VERSION.SDK_INT >= 31) runCatching { ctx.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${ctx.packageName}"))) }
            })
            Spacer(Modifier.height(12.dp))
        }
        item(key = "hero") {
            if (!s.hasLocation) PrayerHero(Modifier.padding(horizontal = 16.dp))
            else {
                val now = rememberNow()
                val next = remember(s, now / 1000) { PrayerCalc.next(s, now) }
                val prevGap = 6 * 3600_000f
                Hero(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(1f - ((next.at - now) / prevGap).coerceIn(0f, 1f), 88.dp, 8.dp, c.accent, c.track) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Txt("باقي", Sk.t.caption2, c.t2)
                                Txt(iso(Dates.shortLeft(next.at - now)), Sk.t.num(Sk.t.headline), c.t1)
                            }
                        }
                        Spacer(Modifier.width(16.dp))
                        Column(Modifier.weight(1f)) {
                            Txt(PrayerNames.all[next.index] + if (next.tomorrow) " · بكرة" else "", Sk.t.title2, c.accentText)
                            Txt(iso(Dates.hm(next.at)), Sk.t.num(Sk.t.title3), c.t1)
                            val pref = s.prayerAlerts[next.index]
                            val snd = AdhanLibrary.find(ctx, pref.soundId)?.name ?: ""
                            Txt(when (pref.mode) { SoundMode.Adhan -> "أذان · $snd"; SoundMode.Alert -> "تنبيه"; SoundMode.Silent -> "صامت" }, Sk.t.footnote, c.t2, maxLines = 1)
                        }
                    }
                }
            }
        }
        if (s.hasLocation) {
            item(key = "rows") {
                val now = rememberNow(60_000)
                val t = remember(s, now / 60_000) { PrayerCalc.today(s, now) }
                val next = remember(s, now / 60_000) { PrayerCalc.next(s, now) }
                Spacer(Modifier.height(16.dp))
                Group {
                    (0 until 6).forEach { i ->
                        val on = (!next.tomorrow && next.index == i) || (next.tomorrow && i == 0)
                        val pref = s.prayerAlerts[i]
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 56.dp).background(if (on) c.accentSoft else androidx.compose.ui.graphics.Color.Transparent)
                                .pressable(pressedScale = .99f, label = "إعداد أذان ${PrayerNames.all[i]}") { app.push(Route.AdhanSettings(i)) }
                                .padding(start = 16.dp, end = 4.dp, top = 6.dp, bottom = 6.dp)
                                .semantics(mergeDescendants = true) { contentDescription = Dates.spoken(PrayerNames.all[i], t[i]) },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Badge(prayerIcons[i], if (on) c.accentText else c.t2)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Txt(PrayerNames.all[i], Sk.t.body, if (on) c.accentText else c.t1, weight = if (on) FontWeight.SemiBold else null)
                                if (pref.mode == SoundMode.Adhan) Txt(AdhanLibrary.find(ctx, pref.soundId)?.name ?: "", Sk.t.caption, c.t2, maxLines = 1)
                            }
                            Txt(iso(Dates.hm(t[i])), Sk.t.num(Sk.t.headline), if (on) c.accentText else c.t1)
                            Box(
                                Modifier.size(48.dp).pressable(label = "نوع التنبيه: ${modeLabel(pref.mode)}") {
                                    val nextMode = when (pref.mode) { SoundMode.Adhan -> SoundMode.Alert; SoundMode.Alert -> SoundMode.Silent; SoundMode.Silent -> if (i == 1) SoundMode.Alert else SoundMode.Adhan }
                                    store.update { st -> st.copy(prayerAlerts = st.prayerAlerts.toMutableList().also { it[i] = pref.copy(mode = nextMode) }) }
                                    AdhanScheduler.scheduleAll(ctx)
                                    if (nextMode != SoundMode.Silent) notif()
                                    app.toast.show(scope, "${PrayerNames.all[i]}: ${modeLabel(nextMode)}")
                                },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(Modifier.size(40.dp).clip(CircleShape).background(c.z1), contentAlignment = Alignment.Center) {
                                    SkIcon(when (pref.mode) { SoundMode.Adhan -> "spk"; SoundMode.Alert -> "bell"; SoundMode.Silent -> "mute" }, if (pref.mode == SoundMode.Silent) c.t3 else c.accentText, size = 20.dp)
                                }
                            }
                        }
                        if (i < 5) Divider(60.dp)
                    }
                }
            }
            item(key = "salawat") {
                Spacer(Modifier.height(16.dp))
                Group {
                    Row56("تذكير الصلاة على النبي ﷺ", icon = "heart", subtitle = if (s.salawatReminder.enabled) "كل ${intervalText(s.salawatReminder.intervalMin)}" else "مقفول",
                        chevron = true, onClick = { app.push(Route.Salawat) })
                }
            }
        }
    }
}

fun modeLabel(m: SoundMode) = when (m) { SoundMode.Adhan -> "أذان كامل"; SoundMode.Alert -> "تنبيه"; SoundMode.Silent -> "صامت" }
fun intervalText(m: Int) = when (m) { 15 -> "15 دقيقة"; 30 -> "30 دقيقة"; 60 -> "ساعة"; 120 -> "ساعتين"; else -> if (m % 60 == 0) "${m / 60} ساعات" else "$m دقيقة" }

// ───────── S07 أذان صلاة ─────────
@Composable
fun AdhanSettingsScreen(index: Int) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val c = Sk.c
    val store = SettingsStore.get(ctx)
    val s by store.state.collectAsStateWithLifecycle()
    val pref = s.prayerAlerts[index]
    fun setPref(p: PrayerAlertPref) { store.update { st -> st.copy(prayerAlerts = st.prayerAlerts.toMutableList().also { it[index] = p }) }; AdhanScheduler.scheduleAll(ctx) }

    Column(Modifier.fillMaxSize()) {
        NavBar("أذان ${PrayerNames.all[index]}", onBack = { app.pop() })
        LazyColumn(contentPadding = PaddingValues(bottom = LocalBottomPad.current)) {
            item {
                val modes = if (index == 1) listOf(SoundMode.Alert to "تنبيه", SoundMode.Silent to "صامت") else listOf(SoundMode.Adhan to "أذان كامل", SoundMode.Alert to "تنبيه", SoundMode.Silent to "صامت")
                Segmented(modes, pref.mode, Modifier.padding(horizontal = 16.dp)) { setPref(pref.copy(mode = it)) }
            }
            if (pref.mode == SoundMode.Adhan) item {
                SectionTitle("صوت المؤذن")
                Group {
                    Row56(AdhanLibrary.find(ctx, pref.soundId)?.name ?: "—", icon = "spk", chevron = true, onClick = { app.push(Route.AdhanLibrary(index)) })
                }
            }
            item {
                SectionTitle("خيارات")
                Group {
                    Row56("تنبيه قبل الأذان", trailing = {
                        Stepper(s.preAdhanMin, 0..30, "دقائق التنبيه", format = { if (it == 0) "مقفول" else "$it د" }) { v -> store.update { it.copy(preAdhanMin = v) }; AdhanScheduler.scheduleAll(ctx) }
                    })
                    Divider()
                    Row56("مستوى الصوت", trailing = {
                        Stepper((s.adhanVolume * 10).toInt(), 1..10, "مستوى الصوت") { v -> store.update { it.copy(adhanVolume = v / 10f) } }
                    })
                    Divider()
                    Row56("اهتزاز", trailing = { Toggle(s.vibrate, "اهتزاز") { v -> store.update { it.copy(vibrate = v) } } })
                    Divider()
                    Row56("دعاء بعد الأذان", trailing = { Toggle(s.duaAfterAdhan, "دعاء بعد الأذان") { v -> store.update { it.copy(duaAfterAdhan = v) } } })
                    Divider()
                    Row56("تجاوز الوضع الصامت", subtitle = "الأذان يشتغل حتى لو الموبايل صامت", trailing = { Toggle(s.bypassSilent, "تجاوز الصامت") { v -> store.update { it.copy(bypassSilent = v) } } })
                }
            }
        }
    }
}

// ───────── مكتبة الأصوات ─────────
@Composable
fun AdhanLibraryScreen(index: Int) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val c = Sk.c
    val scope = rememberCoroutineScope()
    val store = SettingsStore.get(ctx)
    val s by store.state.collectAsStateWithLifecycle()
    var version by remember { mutableIntStateOf(0) }
    val sounds = remember(version) { AdhanLibrary.all(ctx) }
    val progress = remember { mutableStateMapOf<String, Float>() }
    var previewId by remember { mutableStateOf<String?>(null) }
    var errorId by remember { mutableStateOf<String?>(null) }
    val player = remember { arrayOfNulls<MediaPlayer>(1) }
    DisposableEffect(Unit) { onDispose { runCatching { player[0]?.release() }; player[0] = null } }

    fun stopPreview() { runCatching { player[0]?.release() }; player[0] = null; previewId = null }
    fun preview(snd: AdhanSound) {
        if (previewId == snd.id) { stopPreview(); return }
        stopPreview()
        val mp = MediaPlayer()
        val ok = runCatching {
            when {
                snd.customUri != null -> mp.setDataSource(ctx, Uri.parse(snd.customUri))
                AdhanLibrary.hasAsset(ctx, snd.assetPath) -> ctx.assets.openFd(snd.assetPath!!).use { mp.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                else -> mp.setDataSource(AdhanLibrary.downloadedFile(ctx, snd.id).absolutePath)
            }
            mp.setOnCompletionListener { stopPreview() }
            mp.prepare(); mp.start()
        }.isSuccess
        if (ok) { player[0] = mp; previewId = snd.id } else { mp.release(); errorId = snd.id }
    }
    fun select(snd: AdhanSound) {
        store.update { st -> st.copy(prayerAlerts = st.prayerAlerts.toMutableList().also { it[index] = it[index].copy(soundId = snd.id, mode = SoundMode.Adhan) }) }
        AdhanScheduler.scheduleAll(ctx)
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        if (!AdhanLibrary.validateAudio(ctx, uri)) { app.toast.show(scope, "الملف مش مدعوم"); return@rememberLauncherForActivityResult }
        val name = runCatching {
            ctx.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cur -> if (cur.moveToFirst()) cur.getString(0) else null }
        }.getOrNull()?.substringBeforeLast('.') ?: "صوت من ملفاتك"
        val snd = AdhanSound("custom_${System.currentTimeMillis()}", name, customUri = uri.toString())
        AdhanLibrary.saveCustom(ctx, AdhanLibrary.custom(ctx) + snd)
        version++
        select(snd)
    }

    Column(Modifier.fillMaxSize()) {
        NavBar("مكتبة الأصوات", onBack = { stopPreview(); app.pop() })
        LazyColumn(contentPadding = PaddingValues(bottom = LocalBottomPad.current)) {
            item { SectionTitle("المؤذنين") }
            items(sounds, key = { it.id }) { snd ->
                val st = AdhanLibrary.state(ctx, snd)
                val selected = s.prayerAlerts[index].soundId == snd.id
                val prog = progress[snd.id]
                val sizeMb = AdhanLibrary.sizeBytes(ctx, snd) / 1_048_576f
                val status = when (st) {
                    SoundState.Ready -> "مُحمّل · ${iso(String.format(Locale.US, "%.1f MB", sizeMb))}"
                    SoundState.Downloadable -> if (prog != null) "بيتحمّل… ${iso("${(prog * 100).toInt()}%")}" else "للتحميل"
                    SoundState.Custom -> "من ملفاتك"
                    SoundState.Unavailable -> "مش متوفر — أضف ملفه من «أضف صوت»"
                }
                Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp).fillMaxWidth().glassZ2(20.dp).then(if (selected) Modifier.background(c.accentSoft) else Modifier)) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 68.dp)
                            .pressable(enabled = st == SoundState.Ready || st == SoundState.Custom, pressedScale = .99f, label = "اختيار ${snd.name}") { select(snd) }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(48.dp).pressable(enabled = st != SoundState.Unavailable, pressedScale = .92f, label = if (previewId == snd.id) "إيقاف المعاينة" else "معاينة") {
                                when (st) {
                                    SoundState.Downloadable -> if (prog == null) {
                                        progress[snd.id] = 0f
                                        scope.launch {
                                            val ok = AdhanLibrary.download(ctx, snd) { p -> progress[snd.id] = p }
                                            progress.remove(snd.id); version++
                                            app.toast.show(scope, if (ok) "اتحمّل أذان ${snd.name}" else "تعذّر التحميل — جرّب تاني")
                                        }
                                    }
                                    SoundState.Unavailable -> Unit
                                    else -> preview(snd)
                                }
                            },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(Modifier.size(40.dp).clip(CircleShape).background(c.z1).graphicsAlpha(if (st == SoundState.Unavailable) .45f else 1f), contentAlignment = Alignment.Center) {
                                when {
                                    prog != null -> ProgressRing(prog, 32.dp, 3.dp, c.accentText, c.track)
                                    st == SoundState.Downloadable -> SkIcon("download", c.accentText, size = 20.dp)
                                    previewId == snd.id -> SkIcon("pause", c.accentText, size = 20.dp)
                                    else -> SkIcon("play", c.t1, size = 20.dp)
                                }
                            }
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f).graphicsAlpha(if (st == SoundState.Unavailable) .45f else 1f)) {
                            Txt(snd.name, Sk.t.body, c.t1, maxLines = 1, weight = if (selected) FontWeight.SemiBold else null)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (previewId == snd.id) { WaveIndicator(true, c.accentText); Spacer(Modifier.width(6.dp)); Txt("بتسمع دلوقتي", Sk.t.caption, c.accentText) }
                                else Txt(status, Sk.t.caption, c.t2, maxLines = 2)
                            }
                        }
                        if (selected) SkIcon("check", c.accentText, size = 20.dp, contentDescription = "مختار")
                        if (st == SoundState.Custom) IconBtn("trash", "حذف ${snd.name}", tint = c.t2, size = 18.dp) {
                            val before = AdhanLibrary.custom(ctx)
                            AdhanLibrary.saveCustom(ctx, before.filterNot { it.id == snd.id })
                            val affected = s.prayerAlerts.mapIndexedNotNull { i, p -> if (p.soundId == snd.id) i else null }
                            if (affected.isNotEmpty()) store.update { stt -> stt.copy(prayerAlerts = stt.prayerAlerts.map { if (it.soundId == snd.id) it.copy(soundId = AdhanLibrary.DEFAULT_ID) else it }) }
                            version++
                            app.toast.show(scope, "اتحذف «${snd.name}»", "تراجع") {
                                AdhanLibrary.saveCustom(ctx, before)
                                if (affected.isNotEmpty()) store.update { stt -> stt.copy(prayerAlerts = stt.prayerAlerts.mapIndexed { i, p -> if (i in affected) p.copy(soundId = snd.id) else p }) }
                                version++
                            }
                        }
                    }
                    if (errorId == snd.id) Txt("الملف مش مدعوم", Sk.t.caption, c.destructive, Modifier.padding(start = 70.dp, bottom = 8.dp))
                }
            }
            item {
                Spacer(Modifier.height(16.dp))
                Box(Modifier.padding(horizontal = 16.dp)) { SoftButton("أضف صوت", icon = "upload") { picker.launch(arrayOf("audio/mpeg", "audio/mp4", "audio/x-m4a", "audio/ogg", "audio/*")) } }
                Txt("بيقبل mp3 وm4a وogg من ملفاتك.", Sk.t.caption, c.t3, Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

private fun Modifier.graphicsAlpha(a: Float) = this.graphicsLayer { alpha = a }

// ───────── اختيار المدينة ─────────
@Composable
fun CityPickerScreen() {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val c = Sk.c
    val scope = rememberCoroutineScope()
    var q by remember { mutableStateOf("") }
    val locate = rememberLocate { ok -> if (ok) app.pop() else app.toast.show(scope, "تعذّر تحديد الموقع — اختار من القائمة") }
    val list = remember(q) { if (q.isBlank()) Cities.egypt else Cities.egypt.filter { it.name.contains(q.trim()) } }
    Column(Modifier.fillMaxSize()) {
        NavBar("المدينة", onBack = { app.pop() })
        Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).background(c.z1).padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            SkIcon("search", c.t3, size = 18.dp); Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (q.isEmpty()) Txt("دوّر على مدينة", Sk.t.body, c.t3)
                BasicTextField(q, { q = it }, singleLine = true, textStyle = Sk.t.body.copy(color = c.t1), cursorBrush = SolidColor(c.accent), modifier = Modifier.fillMaxWidth())
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(contentPadding = PaddingValues(bottom = LocalBottomPad.current)) {
            item { Group { Row56("استخدم موقعي الحالي", icon = "target", onClick = { locate() }) }; Spacer(Modifier.height(12.dp)) }
            items(list, key = { it.name }) { city ->
                Row56(city.name, onClick = { applyLocation(ctx, city.name, city.lat, city.lng); app.pop(); app.toast.show(scope, "اتحدّثت المواعيد لـ ${city.name}") })
                Divider()
            }
        }
    }
}
