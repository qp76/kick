package com.kicklite.presentation

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kicklite.R
import kotlinx.coroutines.delay

@Composable
fun LaunchSplashOverlay(onFinished: () -> Unit) {
    var visible by remember { mutableStateOf(false) }
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(520, easing = FastOutSlowInEasing),
        label = "launchLogoAlpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.72f,
        animationSpec = tween(850, easing = FastOutSlowInEasing),
        label = "launchLogoScale"
    )
    val motion = rememberInfiniteTransition(label = "launchMotion")
    val orbitRotation by motion.animateFloat(0f, 360f, infiniteRepeatable(tween(2600, easing = LinearEasing)), label = "orbit")
    val glow by motion.animateFloat(0.45f, 0.9f, infiniteRepeatable(tween(850, easing = FastOutSlowInEasing), repeatMode = androidx.compose.animation.core.RepeatMode.Reverse), label = "glow")

    LaunchedEffect(Unit) {
        visible = true
        delay(1500)
        visible = false
        delay(380)
        onFinished()
    }

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF101C18)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier.size(310.dp).graphicsLayer { this.alpha = glow }
                    .background(Brush.radialGradient(listOf(Color(0x6653FC18), Color(0x2571866B), Color.Transparent)), CircleShape)
            )
            Box(modifier = Modifier.size(218.dp).graphicsLayer { rotationZ = orbitRotation }.border(1.dp, Color(0x887FFB63), CircleShape))
            Box(modifier = Modifier.size(188.dp).graphicsLayer { rotationZ = -orbitRotation * 0.62f }.border(1.dp, Color(0x55E8FFD8), CircleShape))
            Image(
                painter = painterResource(R.drawable.kick_lite_icon),
                contentDescription = "Kick Lite",
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .size(178.dp)
                    .graphicsLayer {
                        this.alpha = alpha
                        scaleX = scale
                        scaleY = scale
                        rotationZ = (1f - scale) * -8f
                    }
            )
        }
    }
}
