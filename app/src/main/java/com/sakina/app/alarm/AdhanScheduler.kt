package com.sakina.app.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sakina.app.MainActivity
import com.sakina.app.data.PrayerCalc
import com.sakina.app.data.SettingsStore
import com.sakina.app.data.SoundMode

object AdhanScheduler {
    const val ACTION_ADHAN = "com.sakina.app.ADHAN"
    const val ACTION_PRE = "com.sakina.app.PRE_ADHAN"
    const val ACTION_SNOOZE = "com.sakina.app.PRE_SNOOZE"
    const val EXTRA_INDEX = "idx"
    const val EXTRA_AT = "at"

    fun canExact(ctx: Context): Boolean {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return false
        return Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
    }

    private fun pi(ctx: Context, action: String, idx: Int, at: Long, code: Int): PendingIntent {
        val i = Intent(ctx, AdhanReceiver::class.java).setAction(action).putExtra(EXTRA_INDEX, idx).putExtra(EXTRA_AT, at)
        return PendingIntent.getBroadcast(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun set(ctx: Context, at: Long, op: PendingIntent) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        if (canExact(ctx)) {
            val show = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            runCatching { am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), op) }
                .onFailure { am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, op) }
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, op)
        }
    }

    /** بيجدول الأذان والتنبيه المسبق لأقرب موعد قادم لكل صلاة. */
    fun scheduleAll(ctx: Context) {
        val s = SettingsStore.get(ctx).value
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        for (i in 0 until 6) { am.cancel(pi(ctx, ACTION_ADHAN, i, 0, i)); am.cancel(pi(ctx, ACTION_PRE, i, 0, 10 + i)) }
        if (!s.hasLocation) return
        val now = System.currentTimeMillis()
        val today = PrayerCalc.today(s, now)
        val tomorrow = PrayerCalc.tomorrow(s, now)
        for (i in 0 until 6) {
            val pref = s.prayerAlerts[i]
            if (pref.mode == SoundMode.Silent) continue
            val at = if (today[i] > now + 1000) today[i] else tomorrow[i]
            set(ctx, at, pi(ctx, ACTION_ADHAN, i, at, i))
            if (s.preAdhanMin > 0 && i != 1) {
                val pre = at - s.preAdhanMin * 60_000L
                if (pre > now) set(ctx, pre, pi(ctx, ACTION_PRE, i, at, 10 + i))
            }
        }
    }

    fun snoozePre(ctx: Context, idx: Int, prayerAt: Long) {
        val at = System.currentTimeMillis() + 5 * 60_000L
        if (at < prayerAt) set(ctx, at, pi(ctx, ACTION_PRE, idx, prayerAt, 20 + idx))
    }
}
