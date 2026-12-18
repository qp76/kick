package com.kicklite.presentation.shared

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.kicklite.R
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private class Mote(
    var x: Float, var y: Float, val size: Float, val speed: Float, val sway: Float, val phase: Float, val spin: Float
)

/**
 * Falling snowflakes / sakura petals / glowing yellow stars, drawn from real transparent images.
 * kind: 1 snow, 2 sakura, 3 stars (they fall and shine on and off).
 */
@Composable
fun AmbientEffect(kind: Int, modifier: Modifier = Modifier) {
    if (kind !in 1..3) return
    val image: ImageBitmap = ImageBitmap.imageResource(
        when (kind) { 1 -> R.drawable.fx_snow; 2 -> R.drawable.fx_sakura; else -> R.drawable.fx_star }
    )
    val motes = remember(kind) {
        val r = Random(kind * 31)
        List(if (kind == 3) 26 else 22) {
            Mote(r.nextFloat(), r.nextFloat(), 0.7f + r.nextFloat() * 1.0f, 0.03f + r.nextFloat() * 0.05f,
                0.01f + r.nextFloat() * 0.04f, r.nextFloat() * 6.28f, r.nextFloat() * 360f)
        }
    }
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(kind) {
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                last = now
                motes.forEach { m ->
                    m.y += m.speed * dt
                    if (m.y > 1.08f) { m.y = -0.08f; m.x = Random.nextFloat() }
                }
                tick = now
            }
        }
    }
    Canvas(modifier.fillMaxSize()) {
        tick
        val t = tick / 1_000_000_000f
        val unit = size.minDimension / 100f
        motes.forEach { m ->
            val px = (m.size * unit * (if (kind == 3) 5.5f else 5f)).roundToInt().coerceAtLeast(4)
            val cx = (m.x + sin(t * 0.6f + m.phase) * m.sway) * size.width
            val cy = m.y * size.height
            val alpha: Float
            var scale = 1f
            if (kind == 3) {
                // Shine on and off.
                val s = 0.5f + 0.5f * sin(t * 1.9f + m.phase * 3f)
                alpha = 0.12f + 0.88f * s
                scale = 0.75f + 0.45f * s
            } else alpha = if (kind == 1) 0.8f else 0.9f
            val sz = (px * scale).roundToInt().coerceAtLeast(4)
            val angle = if (kind == 3) 0f else m.spin + t * 28f * (m.phase / 6.28f + 0.3f)
            rotate(angle, pivot = Offset(cx, cy)) {
                drawImage(
                    image,
                    dstOffset = IntOffset((cx - sz / 2f).roundToInt(), (cy - sz / 2f).roundToInt()),
                    dstSize = IntSize(sz, sz),
                    alpha = alpha
                )
            }
        }
    }
}
