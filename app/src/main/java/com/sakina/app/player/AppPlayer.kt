package com.sakina.app.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class PlayKind { None, Radio, Surah, Ayahs }

data class NowPlaying(
    val kind: PlayKind = PlayKind.None,
    val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val error: String? = null,
    val currentAyah: Pair<Int, Int>? = null,
)

/** مشغّل واحد للتطبيق كله (راديو، سور، تلاوة آية بآية) — بيشتغل في الخلفية عن طريق MediaSessionService. */
object AppPlayer {
    private var exo: ExoPlayer? = null
    private val _state = MutableStateFlow(NowPlaying())
    val state: StateFlow<NowPlaying> = _state.asStateFlow()
    private var controllerFuture: ListenableFuture<MediaController>? = null

    fun player(ctx: Context): ExoPlayer = exo ?: ExoPlayer.Builder(ctx.applicationContext)
        .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(), true)
        .setHandleAudioBecomingNoisy(true)
        .build().also { p ->
            exo = p
            p.addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) { _state.value = _state.value.copy(playing = isPlaying, error = if (isPlaying) null else _state.value.error) }
                override fun onPlaybackStateChanged(st: Int) {
                    _state.value = _state.value.copy(buffering = st == Player.STATE_BUFFERING)
                    if (st == Player.STATE_ENDED && _state.value.kind == PlayKind.Ayahs) _state.value = _state.value.copy(currentAyah = null, playing = false)
                }
                override fun onPlayerError(error: PlaybackException) {
                    _state.value = _state.value.copy(playing = false, buffering = false, error = "تعذّر التشغيل")
                }
                override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                    val id = mediaItem?.mediaId ?: return
                    if (_state.value.kind == PlayKind.Ayahs) {
                        val parts = id.split(':')
                        if (parts.size >= 2) _state.value = _state.value.copy(currentAyah = parts[0].toInt() to parts[1].toInt())
                    }
                }
            })
        }

    /** ربط خدمة الجلسة عشان التشغيل يكمّل في الخلفية مع إشعار تحكم. */
    fun connect(ctx: Context) {
        if (controllerFuture != null) return
        val token = SessionToken(ctx, ComponentName(ctx, PlaybackService::class.java))
        controllerFuture = MediaController.Builder(ctx, token).buildAsync()
    }

    private fun item(id: String, uri: String, title: String, artist: String) = MediaItem.Builder()
        .setMediaId(id).setUri(Uri.parse(uri))
        .setMediaMetadata(MediaMetadata.Builder().setTitle(title).setArtist(artist).build())
        .build()

    fun playRadio(ctx: Context, id: String, url: String, title: String) {
        connect(ctx)
        val p = player(ctx)
        _state.value = NowPlaying(PlayKind.Radio, id, title, "بث مباشر", buffering = true)
        p.setMediaItem(item(id, url, title, "سكينة · راديو"))
        p.repeatMode = Player.REPEAT_MODE_OFF
        p.prepare(); p.play()
    }

    fun playSurah(ctx: Context, id: String, uri: String, title: String, reciter: String) {
        connect(ctx)
        val p = player(ctx)
        _state.value = NowPlaying(PlayKind.Surah, id, title, reciter, buffering = true)
        p.setMediaItem(item(id, uri, title, reciter))
        p.repeatMode = Player.REPEAT_MODE_OFF
        p.prepare(); p.play()
    }

    /** تلاوة آية بآية مع تكرار كل آية [repeat] مرة — الـ mediaId = "سورة:آية:رقم". */
    fun playAyahs(ctx: Context, ayahs: List<Pair<Int, Int>>, urlOf: (Int, Int) -> String, title: String, reciter: String, times: Int) {
        if (ayahs.isEmpty()) return
        connect(ctx)
        val p = player(ctx)
        val items = ArrayList<MediaItem>()
        ayahs.forEach { (s, a) -> repeat(times.coerceIn(1, 20)) { r -> items.add(item("$s:$a:$r", urlOf(s, a), title, reciter)) } }
        _state.value = NowPlaying(PlayKind.Ayahs, "ayahs", title, reciter, buffering = true, currentAyah = ayahs.first())
        p.setMediaItems(items)
        p.repeatMode = Player.REPEAT_MODE_OFF
        p.prepare(); p.play()
    }

    fun toggle(ctx: Context) { val p = player(ctx); if (p.isPlaying) p.pause() else { if (p.playbackState == Player.STATE_IDLE) p.prepare(); p.play() } }
    fun stop(ctx: Context) {
        exo?.stop(); exo?.clearMediaItems()
        _state.value = NowPlaying()
    }
    fun position(ctx: Context): Pair<Long, Long> { val p = player(ctx); return p.currentPosition to p.duration.coerceAtLeast(0) }
    fun seek(ctx: Context, ms: Long) { player(ctx).seekTo(ms) }
    fun clearError() { _state.value = _state.value.copy(error = null) }
}

class PlaybackService : MediaSessionService() {
    private var session: MediaSession? = null
    override fun onCreate() {
        super.onCreate()
        session = MediaSession.Builder(this, AppPlayer.player(this)).build()
    }
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session
    override fun onTaskRemoved(rootIntent: android.content.Intent?) {
        val p = session?.player
        if (p == null || !p.playWhenReady || p.mediaItemCount == 0) stopSelf()
    }
    override fun onDestroy() {
        session?.run { release() }
        session = null
        super.onDestroy()
    }
}
