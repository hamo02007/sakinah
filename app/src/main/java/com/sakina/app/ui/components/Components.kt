package com.sakina.app.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sakina.app.ui.theme.Motion
import com.sakina.app.ui.theme.Sk
import com.sakina.app.ui.theme.Tier
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** عزل اتجاه للأرقام والمواعيد داخل نص عربي (bdi). */
fun iso(s: String) = "\u2066$s\u2069"

@Composable
fun Txt(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
    align: TextAlign = TextAlign.Start,
    weight: FontWeight? = null,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color, textAlign = align, fontWeight = weight ?: style.fontWeight),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

enum class Haptic { None, Light, Medium, Success }

fun performHaptic(view: android.view.View, h: Haptic) {
    when (h) {
        Haptic.None -> Unit
        Haptic.Light -> view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        Haptic.Medium -> view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        Haptic.Success -> view.performHapticFeedback(
            if (android.os.Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.LONG_PRESS
        )
    }
}

/** ضغطة بدون Ripple: tactilePress (scale) + Haptic + دور زرار للإتاحة. */
fun Modifier.pressable(
    enabled: Boolean = true,
    pressedScale: Float = 0.97f,
    haptic: Haptic = Haptic.Light,
    label: String? = null,
    role: Role = Role.Button,
    onClick: () -> Unit,
): Modifier = composed {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val reduced = Sk.reduced
    val s by animateFloatAsState(if (pressed && enabled && !reduced) pressedScale else 1f, Motion.tactilePress(), label = "press")
    val view = LocalView.current
    this
        .graphicsLayer { scaleX = s; scaleY = s }
        .semantics { this.role = role; if (label != null) contentDescription = label }
        .clickable(interactionSource = src, indication = null, enabled = enabled) {
            performHaptic(view, haptic); onClick()
        }
}

/** Z2 Pseudo-glass: تعبئة متدرجة + حافة ضوء متدرجة + ظل مزدوج (من غير ظل في Lite). */
@Composable
fun Modifier.glassZ2(radius: Dp = 20.dp, live: Boolean = false): Modifier {
    val c = Sk.c
    val shape = RoundedCornerShape(radius)
    val base = if (Sk.tier == Tier.Lite) this else this.shadow(if (c.dark) 10.dp else 6.dp, shape, ambientColor = c.shadow.copy(alpha = .35f), spotColor = c.shadow.copy(alpha = .35f))
    return base.clip(shape)
        .then(if (live) Modifier.background(c.z2Live) else Modifier.background(c.z2Brush))
        .border(1.dp, c.rimBrush, shape)
}

@Composable
fun Modifier.glassZ3(shape: Shape): Modifier {
    val c = Sk.c
    val base = if (Sk.tier == Tier.Lite) this else this.shadow(14.dp, shape, ambientColor = c.shadow.copy(alpha = .5f), spotColor = c.shadow.copy(alpha = .5f))
    return base.clip(shape).background(c.z3Brush).border(1.dp, Brush.verticalGradient(listOf(c.rimTop.copy(alpha = (c.rimTop.alpha * 1.35f).coerceAtMost(1f)), c.rimBottom)), shape)
}

@Composable
fun Card(modifier: Modifier = Modifier, radius: Dp = 20.dp, padding: Dp = 16.dp, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.glassZ2(radius).padding(padding), content = content)
}

@Composable
fun Hero(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Card(modifier, radius = 28.dp, padding = 20.dp, content = content)

@Composable
fun PrimaryButton(text: String, modifier: Modifier = Modifier, icon: String? = null, enabled: Boolean = true, loading: Boolean = false, onClick: () -> Unit) {
    val c = Sk.c
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier
            .heightIn(min = 50.dp)
            .clip(shape)
            .background(if (enabled) Brush.verticalGradient(listOf(c.btnTop, c.accent)) else Brush.verticalGradient(listOf(c.z1, c.z1)))
            .pressable(enabled = enabled && !loading, haptic = Haptic.Medium, onClick = onClick)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        val fg = if (enabled) c.onAccent else c.t3
        if (loading) Spinner(18.dp, fg) else if (icon != null) { SkIcon(icon, fg, size = 18.dp); Spacer(Modifier.width(8.dp)) }
        if (!loading) Txt(text, Sk.t.headline, fg, maxLines = 1)
    }
}

@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, icon: String? = null, height: Dp = 36.dp, onClick: () -> Unit) {
    val c = Sk.c
    Row(
        modifier.sizeIn(minHeight = 48.dp).pressable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier.height(height).clip(RoundedCornerShape(14.dp)).background(c.accentSoft).padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) { SkIcon(icon, c.accentText, size = 16.dp); Spacer(Modifier.width(6.dp)) }
            Txt(text, Sk.t.subhead, c.accentText, weight = FontWeight.SemiBold, maxLines = 1)
        }
    }
}

@Composable
fun GhostButton(text: String, modifier: Modifier = Modifier, color: Color? = null, onClick: () -> Unit) {
    Box(modifier.sizeIn(minHeight = 48.dp, minWidth = 48.dp).pressable(onClick = onClick).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
        Txt(text, Sk.t.subhead, color ?: Sk.c.accentText, weight = FontWeight.SemiBold, maxLines = 1)
    }
}

@Composable
fun IconBtn(icon: String, label: String, modifier: Modifier = Modifier, tint: Color? = null, size: Dp = 22.dp, filled: Boolean = false, onClick: () -> Unit) {
    Box(modifier.size(48.dp).pressable(label = label, onClick = onClick), contentAlignment = Alignment.Center) {
        SkIcon(icon, tint ?: Sk.c.t1, size = size, filled = filled)
    }
}

@Composable
fun Badge(icon: String, tint: Color, size: Dp = 32.dp, iconSize: Dp = 18.dp, filled: Boolean = false) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.3125f)).background(tint.copy(alpha = .16f)), contentAlignment = Alignment.Center) {
        SkIcon(icon, tint, size = iconSize, filled = filled)
    }
}

@Composable
fun Monogram(text: String, size: Dp = 40.dp) {
    val c = Sk.c
    Box(Modifier.size(size).clip(CircleShape).background(Brush.verticalGradient(listOf(c.accentSoftB, c.accentSoft))), contentAlignment = Alignment.Center) {
        Txt(text.take(1), Sk.t.headline, c.accentText)
    }
}

@Composable
fun <T> Segmented(options: List<Pair<T, String>>, selected: T, modifier: Modifier = Modifier, onSelect: (T) -> Unit) {
    val c = Sk.c
    BoxWithConstraints(modifier.fillMaxWidth().height(40.dp).clip(RoundedCornerShape(12.dp)).background(c.track).padding(2.dp)) {
        val w = maxWidth / options.size
        val idx = options.indexOfFirst { it.first == selected }.coerceAtLeast(0)
        val x by animateDpAsState(w * idx, if (Sk.reduced) tween(0) else Motion.pillGlide(), label = "seg")
        Box(Modifier.offset(x = x).width(w).fillMaxHeight36().clip(RoundedCornerShape(10.dp)).background(c.pillOn))
        Row(Modifier.fillMaxSize()) {
            options.forEach { (v, label) ->
                val on = v == selected
                Box(
                    Modifier.weight(1f).fillMaxHeight36()
                        .semantics { stateDescription = if (on) "مختار" else "" }
                        .pressable(role = Role.Tab) { onSelect(v) },
                    contentAlignment = Alignment.Center
                ) { Txt(label, Sk.t.footnote, if (on) c.t1 else c.t2, weight = if (on) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1) }
            }
        }
    }
}

private fun Modifier.fillMaxHeight36() = this.height(36.dp)

@Composable
fun Chip(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val c = Sk.c
    Box(modifier.sizeIn(minHeight = 48.dp).pressable(role = Role.RadioButton, onClick = onClick), contentAlignment = Alignment.Center) {
        Box(
            Modifier.height(34.dp).clip(RoundedCornerShape(17.dp))
                .background(if (selected) c.accentSoft else c.z1)
                .border(1.dp, if (selected) c.accentSoftB else c.z1Border, RoundedCornerShape(17.dp))
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center
        ) { Txt(text, Sk.t.footnote, if (selected) c.accentText else c.t1, weight = if (selected) FontWeight.SemiBold else FontWeight.Medium, maxLines = 1) }
    }
}

@Composable
fun Toggle(checked: Boolean, label: String, onChange: (Boolean) -> Unit) {
    val c = Sk.c
    val x by animateDpAsState(if (checked) 20.dp else 0.dp, if (Sk.reduced) tween(0) else Motion.pillGlide(), label = "tg")
    Box(
        Modifier.size(width = 56.dp, height = 48.dp)
            .semantics { stateDescription = if (checked) "مفعّل" else "مقفول"; contentDescription = label }
            .pressable(role = Role.Switch) { onChange(!checked) },
        contentAlignment = Alignment.Center
    ) {
        Box(Modifier.size(width = 51.dp, height = 31.dp).clip(RoundedCornerShape(16.dp)).background(if (checked) c.accent else c.toggleOff).padding(2.dp)) {
            Box(Modifier.offset(x = x).size(27.dp).shadow(2.dp, CircleShape).clip(CircleShape).background(Color.White))
        }
    }
}

@Composable
fun ProgressRing(progress: Float, size: Dp, stroke: Dp, color: Color, track: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit = {}) {
    val p by animateFloatAsState(progress.coerceIn(0f, 1f), Motion.heroMorph(), label = "ring")
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val sw = stroke.toPx()
            val d = this.size.minDimension - sw
            val tl = Offset(sw / 2, sw / 2)
            drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(sw))
            if (p > 0f) drawArc(color, -90f, 360f * p, false, tl, Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
        }
        content()
    }
}

@Composable
fun Spinner(size: Dp, color: Color) {
    val reduced = Sk.reduced
    val tr = rememberInfiniteTransition(label = "sp")
    val a by tr.animateFloat(0f, 360f, infiniteRepeatable(tween(900), RepeatMode.Restart), label = "spa")
    Canvas(Modifier.size(size).graphicsLayer { rotationZ = if (reduced) 0f else a }) {
        val sw = 2.dp.toPx()
        drawArc(color, 0f, 270f, false, Offset(sw / 2, sw / 2), Size(this.size.width - sw, this.size.height - sw), style = Stroke(sw, cap = StrokeCap.Round))
    }
}

/** مؤشر موجات — بيتحرّك بس لما فيه صوت شغّال، وثابت في Reduced Motion/Lite. */
@Composable
fun WaveIndicator(active: Boolean, color: Color, modifier: Modifier = Modifier) {
    val animate = active && !Sk.reduced && Sk.tier != Tier.Lite
    Row(modifier.height(16.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically) {
        if (animate) {
            val tr = rememberInfiniteTransition(label = "wave")
            listOf(0, 160, 320).forEach { d ->
                val h by tr.animateFloat(.35f, 1f, infiniteRepeatable(tween(520, delayMillis = d), RepeatMode.Reverse), label = "w$d")
                Box(Modifier.width(3.dp).height(16.dp).graphicsLayer { scaleY = h }.clip(RoundedCornerShape(2.dp)).background(color))
            }
        } else {
            listOf(.5f, 1f, .7f).forEach { h ->
                Box(Modifier.width(3.dp).height(16.dp * h).clip(RoundedCornerShape(2.dp)).background(color.copy(alpha = if (active) 1f else .5f)))
            }
        }
    }
}

@Composable
fun Skeleton(modifier: Modifier, radius: Dp = 10.dp) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(200); visible = true }
    if (visible) Box(modifier.clip(RoundedCornerShape(radius)).background(Sk.c.z1))
    else Box(modifier)
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: (@Composable () -> Unit)? = null) {
    Row(modifier.fillMaxWidth().padding(top = 24.dp, bottom = 8.dp).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
        Txt(text, Sk.t.title3, Sk.c.t1, Modifier.weight(1f))
        trailing?.invoke()
    }
}

@Composable
fun Group(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier.padding(horizontal = 16.dp).fillMaxWidth().glassZ2(20.dp), content = content)
}

@Composable
fun Divider(inset: Dp = 16.dp) {
    Box(Modifier.padding(start = inset).fillMaxWidth().height(1.dp).background(Sk.c.divider))
}

@Composable
fun Row56(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: String? = null,
    iconTint: Color? = null,
    value: String? = null,
    chevron: Boolean = false,
    enabled: Boolean = true,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val c = Sk.c
    val base = modifier.fillMaxWidth().heightIn(min = 56.dp)
        .then(if (selected) Modifier.background(c.accentSoft) else Modifier)
        .then(if (onClick != null) Modifier.pressable(enabled = enabled, pressedScale = .99f, onClick = onClick) else Modifier)
        .graphicsLayer { alpha = if (enabled) 1f else .45f }
        .padding(horizontal = 16.dp, vertical = 8.dp)
    Row(base, verticalAlignment = Alignment.CenterVertically) {
        if (icon != null) { Badge(icon, iconTint ?: c.accentText); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            Txt(title, Sk.t.body, c.t1, maxLines = 2)
            if (subtitle != null) Txt(subtitle, Sk.t.footnote, c.t2, maxLines = 2)
        }
        if (value != null) { Spacer(Modifier.width(8.dp)); Txt(value, Sk.t.subhead, c.t2, maxLines = 1) }
        trailing?.invoke(this)
        if (chevron) { Spacer(Modifier.width(4.dp)); SkIcon("chl", c.t3, size = 16.dp) }
    }
}

@Composable
fun EmptyState(icon: String, title: String, body: String, modifier: Modifier = Modifier, action: String? = null, ghost: String? = null, onGhost: () -> Unit = {}, onAction: () -> Unit = {}) {
    val c = Sk.c
    Column(modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Badge(icon, c.accentText, size = 56.dp, iconSize = 28.dp)
        Spacer(Modifier.height(12.dp))
        Txt(title, Sk.t.headline, c.t1, align = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Txt(body, Sk.t.subhead, c.t2, align = TextAlign.Center)
        if (action != null) { Spacer(Modifier.height(16.dp)); PrimaryButton(action, onClick = onAction) }
        if (ghost != null) GhostButton(ghost, onClick = onGhost)
    }
}

@Composable
fun Banner(text: String, modifier: Modifier = Modifier, warn: Boolean = true, action: String? = null, onAction: () -> Unit = {}) {
    val c = Sk.c
    Row(
        modifier.padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(if (warn) c.warnSoft else c.accentSoft).padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SkIcon(if (warn) "warn" else "pin", if (warn) c.warn else c.accentText, size = 18.dp)
        Spacer(Modifier.width(8.dp))
        Txt(text, Sk.t.footnote, c.t1, Modifier.weight(1f))
        if (action != null) GhostButton(action, onClick = onAction)
    }
}

// ───────── Toast (Undo 5s) ─────────
@Stable
class ToastState {
    var message by mutableStateOf<String?>(null); private set
    var action by mutableStateOf<String?>(null); private set
    internal var onAction: (() -> Unit)? = null
    private var job: Job? = null

    fun show(scope: kotlinx.coroutines.CoroutineScope, msg: String, actionLabel: String? = null, durationMs: Long = 5000, onAct: (() -> Unit)? = null) {
        job?.cancel()
        message = msg; action = actionLabel; onAction = onAct
        job = scope.launch { delay(durationMs); message = null }
    }
    fun dismiss() { job?.cancel(); message = null }
}

@Composable
fun ToastHost(state: ToastState, bottomPadding: Dp, modifier: Modifier = Modifier) {
    val c = Sk.c
    Box(modifier.fillMaxSize().padding(bottom = bottomPadding), contentAlignment = Alignment.BottomCenter) {
        AnimatedVisibility(
            visible = state.message != null,
            enter = if (Sk.reduced) fadeIn() else fadeIn() + slideInVertically(Motion.toast()) { it / 2 },
            exit = fadeOut(tween(150)) + slideOutVertically(tween(180)) { it / 3 },
        ) {
            val shape = RoundedCornerShape(24.dp)
            Row(
                Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).glassZ3(shape).background(c.z5.copy(alpha = .4f))
                    .semantics { }.padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Txt(state.message ?: "", Sk.t.subhead, c.t1, Modifier.weight(1f, fill = false).padding(vertical = 14.dp), maxLines = 2)
                val a = state.action
                if (a != null) {
                    Spacer(Modifier.width(8.dp))
                    GhostButton(a) { state.onAction?.invoke(); state.dismiss() }
                } else Spacer(Modifier.width(12.dp))
            }
        }
    }
}

// ───────── Sheet ─────────
@Composable
fun Sheet(visible: Boolean, onDismiss: () -> Unit, large: Boolean = true, title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = Sk.c
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(visible, enter = fadeIn(tween(200)), exit = fadeOut(tween(160))) {
            Box(Modifier.fillMaxSize().background(c.scrim).clickable(remember { MutableInteractionSource() }, null) { onDismiss() })
        }
        AnimatedVisibility(
            visible, modifier = Modifier.align(Alignment.BottomCenter),
            enter = slideInVertically(if (Sk.reduced) tween(0) else Motion.sheetDetent()) { it },
            exit = slideOutVertically(tween(220)) { it },
        ) {
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val h = if (large) maxHeight * 0.92f else maxHeight * 0.55f
                val shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
                Column(
                    Modifier.fillMaxWidth().heightIn(max = h).widthIn(max = 720.dp).align(Alignment.BottomCenter)
                        .clip(shape).background(c.z4).border(1.dp, c.rimBrush, shape)
                        .clickable(remember { MutableInteractionSource() }, null) {}
                ) {
                    Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
                        Box(Modifier.size(width = 36.dp, height = 5.dp).clip(RoundedCornerShape(3.dp)).background(c.t4))
                    }
                    Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Txt(title ?: "", Sk.t.headline, c.t1, Modifier.weight(1f), maxLines = 1)
                        IconBtn("close", "قفل", tint = c.t2, size = 18.dp, onClick = onDismiss)
                    }
                    content()
                }
            }
        }
    }
}

@Composable
fun ConfirmDialog(title: String, message: String, confirm: String, destructive: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val c = Sk.c
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides androidx.compose.ui.unit.LayoutDirection.Rtl) {
            Column(Modifier.widthIn(max = 320.dp).padding(24.dp).clip(RoundedCornerShape(20.dp)).background(c.z4).border(1.dp, c.rimBrush, RoundedCornerShape(20.dp))) {
                Column(Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Txt(title, Sk.t.headline, c.t1, align = TextAlign.Center)
                    Spacer(Modifier.height(6.dp))
                    Txt(message, Sk.t.subhead, c.t2, align = TextAlign.Center)
                }
                Divider(0.dp)
                Row(Modifier.fillMaxWidth().height(52.dp)) {
                    Box(Modifier.weight(1f).fillMaxSize().pressable(onClick = onDismiss), contentAlignment = Alignment.Center) { Txt("إلغاء", Sk.t.headline, c.accentText) }
                    Box(Modifier.width(1.dp).fillMaxSize().background(c.divider))
                    Box(Modifier.weight(1f).fillMaxSize().pressable(haptic = Haptic.Medium, onClick = onConfirm), contentAlignment = Alignment.Center) {
                        Txt(confirm, Sk.t.headline, if (destructive) c.destructive else c.accentText)
                    }
                }
            }
        }
    }
}

@Composable
fun LargeHeader(title: String, eyebrow: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) { actions() }
        Column(Modifier.padding(horizontal = 16.dp)) {
            if (eyebrow != null) Txt(eyebrow, Sk.t.caption, Sk.c.t3)
            Txt(title, Sk.t.largeTitle, Sk.c.t1)
        }
    }
}

@Composable
fun NavBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
    Row(Modifier.fillMaxWidth().height(52.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconBtn("chr", "رجوع", tint = Sk.c.accentText, onClick = onBack)
        Txt(title, Sk.t.headline, Sk.c.t1, Modifier.weight(1f), maxLines = 1, align = TextAlign.Center)
        Row(Modifier.widthIn(min = 48.dp), horizontalArrangement = Arrangement.End) { actions() }
    }
}

@Composable
fun Stepper(value: Int, range: IntRange, label: String, format: (Int) -> String = { it.toString() }, onChange: (Int) -> Unit) {
    val c = Sk.c
    Row(verticalAlignment = Alignment.CenterVertically) {
        IconBtn("minus", "$label ناقص", tint = if (value > range.first) c.accentText else c.t4, size = 18.dp) { if (value > range.first) onChange(value - 1) }
        Txt(iso(format(value)), Sk.t.num(Sk.t.headline), c.t1, Modifier.widthIn(min = 36.dp), align = TextAlign.Center)
        IconBtn("plus", "$label زايد", tint = if (value < range.last) c.accentText else c.t4, size = 18.dp) { if (value < range.last) onChange(value + 1) }
    }
}

val ScreenPad = PaddingValues(bottom = 112.dp)
