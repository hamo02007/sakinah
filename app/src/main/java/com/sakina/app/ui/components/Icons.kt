package com.sakina.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** أيقونات بخط Phosphor (Regular ↔ Fill) — نفس مسارات المعاينة، عائلة واحدة. */
private sealed interface Shp { val fillable: Boolean; val solid: Boolean }
private class P(val d: String, override val fillable: Boolean = false, override val solid: Boolean = false, val sw: Float = 1.6f) : Shp
private class C(val cx: Float, val cy: Float, val r: Float, override val fillable: Boolean = false, override val solid: Boolean = false) : Shp
private class R(val x: Float, val y: Float, val w: Float, val h: Float, val rx: Float, override val fillable: Boolean = false, override val solid: Boolean = false) : Shp

private val ICONS: Map<String, List<Shp>> = mapOf(
    "today" to listOf(C(12f, 12f, 4f, true), P("M12 3V5M12 19V21M3 12H5M19 12H21M5.6 5.6L7 7M17 17L18.4 18.4M5.6 18.4L7 17M17 7L18.4 5.6")),
    "mushaf" to listOf(P("M4 5.5C6.5 4.2 9.3 4.2 12 6C14.7 4.2 17.5 4.2 20 5.5V19C17.5 17.8 14.7 17.8 12 19.6C9.3 17.8 6.5 17.8 4 19Z", true), P("M12 6V19.6")),
    "mosque" to listOf(P("M6 20V13A6 6 0 0 1 18 13V20Z", true), P("M12 7V4M10.5 4.5H13.5M3.5 20H20.5M3.5 20V12M20.5 20V12M10 20V17A2 2 0 0 1 14 17V20")),
    "beads" to listOf(C(12f, 5f, 2f, true), C(6.5f, 9f, 2f, true), C(17.5f, 9f, 2f, true), C(8f, 15.5f, 2f, true), C(16f, 15.5f, 2f, true), P("M12 17.5V21.5")),
    "radio" to listOf(P("M4 13A8 8 0 0 1 20 13V18A2 2 0 0 1 18 20H16.5V14H20M4 13V18A2 2 0 0 0 6 20H7.5V14H4", true)),
    "gear" to listOf(C(12f, 12f, 3f), P("M12 3.5V5.7M12 18.3V20.5M3.5 12H5.7M18.3 12H20.5M6 6L7.6 7.6M16.4 16.4L18 18M6 18L7.6 16.4M16.4 7.6L18 6")),
    "chl" to listOf(P("M14.5 6L8.5 12L14.5 18", sw = 1.75f)),
    "chr" to listOf(P("M9.5 6L15.5 12L9.5 18", sw = 1.9f)),
    "chd" to listOf(P("M6 9.5L12 15.5L18 9.5", sw = 1.9f)),
    "play" to listOf(P("M8 5.5V18.5L18 12Z", solid = true)),
    "pause" to listOf(R(7f, 5.5f, 3.5f, 13f, 1f, solid = true), R(13.5f, 5.5f, 3.5f, 13f, 1f, solid = true)),
    "plus" to listOf(P("M12 5V19M5 12H19", sw = 1.8f)),
    "minus" to listOf(P("M5 12H19", sw = 1.8f)),
    "bell" to listOf(P("M6.5 16.5V11A5.5 5.5 0 0 1 17.5 11V16.5L19 18H5ZM10 20H14", true)),
    "spk" to listOf(P("M4 9.5H7.5L12 5.5V18.5L7.5 14.5H4Z", true), P("M15.5 9A4 4 0 0 1 15.5 15M18 6.5A7.5 7.5 0 0 1 18 17.5")),
    "mute" to listOf(P("M4 9.5H7.5L12 5.5V18.5L7.5 14.5H4Z", true), P("M16 9.5L21 14.5M21 9.5L16 14.5")),
    "pin" to listOf(P("M12 21C12 21 5.5 14.8 5.5 10A6.5 6.5 0 0 1 18.5 10C18.5 14.8 12 21 12 21Z", true), C(12f, 10f, 2.3f)),
    "check" to listOf(P("M5.5 12.5L9.5 16.5L18.5 7.5", sw = 2f)),
    "repeat" to listOf(P("M17 4L20 7L17 10M20 7H8A4 4 0 0 0 4 11M7 20L4 17L7 14M4 17H16A4 4 0 0 0 20 13")),
    "eyeoff" to listOf(P("M4 4L20 20M10 6.3A9.7 9.7 0 0 1 12 6C17 6 20.5 12 20.5 12A15 15 0 0 1 17.9 15.3M6.4 8A14.6 14.6 0 0 0 3.5 12C3.5 12 7 18 12 18A8.5 8.5 0 0 0 15.4 17.3")),
    "bookmark" to listOf(P("M7 4H17V20L12 16.5L7 20Z", true)),
    "search" to listOf(C(11f, 11f, 6.5f), P("M16 16L20 20", sw = 1.7f)),
    "clock" to listOf(C(12f, 12f, 8.5f), P("M12 7.5V12L15 14")),
    "upload" to listOf(P("M12 15V4M7.5 8.5L12 4L16.5 8.5M5 15V19H19V15")),
    "download" to listOf(P("M12 4V15M7.5 10.5L12 15L16.5 10.5M5 19H19")),
    "moon" to listOf(P("M19 14.5A7.5 7.5 0 0 1 9.5 5A7.5 7.5 0 1 0 19 14.5Z", true)),
    "sunrise" to listOf(P("M5 17A7 7 0 0 1 19 17M3 20H21M12 4V8M9.5 6.5L12 4L14.5 6.5")),
    "heart" to listOf(P("M12 19.5C12 19.5 4.5 15.1 4.5 9.8A4.2 4.2 0 0 1 12 7.4A4.2 4.2 0 0 1 19.5 9.8C19.5 15.1 12 19.5 12 19.5Z", true)),
    "widget" to listOf(R(4f, 4f, 7f, 7f, 2f, true), R(13f, 4f, 7f, 7f, 2f, true), R(4f, 13f, 16f, 7f, 2f, true)),
    "aa" to listOf(P("M5 7V5.5H19V7M12 5.5V18.5M9 18.5H15")),
    "target" to listOf(C(12f, 12f, 8.5f), C(12f, 12f, 4.5f), C(12f, 12f, 1.2f, solid = true)),
    "close" to listOf(P("M6 6L18 18M18 6L6 18", sw = 1.8f)),
    "dots" to listOf(C(6f, 12f, 1.6f, solid = true), C(12f, 12f, 1.6f, solid = true), C(18f, 12f, 1.6f, solid = true)),
    "trash" to listOf(P("M5 7H19M10 7V5H14V7M7 7L8 20H16L17 7")),
    "copy" to listOf(R(8f, 8f, 11f, 12f, 2f), P("M5 16V6A2 2 0 0 1 7 4H15")),
    "undo" to listOf(P("M8 8H15A5 5 0 0 1 15 18H9M8 8L11 5M8 8L11 11")),
    "warn" to listOf(P("M12 4L21 20H3ZM12 10V14M12 17V17.2")),
    "sun" to listOf(C(12f, 12f, 4f, true), P("M12 3V5M12 19V21M3 12H5M19 12H21M5.6 5.6L7 7M17 17L18.4 18.4M5.6 18.4L7 17M17 7L18.4 5.6")),
    "book" to listOf(P("M6 4H18V20H6A2 2 0 0 1 4 18V6A2 2 0 0 1 6 4ZM4 18A2 2 0 0 1 6 16H18", true)),
)

@Composable
fun SkIcon(
    name: String,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 22.dp,
    filled: Boolean = false,
    contentDescription: String? = null,
) {
    val shapes = ICONS[name] ?: ICONS.getValue("dots")
    val paths = remember(name) { shapes.map { if (it is P) PathParser().parsePathString(it.d).toPath() else null } }
    val sem = if (contentDescription != null) Modifier.semantics { this.contentDescription = contentDescription } else Modifier
    Canvas(modifier.size(size).then(sem)) {
        val k = this.size.minDimension / 24f
        scale(k, k, pivot = Offset.Zero) {
            shapes.forEachIndexed { i, s ->
                val fill = s.solid || (filled && s.fillable)
                when (s) {
                    is P -> {
                        val path: Path = paths[i]!!
                        if (fill) drawPath(path, tint, style = Fill)
                        drawPath(path, tint, style = Stroke(width = s.sw, cap = StrokeCap.Round, join = StrokeJoin.Round))
                    }
                    is C -> {
                        if (fill) drawCircle(tint, s.r, Offset(s.cx, s.cy))
                        else drawCircle(tint, s.r, Offset(s.cx, s.cy), style = Stroke(1.6f))
                    }
                    is R -> {
                        if (fill) drawRoundRect(tint, Offset(s.x, s.y), Size(s.w, s.h), CornerRadius(s.rx), style = Fill)
                        else drawRoundRect(tint, Offset(s.x, s.y), Size(s.w, s.h), CornerRadius(s.rx), style = Stroke(1.6f))
                    }
                }
            }
        }
    }
}
