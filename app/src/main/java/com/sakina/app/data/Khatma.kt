package com.sakina.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar
import kotlin.math.ceil
import kotlin.math.max

enum class KhatmaType { Reading, Hifz }

data class Khatma(
    val id: Long,
    val type: KhatmaType,
    val title: String,
    val startDay: Long,      // epoch day
    val days: Int,
    val from: Int,           // صفحة (قراءة) أو فهرس آية (حفظ)
    val to: Int,             // شامل
    val current: Int,        // آخر وحدة خلصت (from-1 = لسه)
    val doneTodayDay: Long,
    val doneToday: Int,
    val perDayOverride: Int = 0,
    val reminderMinute: Int = -1, // -1 مقفول
    val afterPrayer: Boolean = false,
    val review: List<Int> = emptyList(), // آيات محتاجة مراجعة (حفظ)
) {
    val total get() = to - from + 1
    val doneTotal get() = (current - from + 1).coerceIn(0, total)
    val perDay: Int get() = if (perDayOverride > 0) perDayOverride else max(1, ceil(total.toDouble() / days).toInt())
    val finished get() = current >= to
    fun todayDone(today: Long) = if (doneTodayDay == today) doneToday else 0
    fun remaining() = (to - current).coerceAtLeast(0)
    fun lateDays(today: Long): Int {
        val elapsed = (today - startDay).toInt()
        if (elapsed <= 0) return 0
        val expected = (elapsed * perDay).coerceAtMost(total)
        val gap = expected - doneTotal
        return if (gap <= 0) 0 else ceil(gap.toDouble() / perDay).toInt()
    }
    fun endDay(): Long = startDay + days - 1
}

object Day {
    fun today(now: Long = System.currentTimeMillis()): Long {
        val c = Calendar.getInstance().apply { timeInMillis = now }
        val off = c.get(Calendar.ZONE_OFFSET) + c.get(Calendar.DST_OFFSET)
        return Math.floorDiv(now + off, 86_400_000L)
    }
    fun millisOf(day: Long): Long {
        val c = Calendar.getInstance()
        val off = c.get(Calendar.ZONE_OFFSET) + c.get(Calendar.DST_OFFSET)
        return day * 86_400_000L - off
    }
}

class KhatmaStore private constructor(private val ctx: Context) {
    private val store = SettingsStore.get(ctx)
    private val _list = MutableStateFlow(read())
    val list: StateFlow<List<Khatma>> = _list.asStateFlow()

    private fun read(): List<Khatma> = runCatching {
        val arr = JSONArray(store.getString("khatmas", "[]") ?: "[]")
        (0 until arr.length()).map { i ->
            val o = arr.getJSONObject(i)
            val rv = o.optJSONArray("review")
            Khatma(
                id = o.getLong("id"), type = KhatmaType.valueOf(o.getString("type")), title = o.getString("title"),
                startDay = o.getLong("start"), days = o.getInt("days"), from = o.getInt("from"), to = o.getInt("to"),
                current = o.getInt("cur"), doneTodayDay = o.optLong("tday"), doneToday = o.optInt("tdone"),
                perDayOverride = o.optInt("pdo"), reminderMinute = o.optInt("rem", -1), afterPrayer = o.optBoolean("after"),
                review = if (rv == null) emptyList() else (0 until rv.length()).map { rv.getInt(it) }
            )
        }
    }.getOrDefault(emptyList())

    private fun write(l: List<Khatma>) {
        val arr = JSONArray()
        l.forEach { k ->
            arr.put(
                JSONObject().put("id", k.id).put("type", k.type.name).put("title", k.title).put("start", k.startDay)
                    .put("days", k.days).put("from", k.from).put("to", k.to).put("cur", k.current)
                    .put("tday", k.doneTodayDay).put("tdone", k.doneToday).put("pdo", k.perDayOverride)
                    .put("rem", k.reminderMinute).put("after", k.afterPrayer).put("review", JSONArray(k.review))
            )
        }
        store.putString("khatmas", arr.toString())
        _list.value = l
    }

    fun add(k: Khatma) = write(_list.value + k)
    fun remove(id: Long) = write(_list.value.filterNot { it.id == id })
    fun restore(k: Khatma) = write((_list.value + k).sortedBy { it.id })
    fun update(id: Long, f: (Khatma) -> Khatma) = write(_list.value.map { if (it.id == id) f(it) else it })
    fun clearProgress() = write(_list.value.map { it.copy(current = it.from - 1, doneToday = 0, startDay = Day.today(), review = emptyList()) })

    fun active(type: KhatmaType) = _list.value.firstOrNull { it.type == type && !it.finished }

    /** بيتنادى لما القارئ يعرض صفحة — لو هي الصفحة التالية في ختمة القراءة النشطة تتحسب. */
    fun onPageRead(page: Int) {
        val k = active(KhatmaType.Reading) ?: return
        if (page == k.current + 1 && page <= k.to) {
            val today = Day.today()
            update(k.id) { it.copy(current = page, doneTodayDay = today, doneToday = it.todayDone(today) + 1) }
        }
    }

    fun onAyahMemorized(id: Long) {
        val today = Day.today()
        update(id) { it.copy(current = (it.current + 1).coerceAtMost(it.to), doneTodayDay = today, doneToday = it.todayDone(today) + 1) }
    }

    fun onNeedsReview(id: Long, ayahIndex: Int) {
        update(id) { it.copy(review = (it.review + ayahIndex).distinct()) }
        onAyahMemorized(id)
    }

    fun redistribute(id: Long) {
        val today = Day.today()
        update(id) { k ->
            val oldEnd = k.endDay()
            val remainingDays = max(1, (oldEnd - today + 1).toInt())
            val per = max(1, ceil(k.remaining().toDouble() / remainingDays).toInt())
            val newStart = today - (k.doneTotal / per).toLong()
            k.copy(perDayOverride = per, startDay = newStart, days = max(1, (oldEnd - newStart + 1).toInt()))
        }
    }

    fun continueAsIs(id: Long) {
        val today = Day.today()
        update(id) { k -> k.copy(startDay = today - (k.doneTotal / k.perDay).toLong()) }
    }

    companion object {
        @Volatile private var inst: KhatmaStore? = null
        fun get(ctx: Context): KhatmaStore = inst ?: synchronized(this) { inst ?: KhatmaStore(ctx.applicationContext).also { inst = it } }
    }
}
