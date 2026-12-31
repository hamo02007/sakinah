package com.sakina.app.alarm

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.sakina.app.R
import com.sakina.app.data.AdhanLibrary
import com.sakina.app.data.Adhkar
import com.sakina.app.data.PrayerNames
import com.sakina.app.data.SettingsStore
import com.sakina.app.data.SoundMode
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** تشغيل الأذان كخدمة أمامية + إشعار بملء الشاشة لو الموبايل مقفول. */
class AdhanService : Service() {
    private var player: MediaPlayer? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) { finish(showDua = false); return START_NOT_STICKY }
        val idx = intent?.getIntExtra(AdhanScheduler.EXTRA_INDEX, 0) ?: 0
        val at = intent?.getLongExtra(AdhanScheduler.EXTRA_AT, System.currentTimeMillis()) ?: System.currentTimeMillis()
        val notif = buildNotification(this, idx, at, playing = true)
        val type = if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        runCatching { ServiceCompat.startForeground(this, Notif.ID_ADHAN, notif, type) }.onFailure { stopSelf(); return START_NOT_STICKY }
        currentIdx = idx; currentAt = at
        play(idx)
        return START_NOT_STICKY
    }

    private fun play(idx: Int) {
        val s = SettingsStore.get(this).value
        val pref = s.prayerAlerts.getOrNull(idx)
        val am = getSystemService(AudioManager::class.java)
        val silent = am != null && am.ringerMode != AudioManager.RINGER_MODE_NORMAL
        if (s.vibrate) vibrate()
        if (silent && !s.bypassSilent) { stopAfter(8_000); return }
        val mp = MediaPlayer()
        player = mp
        try {
            mp.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build())
            val useAlert = pref?.mode == SoundMode.Alert
            val sound = if (useAlert) null else AdhanLibrary.find(this, pref?.soundId ?: AdhanLibrary.DEFAULT_ID)
            var set = false
            if (sound != null) {
                when {
                    sound.customUri != null -> runCatching { mp.setDataSource(this, Uri.parse(sound.customUri)); set = true }
                    AdhanLibrary.hasAsset(this, sound.assetPath) -> runCatching {
                        assets.openFd(sound.assetPath!!).use { fd -> mp.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length) }; set = true
                    }
                    AdhanLibrary.downloadedFile(this, sound.id).exists() -> runCatching { mp.setDataSource(AdhanLibrary.downloadedFile(this, sound.id).absolutePath); set = true }
                }
            }
            if (!set) {
                val fallback = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                mp.setDataSource(this, fallback)
                if (useAlert) mp.isLooping = false
            }
            mp.setVolume(s.adhanVolume, s.adhanVolume)
            mp.setOnCompletionListener { finish(showDua = s.duaAfterAdhan && !useAlert) }
            mp.setOnErrorListener { _, _, _ -> finish(showDua = false); true }
            mp.prepare()
            mp.start()
            if (useAlert) stopAfter(20_000)
        } catch (e: Exception) {
            finish(showDua = false)
        }
    }

    private fun stopAfter(ms: Long) {
        android.os.Handler(mainLooper).postDelayed({ finish(showDua = false) }, ms)
    }

    private fun vibrate() {
        val v = if (Build.VERSION.SDK_INT >= 31) getSystemService(android.os.VibratorManager::class.java)?.defaultVibrator
        else @Suppress("DEPRECATION") getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        runCatching {
            if (Build.VERSION.SDK_INT >= 26) v?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 400, 250, 400), -1))
            else @Suppress("DEPRECATION") v?.vibrate(longArrayOf(0, 400, 250, 400), -1)
        }
    }

    private fun finish(showDua: Boolean) {
        runCatching { player?.stop() }; runCatching { player?.release() }; player = null
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        if (showDua) {
            val n = NotificationCompat.Builder(this, Notif.CH_DHIKR)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle("دعاء بعد الأذان")
                .setContentText(Adhkar.DUA_AFTER_ADHAN)
                .setStyle(NotificationCompat.BigTextStyle().bigText(Adhkar.DUA_AFTER_ADHAN))
                .setAutoCancel(true).build()
            runCatching { getSystemService(NotificationManager::class.java)?.notify(Notif.ID_ADHAN + 50, n) }
        }
        sendBroadcast(Intent(ACTION_FINISHED).setPackage(packageName))
        stopSelf()
    }

    override fun onDestroy() { runCatching { player?.release() }; player = null; super.onDestroy() }

    companion object {
        const val ACTION_STOP = "com.sakina.app.ADHAN_STOP"
        const val ACTION_FINISHED = "com.sakina.app.ADHAN_FINISHED"
        @Volatile var currentIdx = 0
        @Volatile var currentAt = 0L

        fun stopIntent(ctx: Context) = Intent(ctx, AdhanService::class.java).setAction(ACTION_STOP)

        fun buildNotification(ctx: Context, idx: Int, at: Long, playing: Boolean): android.app.Notification {
            val time = SimpleDateFormat("HH:mm", Locale.US).format(Date(at))
            val full = PendingIntent.getActivity(
                ctx, 7, Intent(ctx, AdhanActivity::class.java).putExtra(AdhanScheduler.EXTRA_INDEX, idx).putExtra(AdhanScheduler.EXTRA_AT, at)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val stop = PendingIntent.getService(ctx, 8, stopIntent(ctx), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            return NotificationCompat.Builder(ctx, Notif.CH_ADHAN)
                .setSmallIcon(R.drawable.ic_notif)
                .setContentTitle("حان الآن موعد ${PrayerNames.all[idx]}")
                .setContentText("\u2066$time\u2069 · سكينة")
                .setPriority(NotificationCompat.PRIORITY_MAX)
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setFullScreenIntent(full, true)
                .setContentIntent(full)
                .setOngoing(playing)
                .addAction(0, "إيقاف", stop)
                .setDeleteIntent(stop)
                .build()
        }
    }
}
