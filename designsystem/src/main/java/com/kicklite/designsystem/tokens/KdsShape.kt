package com.kicklite.designsystem.tokens

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** A deliberate shape scale: compact controls, generous cards and softer hero surfaces. */
object KdsShape {
    val extraSmall = RoundedCornerShape(10.dp)
    val control = RoundedCornerShape(18.dp)
    val card = RoundedCornerShape(26.dp)
    val panel = RoundedCornerShape(32.dp)
    val hero = RoundedCornerShape(topStart = 34.dp, topEnd = 34.dp, bottomStart = 22.dp, bottomEnd = 22.dp)
    val pill = RoundedCornerShape(50)

    val material = Shapes(
        extraSmall = extraSmall,
        small = control,
        medium = card,
        large = panel,
        extraLarge = hero
    )
}
