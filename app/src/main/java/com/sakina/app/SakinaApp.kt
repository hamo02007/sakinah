package com.sakina.app

import android.app.Application
import com.sakina.app.alarm.AdhanScheduler
import com.sakina.app.alarm.Notif
import com.sakina.app.reminder.Reminders
import com.sakina.app.ui.theme.Fonts
import com.sakina.app.widget.Widgets

class SakinaApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Notif.createChannels(this)
        Fonts.init(this)
        AdhanScheduler.scheduleAll(this)
        Reminders.reschedule(this)
        Widgets.schedule(this)
    }
}
