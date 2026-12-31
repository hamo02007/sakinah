package com.sakina.app.reminder

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.sakina.app.MainActivity
import com.sakina.app.R
import com.sakina.app.alarm.Notif
import com.sakina.app.data.Adhkar
import com.sakina.app.data.Day
import com.sakina.app.data.KhatmaStore
import com.sakina.app.data.KhatmaType
import com.sakina.app.data.PrayerCalc
import com.sakina.app.data.PrayerNames
import com.sakina.app.data.ReminderPrefs
import com.sakina.app.data.SettingsStore
import java.util.Calendar
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object Reminders {
    const val KIND_DHIKR = "dhikr"
    const val KIND_SALAWAT = "salawat"
    const val KIND_WIRD = "wird"
    /** أقل مدة مسموحة في أندرويد للجدولة الدورية بـ WorkManager. */
    const val MIN_INTERVAL = 15

    fun reschedule(ctx: Context) {
        val s = SettingsStore.get(ctx).value
        val wm = WorkManager.getInstance(ctx)
        apply(wm, KIND_DHIKR, s.dhikrReminder)
        apply(wm, KIND_SALAWAT, s.salawatReminder)
        scheduleWird(ctx)
    }

    private fun apply(wm: WorkManager, kind: String, r: ReminderPrefs) {
        if (!r.enabled) { wm.cancelUniqueWork("rem_$kind"); return }
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(r.intervalMin.coerceAtLeast(MIN_INTERVAL).toLong(), TimeUnit.MINUTES)
            .setInitialDelay(r.intervalMin.coerceAtLeast(MIN_INTERVAL).toLong(), TimeUnit.MINUTES)
            .setInputData(workDataOf("kind" to kind)).build()
        wm.enqueueUniquePeriodicWork("rem_$kind", ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun scheduleWird(ctx: Context) {
        val wm = WorkManager.getInstance(ctx)
        val k = KhatmaStore.get(ctx).list.value.firstOrNull { !it.finished && it.reminderMinute >= 0 }
        if (k == null) { wm.cancelUniqueWork("rem_wird"); return }
        val now = Calendar.getInstance()
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, k.reminderMinute / 60); set(Calendar.MINUTE, k.reminderMinute % 60); set(Calendar.SECOND, 0)
            if (before(now)) add(Calendar.DAY_OF_YEAR, 1)
        }
        val req = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
            .setInitialDelay(target.timeInMillis - now.timeInMillis, TimeUnit.MILLISECONDS)
            .setInputData(workDataOf("kind" to KIND_WIRD)).build()
        wm.enqueueUniquePeriodicWork("rem_wird", ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun wirdAfterPrayer(ctx: Context) {
        val any = KhatmaStore.get(ctx).list.value.any { !it.finished && it.afterPrayer }
        if (!any) return
        val req = OneTimeWorkRequestBuilder<ReminderWorker>().setInitialDelay(20, TimeUnit.MINUTES)
            .setInputData(workDataOf("kind" to KIND_WIRD)).build()
        WorkManager.getInstance(ctx).enqueueUniqueWork("rem_wird_after", ExistingWorkPolicy.REPLACE, req)
    }

    fun canNotify(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun playSound(ctx: Context, spec: String, volume: Float) {
        val uri: Uri? = when {
            spec == "none" -> null
            spec.startsWith("file:") -> Uri.parse(spec.removePrefix("file:"))
            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
        if (uri == null) return
        runCatching {
            val mp = MediaPlayer()
            mp.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).build())
            mp.setDataSource(ctx, uri)
            mp.setVolume(volume, volume)
            mp.setOnCompletionListener { it.release() }
            mp.setOnErrorListener { p, _, _ -> p.release(); true }
            mp.prepare(); mp.start()
        }
    }
}

class ReminderWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val ctx = applicationContext
        val kind = inputData.getString("kind") ?: return Result.success()
        if (!Reminders.canNotify(ctx)) return Result.success()
        val store = SettingsStore.get(ctx)
        val s = store.value
        if (kind == Reminders.KIND_WIRD) { notifyWird(ctx); return Result.success() }
        val r = if (kind == Reminders.KIND_DHIKR) s.dhikrReminder else s.salawatReminder
        if (!r.enabled || r.items.isEmpty()) return Result.success()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val inWindow = if (r.fromHour <= r.toHour) hour in r.fromHour until r.toHour else (hour >= r.fromHour || hour < r.toHour)
        if (!inWindow) return Result.success()
        if (r.skipAtAdhan) {
            val now = System.currentTimeMillis()
            if (now < store.getLong("adhan_active_until")) return Result.success()
            if (s.hasLocation) {
                val t = PrayerCalc.today(s, now)
                if (PrayerNames.five.any { abs(t[it] - now) < 4 * 60_000L }) return Result.success()
            }
        }
        val key = "rem_idx_$kind"
        val i = store.getInt(key) % r.items.size
        store.putInt(key, i + 1)
        val text = Adhkar.shortText(r.items[i])
        val channel = if (kind == Reminders.KIND_DHIKR) Notif.CH_DHIKR else Notif.CH_SALAWAT
        val nid = if (kind == Reminders.KIND_DHIKR) Notif.ID_DHIKR else Notif.ID_SALAWAT
        val said = PendingIntent.getBroadcast(
            ctx, nid, Intent(ctx, ReminderActionReceiver::class.java).putExtra("nid", nid).putExtra("kind", kind),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val open = PendingIntent.getActivity(ctx, nid + 1, Intent(ctx, MainActivity::class.java).putExtra("tab", 3), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(R.drawable.ic_notif)
            .setSubText(if (kind == Reminders.KIND_DHIKR) "سكينة · ذكر" else "سكينة · الصلاة على النبي ﷺ")
            .setContentTitle(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open).setAutoCancel(true)
            .addAction(0, "قلتها", said)
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(nid, n) }
        Reminders.playSound(ctx, r.sound, r.volume)
        return Result.success()
    }

    private fun notifyWird(ctx: Context) {
        val ks = KhatmaStore.get(ctx)
        val k = ks.active(KhatmaType.Reading) ?: ks.active(KhatmaType.Hifz) ?: return
        val today = Day.today()
        if (k.todayDone(today) >= k.perDay) return
        val unit = if (k.type == KhatmaType.Reading) "صفحة" else "آية"
        val open = PendingIntent.getActivity(ctx, 77, Intent(ctx, MainActivity::class.java).putExtra("tab", 1), PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, Notif.CH_WIRD)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("وردك النهارده")
            .setContentText("فاضل ${k.perDay - k.todayDone(today)} $unit من «${k.title}»")
            .setContentIntent(open).setAutoCancel(true).build()
        runCatching { NotificationManagerCompat.from(ctx).notify(Notif.ID_WIRD, n) }
    }
}

class ReminderActionReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val store = SettingsStore.get(ctx)
        store.putInt("said_total", store.getInt("said_total") + 1)
        val dayKey = "said_${Day.today()}"
        store.putInt(dayKey, store.getInt(dayKey) + 1)
        NotificationManagerCompat.from(ctx).cancel(intent.getIntExtra("nid", 0))
    }
}
