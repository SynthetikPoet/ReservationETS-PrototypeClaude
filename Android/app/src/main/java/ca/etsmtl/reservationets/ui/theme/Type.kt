package ca.etsmtl.reservationets.ui.theme

import ca.etsmtl.reservationets.R

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Barlow, for body text (400, 500, 600). */
val BarlowFamily = FontFamily(
        Font(R.font.barlow_regular, FontWeight.Normal),
        Font(R.font.barlow_medium, FontWeight.Medium),
        Font(R.font.barlow_semibold, FontWeight.SemiBold))

/** Barlow Condensed, for building letters, big numbers and titles (600, 700). */
val BarlowCondensedFamily = FontFamily(
        Font(R.font.barlow_condensed_semibold, FontWeight.SemiBold),
        Font(R.font.barlow_condensed_bold, FontWeight.Bold))

// tabular figures so counts and times do not jitter when they update
private const val TABULAR = "tnum"

// lineHeight must be in sp like fontSize: mixing sp and em makes Compose throw "Cannot perform operation for Sp and Em"
private fun body(size: Int, weight: FontWeight = FontWeight.Normal, lineHeightRatio: Float = 1.5f) = TextStyle(
        fontFamily = BarlowFamily,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = (size * lineHeightRatio).sp,
        fontFeatureSettings = TABULAR)

private fun condensed(size: Int, weight: FontWeight = FontWeight.Bold, lineHeightRatio: Float = 1.15f) = TextStyle(
        fontFamily = BarlowCondensedFamily,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = (size * lineHeightRatio).sp,
        fontFeatureSettings = TABULAR)

/** Type scale of DESIGN.md: 12 / 14 / 16 / 20 / 28 / 44 / 72, condensed for display, Barlow for the rest. */
val AppTypography = Typography(
        displayLarge = condensed(72, lineHeightRatio = 1.05f),
        displayMedium = condensed(44, lineHeightRatio = 1.05f),
        displaySmall = condensed(28, lineHeightRatio = 1.1f),
        headlineLarge = condensed(44, lineHeightRatio = 1.05f),
        headlineMedium = condensed(28, lineHeightRatio = 1.1f),
        headlineSmall = condensed(28, FontWeight.SemiBold, 1.1f),
        titleLarge = condensed(28, lineHeightRatio = 1.1f),
        titleMedium = body(20, FontWeight.SemiBold, 1.3f),
        titleSmall = body(16, FontWeight.SemiBold),
        bodyLarge = body(16),
        bodyMedium = body(14, lineHeightRatio = 1.45f),
        bodySmall = body(12, lineHeightRatio = 1.4f),
        labelLarge = body(14, FontWeight.SemiBold, 1.3f),
        labelMedium = body(12, FontWeight.SemiBold, 1.3f),
        labelSmall = body(12, FontWeight.Medium, 1.3f))
