package com.kicklite.designsystem.tokens

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily

/** Consistent platform sans-serif typography across the complete Material scale. */
object KdsTypography {
    private fun TextStyle.sans() = copy(fontFamily = FontFamily.SansSerif)

    val material: Typography = Typography().let { t ->
        t.copy(
            displayLarge = t.displayLarge.sans(),
            displayMedium = t.displayMedium.sans(),
            displaySmall = t.displaySmall.sans(),
            headlineLarge = t.headlineLarge.sans(),
            headlineMedium = t.headlineMedium.sans(),
            headlineSmall = t.headlineSmall.sans(),
            titleLarge = t.titleLarge.sans(),
            titleMedium = t.titleMedium.sans(),
            titleSmall = t.titleSmall.sans(),
            bodyLarge = t.bodyLarge.sans(),
            bodyMedium = t.bodyMedium.sans(),
            bodySmall = t.bodySmall.sans(),
            labelLarge = t.labelLarge.sans(),
            labelMedium = t.labelMedium.sans(),
            labelSmall = t.labelSmall.sans()
        )
    }
}
