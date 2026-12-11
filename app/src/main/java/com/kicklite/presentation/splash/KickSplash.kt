package com.kicklite.presentation.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.zIndex
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import com.kicklite.R
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Particle launch animation (engine adapted from YumaPlayer, GPL-3.0, by MuwMix).
 * Dust gathers into the Kick logo outline, the logo ignites, then bursts with a shockwave.
 */
@Composable
fun KickParticleSplash(onFinished: () -> Unit) {
    val green = Color(0xFF53FC18)
    val density = LocalDensity.current.density
    val logo: ImageBitmap = ImageBitmap.imageResource(R.drawable.kick_splash_logo)
    val outline = remember { LogoOutline.from(logo.asAndroidBitmap()) }
    val engine = remember { SplashEngine() }
    val renderer = remember { SplashRenderer() }
    var frameTick by remember { mutableLongStateOf(0L) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val fade = remember { Animatable(1f) }

    LaunchedEffect(size) {
        if (size.width == 0 || size.height == 0) return@LaunchedEffect
        SplashSlots.customVectorPath = outline?.path
        engine.init(size.width.toFloat(), size.height.toFloat(), density)
        var last = 0L
        while (true) {
            androidx.compose.runtime.withFrameNanos { now ->
                val dt = if (last == 0L) 0.016f else ((now - last) / 1_000_000_000f).coerceAtMost(0.033f)
                last = now
                engine.update(dt, now / 1_000_000L)
                frameTick = now
            }
            if (engine.currentPhase == SplashPhase.Idle && engine.shockwave == null) break
        }
        fade.animateTo(0f, tween(SplashConfig.Reveal.FADE_MS))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .zIndex(100f)
            .alpha(fade.value)
            .background(
                androidx.compose.ui.graphics.Brush.linearGradient(
                    0f to Color(0xFF042504),
                    0.38f to Color(0xFF010401),
                    0.62f to Color(0xFF010401),
                    1f to Color(0xFF042504)
                )
            )
            .onSizeChanged { size = it }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            frameTick // read to redraw every frame
            if (engine.width <= 0f) return@Canvas
            with(renderer) { render(engine, true, green, green) }

            // Fill the real logo in while the particles ignite, then let it flash away with the burst.
            val o = outline ?: return@Canvas
            val logoAlpha = when (engine.currentPhase) {
                SplashPhase.Ignite -> {
                    val p = (engine.phaseElapsedMs / SplashConfig.Timings.IGNITE_FULL_MS).coerceIn(0f, 1f)
                    p * p
                }
                SplashPhase.Burst -> engine.particleAlpha
                else -> 0f
            }
            if (logoAlpha > 0.01f) {
                val b = android.graphics.RectF()
                o.path.computeBounds(b, true)
                val boxPx = SplashSlots.boxSize(SplashSlots.SHAPE_LOGO, engine.width, engine.height, density)
                val s = boxPx / max(b.width(), b.height())
                val k = logo.width.toFloat() / o.maskW
                val dw = (logo.width * (s / k)).roundToInt()
                val dh = (logo.height * (s / k)).roundToInt()
                val cx = center.x - (b.centerX() * s)
                val cy = center.y - (b.centerY() * s)
                drawImage(
                    image = logo,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(logo.width, logo.height),
                    dstOffset = IntOffset(cx.roundToInt(), cy.roundToInt()),
                    dstSize = IntSize(dw, dh),
                    alpha = logoAlpha.coerceIn(0f, 1f)
                )
            }
        }
    }
}
