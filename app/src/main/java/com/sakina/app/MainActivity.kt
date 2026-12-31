package com.sakina.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.sakina.app.data.Quran
import com.sakina.app.data.Radio
import com.sakina.app.data.Reciters
import com.sakina.app.data.SettingsStore
import com.sakina.app.data.ThemeMode
import com.sakina.app.player.AppPlayer
import com.sakina.app.ui.AppShell
import com.sakina.app.ui.AppState
import com.sakina.app.ui.Route
import com.sakina.app.ui.theme.Fonts
import com.sakina.app.ui.theme.Perf
import com.sakina.app.ui.theme.SakinaTheme
import com.sakina.app.widget.Widgets
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val app = AppState()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Fonts.init(this)
        val store = SettingsStore.get(this)
        applyBars(store.value.theme)
        handleIntent(intent)
        lifecycleScope.launch { Quran.load(this@MainActivity); Widgets.refreshAll(this@MainActivity) }
        lifecycleScope.launch { Reciters.refreshServers(); Radio.refresh() }
        setContent {
            val s by store.state.collectAsStateWithLifecycle()
            val sysDark = androidx.compose.foundation.isSystemInDarkTheme()
            val dark = when (s.theme) { ThemeMode.Dark -> true; ThemeMode.Light -> false; ThemeMode.System -> sysDark }
            val tier = remember(s.perf) { Perf.resolve(this, s.perf) }
            LaunchedEffect(dark) { applyBars(if (dark) ThemeMode.Dark else ThemeMode.Light) }
            SakinaTheme(dark, tier, s.reducedMotion) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { AppShell(app) }
            }
        }
    }

    private fun applyBars(theme: ThemeMode) {
        val dark = theme != ThemeMode.Light
        enableEdgeToEdge(
            statusBarStyle = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT) else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = if (dark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT) else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(i: Intent?) {
        i ?: return
        if (i.hasExtra("tab")) app.selectTab(i.getIntExtra("tab", 0).coerceIn(0, 4))
        val page = i.getIntExtra("page", 0)
        if (page in 1..604) app.push(Route.Reader(page))
        i.removeExtra("tab"); i.removeExtra("page")
    }

    override fun onStart() {
        super.onStart()
        AppPlayer.connect(this)
    }
}
