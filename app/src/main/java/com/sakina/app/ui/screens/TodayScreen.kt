package com.sakina.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakina.app.data.Day
import com.sakina.app.data.Khatma
import com.sakina.app.data.KhatmaStore
import com.sakina.app.data.KhatmaType
import com.sakina.app.data.PrayerCalc
import com.sakina.app.data.PrayerNames
import com.sakina.app.data.Quran
import com.sakina.app.data.SettingsStore
import com.sakina.app.ui.Dates
import com.sakina.app.ui.LocalApp
import com.sakina.app.ui.LocalBottomPad
import com.sakina.app.ui.Route
import com.sakina.app.ui.components.*
import com.sakina.app.ui.theme.Fonts
import com.sakina.app.ui.theme.Sk
import java.util.Calendar

@Composable
fun TodayScreen() {
    val app = LocalApp.current
    val ctx = LocalContext.current
    val c = Sk.c
    val s by SettingsStore.get(ctx).state.collectAsStateWithLifecycle()
    val khatmas by KhatmaStore.get(ctx).list.collectAsStateWithLifecycle()
    val bottom = LocalBottomPad.current

    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = bottom)) {
        item(key = "head", contentType = "head") {
            LargeHeader("اليوم", eyebrow = "${Dates.gregorian()} · ${Dates.hijri()}") {
                IconBtn("search", "بحث في القرآن", tint = c.t1) { app.searchOpen = true }
                IconBtn("gear", "الإعدادات", tint = c.t1) { app.push(Route.Settings) }
            }
        }
        item(key = "hero", contentType = "hero") {
            Spacer(Modifier.height(12.dp))
            PrayerHero(Modifier.padding(horizontal = 16.dp))
        }
        item(key = "wirdTitle", contentType = "title") {
            SectionTitle("وِردي اليوم") { GhostButton("الختمات") { app.mushafSeg = 2; app.selectTab(1) } }
        }
        item(key = "wird", contentType = "wird") {
            val reading = khatmas.firstOrNull { it.type == KhatmaType.Reading && !it.finished }
            val hifz = khatmas.firstOrNull { it.type == KhatmaType.Hifz && !it.finished }
            if (reading == null && hifz == null) {
                Card(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    EmptyState("mushaf", "ابدأ ختمتك الأولى", "حدّد المدة، وسكينة تقسم لك الورد اليومي وتفكّرك بيه.", action = "ختمة جديدة") {
                        app.newKhatmaHifz = false; app.newKhatmaOpen = true
                    }
                }
            } else Row(Modifier.padding(horizontal = 16.dp).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WirdCard(reading, KhatmaType.Reading, Modifier.weight(1f))
                WirdCard(hifz, KhatmaType.Hifz, Modifier.weight(1f))
            }
        }
        item(key = "late", contentType = "late") {
            val today = Day.today()
            val late = khatmas.firstOrNull { !it.finished && it.lateDays(today) > 0 }
            if (late != null) {
                val ks = KhatmaStore.get(ctx)
                Spacer(Modifier.height(12.dp))
                Card(Modifier.padding(horizontal = 16.dp).fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Badge("clock", c.warn)
                        Spacer(Modifier.width(10.dp))
                        Txt("«${late.title}» متأخر ${late.lateDays(today)} أيام", Sk.t.subhead, c.t1, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoftButton("وزّع الباقي على الأيام الجاية") { ks.redistribute(late.id) }
                        GhostButton("كمّل عادي") { ks.continueAsIs(late.id) }
                    }
                }
            }
        }
        item(key = "ayahTitle", contentType = "title") { SectionTitle("آية اليوم") }
        item(key = "ayah", contentType = "ayah") { AyahOfDay() }
    }
}

@Composable
fun PrayerHero(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val c = Sk.c
    val app = LocalApp.current
    val s by SettingsStore.get(ctx).state.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    val locate = rememberLocate { ok -> if (!ok) app.toast.show(scope, "تعذّر تحديد الموقع — اختار مدينتك") }
    Hero(modifier.fillMaxWidth()) {
        if (!s.hasLocation) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Badge("pin", c.accentText)
                Spacer(Modifier.width(10.dp))
                Txt("حدّد مدينتك عشان نحسب المواعيد", Sk.t.headline, c.t1, Modifier.weight(1f))
            }
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                PrimaryButton("تحديد الموقع", icon = "pin") { locate() }
                Spacer(Modifier.width(8.dp))
                GhostButton("اختار مدينة") { app.push(Route.CityPicker) }
            }
            return@Hero
        }
        val now = rememberNow()
        val day = remember(s, now / 60_000) { PrayerCalc.today(s, now) }
        val next = remember(s, now / 1000) { PrayerCalc.next(s, now) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Txt("الصلاة القادمة", Sk.t.footnote, c.t2, Modifier.weight(1f))
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).background(c.z1).pressable(label = "تغيير المدينة") { app.push(Route.CityPicker) }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkIcon("pin", c.t2, size = 14.dp)
                Spacer(Modifier.width(4.dp))
                Txt(s.cityName.ifBlank { "موقعي" }, Sk.t.caption, c.t2, maxLines = 1)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Txt(PrayerNames.all[next.index] + if (next.tomorrow) " · بكرة" else "", Sk.t.title2, c.accentText)
            Spacer(Modifier.width(10.dp))
            Txt(iso(Dates.hm(next.at)), Sk.t.num(Sk.t.title3), c.t1)
        }
        val left = next.at - now
        val minuteKey = left / 60_000
        Txt(
            iso(Dates.countdown(left)), Sk.t.displayHero, c.t1,
            Modifier.semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = "باقي ${minuteKey / 60} ساعة و${minuteKey % 60} دقيقة على ${PrayerNames.all[next.index]}"
            }
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            PrayerNames.five.forEach { i ->
                val on = (!next.tomorrow && next.index == i) || (next.tomorrow && i == 0)
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (on) c.accentSoft else androidx.compose.ui.graphics.Color.Transparent)
                        .padding(vertical = 8.dp).semantics(mergeDescendants = true) { contentDescription = Dates.spoken(PrayerNames.all[i], day[i]) },
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Txt(PrayerNames.all[i], Sk.t.caption, if (on) c.accentText else c.t2, maxLines = 1, weight = if (on) FontWeight.SemiBold else null)
                    Txt(iso(Dates.hm(day[i])), Sk.t.num(Sk.t.subhead, FontWeight.SemiBold), if (on) c.accentText else c.t1, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun WirdCard(k: Khatma?, type: KhatmaType, modifier: Modifier) {
    val c = Sk.c
    val app = LocalApp.current
    val color = if (type == KhatmaType.Reading) c.accent else c.teal
    val title = if (type == KhatmaType.Reading) "ورد القراءة" else "ورد الحفظ"
    Card(modifier.heightIn(min = 176.dp)) {
        Txt(title, Sk.t.subhead, c.t2, weight = FontWeight.Medium)
        Spacer(Modifier.height(10.dp))
        if (k == null) {
            Txt("مفيش ختمة ${if (type == KhatmaType.Reading) "قراءة" else "حفظ"} شغّالة", Sk.t.footnote, c.t3)
            Spacer(Modifier.height(8.dp))
            SoftButton("ابدأ") { app.newKhatmaHifz = type == KhatmaType.Hifz; app.newKhatmaOpen = true }
            return@Card
        }
        val today = Day.today()
        val done = k.todayDone(today)
        ProgressRing(done.toFloat() / k.perDay, 64.dp, 7.dp, color, c.track) {
            Txt(iso("$done/${k.perDay}"), Sk.t.num(Sk.t.footnote, FontWeight.SemiBold), c.t1)
        }
        Spacer(Modifier.height(8.dp))
        Txt(if (done >= k.perDay) "خلّصت ورد النهارده" else "${k.perDay - done} ${if (type == KhatmaType.Reading) "صفحة" else "آية"} فاضلة", Sk.t.caption, c.t2, maxLines = 1)
        SoftButton("أكمل") {
            if (type == KhatmaType.Reading) app.push(Route.Reader((k.current + 1).coerceIn(1, 604)))
            else {
                val d = Quran.data
                val a = d?.ayahAt((k.current + 1).coerceIn(0, d.ayahCount - 1))
                app.push(Route.Reader(a?.page ?: 1, hifzId = k.id))
            }
        }
    }
}

@Composable
private fun AyahOfDay() {
    val ctx = LocalContext.current
    val c = Sk.c
    val app = LocalApp.current
    val data by produceState(Quran.data) { value = Quran.load(ctx) }
    val d = data
    Card(Modifier.padding(horizontal = 16.dp).fillMaxWidth().pressable(pressedScale = .99f) {
        if (d != null) {
            val ref = Quran.sakinaRefs[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % Quran.sakinaRefs.size]
            app.push(Route.Reader(d.pageOf(ref.first, ref.second), focusSurah = ref.first, focusAyah = ref.second))
        }
    }) {
        if (d == null) {
            Skeleton(Modifier.fillMaxWidth().height(24.dp)); Spacer(Modifier.height(8.dp)); Skeleton(Modifier.fillMaxWidth(0.6f).height(24.dp))
        } else {
            val ref = Quran.sakinaRefs[Calendar.getInstance().get(Calendar.DAY_OF_YEAR) % Quran.sakinaRefs.size]
            val a = d.ayah(ref.first, ref.second)
            Txt(
                a.text + "\u00A0" + com.sakina.app.data.ayahMark(a.ayah),
                Sk.t.body.copy(fontFamily = Fonts.quran, fontSize = androidx.compose.ui.unit.TextUnit(22f, androidx.compose.ui.unit.TextUnitType.Sp), lineHeight = androidx.compose.ui.unit.TextUnit(22f * 2.0f, androidx.compose.ui.unit.TextUnitType.Sp), fontWeight = FontWeight.Normal),
                c.tBody, align = TextAlign.Center, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Txt("${d.surah(a.surah).name} · ${a.ayah}", Sk.t.caption, c.accentText, align = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}
