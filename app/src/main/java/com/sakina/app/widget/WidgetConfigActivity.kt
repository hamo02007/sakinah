package com.sakina.app.widget

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.sakina.app.data.SettingsStore
import com.sakina.app.data.ThemeMode
import com.sakina.app.ui.LocalBottomPad
import com.sakina.app.ui.screens.WidgetSettingsScreen
import com.sakina.app.ui.theme.Fonts
import com.sakina.app.ui.theme.Perf
import com.sakina.app.ui.theme.SakinaTheme
import com.sakina.app.ui.theme.Sk

/** S12 إعداد ويدجت الآية — بيفتح من الشاشة الرئيسية لما تضيف الويدجت أو تعدّله. */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Fonts.init(this)
        val id = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        setResult(RESULT_OK, result)
        val s = SettingsStore.get(this).value
        setContent {
            SakinaTheme(s.theme != ThemeMode.Light, Perf.resolve(this, s.perf), s.reducedMotion) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, LocalBottomPad provides androidx.compose.ui.unit.Dp(24f)) {
                    Box(Modifier.fillMaxSize().background(Sk.c.canvas).statusBarsPadding()) {
                        WidgetSettingsScreen(onDone = {
                            Widgets.refreshAll(this@WidgetConfigActivity)
                            setResult(RESULT_OK, result); finish()
                        })
                    }
                }
            }
        }
    }
}
