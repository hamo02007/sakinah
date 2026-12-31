package com.sakina.app.alarm

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sakina.app.MainActivity
import com.sakina.app.R
import com.sakina.app.data.PrayerNames
import com.sakina.app.data.SettingsStore
import com.sakina.app.data.SoundMode
import com.sakina.app.widget.Widgets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AdhanReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val idx = intent.getIntExtra(AdhanScheduler.EXTRA_INDEX, 0)
        val at = intent.getLongExtra(AdhanScheduler.EXTRA_AT, System.currentTimeMillis())
        val s = SettingsStore.get(ctx).value
        when (intent.action) {
            AdhanScheduler.ACTION_ADHAN -> {
                val mode = s.prayerAlerts.getOrNull(idx)?.mode ?: SoundMode.Silent
                SettingsStore.get(ctx).putLong("adhan_active_until", System.currentTimeMillis() + 6 * 60_000L)
                if (mode != SoundMode.Silent) {
                    val svc = Intent(ctx, AdhanService::class.java).putExtra(AdhanScheduler.EXTRA_INDEX, idx).putExtra(AdhanScheduler.EXTRA_AT, at)
                    runCatching { ContextCompat.startForegroundService(ctx, svc) }
                }
                AdhanScheduler.scheduleAll(ctx)
                if (idx != 1) com.sakina.app.reminder.Reminders.wirdAfterPrayer(ctx)
                Widgets.refreshAll(ctx)
            }
            AdhanScheduler.ACTION_PRE, AdhanScheduler.ACTION_SNOOZE -> {
                if (intent.action == AdhanScheduler.ACTION_SNOOZE) {
                    NotificationManagerCompat.from(ctx).cancel(Notif.ID_PRE)
                    AdhanScheduler.snoozePre(ctx, idx, at); return
                }
                notifyPre(ctx, idx, at)
            }
        }
    }

    private fun notifyPre(ctx: Context, idx: Int, at: Long) {
        if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val mins = ((at - System.currentTimeMillis()) / 60_000L).coerceAtLeast(1)
        val time = SimpleDateFormat("HH:mm", Locale.US).format(Date(at))
        val open = PendingIntent.getActivity(ctx, 3, Intent(ctx, MainActivity::class.java).putExtra("tab", 2), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val snooze = PendingIntent.getBroadcast(
            ctx, 40 + idx,
            Intent(ctx, AdhanReceiver::class.java).setAction(AdhanScheduler.ACTION_SNOOZE).putExtra(AdhanScheduler.EXTRA_INDEX, idx).putExtra(AdhanScheduler.EXTRA_AT, at),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = NotificationCompat.Builder(ctx, Notif.CH_PRE)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("${PrayerNames.all[idx]} بعد $mins دقيقة")
            .setContentText("الأذان الساعة \u2066$time\u2069")
            .setContentIntent(open).setAutoCancel(true)
            .addAction(0, "تأجيل 5 د", snooze)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        runCatching { NotificationManagerCompat.from(ctx).notify(Notif.ID_PRE, n) }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        AdhanScheduler.scheduleAll(ctx)
        com.sakina.app.reminder.Reminders.reschedule(ctx)
        Widgets.schedule(ctx)
        Widgets.refreshAll(ctx)
    }
}
