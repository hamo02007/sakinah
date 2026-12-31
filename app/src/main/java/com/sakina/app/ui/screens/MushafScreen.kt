package com.sakina.app.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakina.app.data.Ayah
import com.sakina.app.data.Day
import com.sakina.app.data.Khatma
import com.sakina.app.data.KhatmaStore
import com.sakina.app.data.KhatmaType
import com.sakina.app.data.Quran
import com.sakina.app.data.QuranData
import com.sakina.app.data.SettingsStore
import com.sakina.app.data.SurahInfo
import com.sakina.app.reminder.Reminders
import com.sakina.app.ui.Dates
import com.sakina.app.ui.LocalApp
import com.sakina.app.ui.LocalBottomPad
import com.sakina.app.ui.Route
import com.sakina.app.ui.components.*
import com.sakina.app.ui.theme.Fonts
import com.sakina.app.ui.theme.Sk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.ceil
import kotlin.math.max

@Composable
fun rememberQuran(): QuranData? {
    val ctx = LocalContext.current
    val d by produceState(Quran.data) { value = Quran.load(ctx) }
    return d
}

@Composable
fun MushafScreen() {
    val app = LocalApp.current
    val ctx = LocalContext.current
    val c = Sk.c
    val d = rememberQuran()
    val s by SettingsStore.get(ctx).state.collectAsStateWithLifecycle()
    val khatmas by KhatmaStore.get(ctx).list.collectAsStateWithLifecycle()
    val bottom = LocalBottomPad.current

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = bottom)) {
        item(key = "h") {
            LargeHeader("المصحف") { IconBtn("search", "بحث في القرآن") { app.searchOpen = true } }
            Spacer(Modifier.height(12.dp))
        }
        item(key = "continue") {
            Hero(Modifier.padding(horizontal = 16.dp).fillMaxWidth().pressable(pressedScale = .99f) { app.push(Route.Reader(s.lastPage)) }) {
                Txt("تابع القراءة", Sk.t.footnote, c.t2)
                Spacer(Modifier.height(4.dp))
                if (d == null) Skeleton(Modifier.fillMaxWidth(0.5f).height(28.dp))
                else {
                    val (juz, _, surah) = d.pageInfo(s.lastPage)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Txt("سورة ${d.surah(surah).name}", Sk.t.title2, c.t1)
                            Txt("صفحة ${iso(s.lastPage.toString())} · الجزء ${iso(juz.toString())}", Sk.t.subhead, c.t2)
                        }
                        Box(Modifier.size(48.dp).clip(RoundedCornerShape(24.dp)).background(c.accent), contentAlignment = Alignment.Center) {
                            SkIcon("chl", c.onAccent, size = 22.dp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(16.dp))
            Segmented(listOf(0 to "السور", 1 to "الأجزاء", 2 to "الختمات"), app.mushafSeg, Modifier.padding(horizontal = 16.dp)) { app.mushafSeg = it }
            Spacer(Modifier.height(12.dp))
        }
        if (d == null) {
            items(8, key = { "sk$it" }) { Skeleton(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().height(52.dp), 14.dp) }
        } else when (app.mushafSeg) {
            0 -> items(d.surahs, key = { "s${it.number}" }, contentType = { "surah" }) { su -> SurahRow(su) { app.push(Route.Reader(su.startPage)) } }
            1 -> items((1..30).toList(), key = { "j$it" }, contentType = { "juz" }) { j ->
                val a = d.juzStart(j)
                Row56(
                    "الجزء ${iso(j.toString())}", subtitle = "يبدأ من ${d.surah(a.surah).name} · آية ${iso(a.ayah.toString())}",
                    value = iso(d.juzStartPage(j).toString()), chevron = true, onClick = { app.push(Route.Reader(d.juzStartPage(j))) }
                )
            }
            else -> {
                if (khatmas.isEmpty()) item(key = "noK") {
                    EmptyState("mushaf", "ابدأ ختمتك الأولى", "ختمة قراءة أو حفظ، بالمدة اللي تناسبك.", action = "ختمة جديدة") { app.newKhatmaHifz = false; app.newKhatmaOpen = true }
                } else {
                    items(khatmas, key = { "k${it.id}" }, contentType = { "k" }) { k -> KhatmaCard(k, d) { app.push(Route.KhatmaDetail(k.id)) } }
                    item(key = "addK") {
                        Box(Modifier.fillMaxWidth().padding(16.dp)) { SoftButton("ختمة جديدة", icon = "plus") { app.newKhatmaHifz = false; app.newKhatmaOpen = true } }
                    }
                }
            }
        }
    }
}

@Composable
private fun SurahRow(su: SurahInfo, onClick: () -> Unit) {
    val c = Sk.c
    Row(
        Modifier.fillMaxWidth().height(60.dp).pressable(pressedScale = .99f, label = "سورة ${su.name}", onClick = onClick).padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(c.accentSoft), contentAlignment = Alignment.Center) {
            Txt(su.number.toString(), Sk.t.num(Sk.t.footnote, FontWeight.SemiBold), c.accentText)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Txt(su.name, Sk.t.headline, c.t1, maxLines = 1)
            Txt("${if (su.meccan) "مكية" else "مدنية"} · ${iso(su.ayahCount.toString())} آية", Sk.t.caption, c.t2, maxLines = 1)
        }
        Txt(iso(su.startPage.toString()), Sk.t.num(Sk.t.subhead), c.t3)
    }
}

@Composable
fun KhatmaCard(k: Khatma, d: QuranData, onClick: () -> Unit) {
    val c = Sk.c
    val today = Day.today()
    val color = if (k.type == KhatmaType.Reading) c.accent else c.teal
    Card(Modifier.padding(horizontal = 16.dp, vertical = 6.dp).fillMaxWidth().pressable(pressedScale = .99f, onClick = onClick)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Badge(if (k.type == KhatmaType.Reading) "mushaf" else "eyeoff", color)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Txt(k.title, Sk.t.headline, c.t1, maxLines = 1)
                Txt(if (k.finished) "خلصت — ما شاء الله" else "تختم يوم ${Dates.gregorianShort(Day.millisOf(k.endDay()))}", Sk.t.caption, c.t2)
            }
            SkIcon("chl", c.t3, size = 16.dp)
        }
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(c.track)) {
            Box(Modifier.fillMaxWidth((k.doneTotal.toFloat() / k.total).coerceIn(0f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(color))
        }
        Spacer(Modifier.height(8.dp))
        val unit = if (k.type == KhatmaType.Reading) "صفحة" else "آية"
        Row {
            Txt("النهارده ${iso("${k.todayDone(today)}/${k.perDay}")} $unit", Sk.t.caption, c.t2, Modifier.weight(1f))
            Txt("الباقي ${iso(k.remaining().toString())} $unit", Sk.t.caption, c.t2)
        }
    }
}

// ───────── البحث ─────────
@Composable
fun SearchSheet(visible: Boolean, onDismiss: () -> Unit) {
    val c = Sk.c
    val app = LocalApp.current
    val d = rememberQuran()
    var q by remember { mutableStateOf("") }
    val results by produceState(Pair(emptyList<SurahInfo>(), emptyList<Ayah>()), q, d) {
        value = if (d == null || q.isBlank()) Pair(emptyList(), emptyList()) else withContext(Dispatchers.Default) { d.searchSurahs(q) to d.search(q) }
    }
    Sheet(visible, onDismiss, large = true, title = "بحث في القرآن") {
        Row(
            Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).background(c.z1).padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SkIcon("search", c.t3, size = 18.dp)
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (q.isEmpty()) Txt("اكتب كلمة أو اسم سورة", Sk.t.body, c.t3)
                BasicTextField(q, { q = it }, singleLine = true, textStyle = Sk.t.body.copy(color = c.t1), cursorBrush = SolidColor(c.accent), modifier = Modifier.fillMaxWidth())
            }
        }
        LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (results.first.isNotEmpty()) {
                item(key = "st") { SectionTitle("سور") }
                items(results.first, key = { "rs${it.number}" }) { su -> SurahRow(su) { onDismiss(); app.push(Route.Reader(su.startPage)) } }
            }
            if (results.second.isNotEmpty()) {
                item(key = "at") { SectionTitle("آيات") }
                items(results.second, key = { "ra${it.index}" }, contentType = { "ayah" }) { a ->
                    Column(
                        Modifier.fillMaxWidth().pressable(pressedScale = .99f) { onDismiss(); app.push(Route.Reader(a.page, focusSurah = a.surah, focusAyah = a.ayah)) }
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Txt("${d?.surah(a.surah)?.name ?: ""} · ${a.ayah}", Sk.t.caption, c.accentText)
                        androidx.compose.foundation.text.BasicText(
                            highlight(a.text, q, c.accentSoftB),
                            style = Sk.t.body.copy(fontFamily = Fonts.quran, fontSize = 19.sp, lineHeight = 38.sp, color = c.tBody),
                            maxLines = 3
                        )
                    }
                    Divider()
                }
            }
            if (q.length >= 2 && results.first.isEmpty() && results.second.isEmpty()) item(key = "none") {
                EmptyState("search", "مفيش نتايج", "جرّب كلمة تانية أو من غير تشكيل.")
            }
        }
    }
}

private fun highlight(text: String, q: String, bg: androidx.compose.ui.graphics.Color) = buildAnnotatedString {
    // مطابقة تقريبية بعد إزالة التشكيل: بنحدد مكان الكلمة على مستوى الحروف الأساسية
    val nq = QuranData.normalize(q).trim()
    if (nq.isEmpty()) { append(text); return@buildAnnotatedString }
    val map = ArrayList<Int>(); val sb = StringBuilder()
    text.forEachIndexed { i, ch -> val n = QuranData.normalize(ch.toString()); if (n.isNotEmpty()) { sb.append(n); repeat(n.length) { map.add(i) } } }
    val at = sb.indexOf(nq)
    if (at < 0) { append(text); return@buildAnnotatedString }
    val start = map[at]; val endBase = map[(at + nq.length - 1).coerceAtMost(map.lastIndex)]
    var end = endBase + 1
    while (end < text.length && QuranData.normalize(text[end].toString()).isEmpty()) end++
    append(text.substring(0, start))
    withStyle(SpanStyle(background = bg)) { append(text.substring(start, end)) }
    append(text.substring(end))
}

// ───────── ختمة جديدة (S05) ─────────
@Composable
fun NewKhatmaSheet(visible: Boolean, startHifz: Boolean, onDismiss: () -> Unit) {
    val c = Sk.c
    val ctx = LocalContext.current
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val d = rememberQuran()
    var hifz by remember(visible) { mutableStateOf(startHifz) }
    var days by remember(visible) { mutableStateOf(30) }
    var customDays by remember(visible) { mutableStateOf(false) }
    var startPage by remember(visible) { mutableStateOf(1) }
    var scope2 by remember(visible) { mutableStateOf(0) } // 0 المصحف كله، 1 سورة، 2 جزء
    var surahN by remember(visible) { mutableStateOf(67) }
    var juzN by remember(visible) { mutableStateOf(30) }
    var perDayAyahs by remember(visible) { mutableStateOf(5) }
    var reminder by remember(visible) { mutableStateOf(false) }
    var afterPrayer by remember(visible) { mutableStateOf(false) }
    var dirty by remember(visible) { mutableStateOf(false) }
    var confirmClose by remember { mutableStateOf(false) }
    val notif = rememberNotifPermission()

    val close: () -> Unit = { if (dirty) confirmClose = true else onDismiss() }
    Sheet(visible, { close() }, large = true, title = "ختمة جديدة") {
        if (d == null) { Skeleton(Modifier.padding(16.dp).fillMaxWidth().height(120.dp)); return@Sheet }
        LazyColumn(Modifier.fillMaxWidth(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "type") {
                Segmented(listOf(false to "ختمة قراءة", true to "ختمة حفظ"), hifz, Modifier.padding(horizontal = 16.dp)) { hifz = it; dirty = true }
            }
            if (!hifz) {
                item(key = "dur") {
                    SectionTitle("المدة")
                    Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(7 to "أسبوع", 30 to "شهر", 60 to "شهرين").forEach { (v, l) -> Chip(l, !customDays && days == v) { days = v; customDays = false; dirty = true } }
                        Chip("مخصّص", customDays) { customDays = true; dirty = true }
                    }
                    if (customDays) Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Txt("عدد الأيام", Sk.t.body, c.t1, Modifier.weight(1f))
                        Stepper(days, 3..365, "الأيام") { days = it; dirty = true }
                    }
                }
                item(key = "from") {
                    SectionTitle("تبدأ من")
                    Group {
                        Row56("صفحة", trailing = { Stepper(startPage, 1..604, "صفحة البداية") { startPage = it; dirty = true } })
                        Divider()
                        Row56("من المكان اللي وقفت عنده", value = iso(SettingsStore.get(ctx).value.lastPage.toString()), onClick = { startPage = SettingsStore.get(ctx).value.lastPage; dirty = true })
                    }
                }
            } else {
                item(key = "scope") {
                    SectionTitle("هتحفظ إيه؟")
                    Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Chip("سورة معينة", scope2 == 1) { scope2 = 1; dirty = true }
                        Chip("جزء معين", scope2 == 2) { scope2 = 2; dirty = true }
                        Chip("المصحف كله", scope2 == 0) { scope2 = 0; dirty = true }
                    }
                    Group {
                        if (scope2 == 1) Row56("السورة: ${d.surah(surahN).name}", trailing = { Stepper(surahN, 1..114, "رقم السورة") { surahN = it; dirty = true } })
                        if (scope2 == 2) Row56("الجزء", trailing = { Stepper(juzN, 1..30, "رقم الجزء") { juzN = it; dirty = true } })
                        if (scope2 != 0) Divider()
                        Row56("آيات يوميًا", trailing = { Stepper(perDayAyahs, 1..50, "آيات يوميًا") { perDayAyahs = it; dirty = true } })
                    }
                }
            }
            item(key = "rem") {
                SectionTitle("التذكير")
                Group {
                    Row56("تذكير الورد (الساعة 8 مساءً)", trailing = { Toggle(reminder, "تذكير الورد") { reminder = it; dirty = true; if (it) notif() } })
                    Divider()
                    Row56("ورد بعد كل صلاة", trailing = { Toggle(afterPrayer, "ورد بعد كل صلاة") { afterPrayer = it; dirty = true; if (it) notif() } })
                }
            }
            item(key = "calc") {
                val (from, to) = if (!hifz) startPage to 604 else when (scope2) {
                    1 -> d.indexOf(surahN, 1) to d.indexOf(surahN, d.surah(surahN).ayahCount)
                    2 -> d.indexOf(d.juzStart(juzN).surah, d.juzStart(juzN).ayah) to (if (juzN == 30) d.ayahCount - 1 else d.indexOf(d.juzStart(juzN + 1).surah, d.juzStart(juzN + 1).ayah) - 1)
                    else -> 0 to d.ayahCount - 1
                }
                val total = to - from + 1
                val effDays = if (hifz) max(1, ceil(total.toDouble() / perDayAyahs).toInt()) else days
                val per = if (hifz) perDayAyahs else max(1, ceil(total.toDouble() / days).toInt())
                val endMillis = Day.millisOf(Day.today() + effDays - 1)
                Spacer(Modifier.height(16.dp))
                Card(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Txt("وردك اليومي: ${iso(per.toString())} ${if (hifz) "آيات" else "صفحة"}", Sk.t.headline, c.t1)
                    Txt("… وتختم يوم ${Dates.gregorianShort(endMillis)} إن شاء الله", Sk.t.subhead, c.t2)
                }
                Spacer(Modifier.height(16.dp))
                PrimaryButton("ابدأ الختمة", Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    val title = if (!hifz) "ختمة قراءة" else when (scope2) { 1 -> "حفظ سورة ${d.surah(surahN).name}"; 2 -> "حفظ الجزء $juzN"; else -> "حفظ المصحف" }
                    KhatmaStore.get(ctx).add(
                        Khatma(
                            id = System.currentTimeMillis(), type = if (hifz) KhatmaType.Hifz else KhatmaType.Reading, title = title,
                            startDay = Day.today(), days = effDays, from = from, to = to, current = from - 1, doneTodayDay = 0, doneToday = 0,
                            perDayOverride = if (hifz) perDayAyahs else 0, reminderMinute = if (reminder) 20 * 60 else -1, afterPrayer = afterPrayer
                        )
                    )
                    Reminders.scheduleWird(ctx)
                    onDismiss()
                    app.toast.show(scope, "بدأت «$title» — ربنا يعينك")
                }
            }
        }
    }
    if (confirmClose) ConfirmDialog(
        "تقفل من غير حفظ؟", "التغييرات اللي عملتها هتضيع.", "قفل", destructive = true,
        onConfirm = { confirmClose = false; onDismiss() }, onDismiss = { confirmClose = false }
    )
}

@Composable
fun KhatmaDetailScreen(id: Long) {
    val c = Sk.c
    val ctx = LocalContext.current
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val ks = KhatmaStore.get(ctx)
    val list by ks.list.collectAsStateWithLifecycle()
    val k = list.firstOrNull { it.id == id }
    val d = rememberQuran()
    Column(Modifier.fillMaxSize()) {
        NavBar(k?.title ?: "الختمة", onBack = { app.pop() })
        if (k == null || d == null) return@Column
        LazyColumn(contentPadding = PaddingValues(bottom = LocalBottomPad.current)) {
            item { KhatmaCard(k, d) {} }
            item {
                Spacer(Modifier.height(8.dp))
                Group {
                    val next = if (k.type == KhatmaType.Reading) (k.current + 1).coerceIn(1, 604) else d.ayahAt((k.current + 1).coerceIn(0, d.ayahCount - 1)).page
                    Row56(if (k.type == KhatmaType.Reading) "كمّل القراءة" else "كمّل الحفظ", icon = "mushaf", chevron = true, onClick = {
                        app.push(Route.Reader(next, hifzId = if (k.type == KhatmaType.Hifz) k.id else null))
                    })
                    if (k.type == KhatmaType.Hifz && k.review.isNotEmpty()) {
                        Divider()
                        Row56("آيات للمراجعة", value = iso(k.review.size.toString()), icon = "repeat")
                    }
                    Divider()
                    Row56("تذكير الورد", trailing = { Toggle(k.reminderMinute >= 0, "تذكير الورد") { on -> ks.update(id) { it.copy(reminderMinute = if (on) 20 * 60 else -1) }; Reminders.scheduleWird(ctx) } })
                    Divider()
                    Row56("ورد بعد كل صلاة", trailing = { Toggle(k.afterPrayer, "ورد بعد كل صلاة") { on -> ks.update(id) { it.copy(afterPrayer = on) } } })
                }
            }
            item {
                Spacer(Modifier.height(16.dp))
                Group {
                    Row56("حذف الختمة", icon = "trash", iconTint = c.destructive, onClick = {
                        val copy = k
                        ks.remove(id); app.pop()
                        app.toast.show(scope, "اتحذفت «${copy.title}»", "تراجع") { ks.restore(copy) }
                    })
                }
            }
        }
    }
}
