package com.sakina.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { Dark, Light, System }
enum class PageTheme { Night, Paper, White }
enum class PerfMode { Auto, High, Balanced, Lite }
enum class CalcMethod(val label: String, val fajr: Double, val isha: Double, val ishaMinutes: Int = 0) {
    Egypt("الهيئة المصرية العامة للمساحة", 19.5, 17.5),
    UmmAlQura("أم القرى (مكة)", 18.5, 0.0, 90),
    MWL("رابطة العالم الإسلامي", 18.0, 17.0),
    Karachi("جامعة العلوم الإسلامية بكراتشي", 18.0, 18.0),
    ISNA("أمريكا الشمالية (ISNA)", 15.0, 15.0)
}
enum class SoundMode { Adhan, Alert, Silent }

/** إعداد صلاة واحدة: نوع التنبيه + الصوت المختار. */
data class PrayerAlertPref(val mode: SoundMode, val soundId: String)

data class ReminderPrefs(
    val enabled: Boolean,
    val intervalMin: Int,
    val fromHour: Int,
    val toHour: Int,
    val sound: String,        // none | default | file:<uri>
    val volume: Float,
    val skipAtAdhan: Boolean,
    val items: List<String>   // ids (للأذكار) أو نصوص مخصصة بادئة custom:
)

data class AppSettings(
    val theme: ThemeMode,
    val pageTheme: PageTheme,
    val perf: PerfMode,
    val quranSize: Int,
    val cityName: String,
    val lat: Double,
    val lng: Double,
    val hasLocation: Boolean,
    val method: CalcMethod,
    val hanafiAsr: Boolean,
    val offsets: List<Int>,          // 6 قيم: فجر شروق ظهر عصر مغرب عشاء
    val prayerAlerts: List<PrayerAlertPref>, // 6
    val preAdhanMin: Int,            // 0 = مقفول
    val adhanVolume: Float,
    val vibrate: Boolean,
    val duaAfterAdhan: Boolean,
    val bypassSilent: Boolean,
    val dhikrReminder: ReminderPrefs,
    val salawatReminder: ReminderPrefs,
    val reciterAyah: String,
    val lastPage: Int,
    val bookmarks: Set<String>,      // "s:a"
    val reducedMotion: Boolean,
)

class SettingsStore private constructor(ctx: Context) {
    private val sp: SharedPreferences = ctx.getSharedPreferences("sakina", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<AppSettings> = _state.asStateFlow()
    val value: AppSettings get() = _state.value

    fun update(block: (AppSettings) -> AppSettings) {
        val next = block(_state.value)
        write(next)
        _state.value = next
    }

    private fun readReminder(prefix: String, defItems: List<String>, defSound: String): ReminderPrefs = ReminderPrefs(
        enabled = sp.getBoolean("${prefix}_on", false),
        intervalMin = sp.getInt("${prefix}_int", 60).coerceAtLeast(15),
        fromHour = sp.getInt("${prefix}_from", 8),
        toHour = sp.getInt("${prefix}_to", 22),
        sound = sp.getString("${prefix}_sound", defSound) ?: defSound,
        volume = sp.getFloat("${prefix}_vol", 0.7f),
        skipAtAdhan = sp.getBoolean("${prefix}_skip", true),
        items = sp.getString("${prefix}_items", null)?.split("\u001F")?.filter { it.isNotBlank() } ?: defItems
    )

    private fun writeReminder(e: SharedPreferences.Editor, prefix: String, r: ReminderPrefs) {
        e.putBoolean("${prefix}_on", r.enabled)
        e.putInt("${prefix}_int", r.intervalMin.coerceAtLeast(15))
        e.putInt("${prefix}_from", r.fromHour)
        e.putInt("${prefix}_to", r.toHour)
        e.putString("${prefix}_sound", r.sound)
        e.putFloat("${prefix}_vol", r.volume)
        e.putBoolean("${prefix}_skip", r.skipAtAdhan)
        e.putString("${prefix}_items", r.items.joinToString("\u001F"))
    }

    private fun read(): AppSettings {
        val alerts = (0 until 6).map { i ->
            val defMode = if (i == 1) SoundMode.Silent else SoundMode.Adhan
            PrayerAlertPref(
                mode = runCatching { SoundMode.valueOf(sp.getString("alert_mode_$i", defMode.name)!!) }.getOrDefault(defMode),
                soundId = sp.getString("alert_sound_$i", AdhanLibrary.DEFAULT_ID) ?: AdhanLibrary.DEFAULT_ID
            )
        }
        return AppSettings(
            theme = enumOr(sp.getString("theme", null), ThemeMode.Dark),
            pageTheme = enumOr(sp.getString("page", null), PageTheme.Night),
            perf = enumOr(sp.getString("perf", null), PerfMode.Auto),
            quranSize = sp.getInt("qsize", 24).coerceIn(20, 34),
            cityName = sp.getString("city", "") ?: "",
            lat = sp.getFloat("lat", 0f).toDouble(),
            lng = sp.getFloat("lng", 0f).toDouble(),
            hasLocation = sp.getBoolean("hasLoc", false),
            method = enumOr(sp.getString("method", null), CalcMethod.Egypt),
            hanafiAsr = sp.getBoolean("hanafi", false),
            offsets = (0 until 6).map { sp.getInt("off_$it", 0).coerceIn(-5, 5) },
            prayerAlerts = alerts,
            preAdhanMin = sp.getInt("pre", 10),
            adhanVolume = sp.getFloat("avol", 0.8f),
            vibrate = sp.getBoolean("vib", true),
            duaAfterAdhan = sp.getBoolean("dua", true),
            bypassSilent = sp.getBoolean("bypass", false),
            dhikrReminder = readReminder("dr", Adhkar.defaultReminderIds, "default"),
            salawatReminder = readReminder("sr", listOf("salawat_1"), "default"),
            reciterAyah = sp.getString("reciterAyah", Reciters.ayahReciters.first().id) ?: Reciters.ayahReciters.first().id,
            lastPage = sp.getInt("lastPage", 1).coerceIn(1, 604),
            bookmarks = sp.getStringSet("bookmarks", emptySet())?.toSet() ?: emptySet(),
            reducedMotion = sp.getBoolean("reducedMotion", false),
        )
    }

    private fun write(s: AppSettings) {
        val e = sp.edit()
        e.putString("theme", s.theme.name)
        e.putString("page", s.pageTheme.name)
        e.putString("perf", s.perf.name)
        e.putInt("qsize", s.quranSize)
        e.putString("city", s.cityName)
        e.putFloat("lat", s.lat.toFloat())
        e.putFloat("lng", s.lng.toFloat())
        e.putBoolean("hasLoc", s.hasLocation)
        e.putString("method", s.method.name)
        e.putBoolean("hanafi", s.hanafiAsr)
        s.offsets.forEachIndexed { i, v -> e.putInt("off_$i", v) }
        s.prayerAlerts.forEachIndexed { i, p ->
            e.putString("alert_mode_$i", p.mode.name)
            e.putString("alert_sound_$i", p.soundId)
        }
        e.putInt("pre", s.preAdhanMin)
        e.putFloat("avol", s.adhanVolume)
        e.putBoolean("vib", s.vibrate)
        e.putBoolean("dua", s.duaAfterAdhan)
        e.putBoolean("bypass", s.bypassSilent)
        writeReminder(e, "dr", s.dhikrReminder)
        writeReminder(e, "sr", s.salawatReminder)
        e.putString("reciterAyah", s.reciterAyah)
        e.putInt("lastPage", s.lastPage)
        e.putStringSet("bookmarks", s.bookmarks)
        e.putBoolean("reducedMotion", s.reducedMotion)
        e.apply()
    }

    /** مخزن بسيط لقيم متفرقة (عدّادات، إحصائيات، حالة ويدجت). */
    fun getInt(key: String, def: Int = 0) = sp.getInt(key, def)
    fun putInt(key: String, v: Int) = sp.edit().putInt(key, v).apply()
    fun getLong(key: String, def: Long = 0) = sp.getLong(key, def)
    fun putLong(key: String, v: Long) = sp.edit().putLong(key, v).apply()
    fun getString(key: String, def: String? = null): String? = sp.getString(key, def)
    fun putString(key: String, v: String?) = sp.edit().putString(key, v).apply()
    fun getBool(key: String, def: Boolean = false) = sp.getBoolean(key, def)
    fun putBool(key: String, v: Boolean) = sp.edit().putBoolean(key, v).apply()

    companion object {
        @Volatile private var inst: SettingsStore? = null
        fun get(ctx: Context): SettingsStore = inst ?: synchronized(this) {
            inst ?: SettingsStore(ctx.applicationContext).also { inst = it }
        }
        private inline fun <reified T : Enum<T>> enumOr(v: String?, def: T): T =
            if (v == null) def else runCatching { enumValueOf<T>(v) }.getOrDefault(def)
    }
}
