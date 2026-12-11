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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

private class Mote(
    var x: Float, var y: Float, val size: Float, val speed: Float, val sway: Float, val phase: Float, val spin: Float
)

/** Light falling snow / sakura petals / twinkling stars drawn above the app. kind: 1 snow, 2 sakura, 3 stars. */
@Composable
fun AmbientEffect(kind: Int, modifier: Modifier = Modifier) {
    if (kind !in 1..3) return
    val motes = remember(kind) {
        val r = Random(kind)
        List(if (kind == 3) 40 else 34) {
            Mote(r.nextFloat(), r.nextFloat(), 0.6f + r.nextFloat() * 1.4f, 0.025f + r.nextFloat() * 0.05f, r.nextFloat() * 0.04f, r.nextFloat() * 6.28f, r.nextFloat() * 90f)
        }
    }
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(kind) {
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                val dt = if (last == 0L) 0f else ((now - last) / 1_000_000_000f).coerceAtMost(0.05f)
                last = now
                if (kind != 3) motes.forEach { m ->
                    m.y += m.speed * dt
                    if (m.y > 1.05f) { m.y = -0.05f; m.x = Random.nextFloat() }
                }
                tick = now
            }
        }
    }
    Canvas(modifier.fillMaxSize()) {
        tick
        val unit = size.minDimension / 100f
        motes.forEach { m ->
            val t = tick / 1_000_000_000f
            val cx = (m.x + sin(t * 0.6f + m.phase) * m.sway) * size.width
            val cy = m.y * size.height
            when (kind) {
                1 -> drawCircle(Color.White.copy(alpha = 0.75f), radius = m.size * unit * 0.8f, center = Offset(cx, cy))
                2 -> rotate(m.spin + t * 40f * (m.phase / 6.28f + 0.3f), pivot = Offset(cx, cy)) {
                    drawOval(
                        Color(0xFFFFB7C9).copy(alpha = 0.8f),
                        topLeft = Offset(cx - m.size * unit * 1.1f, cy - m.size * unit * 0.6f),
                        size = Size(m.size * unit * 2.2f, m.size * unit * 1.2f)
                    )
                }
                else -> {
                    val a = (0.35f + 0.65f * (0.5f + 0.5f * sin(t * 1.6f + m.phase * 3f))).coerceIn(0f, 1f)
                    drawCircle(Color(0xFFFFE9A8).copy(alpha = a), radius = m.size * unit * 0.45f, center = Offset(m.x * size.width, m.y * size.height))
                }
            }
        }
    }
}
