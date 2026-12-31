package com.sakina.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sakina.app.player.AppPlayer
import com.sakina.app.player.PlayKind
import com.sakina.app.ui.components.Haptic
import com.sakina.app.ui.components.SkIcon
import com.sakina.app.ui.components.ToastHost
import com.sakina.app.ui.components.Txt
import com.sakina.app.ui.components.WaveIndicator
import com.sakina.app.ui.components.backdropBlur
import com.sakina.app.ui.components.backdropSource
import com.sakina.app.ui.components.glassZ3
import com.sakina.app.ui.components.pressable
import com.sakina.app.ui.components.rememberBackdrop
import com.sakina.app.ui.components.Spinner
import com.sakina.app.ui.screens.*
import com.sakina.app.ui.theme.Motion
import com.sakina.app.ui.theme.Perf
import com.sakina.app.ui.theme.Sk
import com.sakina.app.ui.theme.Tier

private data class TabDef(val label: String, val icon: String)
private val TABS = listOf(TabDef("اليوم", "today"), TabDef("المصحف", "mushaf"), TabDef("الصلاة", "mosque"), TabDef("الأذكار", "beads"), TabDef("الاستماع", "radio"))

@Composable
fun AppShell(app: AppState) {
    val c = Sk.c
    val ctx = LocalContext.current
    val now by AppPlayer.state.collectAsStateWithLifecycle()
    val miniVisible = now.kind != PlayKind.None
    val tier = Sk.tier
    val blur = Perf.blurAllowed(tier)
    val backdrop = rememberBackdrop()
    val imeVisible = WindowInsets.ime.getBottom(LocalDensity.current) > 0

    BackHandler(enabled = app.stack.isNotEmpty() || app.searchOpen || app.newKhatmaOpen || app.playerOpen) {
        when {
            app.playerOpen -> app.playerOpen = false
            app.newKhatmaOpen -> app.newKhatmaOpen = false
            app.searchOpen -> app.searchOpen = false
            else -> app.pop()
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(if (c.dark) Color(0xFF070709) else c.canvas)) {
        val tablet = maxWidth >= 600.dp
        val inRoot = app.stack.isEmpty()
        val fullScreen = app.top is Route.Reader || app.top is Route.Tasbeeh
        val bottomPad = if (miniVisible) 176.dp else 112.dp

        CompositionLocalProvider(LocalApp provides app, LocalBottomPad provides if (tablet) (if (miniVisible) 88.dp else 24.dp) else bottomPad) {
            Row(Modifier.fillMaxSize()) {
                if (tablet && !fullScreen) Rail(app)
                Box(Modifier.weight(1f).fillMaxHeight()) {
                    // المحتوى (مصدر التمويه)
                    Box(Modifier.fillMaxSize().backdropSource(backdrop, blur)) {
                        Orbs()
                        AnimatedContent(
                            targetState = app.tab,
                            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                            label = "tabs"
                        ) { t ->
                            Box(Modifier.fillMaxSize().statusBarsPadding()) {
                                when (t) {
                                    0 -> TodayScreen()
                                    1 -> MushafScreen()
                                    2 -> PrayerScreen()
                                    3 -> AdhkarScreen()
                                    else -> ListenScreen()
                                }
                            }
                        }
                        // شاشات Push
                        val reduced = Sk.reduced
                        AnimatedContent(
                            targetState = app.top,
                            transitionSpec = {
                                if (reduced) fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                                else if (targetState != null) (slideInHorizontally(Motion.pushPop()) { -it } + fadeIn(tween(120))) togetherWith fadeOut(tween(160))
                                else fadeIn(tween(1)) togetherWith (slideOutHorizontally(tween(220)) { -it } + fadeOut(tween(200)))
                            },
                            label = "push"
                        ) { r ->
                            if (r != null) {
                                Box(Modifier.fillMaxSize().background(if (c.dark) Color(0xFF070709) else c.canvas)) {
                                    when (r) {
                                        is Route.Reader -> ReaderScreen(r)
                                        is Route.Tasbeeh -> Box(Modifier.statusBarsPadding()) { TasbeehScreen() }
                                        else -> Box(Modifier.fillMaxSize().statusBarsPadding()) { PushContent(r) }
                                    }
                                }
                            }
                        }
                    }

                    // المشغّل الصغير + Tab Bar (طبقات عائمة)
                    val showTab = inRoot && !tablet && !imeVisible
                    Column(
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsPadding(WindowInsets.navigationBars),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        AnimatedVisibility(miniVisible && !fullScreen, enter = fadeIn() + slideInVertically { it / 2 }, exit = fadeOut() + slideOutVertically { it / 2 }) {
                            MiniPlayer(onOpen = { app.playerOpen = true }, backdrop = backdrop, blur = blur)
                        }
                        if (miniVisible && !fullScreen) Spacer(Modifier.height(8.dp))
                        AnimatedVisibility(showTab, enter = fadeIn(tween(160)), exit = fadeOut(tween(120))) {
                            TabBar(app, backdrop, blur)
                        }
                        Spacer(Modifier.height(if (showTab || (miniVisible && !fullScreen && !tablet)) 16.dp else if (miniVisible && tablet) 16.dp else 0.dp))
                    }

                    ToastHost(app.toast, bottomPadding = if (fullScreen) 96.dp else bottomPad)
                }
            }

            SearchSheet(app.searchOpen) { app.searchOpen = false }
            NewKhatmaSheet(app.newKhatmaOpen, app.newKhatmaHifz) { app.newKhatmaOpen = false }
            FullPlayerSheet(app.playerOpen) { app.playerOpen = false }
        }
    }
}


@Composable
private fun PushContent(r: Route) {
    when (r) {
        Route.Settings -> SettingsScreen()
        is Route.KhatmaDetail -> KhatmaDetailScreen(r.id)
        is Route.AdhanSettings -> AdhanSettingsScreen(r.index)
        is Route.AdhanLibrary -> AdhanLibraryScreen(r.index)
        Route.Salawat -> ReminderScreen(salawat = true)
        is Route.AdhkarSection -> AdhkarSectionScreen(r.id)
        Route.DhikrReminder -> ReminderScreen(salawat = false)
        is Route.ReciterSurahs -> ReciterScreen(r.id)
        Route.WidgetSettings -> WidgetSettingsScreen()
        Route.CityPicker -> CityPickerScreen()
        else -> Unit
    }
}

@Composable
private fun Orbs() {
    val c = Sk.c
    if (c.orbEmerald.alpha == 0f && c.orbGold.alpha == 0f) return
    Box(Modifier.fillMaxSize().drawBehind {
        if (c.orbGold.alpha > 0f) drawRect(Brush.radialGradient(listOf(c.orbGold, Color.Transparent), center = Offset(size.width, 0f), radius = size.width * 0.8f))
        drawRect(Brush.radialGradient(listOf(c.orbEmerald, Color.Transparent), center = Offset(0f, if (c.orbGold.alpha > 0f) size.height else 0f), radius = size.width * 0.9f))
    })
}

@Composable
private fun TabBar(app: AppState, backdrop: com.sakina.app.ui.components.Backdrop, blur: Boolean) {
    val c = Sk.c
    val shape = RoundedCornerShape(30.dp)
    val radius = if (Sk.tier == Tier.High) 32.dp else 20.dp
    BoxWithConstraints(Modifier.padding(horizontal = 16.dp).widthIn(max = 460.dp).fillMaxWidth().height(60.dp)) {
        val w = (maxWidth - 12.dp) / TABS.size
        val x by animateDpAsState(w * app.tab, if (Sk.reduced) tween(0) else Motion.pillGlide(), label = "pill")
        Box(Modifier.fillMaxSize().backdropBlur(backdrop, blur, radius, shape).glassZ3(shape).padding(6.dp)) {
            Box(Modifier.offset(x = x).width(w).fillMaxHeight().clip(RoundedCornerShape(24.dp)).background(c.pillOn))
            Row(Modifier.fillMaxSize()) {
                TABS.forEachIndexed { i, t ->
                    val on = app.tab == i
                    Column(
                        Modifier.weight(1f).fillMaxHeight().pressable(role = Role.Tab, label = t.label, haptic = Haptic.Light) {
                            if (app.tab == i) app.stack.clear() else app.selectTab(i)
                        },
                        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
                    ) {
                        SkIcon(t.icon, if (on) c.accentText else c.t2, size = 22.dp, filled = on)
                        Txt(t.label, Sk.t.caption2, if (on) c.accentText else c.t2, maxLines = 1, weight = if (on) FontWeight.SemiBold else FontWeight.Medium)
                    }
                }
            }
        }
    }
}

@Composable
private fun Rail(app: AppState) {
    val c = Sk.c
    Column(
        Modifier.width(80.dp).fillMaxHeight().background(c.z3Top).statusBarsPadding().padding(top = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TABS.forEachIndexed { i, t ->
            val on = app.tab == i
            Column(
                Modifier.size(width = 72.dp, height = 64.dp).clip(RoundedCornerShape(18.dp)).background(if (on) c.pillOn else Color.Transparent)
                    .pressable(role = Role.Tab, label = t.label) { app.selectTab(i) },
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center
            ) {
                SkIcon(t.icon, if (on) c.accentText else c.t2, filled = on)
                Txt(t.label, Sk.t.caption2, if (on) c.accentText else c.t2, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MiniPlayer(onOpen: () -> Unit, backdrop: com.sakina.app.ui.components.Backdrop, blur: Boolean) {
    val c = Sk.c
    val ctx = LocalContext.current
    val st by AppPlayer.state.collectAsStateWithLifecycle()
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.padding(horizontal = 16.dp).widthIn(max = 460.dp).fillMaxWidth().height(56.dp)
            .backdropBlur(backdrop, blur, 20.dp, shape).glassZ3(shape)
            .pressable(pressedScale = .98f, label = "فتح المشغّل", onClick = onOpen).padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(c.accentSoft), contentAlignment = Alignment.Center) {
            SkIcon(if (st.kind == PlayKind.Radio) "radio" else "mushaf", c.accentText, size = 20.dp)
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Txt(st.title, Sk.t.subhead, c.t1, maxLines = 1, weight = FontWeight.SemiBold)
            Txt(st.error ?: st.subtitle, Sk.t.caption, if (st.error != null) c.destructive else c.t2, maxLines = 1)
        }
        WaveIndicator(st.playing, c.accentText)
        Spacer(Modifier.width(4.dp))
        Box(Modifier.size(48.dp).pressable(label = if (st.playing) "إيقاف مؤقت" else "تشغيل") { AppPlayer.toggle(ctx) }, contentAlignment = Alignment.Center) {
            if (st.buffering) Spinner(20.dp, c.accentText) else SkIcon(if (st.playing) "pause" else "play", c.t1, size = 24.dp)
        }
        Box(Modifier.size(40.dp).pressable(label = "إيقاف") { AppPlayer.stop(ctx) }, contentAlignment = Alignment.Center) {
            SkIcon("close", c.t2, size = 16.dp)
        }
    }
}
