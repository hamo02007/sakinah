package com.sakina.app.data

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.math.tan

object PrayerNames {
    val all = listOf("الفجر", "الشروق", "الظهر", "العصر", "المغرب", "العشاء")
    /** فهارس الصلوات الخمس داخل مصفوفة الستة. */
    val five = intArrayOf(0, 2, 3, 4, 5)
}

data class DayTimes(val dayStart: Long, val times: LongArray) {
    operator fun get(i: Int) = times[i]
}

data class NextPrayer(val index: Int, val at: Long, val tomorrow: Boolean)

/** حساب فلكي محلي بالكامل (بدون نت) بطريقة الزاوية — الافتراضي الهيئة المصرية العامة للمساحة. */
object PrayerCalc {
    private fun dtr(d: Double) = d * Math.PI / 180.0
    private fun rtd(r: Double) = r * 180.0 / Math.PI
    private fun fix(a: Double, b: Double): Double { val r = a - b * floor(a / b); return if (r < 0) r + b else r }
    private fun dsin(d: Double) = sin(dtr(d))
    private fun dcos(d: Double) = cos(dtr(d))
    private fun dtan(d: Double) = tan(dtr(d))
    private fun darcsin(x: Double) = rtd(asin(x))
    private fun darccos(x: Double) = rtd(acos(x.coerceIn(-1.0, 1.0)))
    private fun darctan2(y: Double, x: Double) = rtd(atan2(y, x))
    private fun darccot(x: Double) = rtd(atan(1 / x))

    private fun julian(y: Int, m: Int, d: Int): Double {
        var yy = y; var mm = m
        if (mm <= 2) { yy -= 1; mm += 12 }
        val a = floor(yy / 100.0)
        val b = 2 - a + floor(a / 4.0)
        return floor(365.25 * (yy + 4716)) + floor(30.6001 * (mm + 1)) + d + b - 1524.5
    }

    private fun sunPosition(jd: Double): Pair<Double, Double> {
        val d = jd - 2451545.0
        val g = fix(357.529 + 0.98560028 * d, 360.0)
        val q = fix(280.459 + 0.98564736 * d, 360.0)
        val l = fix(q + 1.915 * dsin(g) + 0.020 * dsin(2 * g), 360.0)
        val e = 23.439 - 0.00000036 * d
        val ra = darctan2(dcos(e) * dsin(l), dcos(l)) / 15.0
        val eqt = q / 15.0 - fix(ra, 24.0)
        val decl = darcsin(dsin(e) * dsin(l))
        return decl to eqt
    }

    fun compute(cal: Calendar, s: AppSettings): DayTimes {
        val y = cal.get(Calendar.YEAR); val m = cal.get(Calendar.MONTH) + 1; val d = cal.get(Calendar.DAY_OF_MONTH)
        val dayCal = Calendar.getInstance().apply { clear(); set(y, m - 1, d, 0, 0, 0) }
        val dayStart = dayCal.timeInMillis
        val tz = TimeZone.getDefault().getOffset(dayStart + 12 * 3600_000L) / 3600_000.0
        val lat = s.lat; val lng = s.lng
        val jDate = julian(y, m, d) - lng / (15.0 * 24.0)

        fun midDay(t: Double): Double { val eqt = sunPosition(jDate + t).second; return fix(12 - eqt, 24.0) }
        fun sunAngleTime(angle: Double, t: Double, ccw: Boolean): Double {
            val decl = sunPosition(jDate + t).first
            val noon = midDay(t)
            val tt = 1.0 / 15.0 * darccos((-dsin(angle) - dsin(decl) * dsin(lat)) / (dcos(decl) * dcos(lat)))
            return noon + if (ccw) -tt else tt
        }
        fun asrTime(factor: Double, t: Double): Double {
            val decl = sunPosition(jDate + t).first
            val angle = -darccot(factor + dtan(abs(lat - decl)))
            return sunAngleTime(angle, t, false)
        }

        val method = s.method
        // تكرار واحد لتحسين الدقة
        var times = doubleArrayOf(5.0, 6.0, 12.0, 13.0, 18.0, 18.0)
        repeat(2) {
            val p = times.map { it / 24.0 }
            times = doubleArrayOf(
                sunAngleTime(method.fajr, p[0], true),
                sunAngleTime(0.833, p[1], true),
                midDay(p[2]),
                asrTime(if (s.hanafiAsr) 2.0 else 1.0, p[3]),
                sunAngleTime(0.833, p[4], false),
                if (method.ishaMinutes > 0) 0.0 else sunAngleTime(method.isha, p[5], false)
            )
        }
        if (method.ishaMinutes > 0) times[5] = times[4] + method.ishaMinutes / 60.0
        val out = LongArray(6) { i ->
            val h = times[i] + tz - lng / 15.0
            val minutes = (h * 60.0).roundToLong() + s.offsets[i]
            dayStart + minutes * 60_000L
        }
        return DayTimes(dayStart, out)
    }

    fun today(s: AppSettings, now: Long = System.currentTimeMillis()): DayTimes =
        compute(Calendar.getInstance().apply { timeInMillis = now }, s)

    fun tomorrow(s: AppSettings, now: Long = System.currentTimeMillis()): DayTimes =
        compute(Calendar.getInstance().apply { timeInMillis = now; add(Calendar.DAY_OF_YEAR, 1) }, s)

    /** الصلاة الجاية من الخمس (الشروق مش صلاة). */
    fun next(s: AppSettings, now: Long = System.currentTimeMillis()): NextPrayer {
        val t = today(s, now)
        for (i in PrayerNames.five) if (t[i] > now) return NextPrayer(i, t[i], false)
        val tm = tomorrow(s, now)
        return NextPrayer(0, tm[0], true)
    }
}

data class City(val name: String, val lat: Double, val lng: Double)

object Cities {
    val egypt = listOf(
        City("القاهرة", 30.0444, 31.2357), City("الجيزة", 30.0131, 31.2089), City("الإسكندرية", 31.2001, 29.9187),
        City("طنطا", 30.7865, 31.0004), City("المنصورة", 31.0409, 31.3785), City("الزقازيق", 30.5877, 31.5020),
        City("بنها", 30.4591, 31.1786), City("شبين الكوم", 30.5526, 31.0089), City("كفر الشيخ", 31.1107, 30.9388),
        City("دمنهور", 31.0341, 30.4682), City("دمياط", 31.4165, 31.8133), City("بورسعيد", 31.2653, 32.3019),
        City("الإسماعيلية", 30.5965, 32.2715), City("السويس", 29.9668, 32.5498), City("العريش", 31.1316, 33.7984),
        City("الطور", 28.2364, 33.6225), City("الفيوم", 29.3084, 30.8428), City("بني سويف", 29.0661, 31.0994),
        City("المنيا", 28.0871, 30.7618), City("أسيوط", 27.1809, 31.1837), City("سوهاج", 26.5591, 31.6957),
        City("قنا", 26.1551, 32.7160), City("الأقصر", 25.6872, 32.6396), City("أسوان", 24.0889, 32.8998),
        City("الغردقة", 27.2579, 33.8116), City("مرسى مطروح", 31.3543, 27.2373), City("الخارجة", 25.4390, 30.5586),
        City("المحلة الكبرى", 30.9697, 31.1663), City("شرم الشيخ", 27.9158, 34.3299), City("6 أكتوبر", 29.9285, 30.9188)
    )
    fun nearest(lat: Double, lng: Double): City = egypt.minBy { (it.lat - lat) * (it.lat - lat) + (it.lng - lng) * (it.lng - lng) }
}
