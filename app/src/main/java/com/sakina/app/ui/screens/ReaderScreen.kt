package com.sakina.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakina.app.data.Ayah
import com.sakina.app.data.KhatmaStore
import com.sakina.app.data.KhatmaType
import com.sakina.app.data.PageTheme
import com.sakina.app.data.Quran
import com.sakina.app.data.QuranData
import com.sakina.app.data.Reciters
import com.sakina.app.data.SettingsStore
import com.sakina.app.data.ayahMark
import com.sakina.app.player.AppPlayer
import com.sakina.app.player.PlayKind
import com.sakina.app.ui.LocalApp
import com.sakina.app.ui.Route
import com.sakina.app.ui.components.*
import com.sakina.app.ui.theme.Fonts
import com.sakina.app.ui.theme.PageColors
import com.sakina.app.ui.theme.Perf
import com.sakina.app.ui.theme.Sk
import com.sakina.app.ui.theme.pageColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

enum class HideMode { Hide, FirstWord, Full }

@Composable
fun ReaderScreen(route: Route.Reader) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val c = Sk.c
    val store = SettingsStore.get(ctx)
    val s by store.state.collectAsStateWithLifecycle()
    val d = rememberQuran()
    val scope = rememberCoroutineScope()
    val pc = pageColors(s.pageTheme)
    val now by AppPlayer.state.collectAsStateWithLifecycle()
    val khatmas by KhatmaStore.get(ctx).list.collectAsStateWithLifecycle()

    var chrome by remember { mutableStateOf(true) }
    var settingsOpen by remember { mutableStateOf(false) }
    var menuAyah by remember { mutableStateOf<Ayah?>(null) }
    var repeatN by remember { mutableIntStateOf(1) }
    var hifzId by remember { mutableStateOf(route.hifzId) }
    var practiceFrom by remember { mutableStateOf<Int?>(null) } // حفظ حر من آية بدون ختمة
    var hideMode by remember { mutableStateOf(HideMode.Hide) }
    var focus by remember { mutableStateOf(if (route.focusSurah > 0) route.focusSurah to route.focusAyah else null) }
    LaunchedEffect(focus) { if (focus != null) { delay(4000); focus = null } }

    val backdrop = rememberBackdrop()
    val blur = Perf.blurAllowed(Sk.tier)

    Box(Modifier.fillMaxSize().background(pc.page)) {
        if (d == null) {
            Column(Modifier.fillMaxSize().padding(24.dp).windowInsetsPadding(WindowInsets.statusBars), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                repeat(10) { Skeleton(Modifier.fillMaxWidth().height(20.dp), 6.dp) }
            }
            return@Box
        }
        val hifzK = khatmas.firstOrNull { it.id == hifzId && it.type == KhatmaType.Hifz }
        // أول آية مخفية (الآية اللي عليها الدور في الحفظ)
        val hifzTarget: Int? = hifzK?.let { (it.current + 1).coerceAtMost(it.to) } ?: practiceFrom
        val todayDoneHifz = hifzK?.todayDone(com.sakina.app.data.Day.today()) ?: 0
        val hifzDoneToday = hifzK != null && todayDoneHifz >= hifzK.perDay

        BoxWithConstraints(Modifier.fillMaxSize()) {
            val spread = maxWidth > maxHeight && maxWidth >= 840.dp
            val count = if (spread) 302 else 604
            val initial = if (spread) (route.page - 1) / 2 else route.page - 1
            val pager = rememberPagerState(initialPage = initial) { count }

            LaunchedEffect(pager, spread) {
                snapshotFlow { pager.settledPage }.distinctUntilChanged().collect { p ->
                    val page = if (spread) p * 2 + 1 else p + 1
                    store.update { it.copy(lastPage = page) }
                    KhatmaStore.get(ctx).onPageRead(page)
                    if (spread) KhatmaStore.get(ctx).onPageRead(page + 1)
                }
            }
            // تقليب الصفحة تلقائيًا مع التلاوة
            LaunchedEffect(now.currentAyah, now.kind) {
                val ca = now.currentAyah ?: return@LaunchedEffect
                if (now.kind != PlayKind.Ayahs) return@LaunchedEffect
                val page = d.pageOf(ca.first, ca.second)
                val target = if (spread) (page - 1) / 2 else page - 1
                if (target != pager.currentPage) { if (Sk_reducedSafe) pager.scrollToPage(target) else pager.animateScrollToPage(target) }
            }

            HorizontalPager(
                state = pager, beyondViewportPageCount = 1,
                modifier = Modifier.fillMaxSize().backdropSource(backdrop, blur),
                key = { it }
            ) { p ->
                val highlight = when {
                    now.kind == PlayKind.Ayahs && now.currentAyah != null -> now.currentAyah
                    else -> focus
                }
                val pageArgs = PageArgs(d, pc, s.quranSize, highlight?.let { d.indexOf(it.first, it.second) }, hifzTarget, hideMode, hifzDoneToday)
                if (spread) Row(Modifier.fillMaxSize()) {
                    QuranPage(p * 2 + 1, pageArgs, Modifier.weight(1f), onTap = { chrome = !chrome }, onLong = { menuAyah = it })
                    Box(Modifier.width(1.dp).fillMaxHeight().background(pc.frame))
                    QuranPage(p * 2 + 2, pageArgs, Modifier.weight(1f), onTap = { chrome = !chrome }, onLong = { menuAyah = it })
                } else QuranPage(p + 1, pageArgs, Modifier.fillMaxSize(), onTap = { chrome = !chrome }, onLong = { menuAyah = it })
            }

            val curPage = if (spread) pager.currentPage * 2 + 1 else pager.currentPage + 1
            val (juz, hizb, surah) = d.pageInfo(curPage)

            // الهيدر (بيختفي بالدوسة — opacity 200ms)
            AnimatedVisibility(chrome, enter = fadeIn(tween(200)), exit = fadeOut(tween(160)), modifier = Modifier.align(Alignment.TopCenter)) {
                val shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp)
                Row(
                    Modifier.fillMaxWidth().backdropBlur(backdrop, blur, 20.dp, shape).glassZ3(shape)
                        .windowInsetsPadding(WindowInsets.statusBars).height(52.dp).padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconBtn("chr", "رجوع", tint = c.accentText) { app.pop() }
                    Txt(d.surah(surah).name, Sk.t.headline, c.t1, Modifier.weight(1f), align = TextAlign.Center, maxLines = 1)
                    val bm = "p:$curPage" in s.bookmarks
                    IconBtn("bookmark", if (bm) "شيل العلامة" else "علامة على الصفحة", tint = if (bm) c.accentText else c.t1, filled = bm) {
                        store.update { st -> st.copy(bookmarks = if (bm) st.bookmarks - "p:$curPage" else st.bookmarks + "p:$curPage") }
                        app.toast.show(scope, if (bm) "اتشالت العلامة" else "اتحطّت علامة على صفحة $curPage")
                    }
                }
            }

            // الفوتر + Dock
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars), horizontalAlignment = Alignment.CenterHorizontally) {
                if (hifzTarget != null) {
                    HifzSheet(
                        d, hifzTarget, hifzK?.perDay ?: 0, todayDoneHifz, hifzDoneToday, repeatN, hideMode,
                        onMode = { hideMode = it },
                        onMemorized = {
                            performHapticSafe(ctx)
                            if (hifzK != null) KhatmaStore.get(ctx).onAyahMemorized(hifzK.id) else practiceFrom = (practiceFrom ?: 0) + 1
                            hideMode = HideMode.Hide
                        },
                        onReview = {
                            if (hifzK != null) KhatmaStore.get(ctx).onNeedsReview(hifzK.id, hifzTarget) else practiceFrom = (practiceFrom ?: 0) + 1
                            hideMode = HideMode.Hide
                            app.toast.show(scope, "اتضافت لمراجعة بكرة")
                        },
                        onReciteOld = { hifzId = null; practiceFrom = null },
                        onClose = { hifzId = null; practiceFrom = null }
                    )
                    Spacer(Modifier.height(8.dp))
                }
                AnimatedVisibility(chrome, enter = fadeIn(tween(200)), exit = fadeOut(tween(160))) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(Modifier.padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Txt("الجزء ${iso(juz.toString())}", Sk.t.caption, pc.ink2)
                            Txt("صفحة ${iso(curPage.toString())}", Sk.t.caption, pc.ink2)
                            Txt("الحزب ${iso(hizb.toString())}", Sk.t.caption, pc.ink2)
                        }
                        val shape = RoundedCornerShape(30.dp)
                        Row(
                            Modifier.padding(horizontal = 16.dp, vertical = 8.dp).widthIn(max = 460.dp).height(60.dp)
                                .backdropBlur(backdrop, blur, 20.dp, shape).glassZ3(shape).padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            if (spread) IconBtn("chr", "الصفحة اللي قبلها") { scope.launch { pager.animateScrollToPage((pager.currentPage - 1).coerceAtLeast(0)) } }
                            IconBtn("moon", "شكل الصفحة", tint = c.t1) { settingsOpen = true }
                            IconBtn("aa", "حجم الخط", tint = c.t1) { settingsOpen = true }
                            val playingAyahs = now.kind == PlayKind.Ayahs && now.playing
                            Box(
                                Modifier.size(48.dp).pressable(label = if (playingAyahs) "إيقاف التلاوة" else "تشغيل التلاوة") {
                                    if (now.kind == PlayKind.Ayahs && now.currentAyah != null) AppPlayer.toggle(ctx)
                                    else {
                                        val first = d.pageAyahs(curPage).first()
                                        playFrom(ctx, d, first, repeatN)
                                    }
                                },
                                contentAlignment = Alignment.Center
                            ) {
                                Box(Modifier.size(40.dp).clip(CircleShape).background(c.accent), contentAlignment = Alignment.Center) {
                                    if (now.kind == PlayKind.Ayahs && now.buffering) Spinner(18.dp, c.onAccent)
                                    else SkIcon(if (playingAyahs) "pause" else "play", c.onAccent, size = 20.dp)
                                }
                            }
                            Box(Modifier.size(48.dp).pressable(label = "التكرار ${repeatN} مرة") { repeatN = if (repeatN >= 10) 1 else if (repeatN == 1) 3 else if (repeatN == 3) 5 else 10 }, contentAlignment = Alignment.Center) {
                                SkIcon("repeat", if (repeatN > 1) c.accentText else c.t1)
                                if (repeatN > 1) Txt(repeatN.toString(), Sk.t.num(Sk.t.caption2, FontWeight.Bold), c.accentText, Modifier.align(Alignment.BottomEnd).padding(4.dp))
                            }
                            val hifzOn = hifzTarget != null
                            IconBtn("eyeoff", if (hifzOn) "قفل وضع الحفظ" else "وضع الحفظ", tint = if (hifzOn) c.accentText else c.t1) {
                                if (hifzOn) { hifzId = null; practiceFrom = null }
                                else {
                                    val active = khatmas.firstOrNull { it.type == KhatmaType.Hifz && !it.finished }
                                    if (active != null) hifzId = active.id else practiceFrom = d.pageRange(curPage).first
                                }
                            }
                            if (spread) IconBtn("chl", "الصفحة اللي بعدها") { scope.launch { pager.animateScrollToPage((pager.currentPage + 1).coerceAtMost(count - 1)) } }
                        }
                    }
                }
            }
        }

        ReaderSettingsSheet(settingsOpen, repeatN, { repeatN = it }) { settingsOpen = false }
        AyahMenuSheet(menuAyah, d, onDismiss = { menuAyah = null }, onPlay = { a -> menuAyah = null; playFrom(ctx, d, a, repeatN) }, onHifz = { a ->
            menuAyah = null; hifzId = null; practiceFrom = a.index; hideMode = HideMode.Hide
        }, onBookmark = { a ->
            val key = "${a.surah}:${a.ayah}"
            store.update { st -> st.copy(bookmarks = if (key in st.bookmarks) st.bookmarks - key else st.bookmarks + key) }
            menuAyah = null; app.toast.show(scope, "اتحفظت العلامة")
        }, onCopy = { a ->
            val cm = ctx.getSystemService(ClipboardManager::class.java)
            cm?.setPrimaryClip(ClipData.newPlainText("آية", "${a.text} ${ayahMark(a.ayah)} [${d.surah(a.surah).name}: ${a.ayah}]"))
            menuAyah = null; app.toast.show(scope, "اتنسخت الآية")
        })
    }
}

private const val Sk_reducedSafe = false

private fun performHapticSafe(ctx: android.content.Context) {
    (ctx as? android.app.Activity)?.window?.decorView?.let { performHaptic(it, Haptic.Success) }
}

fun playFrom(ctx: android.content.Context, d: QuranData, from: Ayah, repeat: Int) {
    val s = SettingsStore.get(ctx).value
    val r = Reciters.ayahReciters.firstOrNull { it.id == s.reciterAyah } ?: Reciters.ayahReciters.first()
    val su = d.surah(from.surah)
    val list = (from.ayah..su.ayahCount).map { from.surah to it }
    AppPlayer.playAyahs(ctx, list, { a, b -> Reciters.ayahUrl(r, a, b) }, "سورة ${su.name}", r.name, repeat)
}

data class PageArgs(
    val d: QuranData, val pc: PageColors, val size: Int, val highlightIdx: Int?,
    val hifzTarget: Int?, val hideMode: HideMode, val hifzDoneToday: Boolean,
)

private data class Block(val surahStart: Int?, val ayahs: List<Ayah>)

@Composable
private fun QuranPage(page: Int, a: PageArgs, modifier: Modifier, onTap: () -> Unit, onLong: (Ayah) -> Unit) {
    val d = a.d; val pc = a.pc
    val blocks = remember(page, d) {
        val list = d.pageAyahs(page)
        val out = ArrayList<Block>(); var cur = ArrayList<Ayah>(); var curStart: Int? = null
        list.forEach { ay ->
            if (ay.ayah == 1) { if (cur.isNotEmpty() || curStart != null) out.add(Block(curStart, cur)); cur = ArrayList(); curStart = ay.surah }
            cur.add(ay)
        }
        if (cur.isNotEmpty()) out.add(Block(curStart, cur))
        out
    }
    val style = remember(a.size, pc) {
        TextStyle(
            fontFamily = Fonts.quran, fontSize = a.size.sp, lineHeight = (a.size * 2.15f).sp, color = pc.ink,
            textAlign = TextAlign.Justify, letterSpacing = 0.sp, fontWeight = FontWeight.Normal,
            lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
        )
    }
    Column(
        modifier.fillMaxHeight().verticalScroll(rememberScrollState())
            .pointerInput(Unit) { detectTapGestures(onTap = { onTap() }) }
            .windowInsetsPadding(WindowInsets.statusBars).padding(top = 56.dp, bottom = 150.dp, start = 18.dp, end = 18.dp),
    ) {
        blocks.forEach { b ->
            if (b.surahStart != null) {
                SurahBand(d.surah(b.surahStart).fullName, pc)
                if (b.surahStart != 1 && b.surahStart != 9) {
                    BasicText(Quran.bismillah(d), Modifier.fillMaxWidth().padding(vertical = 4.dp), style = style.copy(textAlign = TextAlign.Center))
                }
            }
            if (b.ayahs.isNotEmpty()) AyahParagraph(b.ayahs, a, style, onTap, onLong)
        }
    }
}

@Composable
private fun SurahBand(name: String, pc: PageColors) {
    Box(
        Modifier.padding(vertical = 10.dp).fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp))
            .background(pc.frame.copy(alpha = pc.frame.alpha * 0.35f)).border(1.dp, pc.frame, RoundedCornerShape(12.dp)),
        contentAlignment = Alignment.Center
    ) {
        BasicText(name, style = TextStyle(fontFamily = Fonts.quran, fontSize = 20.sp, color = pc.mark, textAlign = TextAlign.Center))
    }
}

@Composable
private fun AyahParagraph(ayahs: List<Ayah>, a: PageArgs, style: TextStyle, onTap: () -> Unit, onLong: (Ayah) -> Unit) {
    val pc = a.pc
    val built = remember(ayahs, a.highlightIdx, a.hifzTarget, a.hideMode, pc, a.hifzDoneToday) {
        val ranges = ArrayList<Triple<Int, Int, Ayah>>()
        val hiddenStyle = SpanStyle(color = Color.Transparent, background = pc.frame.copy(alpha = pc.frame.alpha * 0.55f))
        val str: AnnotatedString = buildAnnotatedString {
            ayahs.forEach { ay ->
                val start = length
                val hidden = a.hifzTarget != null && !a.hifzDoneToday && ay.index >= a.hifzTarget
                val isTarget = a.hifzTarget != null && ay.index == a.hifzTarget
                val hl = a.highlightIdx == ay.index
                when {
                    hidden && isTarget && a.hideMode == HideMode.Full -> append(ay.text)
                    hidden && isTarget && a.hideMode == HideMode.FirstWord -> {
                        val sp = ay.text.indexOf(' ')
                        if (sp > 0) { append(ay.text.substring(0, sp)); withStyle(hiddenStyle) { append(ay.text.substring(sp)) } } else append(ay.text)
                    }
                    hidden -> withStyle(hiddenStyle) { append(ay.text) }
                    else -> append(ay.text)
                }
                append('\u00A0')
                withStyle(SpanStyle(color = pc.mark)) { append(ayahMark(ay.ayah)) }
                if (hl) addStyle(SpanStyle(background = pc.highlight), start, length)
                ranges.add(Triple(start, length, ay))
                append(' ')
            }
        }
        str to ranges
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val desc = remember(ayahs) { ayahs.joinToString(" ") { "${it.text} — آية ${it.ayah}" } }
    BasicText(
        built.first,
        Modifier.fillMaxWidth()
            .semantics { contentDescription = desc }
            .pointerInput(built) {
                detectTapGestures(
                    onTap = { onTap() },
                    onLongPress = { pos ->
                        val l = layout ?: return@detectTapGestures
                        val off = l.getOffsetForPosition(pos)
                        built.second.firstOrNull { off in it.first until it.second }?.let { onLong(it.third) }
                    }
                )
            },
        style = style,
        onTextLayout = { layout = it }
    )
}

@Composable
private fun HifzSheet(
    d: QuranData, target: Int, perDay: Int, doneToday: Int, finishedToday: Boolean, repeat: Int, mode: HideMode,
    onMode: (HideMode) -> Unit, onMemorized: () -> Unit, onReview: () -> Unit, onReciteOld: () -> Unit, onClose: () -> Unit,
) {
    val c = Sk.c
    val shape = RoundedCornerShape(24.dp)
    Column(Modifier.padding(horizontal = 12.dp).widthIn(max = 560.dp).fillMaxWidth().clip(shape).background(c.z4).border(1.dp, c.rimBrush, shape).padding(14.dp)) {
        if (finishedToday) {
            EmptyState("check", "خلّصت ورد الحفظ النهارده", "ما شاء الله — كمّل بكرة إن شاء الله.", ghost = "سمّع اللي حفظته قبل كده", onGhost = onReciteOld)
            return@Column
        }
        val a = d.ayahAt(target)
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(if (perDay > 0) doneToday.toFloat() / perDay else 0f, 48.dp, 5.dp, c.teal, c.track) {
                Txt(if (perDay > 0) iso("$doneToday/$perDay") else "—", Sk.t.num(Sk.t.caption2, FontWeight.SemiBold), c.t1)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Txt("ورد الحفظ", Sk.t.caption, c.t2)
                Txt("${d.surah(a.surah).name} · آية ${iso(a.ayah.toString())}" + if (repeat > 1) " · كرّر ${iso(repeat.toString())} مرات" else "", Sk.t.subhead, c.t1, maxLines = 1, weight = FontWeight.SemiBold)
            }
            IconBtn("close", "قفل وضع الحفظ", tint = c.t2, size = 18.dp, onClick = onClose)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Chip("إخفاء الآية", mode == HideMode.Hide) { onMode(HideMode.Hide) }
            Chip("أول كلمة بس", mode == HideMode.FirstWord) { onMode(HideMode.FirstWord) }
            Chip("الآية كاملة", mode == HideMode.Full) { onMode(HideMode.Full) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f).height(44.dp).clip(RoundedCornerShape(14.dp)).background(c.z1).pressable(onClick = onReview), contentAlignment = Alignment.Center) {
                Txt("محتاج مراجعة", Sk.t.headline, c.t1)
            }
            PrimaryButton("حفظتها", Modifier.weight(1f), icon = "check", onClick = onMemorized)
        }
    }
}

@Composable
private fun ReaderSettingsSheet(visible: Boolean, repeat: Int, onRepeat: (Int) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val c = Sk.c
    val store = SettingsStore.get(ctx)
    val s by store.state.collectAsStateWithLifecycle()
    Sheet(visible, onDismiss, large = false, title = "شكل الصفحة") {
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Segmented(listOf(PageTheme.Night to "ليلي", PageTheme.Paper to "ورقي", PageTheme.White to "أبيض"), s.pageTheme, Modifier.padding(horizontal = 16.dp)) { v -> store.update { it.copy(pageTheme = v) } }
                SectionTitle("حجم الخط")
                Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(20 to "صغير", 24 to "متوسط", 28 to "كبير", 34 to "كبير جدًا").forEach { (v, l) -> Chip(l, s.quranSize == v) { store.update { it.copy(quranSize = v) } } }
                }
                SectionTitle("القارئ")
            }
            items(Reciters.ayahReciters, key = { it.id }) { r ->
                Row56(r.name, selected = s.reciterAyah == r.id, onClick = { store.update { it.copy(reciterAyah = r.id) } }, trailing = { if (s.reciterAyah == r.id) SkIcon("check", c.accentText, size = 18.dp) })
            }
            item {
                SectionTitle("تكرار كل آية")
                Row(Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(1, 3, 5, 10).forEach { v -> Chip(if (v == 1) "من غير تكرار" else "$v مرات", repeat == v) { onRepeat(v) } }
                }
            }
        }
    }
}

@Composable
private fun AyahMenuSheet(a: Ayah?, d: QuranData, onDismiss: () -> Unit, onBookmark: (Ayah) -> Unit, onCopy: (Ayah) -> Unit, onPlay: (Ayah) -> Unit, onHifz: (Ayah) -> Unit) {
    val holder = remember { arrayOfNulls<Ayah>(1) }
    if (a != null) holder[0] = a
    val x = holder[0]
    Sheet(a != null, onDismiss, large = false, title = x?.let { "${d.surah(it.surah).name} · آية ${it.ayah}" }) {
        if (x == null) return@Sheet
        Column(Modifier.padding(bottom = 16.dp)) {
            Row56("علامة", icon = "bookmark", onClick = { onBookmark(x) })
            Divider()
            Row56("نسخ", icon = "copy", onClick = { onCopy(x) })
            Divider()
            Row56("تشغيل من هنا", icon = "play", onClick = { onPlay(x) })
            Divider()
            Row56("ابدأ الحفظ من هنا", icon = "eyeoff", onClick = { onHifz(x) })
        }
    }
}
