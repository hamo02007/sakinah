package com.sakina.app.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.sakina.app.data.PrayerNames
import com.sakina.app.data.SettingsStore
import com.sakina.app.data.ThemeMode
import com.sakina.app.ui.components.Badge
import com.sakina.app.ui.components.PrimaryButton
import com.sakina.app.ui.components.Txt
import com.sakina.app.ui.components.iso
import com.sakina.app.ui.theme.Fonts
import com.sakina.app.ui.theme.Perf
import com.sakina.app.ui.theme.SakinaTheme
import com.sakina.app.ui.theme.Sk
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** شاشة الأذان بملء الشاشة: زجاج Z4 فوق Scrim ‎.68. */
class AdhanActivity : ComponentActivity() {
    private val finished = object : BroadcastReceiver() { override fun onReceive(c: Context?, i: Intent?) = finish() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        ContextCompat.registerReceiver(this, finished, IntentFilter(AdhanService.ACTION_FINISHED), ContextCompat.RECEIVER_NOT_EXPORTED)
        Fonts.init(this)
        val idx = intent.getIntExtra(AdhanScheduler.EXTRA_INDEX, AdhanService.currentIdx)
        val at = intent.getLongExtra(AdhanScheduler.EXTRA_AT, AdhanService.currentAt)
        val s = SettingsStore.get(this).value
        val dark = s.theme != ThemeMode.Light
        val tier = Perf.resolve(this, s.perf)
        setContent {
            SakinaTheme(dark, tier, s.reducedMotion) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val c = Sk.c
                    Box(Modifier.fillMaxSize().background(c.scrim.copy(alpha = .68f)), contentAlignment = Alignment.Center) {
                        Column(
                            Modifier.padding(24.dp).widthIn(max = 380.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(c.z4)
                                .border(1.dp, c.rimBrush, RoundedCornerShape(28.dp)).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Badge("mosque", c.accentText, size = 64.dp, iconSize = 32.dp, filled = true)
                            Spacer(Modifier.height(4.dp))
                            Txt("حان الآن موعد", Sk.t.subhead, c.t2, align = TextAlign.Center)
                            Txt(PrayerNames.all.getOrElse(idx) { "" }, Sk.t.title1, c.t1, align = TextAlign.Center)
                            Txt(iso(SimpleDateFormat("HH:mm", Locale.US).format(Date(if (at > 0) at else System.currentTimeMillis()))), Sk.t.displayHero, c.accentText, align = TextAlign.Center)
                            Spacer(Modifier.height(8.dp))
                            PrimaryButton("إيقاف", Modifier.fillMaxWidth()) {
                                startService(AdhanService.stopIntent(this@AdhanActivity)); finish()
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onDestroy() { runCatching { unregisterReceiver(finished) }; super.onDestroy() }
}
