package com.sakina.app.ui

import android.icu.util.IslamicCalendar
import android.icu.util.ULocale
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sakina.app.ui.components.ToastState
import java.util.Calendar

sealed interface Route {
    data object Settings : Route
    data class Reader(val page: Int, val hifzId: Long? = null, val focusSurah: Int = 0, val focusAyah: Int = 0) : Route
    data class KhatmaDetail(val id: Long) : Route
    data class AdhanSettings(val index: Int) : Route
    data class AdhanLibrary(val index: Int) : Route
    data object Salawat : Route
    data class AdhkarSection(val id: String) : Route
    data object Tasbeeh : Route
    data object DhikrReminder : Route
    data class ReciterSurahs(val id: String) : Route
    data object WidgetSettings : Route
    data object CityPicker : Route
}

@Stable
class AppState {
    var tab by mutableIntStateOf(0)
    val stack = mutableStateListOf<Route>()
    var searchOpen by mutableStateOf(false)
    var newKhatmaOpen by mutableStateOf(false)
    var newKhatmaHifz by mutableStateOf(false)
    var playerOpen by mutableStateOf(false)
    var mushafSeg by mutableIntStateOf(0)
    val toast = ToastState()

    fun push(r: Route) { stack.add(r) }
    fun pop(): Boolean { if (stack.isEmpty()) return false; stack.removeAt(stack.lastIndex); return true }
    fun selectTab(i: Int) { stack.clear(); tab = i }
    val top: Route? get() = stack.lastOrNull()
}

val LocalApp = staticCompositionLocalOf { AppState() }
val LocalBottomPad = staticCompositionLocalOf<Dp> { 112.dp }

object Dates {
    private val days = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    private val months = listOf("يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو", "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر")
    private val hijriMonths = listOf("محرم", "صفر", "ربيع الأول", "ربيع الآخر", "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان", "رمضان", "شوال", "ذو القعدة", "ذو الحجة")

    fun gregorian(c: Calendar = Calendar.getInstance()) =
        "${days[c.get(Calendar.DAY_OF_WEEK) - 1]} ${c.get(Calendar.DAY_OF_MONTH)} ${months[c.get(Calendar.MONTH)]}"

    fun gregorianShort(millis: Long): String { val c = Calendar.getInstance().apply { timeInMillis = millis }; return "${c.get(Calendar.DAY_OF_MONTH)} ${months[c.get(Calendar.MONTH)]}" }

    fun hijri(millis: Long = System.currentTimeMillis()): String = runCatching {
        val ic = IslamicCalendar(ULocale("ar@calendar=islamic-umalqura"))
        ic.calculationType = IslamicCalendar.CalculationType.ISLAMIC_UMALQURA
        ic.timeInMillis = millis
        "${ic.get(android.icu.util.Calendar.DAY_OF_MONTH)} ${hijriMonths[ic.get(android.icu.util.Calendar.MONTH)]} ${ic.get(android.icu.util.Calendar.YEAR)}"
    }.getOrDefault("")

    fun hm(millis: Long): String { val c = Calendar.getInstance().apply { timeInMillis = millis }; return "%02d:%02d".format(java.util.Locale.US, c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE)) }

    fun spoken(name: String, millis: Long): String { val c = Calendar.getInstance().apply { timeInMillis = millis }; return "$name الساعة ${c.get(Calendar.HOUR_OF_DAY)} و${c.get(Calendar.MINUTE)} دقيقة" }

    fun countdown(ms: Long): String {
        val t = (ms / 1000).coerceAtLeast(0)
        return "%02d:%02d:%02d".format(java.util.Locale.US, t / 3600, (t % 3600) / 60, t % 60)
    }
    fun shortLeft(ms: Long): String { val m = (ms / 60_000).coerceAtLeast(0); return "%d:%02d".format(java.util.Locale.US, m / 60, m % 60) }
}
