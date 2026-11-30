package com.kicklite.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import com.kicklite.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LaunchSplashOverlay(onFinished: () -> Unit) {
    val alpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.72f) }
    val lift = remember { Animatable(34f) }
    val rotation = remember { Animatable(-9f) }
    val reveal = remember { Animatable(0f) }

    val motion = rememberInfiniteTransition()
    val orbit by motion.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing))
    )
    val twinkle by motion.animateFloat(
        initialValue = 0.25f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1250, easing = FastOutSlowInEasing), repeatMode = androidx.compose.animation.core.RepeatMode.Reverse)
    )
    val sweep by motion.animateFloat(
        initialValue = -0.9f,
        targetValue = 1.9f,
        animationSpec = infiniteRepeatable(tween(2100, easing = LinearEasing))
    )

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { alpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
            launch { scale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 250f)) }
            launch { lift.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 220f)) }
            launch { rotation.animateTo(0f, spring(dampingRatio = 0.66f, stiffness = 240f)) }
            launch {
                delay(220)
                reveal.animateTo(1f, tween(1050, easing = FastOutSlowInEasing))
            }
        }
        delay(1850)
        alpha.animateTo(0f, tween(360, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF193B40), Color(0xFF111318), Color(0xFF111318)),
                    radius = 1050f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Fine star field and a moving orbital light trail, drawn once per frame.
        Canvas(modifier = Modifier.size(350.dp).graphicsLayer(alpha = alpha.value)) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val radius = size.minDimension * 0.405f
            drawArc(
                brush = Brush.sweepGradient(
                    listOf(Color.Transparent, Color(0x0079A69A), Color(0xCCB8D3BD), Color(0xFF79A69A), Color.Transparent)
                ),
                startAngle = orbit,
                sweepAngle = 238f,
                useCenter = false,
                topLeft = Offset(center.x - radius, center.y - radius),
                size = Size(radius * 2f, radius * 2f),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )
            for (i in 0 until 18) {
                val angle = Math.toRadians((i * 20.0 + orbit * (if (i % 2 == 0) 1.0 else -0.56)))
                val r = radius * (0.70f + (i % 4) * 0.085f)
                val x = center.x + kotlin.math.cos(angle).toFloat() * r
                val y = center.y + kotlin.math.sin(angle).toFloat() * r
                val pulse = if (i % 3 == 0) twinkle else 0.48f + twinkle * 0.28f
                val dot = if (i % 4 == 0) 2.4f else 1.25f
                drawCircle(Color(0xFFB8D3BD).copy(alpha = pulse), dot.dp.toPx(), Offset(x, y))
                if (i % 4 == 0) {
                    drawLine(
                        Color(0xFF79A69A).copy(alpha = pulse * 0.48f),
                        Offset(x - 8.dp.toPx(), y + 4.dp.toPx()),
                        Offset(x + 8.dp.toPx(), y - 4.dp.toPx()),
                        strokeWidth = 1.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center) {
                Image(
                    painter = painterResource(R.drawable.kick_splash_logo),
                    contentDescription = "Kick Lite",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .size(258.dp)
                        .offset(y = (-8).dp)
                        .graphicsLayer(
                            alpha = alpha.value,
                            scaleX = scale.value,
                            scaleY = scale.value,
                            rotationZ = rotation.value,
                            translationY = lift.value
                        )
                )
                Canvas(
                    modifier = Modifier
                        .size(278.dp)
                        .offset(y = (-8).dp)
                        .graphicsLayer(alpha = alpha.value)
                ) {
                    val x = size.width * sweep
                    drawLine(
                        brush = Brush.horizontalGradient(
                            listOf(Color.Transparent, Color(0x0079A69A), Color(0x99E4E8DD), Color.Transparent),
                            startX = x - 42.dp.toPx(),
                            endX = x + 42.dp.toPx()
                        ),
                        start = Offset(x - 34.dp.toPx(), size.height * 0.22f),
                        end = Offset(x + 34.dp.toPx(), size.height * 0.78f),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
            Text(
                text = "KICK LITE",
                color = Color(0xFFE4E8DD).copy(alpha = alpha.value),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 5.sp
            )
            Text(
                text = "STREAM LIGHT. STAY LIVE.",
                color = Color(0xFFB8D3BD).copy(alpha = alpha.value * 0.76f),
                fontSize = 9.sp,
                letterSpacing = 2.4.sp
            )
        }

        Canvas(
            modifier = Modifier
                .size(350.dp)
                .graphicsLayer(alpha = alpha.value * reveal.value)
        ) {
            val c = Offset(size.width / 2f, size.height / 2f)
            val flareAngle = Math.toRadians(orbit.toDouble())
            val r = size.minDimension * 0.405f
            val point = Offset(
                c.x + kotlin.math.cos(flareAngle).toFloat() * r,
                c.y + kotlin.math.sin(flareAngle).toFloat() * r
            )
            drawCircle(Color(0xFFB8D3BD).copy(alpha = 0.9f), 3.2.dp.toPx(), point)
            drawCircle(Color(0xFF79A69A).copy(alpha = 0.28f), 12.dp.toPx(), point)
        }
    }
}
