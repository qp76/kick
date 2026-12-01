package com.kicklite.designsystem.tokens

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Material 3 Expressive shape scale with increased corner families for prominent surfaces. */
object KdsShape {
    val extraSmall = RoundedCornerShape(10.dp)
    val small = RoundedCornerShape(14.dp)
    val control = RoundedCornerShape(18.dp)
    val card = RoundedCornerShape(24.dp)
    val panel = RoundedCornerShape(28.dp)
    val hero = RoundedCornerShape(34.dp)
    val largeIncreased = RoundedCornerShape(38.dp)
    val extraLargeIncreased = RoundedCornerShape(44.dp)
    val extraExtraLarge = RoundedCornerShape(52.dp)
    val pill = RoundedCornerShape(50)

    val material = Shapes(
        extraSmall = extraSmall,
        small = small,
        medium = control,
        large = card,
        extraLarge = hero,
        largeIncreased = largeIncreased,
        extraLargeIncreased = extraLargeIncreased,
        extraExtraLarge = extraExtraLarge
    )
}
