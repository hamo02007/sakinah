package com.sakina.app.ui.theme

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sakina.app.data.PageTheme
import com.sakina.app.data.PerfMode
import kotlin.math.sqrt

enum class Tier { High, Balanced, Lite }

@Immutable
data class SakinaColors(
    val dark: Boolean,
    val canvas: Color,
    val t1: Color, val tBody: Color, val t2: Color, val t3: Color, val t4: Color,
    val accent: Color, val accentText: Color, val accentSoft: Color, val accentSoftB: Color, val onAccent: Color,
    val btnTop: Color,
    val divider: Color, val dividerStrong: Color, val focus: Color,
    val z1: Color, val z1Border: Color,
    val z2Top: Color, val z2Bottom: Color, val z2Live: Color,
    val rimTop: Color, val rimBottom: Color,
    val z3Top: Color, val z3Bottom: Color, val z4: Color, val z5: Color, val scrim: Color,
    val pillOn: Color, val track: Color, val toggleOff: Color,
    val success: Color, val successSoft: Color, val warn: Color, val warnSoft: Color, val destructive: Color,
    val gold: Color, val teal: Color, val emerald: Color, val indigo: Color, val coral: Color, val silver: Color,
    val orbGold: Color, val orbEmerald: Color,
    val shadow: Color,
) {
    val z2Brush get() = Brush.verticalGradient(listOf(z2Top, z2Bottom))
    val z3Brush get() = Brush.verticalGradient(listOf(z3Top, z3Bottom))
    val rimBrush get() = Brush.verticalGradient(listOf(rimTop, rimBottom))
    fun category(tint: String) = when (tint) { "indigo" -> indigo; "emerald" -> emerald; "silver" -> silver; "coral" -> coral; "teal" -> teal; else -> gold }
}

private fun rgba(r: Int, g: Int, b: Int, a: Float) = Color(r, g, b, (a * 255).toInt())

fun sakinaColors(dark: Boolean, tier: Tier): SakinaColors {
    val lite = tier == Tier.Lite
    return if (dark) SakinaColors(
        dark = true, canvas = Color(0xFF000000),
        t1 = Color.White, tBody = rgba(255, 255, 255, .92f), t2 = rgba(235, 235, 245, .68f), t3 = rgba(235, 235, 245, .52f), t4 = rgba(235, 235, 245, .28f),
        accent = Color(0xFFD4AF37), accentText = Color(0xFFE3C152), accentSoft = rgba(212, 175, 55, .14f), accentSoftB = rgba(212, 175, 55, .32f), onAccent = Color(0xFF0A0A0C),
        btnTop = Color(0xFFE0BF50),
        divider = rgba(255, 255, 255, .08f), dividerStrong = rgba(255, 255, 255, .14f), focus = rgba(212, 175, 55, .65f),
        z1 = if (lite) Color(0xFF1A1A1F) else rgba(255, 255, 255, .05f), z1Border = rgba(255, 255, 255, .09f),
        z2Top = if (lite) Color(0xFF131317) else rgba(30, 30, 36, .84f), z2Bottom = if (lite) Color(0xFF131317) else rgba(20, 20, 24, .86f),
        z2Live = if (lite) Color(0xFF131317) else rgba(26, 26, 30, .54f),
        rimTop = if (lite) rgba(255, 255, 255, .10f) else rgba(255, 255, 255, .16f), rimBottom = if (lite) rgba(255, 255, 255, .10f) else rgba(255, 255, 255, .04f),
        z3Top = if (lite) rgba(22, 22, 27, .96f) else rgba(30, 30, 36, .74f), z3Bottom = if (lite) rgba(22, 22, 27, .96f) else rgba(18, 18, 22, .80f),
        z4 = if (lite) rgba(28, 28, 34, .98f) else rgba(24, 24, 28, .88f), z5 = if (lite) Color(0xFF202026) else rgba(18, 18, 22, .92f),
        scrim = if (lite) rgba(0, 0, 0, .68f) else rgba(0, 0, 0, .56f),
        pillOn = rgba(255, 255, 255, .12f), track = rgba(255, 255, 255, .10f), toggleOff = rgba(120, 120, 128, .34f),
        success = Color(0xFF32D74B), successSoft = rgba(48, 209, 88, .14f), warn = Color(0xFFFFD60A), warnSoft = rgba(255, 214, 10, .14f), destructive = Color(0xFFFF6961),
        gold = Color(0xFFD4AF37), teal = Color(0xFF40C8E0), emerald = Color(0xFF30D158), indigo = Color(0xFF7D7AFF), coral = Color(0xFFFF7A6B), silver = Color(0xFF8E9BB0),
        orbGold = if (tier == Tier.High) rgba(212, 175, 55, .06f) else Color.Transparent,
        orbEmerald = if (lite) Color.Transparent else rgba(38, 150, 118, .075f),
        shadow = Color.Black,
    ) else SakinaColors(
        dark = false, canvas = Color(0xFFF2F2F7),
        t1 = Color(0xFF0A0A0D), tBody = Color(0xFF1C1C1E), t2 = rgba(60, 60, 67, .86f), t3 = rgba(60, 60, 67, .76f), t4 = rgba(60, 60, 67, .30f),
        accent = Color(0xFF8E6E14), accentText = Color(0xFF7E610E), accentSoft = rgba(142, 110, 20, .10f), accentSoftB = rgba(142, 110, 20, .26f), onAccent = Color.White,
        btnTop = Color(0xFF9C7B1C),
        divider = rgba(60, 60, 67, .12f), dividerStrong = rgba(60, 60, 67, .20f), focus = rgba(142, 110, 20, .50f),
        z1 = if (lite) Color(0xFFE8E8EE) else rgba(118, 118, 128, .10f), z1Border = rgba(15, 23, 42, .08f),
        z2Top = if (lite) Color.White else rgba(255, 255, 255, .93f), z2Bottom = if (lite) Color.White else rgba(255, 255, 255, .93f),
        z2Live = if (lite) Color.White else rgba(255, 255, 255, .70f),
        rimTop = if (lite) rgba(15, 23, 42, .07f) else rgba(255, 255, 255, .95f), rimBottom = if (lite) rgba(15, 23, 42, .07f) else rgba(15, 23, 42, .06f),
        z3Top = if (lite) rgba(248, 248, 250, .96f) else rgba(248, 248, 252, .82f), z3Bottom = if (lite) rgba(248, 248, 250, .96f) else rgba(248, 248, 252, .82f),
        z4 = if (lite) rgba(255, 255, 255, .99f) else rgba(255, 255, 255, .92f), z5 = if (lite) Color.White else rgba(255, 255, 255, .95f),
        scrim = if (lite) rgba(15, 23, 42, .32f) else rgba(15, 23, 42, .24f),
        pillOn = rgba(255, 255, 255, .92f), track = rgba(118, 118, 128, .14f), toggleOff = rgba(120, 120, 128, .18f),
        success = Color(0xFF1E7533), successSoft = rgba(36, 138, 61, .10f), warn = Color(0xFF9E4500), warnSoft = rgba(178, 80, 0, .10f), destructive = Color(0xFFC40014),
        gold = Color(0xFF8E6E14), teal = Color(0xFF00829A), emerald = Color(0xFF248A3D), indigo = Color(0xFF5856D6), coral = Color(0xFFC94132), silver = Color(0xFF596678),
        orbGold = if (tier == Tier.High) rgba(180, 145, 45, .045f) else Color.Transparent,
        orbEmerald = if (lite) Color.Transparent else rgba(30, 130, 100, .05f),
        shadow = Color(0xFF0F172A),
    )
}

@Immutable
data class PageColors(val page: Color, val ink: Color, val ink2: Color, val mark: Color, val frame: Color, val highlight: Color)

fun pageColors(t: PageTheme) = when (t) {
    PageTheme.Night -> PageColors(Color(0xFF0B0B0D), rgba(255, 255, 255, .92f), rgba(235, 235, 245, .60f), Color(0xFFE3C152), rgba(212, 175, 55, .28f), rgba(212, 175, 55, .18f))
    PageTheme.Paper -> PageColors(Color(0xFFF7F1E3), Color(0xFF1F1B14), rgba(60, 50, 30, .70f), Color(0xFF7E610E), rgba(142, 110, 20, .30f), rgba(212, 175, 55, .18f))
    PageTheme.White -> PageColors(Color(0xFFFFFFFF), Color(0xFF111114), rgba(60, 60, 67, .76f), Color(0xFF7E610E), rgba(142, 110, 20, .22f), rgba(212, 175, 55, .18f))
}

/** الخطوط من مجلد assets (بتتجهّز وقت البناء). لو مش موجودة يرجع لخط النظام. */
object Fonts {
    @Volatile var ui: FontFamily = FontFamily.Default; private set
    @Volatile var num: FontFamily = FontFamily.Default; private set
    @Volatile var quran: FontFamily = FontFamily.Serif; private set
    @Volatile var quranTypeface: android.graphics.Typeface? = null; private set
    @Volatile private var loaded = false

    private fun exists(ctx: Context, p: String) = runCatching { ctx.assets.open(p).use { true } }.getOrDefault(false)

    fun init(ctx: Context) {
        if (loaded) return
        loaded = true
        val am = ctx.assets
        val plex = listOf(
            "fonts/IBMPlexSansArabic-Regular.ttf" to FontWeight.Normal,
            "fonts/IBMPlexSansArabic-Medium.ttf" to FontWeight.Medium,
            "fonts/IBMPlexSansArabic-SemiBold.ttf" to FontWeight.SemiBold,
            "fonts/IBMPlexSansArabic-Bold.ttf" to FontWeight.Bold,
        ).filter { exists(ctx, it.first) }
        if (plex.isNotEmpty()) ui = FontFamily(plex.map { Font(it.first, am, it.second) })
        num = if (exists(ctx, "fonts/Inter.ttf")) FontFamily(
            Font("fonts/Inter.ttf", am, FontWeight.Normal), Font("fonts/Inter.ttf", am, FontWeight.Medium),
            Font("fonts/Inter.ttf", am, FontWeight.SemiBold), Font("fonts/Inter.ttf", am, FontWeight.Bold)
        ) else ui
        if (exists(ctx, "fonts/AmiriQuran-Regular.ttf")) {
            quran = FontFamily(Font("fonts/AmiriQuran-Regular.ttf", am, FontWeight.Normal))
            quranTypeface = runCatching { android.graphics.Typeface.createFromAsset(am, "fonts/AmiriQuran-Regular.ttf") }.getOrNull()
        }
    }
}

private val lhStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)

@Immutable
class SakinaType(private val ui: FontFamily, private val numFamily: FontFamily) {
    private fun s(size: Int, lh: Int, w: FontWeight = FontWeight.Normal, f: FontFamily = ui) =
        TextStyle(fontFamily = f, fontSize = size.sp, lineHeight = lh.sp, fontWeight = w, letterSpacing = 0.sp, lineHeightStyle = lhStyle)
    val largeTitle = s(34, 46, FontWeight.Bold)
    val title1 = s(28, 38, FontWeight.Bold)
    val title2 = s(22, 32, FontWeight.Bold)
    val title3 = s(20, 30, FontWeight.SemiBold)
    val headline = s(17, 26, FontWeight.SemiBold)
    val body = s(17, 27)
    val callout = s(16, 24)
    val subhead = s(15, 22)
    val footnote = s(13, 20)
    val caption = s(12, 18, FontWeight.Medium)
    val caption2 = s(11, 16, FontWeight.Medium)
    val reading = s(17, 30)
    val displayHero = TextStyle(fontFamily = numFamily, fontSize = 44.sp, lineHeight = 52.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", letterSpacing = 0.sp)
    val display64 = TextStyle(fontFamily = numFamily, fontSize = 64.sp, lineHeight = 72.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = "tnum", letterSpacing = 0.sp)
    fun num(base: TextStyle, w: FontWeight? = null) = base.copy(fontFamily = numFamily, fontFeatureSettings = "tnum", fontWeight = w ?: base.fontWeight)
}

/** رموز الحركة الـ 12 كـ Spring (stiffness / damping / mass ⇒ dampingRatio). */
object Motion {
    private fun <T> sp(stiffness: Float, damping: Float, mass: Float): SpringSpec<T> =
        spring(dampingRatio = (damping / (2f * sqrt(stiffness * mass))).coerceIn(0.3f, 1f), stiffness = stiffness)
    fun <T> tactilePress() = sp<T>(500f, 34f, .8f)
    fun <T> tabIconBounce() = sp<T>(480f, 26f, .75f)
    fun <T> pillGlide() = sp<T>(420f, 32f, .9f)
    fun <T> pushPop() = sp<T>(320f, 35f, 1f)
    fun <T> sheetDetent() = sp<T>(300f, 33f, 1f)
    fun <T> heroMorph() = sp<T>(280f, 31f, 1f)
    fun <T> popover() = sp<T>(400f, 32f, .85f)
    fun <T> alert() = sp<T>(420f, 36f, .9f)
    fun <T> toast() = sp<T>(380f, 30f, .9f)
    fun <T> accordion() = sp<T>(360f, 34f, 1f)
    fun <T> none() = spring<T>(stiffness = Spring.StiffnessHigh)
}

data class Layout(val tabBar: Int = 60, val bottomOffset: Int = 28, val scrollPad: Int = 112, val scrollPadMini: Int = 176, val mini: Int = 56, val rail: Int = 80)

val LocalColors = staticCompositionLocalOf { sakinaColors(true, Tier.Balanced) }
val LocalType = staticCompositionLocalOf { SakinaType(FontFamily.Default, FontFamily.Default) }
val LocalTier = staticCompositionLocalOf { Tier.Balanced }
val LocalReducedMotion = staticCompositionLocalOf { false }

object Sk {
    val c: SakinaColors @Composable @ReadOnlyComposable get() = LocalColors.current
    val t: SakinaType @Composable @ReadOnlyComposable get() = LocalType.current
    val tier: Tier @Composable @ReadOnlyComposable get() = LocalTier.current
    val reduced: Boolean @Composable @ReadOnlyComposable get() = LocalReducedMotion.current
    val r6 = 6.dp; val r10 = 10.dp; val r14 = 14.dp; val r20 = 20.dp; val r24 = 24.dp; val r28 = 28.dp
}

object Perf {
    fun resolve(ctx: Context, mode: PerfMode): Tier = when (mode) {
        PerfMode.High -> Tier.High
        PerfMode.Balanced -> Tier.Balanced
        PerfMode.Lite -> Tier.Lite
        PerfMode.Auto -> {
            val am = ctx.getSystemService(ActivityManager::class.java)
            val mi = ActivityManager.MemoryInfo().also { am?.getMemoryInfo(it) }
            val capable = Build.VERSION.SDK_INT >= 31 && am?.isLowRamDevice == false && mi.totalMem > 4L * 1024 * 1024 * 1024
            if (capable) Tier.Balanced else Tier.Lite
        }
    }
    /** التمويه الحي مسموح بس على API 31+ ومش في Lite. */
    fun blurAllowed(tier: Tier) = Build.VERSION.SDK_INT >= 31 && tier != Tier.Lite
}

@Composable
fun SakinaTheme(dark: Boolean, tier: Tier, reduced: Boolean, content: @Composable () -> Unit) {
    val colors = sakinaColors(dark, tier)
    val type = SakinaType(Fonts.ui, Fonts.num)
    CompositionLocalProvider(
        LocalColors provides colors, LocalType provides type, LocalTier provides tier, LocalReducedMotion provides reduced,
        content = content
    )
}

