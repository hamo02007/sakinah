package com.sakina.app.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

data class SurahInfo(
    val number: Int,
    val name: String,          // الاسم المختصر (الفاتحة)
    val fullName: String,      // من المصدر (سُورَةُ ٱلْفَاتِحَةِ)
    val meccan: Boolean,
    val ayahCount: Int,
    val startPage: Int,
)

data class Ayah(val index: Int, val surah: Int, val ayah: Int, val page: Int, val juz: Int, val hizbQuarter: Int, val text: String)

/** المصحف كله في الذاكرة كمصفوفات مضغوطة (نص وليس صور) — حوالي 1.5MB. */
class QuranData internal constructor(
    val surahs: List<SurahInfo>,
    private val sArr: IntArray,
    private val aArr: IntArray,
    private val pArr: IntArray,
    private val jArr: IntArray,
    private val hArr: IntArray,
    private val texts: Array<String>,
) {
    val ayahCount: Int get() = texts.size
    private val surahStart = IntArray(115)
    private val pageStart = IntArray(606)
    private val juzStartIdx = IntArray(31)
    @Volatile private var normalized: Array<String>? = null

    init {
        var lastS = 0; var lastP = 0; var lastJ = 0
        for (i in texts.indices) {
            if (sArr[i] != lastS) { surahStart[sArr[i]] = i; lastS = sArr[i] }
            if (pArr[i] != lastP) { for (p in lastP + 1..pArr[i]) pageStart[p] = i; lastP = pArr[i] }
            if (jArr[i] != lastJ) { juzStartIdx[jArr[i]] = i; lastJ = jArr[i] }
        }
        surahStart[0] = 0
        pageStart[605] = texts.size
    }

    fun ayahAt(i: Int) = Ayah(i, sArr[i], aArr[i], pArr[i], jArr[i], hArr[i], texts[i])
    fun indexOf(surah: Int, ayah: Int): Int = (surahStart[surah.coerceIn(1, 114)] + ayah - 1).coerceIn(0, texts.size - 1)
    fun ayah(surah: Int, ayah: Int) = ayahAt(indexOf(surah, ayah))
    fun pageRange(page: Int): IntRange = pageStart[page.coerceIn(1, 604)] until pageStart[page.coerceIn(1, 604) + 1]
    fun pageAyahs(page: Int): List<Ayah> = pageRange(page).map { ayahAt(it) }
    fun pageOf(surah: Int, ayah: Int) = pArr[indexOf(surah, ayah)]
    fun juzStartPage(juz: Int) = pArr[juzStartIdx[juz.coerceIn(1, 30)]]
    fun juzStart(juz: Int) = ayahAt(juzStartIdx[juz.coerceIn(1, 30)])
    fun surah(n: Int) = surahs[(n - 1).coerceIn(0, 113)]
    fun surahsOnPage(page: Int): List<Int> = pageRange(page).map { sArr[it] }.distinct()
    fun pageInfo(page: Int): Triple<Int, Int, Int> { // juz, hizb, surah
        val i = pageStart[page.coerceIn(1, 604)]
        return Triple(jArr[i], (hArr[i] - 1) / 4 + 1, sArr[i])
    }

    fun search(query: String, limit: Int = 60): List<Ayah> {
        val q = normalize(query).trim()
        if (q.length < 2) return emptyList()
        val norm = normalized ?: Array(texts.size) { normalize(texts[it]) }.also { normalized = it }
        val out = ArrayList<Ayah>()
        for (i in norm.indices) {
            if (norm[i].contains(q)) { out.add(ayahAt(i)); if (out.size >= limit) break }
        }
        return out
    }

    fun searchSurahs(query: String): List<SurahInfo> {
        val q = normalize(query).trim()
        if (q.isEmpty()) return emptyList()
        return surahs.filter { normalize(it.name).contains(q) || it.number.toString() == q }
    }

    companion object {
        fun normalize(s: String): String {
            val sb = StringBuilder(s.length)
            for (c in s) {
                val code = c.code
                if (code in 0x0610..0x061A || code in 0x064B..0x065F || code == 0x0670 || code in 0x06D6..0x06ED || code == 0x0640) continue
                sb.append(
                    when (c) {
                        'ٱ', 'أ', 'إ', 'آ' -> 'ا'
                        'ى' -> 'ي'
                        'ة' -> 'ه'
                        'ؤ' -> 'و'
                        'ئ' -> 'ي'
                        else -> c
                    }
                )
            }
            return sb.toString()
        }
    }
}

object Quran {
    private val mutex = Mutex()
    @Volatile var data: QuranData? = null
        private set

    val plainNames = listOf(
        "الفاتحة", "البقرة", "آل عمران", "النساء", "المائدة", "الأنعام", "الأعراف", "الأنفال", "التوبة", "يونس",
        "هود", "يوسف", "الرعد", "إبراهيم", "الحجر", "النحل", "الإسراء", "الكهف", "مريم", "طه",
        "الأنبياء", "الحج", "المؤمنون", "النور", "الفرقان", "الشعراء", "النمل", "القصص", "العنكبوت", "الروم",
        "لقمان", "السجدة", "الأحزاب", "سبأ", "فاطر", "يس", "الصافات", "ص", "الزمر", "غافر",
        "فصلت", "الشورى", "الزخرف", "الدخان", "الجاثية", "الأحقاف", "محمد", "الفتح", "الحجرات", "ق",
        "الذاريات", "الطور", "النجم", "القمر", "الرحمن", "الواقعة", "الحديد", "المجادلة", "الحشر", "الممتحنة",
        "الصف", "الجمعة", "المنافقون", "التغابن", "الطلاق", "التحريم", "الملك", "القلم", "الحاقة", "المعارج",
        "نوح", "الجن", "المزمل", "المدثر", "القيامة", "الإنسان", "المرسلات", "النبأ", "النازعات", "عبس",
        "التكوير", "الانفطار", "المطففين", "الانشقاق", "البروج", "الطارق", "الأعلى", "الغاشية", "الفجر", "البلد",
        "الشمس", "الليل", "الضحى", "الشرح", "التين", "العلق", "القدر", "البينة", "الزلزلة", "العاديات",
        "القارعة", "التكاثر", "العصر", "الهمزة", "الفيل", "قريش", "الماعون", "الكوثر", "الكافرون", "النصر",
        "المسد", "الإخلاص", "الفلق", "الناس"
    )

    /** آيات السكينة والطمأنينة — تُقرأ نصوصها من ملف المصحف نفسه، مش مكتوبة يدويًا. */
    val sakinaRefs: List<Pair<Int, Int>> = listOf(
        13 to 28, 48 to 4, 9 to 40, 48 to 18, 48 to 26, 2 to 248, 9 to 26, 94 to 5, 94 to 6, 65 to 3,
        2 to 286, 39 to 53, 3 to 139, 2 to 152, 2 to 186, 20 to 46, 3 to 173, 8 to 10, 12 to 87, 93 to 3,
        93 to 5, 40 to 60, 2 to 153, 65 to 2, 29 to 69, 9 to 51, 16 to 97, 57 to 23, 89 to 27, 89 to 28
    )

    fun bismillah(d: QuranData): String = d.ayah(1, 1).text

    suspend fun load(ctx: Context): QuranData? {
        data?.let { return it }
        return mutex.withLock {
            data?.let { return@withLock it }
            withContext(Dispatchers.IO) {
                runCatching {
                    val am = ctx.assets
                    val meta = am.open("quran/surahs.tsv").bufferedReader(Charsets.UTF_8).readLines().filter { it.isNotBlank() }
                    val lines = am.open("quran/ayahs.tsv").bufferedReader(Charsets.UTF_8).readLines().filter { it.isNotBlank() }
                    val n = lines.size
                    val s = IntArray(n); val a = IntArray(n); val p = IntArray(n); val j = IntArray(n); val h = IntArray(n)
                    val t = Array(n) { "" }
                    lines.forEachIndexed { i, line ->
                        val f = line.split('\t', limit = 6)
                        s[i] = f[0].toInt(); a[i] = f[1].toInt(); p[i] = f[2].toInt(); j[i] = f[3].toInt(); h[i] = f[4].toInt(); t[i] = f[5]
                    }
                    val surahs = meta.map { line ->
                        val f = line.split('\t')
                        val num = f[0].toInt()
                        SurahInfo(num, plainNames[num - 1], f[1], f[2].startsWith("Mec"), f[3].toInt(), f[4].toInt())
                    }
                    QuranData(surahs, s, a, p, j, h, t)
                }.getOrNull()
            }?.also { data = it }
        }
    }
}

/** أرقام عربية هندية لأرقام الآيات جوه المصحف فقط. */
fun Int.toArabicIndic(): String {
    val digits = "٠١٢٣٤٥٦٧٨٩"
    return toString().map { if (it.isDigit()) digits[it - '0'] else it }.joinToString("")
}

fun ayahMark(n: Int): String = "\uFD3F" + n.toArabicIndic() + "\uFD3E"
