package com.kicklite.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kicklite.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Launch animation, painted entirely from the active colour scheme so it follows the user's palette:
 * a bloom of rounded petals spins open with a bouncy spring, ripples radiate from the logo,
 * and the wordmark springs in letter by letter before the whole screen lifts away.
 */
@Composable
fun LaunchSplashOverlay(onFinished: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val background = scheme.background
    val primary = scheme.primary
    val accent = scheme.tertiary
    val textColor = scheme.onBackground
    val muted = scheme.onSurfaceVariant

    val word = "KICK LITE"
    val glow = remember { Animatable(0f) }
    val bloom = remember { Animatable(0f) }
    val spin = remember { Animatable(0f) }
    val logo = remember { Animatable(0f) }
    val ripple = remember { Animatable(0f) }
    val tagline = remember { Animatable(0f) }
    val exit = remember { Animatable(0f) }
    val letters = remember { List(word.length) { Animatable(0f) } }

    val idle = rememberInfiniteTransition(label = "splash-idle")
    val breathe by idle.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breathe"
    )
    val drift by idle.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "drift"
    )

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { glow.animateTo(1f, spring(dampingRatio = 1f, stiffness = 60f)) }
            launch { bloom.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 120f)) }
            launch { spin.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 70f)) }
            launch {
                delay(260)
                logo.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 220f))
            }
            launch {
                delay(420)
                ripple.animateTo(1f, tween(1300, easing = FastOutSlowInEasing))
            }
            letters.forEachIndexed { i, a ->
                launch {
                    delay(620L + i * 55L)
                    a.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 300f))
                }
            }
            launch {
                delay(1100)
                tagline.animateTo(1f, tween(500, easing = FastOutSlowInEasing))
            }
        }
        delay(650)
        exit.animateTo(1f, tween(420, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = 1f - exit.value
                val s = 1f + exit.value * 0.12f
                scaleX = s
                scaleY = s
            }
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        // Colour wash behind everything.
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.22f * glow.value), primary.copy(alpha = 0.07f * glow.value), background),
                    center = Offset(size.width / 2f, size.height * 0.46f),
                    radius = size.maxDimension * (0.25f + 0.45f * glow.value)
                )
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(300.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(300.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)

                    // Ripples radiating from the centre.
                    for (k in 0..1) {
                        val t = ((ripple.value - k * 0.22f) / (1f - k * 0.22f)).coerceIn(0f, 1f)
                        if (t > 0f && t < 1f) {
                            drawCircle(
                                color = accent.copy(alpha = (1f - t) * 0.55f),
                                radius = size.minDimension * (0.2f + 0.3f * t),
                                center = c,
                                style = Stroke(width = (3f - 2f * t).dp.toPx())
                            )
                        }
                    }

                    // Bloom of rounded petals: 6 squircle-ish blades rotate open with the spring.
                    val petals = 6
                    val side = size.minDimension * 0.36f * bloom.value.coerceAtLeast(0f)
                    for (i in 0 until petals) {
                        val base = i * (360f / petals)
                        val angle = base + spin.value * 90f + drift * 0.08f
                        val color = if (i % 2 == 0) primary else accent
                        rotate(degrees = angle, pivot = c) {
                            drawRoundRect(
                                color = color.copy(alpha = 0.20f + 0.10f * breathe),
                                topLeft = Offset(c.x - side / 2f, c.y - side * 0.95f),
                                size = Size(side, side * 0.95f),
                                cornerRadius = CornerRadius(side * 0.46f, side * 0.46f)
                            )
                        }
                    }
                    // Solid core disc the logo sits on.
                    drawCircle(
                        color = scheme.surfaceContainerHigh,
                        radius = size.minDimension * 0.19f * logo.value.coerceAtLeast(0f),
                        center = c
                    )
                    drawCircle(
                        color = primary.copy(alpha = 0.55f),
                        radius = size.minDimension * 0.19f * logo.value.coerceAtLeast(0f),
                        center = c,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }
                Image(
                    painter = painterResource(R.drawable.kick_splash_logo),
                    contentDescription = "Kick Lite",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(112.dp)
                        .graphicsLayer {
                            val s = logo.value.coerceAtLeast(0f) * (1f + 0.03f * breathe)
                            scaleX = s
                            scaleY = s
                            alpha = logo.value.coerceIn(0f, 1f)
                        }
                )
            }
            Spacer(Modifier.height(6.dp))
            Row {
                word.forEachIndexed { i, ch ->
                    Text(
                        text = ch.toString(),
                        color = textColor,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 4.sp,
                        modifier = Modifier.graphicsLayer {
                            val v = letters[i].value
                            alpha = v.coerceIn(0f, 1f)
                            translationY = (1f - v) * 38.dp.toPx()
                        }
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "STREAM LIGHT. STAY LIVE.",
                color = muted,
                fontSize = 11.sp,
                letterSpacing = 3.sp,
                modifier = Modifier.graphicsLayer { alpha = tagline.value }
            )
        }
    }
}
