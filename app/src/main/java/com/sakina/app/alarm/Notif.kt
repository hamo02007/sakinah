package com.sakina.app.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import com.sakina.app.R

object Notif {
    const val CH_ADHAN = "adhan_v1"
    const val CH_PRE = "pre_v1"
    const val CH_DHIKR = "dhikr_v1"
    const val CH_SALAWAT = "salawat_v1"
    const val CH_WIRD = "wird_v1"

    const val ID_ADHAN = 1001
    const val ID_PRE = 1002
    const val ID_DHIKR = 1003
    const val ID_SALAWAT = 1004
    const val ID_WIRD = 1005

    fun createChannels(ctx: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        nm.createNotificationChannel(NotificationChannel(CH_ADHAN, ctx.getString(R.string.ch_adhan), NotificationManager.IMPORTANCE_HIGH).apply {
            setSound(null, null); enableVibration(false); lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        })
        nm.createNotificationChannel(NotificationChannel(CH_PRE, ctx.getString(R.string.ch_pre), NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(NotificationChannel(CH_DHIKR, ctx.getString(R.string.ch_dhikr), NotificationManager.IMPORTANCE_DEFAULT).apply { setSound(null, null) })
        nm.createNotificationChannel(NotificationChannel(CH_SALAWAT, ctx.getString(R.string.ch_salawat), NotificationManager.IMPORTANCE_DEFAULT).apply { setSound(null, null) })
        nm.createNotificationChannel(NotificationChannel(CH_WIRD, ctx.getString(R.string.ch_wird), NotificationManager.IMPORTANCE_DEFAULT))
    }
}
