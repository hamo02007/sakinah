package com.sakina.app.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.unit.Dp

/** تمويه حي حقيقي للطبقات العائمة بس (Tab Bar / المشغّل الصغير) — API 31+ وفي High/Balanced. */
@Stable
class Backdrop(val layer: GraphicsLayer) {
    var origin by mutableStateOf(Offset.Zero)
}

@Composable
fun rememberBackdrop(): Backdrop {
    val l = rememberGraphicsLayer()
    return remember(l) { Backdrop(l) }
}

fun Modifier.backdropSource(b: Backdrop?, enabled: Boolean): Modifier =
    if (b == null || !enabled) this
    else this
        .onGloballyPositioned { b.origin = it.positionInRoot() }
        .drawWithContent {
            b.layer.record { this@drawWithContent.drawContent() }
            drawLayer(b.layer)
        }

@Composable
fun Modifier.backdropBlur(b: Backdrop?, enabled: Boolean, radius: Dp, shape: Shape): Modifier {
    if (b == null || !enabled) return this
    val blurLayer = rememberGraphicsLayer()
    var pos by remember { mutableStateOf(Offset.Zero) }
    return this
        .onGloballyPositioned { pos = it.positionInRoot() }
        .clip(shape)
        .drawBehind {
            val r = radius.toPx()
            blurLayer.renderEffect = BlurEffect(r, r, TileMode.Clamp)
            blurLayer.record {
                translate(b.origin.x - pos.x, b.origin.y - pos.y) { drawLayer(b.layer) }
            }
            drawLayer(blurLayer)
        }
}
