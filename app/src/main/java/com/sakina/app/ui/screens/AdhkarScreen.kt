package com.sakina.app.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakina.app.data.Adhkar
import com.sakina.app.data.Day
import com.sakina.app.data.Dhikr
import com.sakina.app.data.QuranData
import com.sakina.app.data.ReminderPrefs
import com.sakina.app.data.SettingsStore
import com.sakina.app.data.ayahMark
import com.sakina.app.reminder.Reminders
import com.sakina.app.ui.LocalApp
import com.sakina.app.ui.LocalBottomPad
import com.sakina.app.ui.Route
import com.sakina.app.ui.components.*
import com.sakina.app.ui.theme.Fonts
import com.sakina.app.ui.theme.Motion
import com.sakina.app.ui.theme.Sk
import kotlinx.coroutines.launch

private fun dhikrText(d: Dhikr, q: QuranData?): String =
    d.text ?: if (q == null) "" else d.quran.joinToString(" ") { (s, a, b) -> (a..b).joinToString(" ") { q.ayah(s, it).text + "\u00A0" + ayahMark(it) } }

private val sectionIcons = mapOf("morning" to "sunrise", "evening" to "moon", "after_prayer" to "mosque", "sleep" to "moon", "quran_duas" to "mushaf")

@Composable
fun AdhkarScreen() {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val c = Sk.c
    val store = SettingsStore.get(ctx)
    val s by store.state.collectAsStateWithLifecycle()
    val today = Day.today()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = LocalBottomPad.current)) {
        item(key = "h") { LargeHeader("الأذكار"); Spacer(Modifier.height(12.dp)) }
        item(key = "hero") {
            val count = store.getInt("tasbeeh_count")
            Hero(Modifier.padding(horizontal = 16.dp).fillMaxWidth().pressable(pressedScale = .99f, label = "فتح المسبحة") { app.push(Route.Tasbeeh) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing((count % 33) / 33f, 72.dp, 7.dp, c.accent, c.track) { Txt(iso(count.toString()), Sk.t.num(Sk.t.headline), c.t1) }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Txt("المسبحة", Sk.t.title3, c.t1)
                        Txt(Adhkar.tasbeehChips[store.getInt("tasbeeh_dhikr").coerceIn(0, Adhkar.tasbeehChips.size - 1)], Sk.t.subhead, c.t2, maxLines = 1)
                    }
                    SkIcon("chl", c.t3, size = 16.dp)
                }
            }
        }
        item(key = "libT") { SectionTitle("المكتبة") }
        item(key = "lib") {
            Group {
                Adhkar.sections.forEachIndexed { i, sec ->
                    val done = sec.items.count { store.getInt("adhc_${it.id}_$today") >= it.count }
                    Row56(
                        sec.title, icon = sectionIcons[sec.id] ?: "beads", iconTint = c.category(sec.tint), chevron = true,
                        onClick = { app.push(Route.AdhkarSection(sec.id)) },
                        trailing = {
                            if (done > 0) Box(Modifier.clip(RoundedCornerShape(10.dp)).background(c.accentSoft).padding(horizontal = 8.dp, vertical = 2.dp)) {
                                Txt(iso("$done/${sec.items.size}"), Sk.t.num(Sk.t.caption), c.accentText)
                            }
                        }
                    )
                    if (i < Adhkar.sections.lastIndex) Divider(60.dp)
                }
            }
        }
        item(key = "rem") {
            Spacer(Modifier.height(16.dp))
            Group {
                Row56("تذكير بالذكر", icon = "bell", subtitle = if (s.dhikrReminder.enabled) "كل ${intervalText(s.dhikrReminder.intervalMin)}" else "مقفول", chevron = true, onClick = { app.push(Route.DhikrReminder) })
                Divider(60.dp)
                Row56("الصلاة على النبي ﷺ", icon = "heart", subtitle = if (s.salawatReminder.enabled) "كل ${intervalText(s.salawatReminder.intervalMin)}" else "مقفول", chevron = true, onClick = { app.push(Route.Salawat) })
            }
        }
    }
}

@Composable
fun AdhkarSectionScreen(id: String) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val c = Sk.c
    val sec = Adhkar.section(id) ?: return
    val q = rememberQuran()
    val store = SettingsStore.get(ctx)
    val today = Day.today()
    val counts = remember { mutableStateListOf<Int>().also { l -> sec.items.forEach { l.add(store.getInt("adhc_${it.id}_$today")) } } }
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    Column(Modifier.fillMaxSize()) {
        NavBar(sec.title, onBack = { app.pop() })
        LazyColumn(state = list, contentPadding = PaddingValues(bottom = LocalBottomPad.current)) {
            itemsIndexed(sec.items, key = { _, d -> d.id }, contentType = { _, _ -> "dhikr" }) { i, d ->
                val n = counts[i]
                val done = n >= d.count
                val text = dhikrText(d, q)
                Card(
                    Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth()
                        .graphicsLayer { alpha = if (done) .62f else 1f }
                        .pressable(enabled = !done, pressedScale = .99f, haptic = Haptic.Light, label = "عدّ") {
                            val nn = (n + 1).coerceAtMost(d.count)
                            counts[i] = nn; store.putInt("adhc_${d.id}_$today", nn)
                            if (nn >= d.count) {
                                performHaptic(view, Haptic.Success)
                                if (i + 1 < sec.items.size) scope.launch { list.animateScrollToItem(i + 1) }
                            }
                        }
                ) {
                    Txt(
                        text, if (d.text == null) Sk.t.reading.copy(fontFamily = Fonts.quran, fontSize = 20.sp, lineHeight = 40.sp, fontWeight = FontWeight.Normal) else Sk.t.reading,
                        c.tBody
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Txt(d.virtue ?: "", Sk.t.footnote, c.t3, Modifier.weight(1f))
                        ProgressRing(n.toFloat() / d.count, 44.dp, 4.dp, if (done) c.success else c.accent, c.track) {
                            if (done) SkIcon("check", c.success, size = 18.dp, contentDescription = "تم")
                            else Txt(iso("$n/${d.count}"), Sk.t.num(Sk.t.caption2, FontWeight.SemiBold), c.t1)
                        }
                    }
                }
            }
            item {
                Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                    GhostButton("ابدأ من الأول") {
                        sec.items.forEachIndexed { i, d -> counts[i] = 0; store.putInt("adhc_${d.id}_$today", 0) }
                        scope.launch { list.animateScrollToItem(0) }
                    }
                }
            }
        }
    }
}

// ───────── S09 المسبحة ─────────
@Composable
fun TasbeehScreen() {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val c = Sk.c
    val store = SettingsStore.get(ctx)
    val scope = rememberCoroutineScope()
    val view = LocalView.current
    val reduced = Sk.reduced
    var count by remember { mutableIntStateOf(store.getInt("tasbeeh_count")) }
    var dhikr by remember { mutableIntStateOf(store.getInt("tasbeeh_dhikr").coerceIn(0, Adhkar.tasbeehChips.size - 1)) }
    var goal by remember { mutableIntStateOf(store.getInt("tasbeeh_goal", 33)) }
    var lastTap by remember { mutableLongStateOf(0L) }
    val pulse = remember { Animatable(1f) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
        NavBar("المسبحة", onBack = { app.pop() })
        FlowRow(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Adhkar.tasbeehChips.forEachIndexed { i, t -> Chip(t, dhikr == i) { dhikr = i; store.putInt("tasbeeh_dhikr", i) } }
        }
        Spacer(Modifier.height(24.dp))
        val label = when {
            count > 99_999 -> "${count / 1000}K"
            count > 9_999 -> String.format(java.util.Locale.US, "%.1fK", count / 1000f)
            else -> count.toString()
        }
        val numStyle = if (count > 9_999) Sk.t.display64.copy(fontSize = 52.sp, lineHeight = 60.sp) else Sk.t.display64
        Box(
            Modifier.size(240.dp).graphicsLayer { scaleX = pulse.value; scaleY = pulse.value }
                .clip(CircleShape).glassZ2(120.dp)
                .semantics { contentDescription = "العدد $count — دوس للتسبيح" }
                .pressable(pressedScale = .97f, haptic = Haptic.None, role = Role.Button) {
                    val now = System.currentTimeMillis()
                    if (now - lastTap >= 60) { performHaptic(view, Haptic.Light); lastTap = now }
                    count++; store.putInt("tasbeeh_count", count)
                    val dayKey = "tasbeeh_${Day.today()}"; store.putInt(dayKey, store.getInt(dayKey) + 1)
                    if (goal > 0 && count % goal == 0) {
                        performHaptic(view, Haptic.Success)
                        if (!reduced) scope.launch { pulse.animateTo(1.03f, Motion.heroMorph()); pulse.animateTo(1f, Motion.heroMorph()) }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            ProgressRing(if (goal > 0) (count % goal).toFloat() / goal else 0f, 220.dp, 10.dp, c.accent, c.track) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Txt(iso(label), numStyle, c.t1)
                    if (goal > 0) Txt(iso("${count / goal} × $goal"), Sk.t.num(Sk.t.footnote), c.t2)
                }
            }
        }
        Spacer(Modifier.height(16.dp))
        Txt(Adhkar.tasbeehChips[dhikr], Sk.t.title3, c.t1, align = TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp))
        Spacer(Modifier.height(20.dp))
        Segmented(listOf(33 to "33", 100 to "100", 1000 to "1000", 0 to "مفتوح"), goal, Modifier.padding(horizontal = 16.dp)) { goal = it; store.putInt("tasbeeh_goal", it) }
        Spacer(Modifier.height(12.dp))
        GhostButton("تصفير") {
            val before = count
            count = 0; store.putInt("tasbeeh_count", 0)
            app.toast.show(scope, "اتصفّر العدّاد", "تراجع") { count = before; store.putInt("tasbeeh_count", before) }
        }
        Spacer(Modifier.height(32.dp))
    }
}

// ───────── S10 التذكير بالذكر / الصلاة على النبي ﷺ ─────────
@Composable
fun ReminderScreen(salawat: Boolean) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val c = Sk.c
    val scope = rememberCoroutineScope()
    val store = SettingsStore.get(ctx)
    val s by store.state.collectAsStateWithLifecycle()
    val r = if (salawat) s.salawatReminder else s.dhikrReminder
    val notif = rememberNotifPermission()
    var addOpen by remember { mutableStateOf(false) }
    var custom by remember { mutableStateOf(false) }
    var customText by remember { mutableStateOf("") }

    fun set(nr: ReminderPrefs) {
        store.update { if (salawat) it.copy(salawatReminder = nr) else it.copy(dhikrReminder = nr) }
        Reminders.reschedule(ctx)
    }
    val fileLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            set(r.copy(sound = "file:$uri"))
        }
    }
    val library = if (salawat) Adhkar.short.filter { it.first.startsWith("salawat") } else Adhkar.short.filterNot { it.first.startsWith("salawat") }
    val customItems = r.items.filter { it.startsWith("custom:") }

    Column(Modifier.fillMaxSize()) {
        NavBar(if (salawat) "الصلاة على النبي ﷺ" else "التذكير بالذكر", onBack = { app.pop() })
        LazyColumn(contentPadding = PaddingValues(bottom = LocalBottomPad.current)) {
            item {
                Group { Row56("التذكير", icon = if (salawat) "heart" else "bell", trailing = { Toggle(r.enabled, "التذكير") { v -> set(r.copy(enabled = v)); if (v) notif() } }) }
            }
            item { SectionTitle("الأذكار اللي بتظهر") }
            item {
                Group {
                    (library.map { it.first } + customItems).forEachIndexed { i, id ->
                        val on = id in r.items
                        Row56(
                            Adhkar.shortText(id), trailing = {
                                if (id.startsWith("custom:")) IconBtn("trash", "حذف", tint = c.t2, size = 18.dp) {
                                    val before = r
                                    set(r.copy(items = r.items - id))
                                    app.toast.show(scope, "اتحذف الذكر", "تراجع") { set(before) }
                                } else Toggle(on, Adhkar.shortText(id)) { v -> set(r.copy(items = if (v) r.items + id else r.items - id)) }
                            }
                        )
                        Divider()
                    }
                    Row56("إضافة", icon = "plus", onClick = { addOpen = true })
                }
            }
            item {
                SectionTitle("كل قد إيه")
                FlowRow(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(15, 30, 60, 120).forEach { m -> Chip(intervalText(m), r.intervalMin == m) { set(r.copy(intervalMin = m)) } }
                    Chip("مخصّص", r.intervalMin !in listOf(15, 30, 60, 120)) { if (r.intervalMin in listOf(15, 30, 60, 120)) set(r.copy(intervalMin = 45)) }
                }
                if (r.intervalMin !in listOf(15, 30, 60, 120)) Group {
                    Row56("كل (دقيقة)", subtitle = "أقل مدة 15 دقيقة", trailing = {
                        Stepper(r.intervalMin / 5, 3..96, "الدقائق", format = { "${it * 5}" }) { v -> set(r.copy(intervalMin = (v * 5).coerceAtLeast(Reminders.MIN_INTERVAL))) }
                    })
                }
            }
            item {
                SectionTitle("الساعات المسموحة")
                Group {
                    Row56("من", trailing = { Stepper(r.fromHour, 0..23, "من الساعة", format = { "%02d:00".format(java.util.Locale.US, it) }) { v -> set(r.copy(fromHour = v)) } })
                    Divider()
                    Row56("إلى", trailing = { Stepper(r.toHour, 0..23, "إلى الساعة", format = { "%02d:00".format(java.util.Locale.US, it) }) { v -> set(r.copy(toHour = v)) } })
                }
            }
            item {
                SectionTitle("الصوت")
                Group {
                    Row56("من غير صوت", selected = r.sound == "none", onClick = { set(r.copy(sound = "none")) }, trailing = { if (r.sound == "none") SkIcon("check", c.accentText, size = 18.dp) })
                    Divider()
                    Row56("نغمة الإشعار", selected = r.sound == "default", onClick = { set(r.copy(sound = "default")) }, trailing = { if (r.sound == "default") SkIcon("check", c.accentText, size = 18.dp) })
                    Divider()
                    Row56("صوت من ملفاتك", selected = r.sound.startsWith("file:"), icon = "upload", onClick = { fileLauncher.launch(arrayOf("audio/*")) }, trailing = { if (r.sound.startsWith("file:")) SkIcon("check", c.accentText, size = 18.dp) })
                    Divider()
                    Row56("مستوى الصوت", trailing = { Stepper((r.volume * 10).toInt(), 1..10, "مستوى الصوت") { v -> set(r.copy(volume = v / 10f)) } })
                    Divider()
                    Row56("ما يظهرش وقت الأذان", trailing = { Toggle(r.skipAtAdhan, "ما يظهرش وقت الأذان") { v -> set(r.copy(skipAtAdhan = v)) } })
                }
                Txt("الإشعار بيظهر فيه زرار «قلتها» وبيتحسب في إحصائيتك. أندرويد بينفّذ الجدولة الدورية كل 15 دقيقة على الأقل، والتوقيت ممكن يتأخر شوية لتوفير البطارية.", Sk.t.caption, c.t3, Modifier.padding(16.dp))
            }
        }
    }

    Sheet(addOpen, { addOpen = false; custom = false }, large = false, title = "إضافة ذكر") {
        Column(Modifier.padding(bottom = 16.dp)) {
            Segmented(listOf(false to "من المكتبة", true to "اكتبه بنفسك"), custom, Modifier.padding(horizontal = 16.dp)) { custom = it }
            Spacer(Modifier.height(8.dp))
            if (!custom) {
                Adhkar.short.filter { it.first !in r.items }.forEach { (id, t) ->
                    Row56(t, onClick = { set(r.copy(items = r.items + id)); addOpen = false })
                    Divider()
                }
            } else {
                Box(Modifier.padding(16.dp).fillMaxWidth().heightIn(min = 88.dp).clip(RoundedCornerShape(14.dp)).background(c.z1).padding(12.dp)) {
                    if (customText.isEmpty()) Txt("اكتب الذكر هنا", Sk.t.body, c.t3)
                    BasicTextField(customText, { customText = it }, textStyle = Sk.t.body.copy(color = c.t1), cursorBrush = SolidColor(c.accent), modifier = Modifier.fillMaxWidth())
                }
                PrimaryButton("إضافة", Modifier.padding(horizontal = 16.dp).fillMaxWidth(), enabled = customText.isNotBlank()) {
                    set(r.copy(items = r.items + "custom:${customText.trim()}")); customText = ""; addOpen = false; custom = false
                }
            }
        }
    }
}
