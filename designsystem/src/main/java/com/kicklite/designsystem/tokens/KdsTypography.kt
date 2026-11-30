package com.kicklite.designsystem.tokens

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/** A clearer expressive type scale with strong page titles and compact supporting copy. */
object KdsTypography {
    private fun TextStyle.sans(
        size: TextUnit,
        line: TextUnit,
        weight: FontWeight = FontWeight.Normal,
        tracking: TextUnit = 0.sp
    ) = copy(
        fontFamily = FontFamily.SansSerif,
        fontSize = size,
        lineHeight = line,
        fontWeight = weight,
        letterSpacing = tracking
    )

    val material: Typography = Typography().let { t ->
        t.copy(
            displayLarge = t.displayLarge.sans(57.sp, 64.sp, FontWeight.Bold, (-0.5).sp),
            displayMedium = t.displayMedium.sans(45.sp, 52.sp, FontWeight.Bold, (-0.4).sp),
            displaySmall = t.displaySmall.sans(36.sp, 44.sp, FontWeight.Bold, (-0.3).sp),
            headlineLarge = t.headlineLarge.sans(32.sp, 40.sp, FontWeight.Bold, (-0.2).sp),
            headlineMedium = t.headlineMedium.sans(28.sp, 36.sp, FontWeight.SemiBold),
            headlineSmall = t.headlineSmall.sans(24.sp, 32.sp, FontWeight.SemiBold),
            titleLarge = t.titleLarge.sans(22.sp, 28.sp, FontWeight.SemiBold),
            titleMedium = t.titleMedium.sans(16.sp, 24.sp, FontWeight.SemiBold),
            titleSmall = t.titleSmall.sans(14.sp, 20.sp, FontWeight.SemiBold),
            bodyLarge = t.bodyLarge.sans(16.sp, 24.sp),
            bodyMedium = t.bodyMedium.sans(14.sp, 20.sp),
            bodySmall = t.bodySmall.sans(12.sp, 16.sp),
            labelLarge = t.labelLarge.sans(14.sp, 20.sp, FontWeight.SemiBold),
            labelMedium = t.labelMedium.sans(12.sp, 16.sp, FontWeight.Medium),
            labelSmall = t.labelSmall.sans(11.sp, 16.sp, FontWeight.Medium, 0.1.sp)
        )
    }
}
