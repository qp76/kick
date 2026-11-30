package com.kicklite.presentation

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.kicklite.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LaunchSplashOverlay(onFinished: () -> Unit) {
    val splashAlpha = remember { Animatable(0f) }
    val scale = remember { Animatable(0.88f) }
    val lift = remember { Animatable(18f) }
    val reveal = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { splashAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
            launch { scale.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = 360f)) }
            launch { lift.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 300f)) }
            launch {
                delay(180)
                reveal.animateTo(1f, tween(620, easing = FastOutSlowInEasing))
            }
        }
        delay(620)
        splashAlpha.animateTo(0f, tween(240, easing = FastOutSlowInEasing))
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFF07130E),
                    0.52f to Color(0xFF0C1C13),
                    1f to Color(0xFF050B08)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(260.dp)
                .blur(70.dp)
                .background(Color(0x6653FC18), androidx.compose.foundation.shape.CircleShape)
                .graphicsLayer { alpha = 0.34f }
        )

        Image(
            painter = painterResource(R.drawable.kick_splash_logo),
            contentDescription = "Kick Lite",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .width(286.dp)
                .height(216.dp)
                .offset(y = (-12).dp)
                .graphicsLayer {
                    this.alpha = splashAlpha.value
                    scaleX = scale.value
                    scaleY = scale.value
                    translationY = lift.value
                }
        )

        Canvas(
            modifier = Modifier
                .width(220.dp)
                .height(3.dp)
                .offset(y = 126.dp)
                .graphicsLayer { alpha = splashAlpha.value }
        ) {
            val end = size.width * reveal.value
            if (end > 0f) {
                drawLine(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, Color(0xFF53FC18), Color(0xFFD8FFB8), Color.Transparent)
                    ),
                    start = androidx.compose.ui.geometry.Offset((size.width - end) / 2f, size.height / 2f),
                    end = androidx.compose.ui.geometry.Offset((size.width + end) / 2f, size.height / 2f),
                    strokeWidth = size.height,
                    cap = StrokeCap.Round
                )
            }
        }
    }
}
