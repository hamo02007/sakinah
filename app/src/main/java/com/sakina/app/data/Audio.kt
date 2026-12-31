package com.sakina.app.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

object Net {
    fun online(ctx: Context): Boolean {
        val cm = ctx.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun open(url: String, timeoutMs: Int = 20_000): HttpURLConnection {
        var current = url
        repeat(6) {
            val c = (URL(current).openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs; readTimeout = timeoutMs
                instanceFollowRedirects = false
                setRequestProperty("User-Agent", "Sakina-Android")
            }
            val code = c.responseCode
            if (code in 300..399) {
                val loc = c.getHeaderField("Location") ?: return c
                current = URL(URL(current), loc).toString()
                c.disconnect()
            } else return c
        }
        throw IllegalStateException("too many redirects")
    }

    fun text(url: String): String = open(url).let { c ->
        try { if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}"); c.inputStream.bufferedReader().readText() } finally { c.disconnect() }
    }

    /** تحميل لملف مؤقت ثم نقل — مع تقدم 0..1. */
    fun download(url: String, dest: File, onProgress: (Float) -> Unit = {}): Boolean {
        val tmp = File(dest.parentFile, dest.name + ".part")
        val c = open(url, 30_000)
        try {
            if (c.responseCode !in 200..299) return false
            val total = c.contentLengthLong
            dest.parentFile?.mkdirs()
            c.inputStream.use { input ->
                tmp.outputStream().use { out ->
                    val buf = ByteArray(32 * 1024); var read: Int; var sum = 0L
                    while (input.read(buf).also { read = it } >= 0) {
                        out.write(buf, 0, read); sum += read
                        if (total > 0) onProgress((sum.toFloat() / total).coerceIn(0f, 1f))
                    }
                }
            }
            return tmp.renameTo(dest)
        } finally { c.disconnect(); if (tmp.exists()) tmp.delete() }
    }
}

sealed interface SoundSource {
    data class Archive(val identifier: String) : SoundSource
    data class Direct(val url: String) : SoundSource
}

data class AdhanSound(
    val id: String,
    val name: String,
    val assetPath: String? = null,
    val sources: List<SoundSource> = emptyList(),
    val customUri: String? = null,
)

enum class SoundState { Ready, Downloadable, Custom, Unavailable }

object AdhanLibrary {
    const val DEFAULT_ID = "islam_sobhy"
    const val SYSTEM_ID = "system"

    val builtIn = listOf(
        AdhanSound("islam_sobhy", "إسلام صبحي", "adhan/islam_sobhy.mp3", listOf(SoundSource.Archive("203.-mp-3"))),
        AdhanSound(
            "abdulbasit", "عبد الباسط عبد الصمد", "adhan/abdulbasit.mp3",
            listOf(
                SoundSource.Archive("6Janop"),
                SoundSource.Direct(
                    "https://raw.githubusercontent.com/Kiwifu/adhan-mp3/main/" +
                        URLEncoder.encode("Abdulbasit_Abdusamad_1_-_Egypt_ (عبد_الباسط_عبد_الصمد_-_مصر).mp3", "UTF-8").replace("+", "%20")
                )
            )
        ),
        // ماهر المعيقلي: ما لقيتش تسجيل أذان بمصدر تحميل مباشر موثوق — متاح عن طريق «أضف صوت».
        AdhanSound("maher", "ماهر المعيقلي", null, emptyList()),
    )

    fun custom(ctx: Context): List<AdhanSound> {
        val raw = SettingsStore.get(ctx).getString("custom_sounds", "[]") ?: "[]"
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                AdhanSound(o.getString("id"), o.getString("name"), customUri = o.getString("uri"))
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustom(ctx: Context, list: List<AdhanSound>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("id", it.id).put("name", it.name).put("uri", it.customUri)) }
        SettingsStore.get(ctx).putString("custom_sounds", arr.toString())
    }

    fun all(ctx: Context) = builtIn + custom(ctx)
    fun find(ctx: Context, id: String) = all(ctx).firstOrNull { it.id == id }

    fun downloadedFile(ctx: Context, id: String) = File(ctx.filesDir, "adhan/$id.mp3")

    fun hasAsset(ctx: Context, path: String?): Boolean =
        path != null && runCatching { ctx.assets.openFd(path).use { it.length > 0 } }.getOrDefault(false)

    fun sizeBytes(ctx: Context, s: AdhanSound): Long = when {
        hasAsset(ctx, s.assetPath) -> runCatching { ctx.assets.openFd(s.assetPath!!).use { it.length } }.getOrDefault(0L)
        downloadedFile(ctx, s.id).exists() -> downloadedFile(ctx, s.id).length()
        else -> 0L
    }

    fun state(ctx: Context, s: AdhanSound): SoundState = when {
        s.customUri != null -> SoundState.Custom
        hasAsset(ctx, s.assetPath) || downloadedFile(ctx, s.id).exists() -> SoundState.Ready
        s.sources.isNotEmpty() -> SoundState.Downloadable
        else -> SoundState.Unavailable
    }

    private fun resolve(src: SoundSource): String = when (src) {
        is SoundSource.Direct -> src.url
        is SoundSource.Archive -> {
            val meta = JSONObject(Net.text("https://archive.org/metadata/${src.identifier}"))
            val files = meta.getJSONArray("files")
            var name: String? = null
            for (i in 0 until files.length()) {
                val n = files.getJSONObject(i).optString("name")
                if (n.lowercase().endsWith(".mp3")) { name = n; break }
            }
            requireNotNull(name) { "no mp3" }
            "https://archive.org/download/${src.identifier}/" + URLEncoder.encode(name, "UTF-8").replace("+", "%20")
        }
    }

    private fun looksLikeMp3(f: File): Boolean = runCatching {
        if (f.length() < 200_000) return false
        val h = ByteArray(3); f.inputStream().use { it.read(h) }
        (h[0] == 'I'.code.toByte() && h[1] == 'D'.code.toByte() && h[2] == '3'.code.toByte()) ||
            (h[0] == 0xFF.toByte() && (h[1].toInt() and 0xE0) == 0xE0)
    }.getOrDefault(false)

    /** بيجرّب المصادر بالترتيب لحد ما ملف صوتي سليم يتحمّل. */
    suspend fun download(ctx: Context, s: AdhanSound, onProgress: (Float) -> Unit): Boolean = withContext(Dispatchers.IO) {
        val dest = downloadedFile(ctx, s.id)
        for (src in s.sources) {
            val ok = runCatching { Net.download(resolve(src), dest, onProgress) && looksLikeMp3(dest) }.getOrDefault(false)
            if (ok) return@withContext true
            dest.delete()
        }
        false
    }

    /** يتأكد إن الملف المضاف صوت فعلاً قبل ما يتقبل. */
    fun validateAudio(ctx: Context, uri: Uri): Boolean = runCatching {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(ctx, uri)
            (r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L) > 0L
        } finally { r.release() }
    }.getOrDefault(false)
}

data class Reciter(val id: String, val name: String, val everyAyahFolder: String? = null, val surahServer: String? = null, val apiMatch: String? = null)

object Reciters {
    /** تلاوة آية بآية للقارئ (تظليل الآية وتقليب الصفحة). */
    val ayahReciters = listOf(
        Reciter("alafasy", "مشاري العفاسي", everyAyahFolder = "Alafasy_128kbps"),
        Reciter("husary", "محمود خليل الحصري", everyAyahFolder = "Husary_128kbps"),
        Reciter("minshawi", "محمد صديق المنشاوي", everyAyahFolder = "Minshawy_Murattal_128kbps"),
        Reciter("basit", "عبد الباسط عبد الصمد", everyAyahFolder = "Abdul_Basit_Murattal_192kbps"),
        Reciter("maher", "ماهر المعيقلي", everyAyahFolder = "MaherAlMuaiqly128kbps"),
    )

    fun ayahUrl(r: Reciter, surah: Int, ayah: Int): String =
        "https://everyayah.com/data/${r.everyAyahFolder}/" + pad3(surah) + pad3(ayah) + ".mp3"

    /** تلاوات كاملة بالسورة (تبويب الاستماع). */
    val surahReciters = listOf(
        Reciter("afs", "مشاري راشد العفاسي", surahServer = "https://server8.mp3quran.net/afs/", apiMatch = "العفاسي"),
        Reciter("basit", "عبد الباسط عبد الصمد", surahServer = "https://server7.mp3quran.net/basit/", apiMatch = "عبدالباسط"),
        Reciter("husr", "محمود خليل الحصري", surahServer = "https://server13.mp3quran.net/husr/", apiMatch = "الحصري"),
        Reciter("minsh", "محمد صديق المنشاوي", surahServer = "https://server10.mp3quran.net/minsh/", apiMatch = "المنشاوي"),
        Reciter("maher", "ماهر المعيقلي", surahServer = "https://server12.mp3quran.net/maher/", apiMatch = "ماهر المعيقلي"),
        Reciter("yasser", "ياسر الدوسري", surahServer = "https://server11.mp3quran.net/yasser/", apiMatch = "ياسر الدوسري"),
    )

    @Volatile private var resolvedServers: Map<String, String> = emptyMap()

    /** بيحدّث روابط السيرفرات من واجهة mp3quran الرسمية لو النت متاح، وإلا بيستخدم الروابط الثابتة. */
    suspend fun refreshServers() = withContext(Dispatchers.IO) {
        runCatching {
            val json = JSONObject(Net.text("https://mp3quran.net/api/v3/reciters?language=ar"))
            val arr = json.getJSONArray("reciters")
            val map = HashMap<String, String>()
            for (r in surahReciters) {
                val key = r.apiMatch ?: continue
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    if (!o.optString("name").replace(" ", "").contains(key.replace(" ", ""))) continue
                    val moshaf = o.optJSONArray("moshaf") ?: continue
                    for (k in 0 until moshaf.length()) {
                        val m = moshaf.getJSONObject(k)
                        if (m.optInt("surah_total") == 114 && m.optString("name").contains("حفص")) {
                            map[r.id] = m.optString("server"); break
                        }
                    }
                    if (map.containsKey(r.id)) break
                }
            }
            if (map.isNotEmpty()) resolvedServers = map
        }
    }

    fun surahUrl(r: Reciter, surah: Int): String {
        val base = (resolvedServers[r.id] ?: r.surahServer!!).let { if (it.endsWith("/")) it else "$it/" }
        return base + pad3(surah) + ".mp3"
    }

    fun localSurahFile(ctx: Context, r: Reciter, surah: Int) = File(ctx.filesDir, "recitations/${r.id}/" + pad3(surah) + ".mp3")
}

data class Station(val id: String, val name: String, val url: String, val apiMatch: String? = null)

object Radio {
    val stations = listOf(
        Station("cairo", "إذاعة القرآن الكريم من القاهرة", "https://stream.radiojar.com/8s5u5tpdtwzuv"),
        Station("afasy", "إذاعة مشاري راشد العفاسي", "https://backup.qurango.net/radio/mishary_alafasi", apiMatch = "العفاسي"),
    )
    @Volatile private var resolved: Map<String, String> = emptyMap()

    suspend fun refresh() = withContext(Dispatchers.IO) {
        runCatching {
            val arr = JSONObject(Net.text("https://mp3quran.net/api/v3/radios?language=ar")).getJSONArray("radios")
            val map = HashMap<String, String>()
            for (s in stations) {
                val key = s.apiMatch ?: continue
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    if (o.optString("name").contains(key)) { map[s.id] = o.optString("url"); break }
                }
            }
            if (map.isNotEmpty()) resolved = map
        }
    }

    fun url(s: Station) = resolved[s.id]?.takeIf { it.startsWith("http") } ?: s.url
}

fun pad3(n: Int): String = n.toString().padStart(3, '0')
