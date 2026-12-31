package com.sakina.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakina.app.data.Net
import com.sakina.app.data.Quran
import com.sakina.app.data.Radio
import com.sakina.app.data.Reciters
import com.sakina.app.player.AppPlayer
import com.sakina.app.player.PlayKind
import com.sakina.app.ui.LocalApp
import com.sakina.app.ui.LocalBottomPad
import com.sakina.app.ui.Route
import com.sakina.app.ui.components.*
import com.sakina.app.ui.theme.Sk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ListenScreen() {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val c = Sk.c
    val scope = rememberCoroutineScope()
    val now by AppPlayer.state.collectAsStateWithLifecycle()
    val online by produceState(Net.online(ctx)) { while (true) { value = Net.online(ctx); delay(5000) } }
    LaunchedEffect(now.error) {
        if (now.error != null && now.kind == PlayKind.Radio) {
            app.toast.show(scope, "تعذّر الاتصال بالمحطة", "إعادة المحاولة") {
                Radio.stations.firstOrNull { it.id == now.id }?.let { st -> AppPlayer.playRadio(ctx, st.id, Radio.url(st), st.name) }
            }
            AppPlayer.clearError()
        }
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = LocalBottomPad.current)) {
        item(key = "h") { LargeHeader("الاستماع"); Spacer(Modifier.height(8.dp)) }
        if (!online) item(key = "off") { Banner("الراديو محتاج نت — التلاوات المحمّلة شغّالة عادي"); Spacer(Modifier.height(8.dp)) }
        item(key = "rt") { SectionTitle("الراديو · مباشر") }
        item(key = "radio") {
            Group {
                Radio.stations.forEachIndexed { i, st ->
                    val active = now.kind == PlayKind.Radio && now.id == st.id
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 68.dp).background(if (active) c.accentSoft else androidx.compose.ui.graphics.Color.Transparent)
                            .graphicsLayer { alpha = if (online) 1f else .45f }
                            .pressable(enabled = online, pressedScale = .98f, label = st.name) {
                                if (active) AppPlayer.toggle(ctx) else AppPlayer.playRadio(ctx, st.id, Radio.url(st), st.name)
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Badge("radio", c.accentText, size = 44.dp, iconSize = 22.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Txt(st.name, Sk.t.body, c.t1, maxLines = 2, weight = if (active) FontWeight.SemiBold else null)
                            Txt("بث مباشر", Sk.t.caption, c.t2)
                        }
                        if (active) WaveIndicator(now.playing, c.accentText)
                        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                            if (active && now.buffering) Spinner(20.dp, c.accentText)
                            else SkIcon(if (active && now.playing) "pause" else "play", c.t1, size = 22.dp)
                        }
                    }
                    if (i < Radio.stations.lastIndex) Divider(68.dp)
                }
            }
        }
        item(key = "tt") { SectionTitle("تلاوات") }
        item(key = "reciters") {
            Group {
                Reciters.surahReciters.forEachIndexed { i, r ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 64.dp).pressable(pressedScale = .99f, label = r.name) { app.push(Route.ReciterSurahs(r.id)) }.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Monogram(r.name)
                        Spacer(Modifier.width(12.dp))
                        Txt(r.name, Sk.t.body, c.t1, Modifier.weight(1f), maxLines = 1)
                        SkIcon("chl", c.t3, size = 16.dp)
                    }
                    if (i < Reciters.surahReciters.lastIndex) Divider(64.dp)
                }
            }
        }
    }
}

@Composable
fun ReciterScreen(id: String) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val c = Sk.c
    val scope = rememberCoroutineScope()
    val r = Reciters.surahReciters.firstOrNull { it.id == id } ?: return
    val d = rememberQuran()
    val now by AppPlayer.state.collectAsStateWithLifecycle()
    val progress = remember { mutableStateMapOf<Int, Float>() }
    var version by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        NavBar(r.name, onBack = { app.pop() })
        if (d == null) return@Column
        LazyColumn(contentPadding = PaddingValues(bottom = LocalBottomPad.current)) {
            items(d.surahs, key = { it.number }, contentType = { "s" }) { su ->
                val local = remember(version, su.number) { Reciters.localSurahFile(ctx, r, su.number).exists() }
                val pid = "${r.id}:${su.number}"
                val active = now.kind == PlayKind.Surah && now.id == pid
                val prog = progress[su.number]
                Row(
                    Modifier.fillMaxWidth().height(60.dp).background(if (active) c.accentSoft else androidx.compose.ui.graphics.Color.Transparent)
                        .pressable(pressedScale = .99f, label = "تشغيل ${su.name}") {
                            if (active) AppPlayer.toggle(ctx)
                            else {
                                val f = Reciters.localSurahFile(ctx, r, su.number)
                                if (!f.exists() && !Net.online(ctx)) { app.toast.show(scope, "السورة دي مش محمّلة ومفيش نت"); return@pressable }
                                AppPlayer.playSurah(ctx, pid, if (f.exists()) f.toURI().toString() else Reciters.surahUrl(r, su.number), "سورة ${su.name}", r.name)
                            }
                        }.padding(start = 16.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Txt(su.number.toString(), Sk.t.num(Sk.t.footnote), c.t3, Modifier.width(32.dp))
                    Column(Modifier.weight(1f)) {
                        Txt(su.name, Sk.t.body, c.t1, maxLines = 1, weight = if (active) FontWeight.SemiBold else null)
                        if (local) Txt("محمّلة", Sk.t.caption, c.success)
                    }
                    if (active) WaveIndicator(now.playing, c.accentText)
                    Box(
                        Modifier.size(48.dp).pressable(enabled = !local && prog == null, label = if (local) "محمّلة" else "تحميل ${su.name}") {
                            progress[su.number] = 0f
                            scope.launch {
                                val ok = withContext(Dispatchers.IO) {
                                    runCatching { Net.download(Reciters.surahUrl(r, su.number), Reciters.localSurahFile(ctx, r, su.number)) { p -> progress[su.number] = p } }.getOrDefault(false)
                                }
                                progress.remove(su.number); version++
                                app.toast.show(scope, if (ok) "اتحمّلت سورة ${su.name}" else "تعذّر التحميل")
                            }
                        },
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            prog != null -> ProgressRing(prog, 26.dp, 3.dp, c.accentText, c.track)
                            local -> SkIcon("check", c.success, size = 18.dp)
                            else -> SkIcon("download", c.t2, size = 20.dp)
                        }
                    }
                }
                Divider(48.dp)
            }
        }
    }
}

@Composable
fun FullPlayerSheet(visible: Boolean, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val c = Sk.c
    val now by AppPlayer.state.collectAsStateWithLifecycle()
    Sheet(visible, onDismiss, large = true, title = "") {
        val pos by produceState(0L to 0L, visible) { while (visible) { value = AppPlayer.position(ctx); delay(500) } }
        Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(200.dp).clip(RoundedCornerShape(28.dp)).glassZ2(28.dp), contentAlignment = Alignment.Center) {
                SkIcon(if (now.kind == PlayKind.Radio) "radio" else "mushaf", c.accentText, size = 72.dp, filled = true)
            }
            Spacer(Modifier.height(24.dp))
            Txt(now.title, Sk.t.title2, c.t1, align = TextAlign.Center)
            Txt(now.error ?: now.subtitle, Sk.t.subhead, if (now.error != null) c.destructive else c.t2, align = TextAlign.Center)
            now.currentAyah?.let { (s, a) -> Txt("${Quran.data?.surah(s)?.name ?: ""} · آية $a", Sk.t.caption, c.accentText) }
            Spacer(Modifier.height(24.dp))
            if (now.kind != PlayKind.Radio && pos.second > 0) {
                // محور الصوت ما بينعكسش (من الشمال لليمين)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    val frac = (pos.first.toFloat() / pos.second).coerceIn(0f, 1f)
                    Canvas(
                        Modifier.fillMaxWidth().height(28.dp).pointerInput(pos.second) {
                            detectTapGestures { o -> AppPlayer.seek(ctx, (o.x / size.width * pos.second).toLong()) }
                        }
                    ) {
                        val y = size.height / 2
                        drawRoundRect(c.track, Offset(0f, y - 3), Size(size.width, 6f), CornerRadius(3f))
                        drawRoundRect(c.accent, Offset(0f, y - 3), Size(size.width * frac, 6f), CornerRadius(3f))
                        drawCircle(c.accent, 8f, Offset(size.width * frac, y))
                    }
                    Row(Modifier.fillMaxWidth()) {
                        Txt(mmss(pos.first), Sk.t.num(Sk.t.caption), c.t2, Modifier.weight(1f))
                        Txt(mmss(pos.second), Sk.t.num(Sk.t.caption), c.t2)
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                IconBtn("close", "إيقاف", tint = c.t2) { AppPlayer.stop(ctx); onDismiss() }
                Box(Modifier.size(72.dp).clip(CircleShape).background(c.accent).pressable(label = if (now.playing) "إيقاف مؤقت" else "تشغيل") { AppPlayer.toggle(ctx) }, contentAlignment = Alignment.Center) {
                    if (now.buffering) Spinner(28.dp, c.onAccent) else SkIcon(if (now.playing) "pause" else "play", c.onAccent, size = 32.dp)
                }
                Box(Modifier.size(48.dp))
            }
        }
    }
}

private fun mmss(ms: Long): String { val t = (ms / 1000).coerceAtLeast(0); return "%d:%02d".format(java.util.Locale.US, t / 60, t % 60) }
