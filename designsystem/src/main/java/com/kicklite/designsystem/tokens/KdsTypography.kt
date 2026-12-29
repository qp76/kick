@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.kicklite.designsystem.tokens

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

/**
 * Material 3 Expressive type scale.
 *
 * Baseline styles stay calm; the `*Emphasized` styles carry the hierarchy:
 *  - hero headers          -> displaySmallEmphasized / headlineLargeEmphasized (tight tracking)
 *  - section + stream titles -> titleMediumEmphasized
 *  - buttons, chips, nav labels -> labelLargeEmphasized
 */
object KdsTypography {
    private fun TextStyle.sans(
        size: TextUnit,
        line: TextUnit,
        weight: FontWeight,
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
            // Baseline
            displayLarge = t.displayLarge.sans(57.sp, 64.sp, FontWeight.Normal, (-0.25).sp),
            displayMedium = t.displayMedium.sans(45.sp, 52.sp, FontWeight.Normal),
            displaySmall = t.displaySmall.sans(36.sp, 44.sp, FontWeight.Normal),
            headlineLarge = t.headlineLarge.sans(32.sp, 40.sp, FontWeight.Normal),
            headlineMedium = t.headlineMedium.sans(28.sp, 36.sp, FontWeight.Normal),
            headlineSmall = t.headlineSmall.sans(24.sp, 32.sp, FontWeight.Normal),
            titleLarge = t.titleLarge.sans(22.sp, 28.sp, FontWeight.Medium),
            titleMedium = t.titleMedium.sans(16.sp, 24.sp, FontWeight.Medium, 0.15.sp),
            titleSmall = t.titleSmall.sans(14.sp, 20.sp, FontWeight.Medium, 0.1.sp),
            bodyLarge = t.bodyLarge.sans(16.sp, 24.sp, FontWeight.Normal, 0.5.sp),
            bodyMedium = t.bodyMedium.sans(14.sp, 20.sp, FontWeight.Normal, 0.25.sp),
            bodySmall = t.bodySmall.sans(12.sp, 16.sp, FontWeight.Normal, 0.4.sp),
            labelLarge = t.labelLarge.sans(14.sp, 20.sp, FontWeight.Medium, 0.1.sp),
            labelMedium = t.labelMedium.sans(12.sp, 16.sp, FontWeight.Medium, 0.5.sp),
            labelSmall = t.labelSmall.sans(11.sp, 16.sp, FontWeight.Medium, 0.5.sp),

            // Emphasized (M3E)
            displayLargeEmphasized = t.displayLargeEmphasized.sans(57.sp, 64.sp, FontWeight.Bold, (-1).sp),
            displayMediumEmphasized = t.displayMediumEmphasized.sans(45.sp, 52.sp, FontWeight.Bold, (-0.8).sp),
            displaySmallEmphasized = t.displaySmallEmphasized.sans(36.sp, 44.sp, FontWeight.ExtraBold, (-0.8).sp),
            headlineLargeEmphasized = t.headlineLargeEmphasized.sans(32.sp, 40.sp, FontWeight.ExtraBold, (-0.6).sp),
            headlineMediumEmphasized = t.headlineMediumEmphasized.sans(28.sp, 36.sp, FontWeight.Bold, (-0.4).sp),
            headlineSmallEmphasized = t.headlineSmallEmphasized.sans(24.sp, 32.sp, FontWeight.Bold, (-0.2).sp),
            titleLargeEmphasized = t.titleLargeEmphasized.sans(22.sp, 28.sp, FontWeight.Bold, (-0.1).sp),
            titleMediumEmphasized = t.titleMediumEmphasized.sans(16.sp, 24.sp, FontWeight.Bold, 0.1.sp),
            titleSmallEmphasized = t.titleSmallEmphasized.sans(14.sp, 20.sp, FontWeight.Bold, 0.1.sp),
            labelLargeEmphasized = t.labelLargeEmphasized.sans(14.sp, 20.sp, FontWeight.Bold, 0.2.sp),
            labelMediumEmphasized = t.labelMediumEmphasized.sans(12.sp, 16.sp, FontWeight.Bold, 0.5.sp),
            labelSmallEmphasized = t.labelSmallEmphasized.sans(11.sp, 16.sp, FontWeight.Bold, 0.5.sp)
        )
    }
}
