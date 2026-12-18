package com.kicklite.designsystem.tokens

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp

/** Expanded Material 3 Expressive shape scale. */
object KdsShape {
    val extraSmall = RoundedCornerShape(8.dp)
    val small = RoundedCornerShape(12.dp)
    val control = RoundedCornerShape(16.dp)
    val medium = RoundedCornerShape(16.dp)
    val large = RoundedCornerShape(24.dp)
    val card = RoundedCornerShape(24.dp)
    val extraLarge = RoundedCornerShape(28.dp)
    val panel = extraLarge
    val extraLargeIncreased = RoundedCornerShape(32.dp)
    val hero = extraLargeIncreased
    val extraExtraLarge = RoundedCornerShape(48.dp)
    val pill = CircleShape

    /** Top-rounded bottom sheet (live chat). */
    val sheet = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp)

    // Segmented list: outer corners are large, inner corners are tight.
    val segmentOuter = 24.dp
    val segmentInner = 4.dp
    val segmentGap = 2.dp
}
