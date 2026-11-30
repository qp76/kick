package com.kicklite.designsystem.tokens

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Expressive, soft geometry shared by cards, controls and sheets. */
object KdsShape {
    val control = RoundedCornerShape(16.dp)
    val card = RoundedCornerShape(26.dp)
    val panel = RoundedCornerShape(32.dp)
    val pill = RoundedCornerShape(50)

    val material = Shapes(small = control, medium = card, large = panel)
}
