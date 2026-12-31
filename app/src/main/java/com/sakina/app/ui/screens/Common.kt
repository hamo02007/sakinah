package com.sakina.app.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import com.sakina.app.alarm.AdhanScheduler
import com.sakina.app.data.Cities
import com.sakina.app.data.SettingsStore
import com.sakina.app.widget.Widgets
import kotlinx.coroutines.delay

@Composable
fun rememberNow(periodMs: Long = 1000L): Long {
    val v by produceState(System.currentTimeMillis(), periodMs) {
        while (true) { value = System.currentTimeMillis(); delay(periodMs - (value % periodMs).coerceAtMost(periodMs - 1)) }
    }
    return v
}

fun applyLocation(ctx: Context, name: String, lat: Double, lng: Double) {
    SettingsStore.get(ctx).update { it.copy(cityName = name, lat = lat, lng = lng, hasLocation = true) }
    AdhanScheduler.scheduleAll(ctx)
    Widgets.refreshAll(ctx)
}

@SuppressLint("MissingPermission")
private fun fetchLocation(ctx: Context, onResult: (Location?) -> Unit) {
    val lm = ctx.getSystemService(LocationManager::class.java) ?: return onResult(null)
    val providers = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER, LocationManager.PASSIVE_PROVIDER).filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
    val last = providers.mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }.maxByOrNull { it.time }
    if (last != null && System.currentTimeMillis() - last.time < 6 * 3600_000L) return onResult(last)
    val p = providers.firstOrNull() ?: return onResult(last)
    if (Build.VERSION.SDK_INT >= 30) {
        lm.getCurrentLocation(p, null, ContextCompat.getMainExecutor(ctx)) { onResult(it ?: last) }
    } else {
        @Suppress("DEPRECATION")
        runCatching { lm.requestSingleUpdate(p, { l -> onResult(l) }, Looper.getMainLooper()) }.onFailure { onResult(last) }
    }
}

/** بيطلب إذن الموقع التقريبي ويحسب أقرب مدينة لعرض اسمها. */
@Composable
fun rememberLocate(onDone: (ok: Boolean) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) onDone(false) else fetchLocation(ctx) { loc ->
            if (loc == null) onDone(false) else {
                val near = Cities.nearest(loc.latitude, loc.longitude)
                applyLocation(ctx, near.name, loc.latitude, loc.longitude); onDone(true)
            }
        }
    }
    return remember {
        {
            if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                fetchLocation(ctx) { loc ->
                    if (loc == null) onDone(false) else {
                        val near = Cities.nearest(loc.latitude, loc.longitude)
                        applyLocation(ctx, near.name, loc.latitude, loc.longitude); onDone(true)
                    }
                }
            } else launcher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }
}

@Composable
fun rememberNotifPermission(onResult: (Boolean) -> Unit = {}): () -> Unit {
    val ctx = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { onResult(it) }
    return remember {
        {
            if (Build.VERSION.SDK_INT >= 33 && ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            else onResult(true)
        }
    }
}
