package ca.etsmtl.reservationets.ui.theme

import ca.etsmtl.reservationets.domain.CrowdingLevel
import ca.etsmtl.reservationets.domain.model.AlertSeverity

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.font.FontWeight

private val LocalStatusColors = staticCompositionLocalOf { LightStatusColors }

// Material's defaults, with bolder titles so the building names and numbers stand out on a busy screen.
private val AppTypography: Typography = Typography().let { base ->
    base.copy(
            titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
            titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
            headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.Bold),
            headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Bold))
}

/**
 * Applies the app's light or dark theme, including the status palette.
 * @param isDark Whether to use the dark theme (follows the system by default).
 * @param content The themed content.
 */
@Composable
fun ReservationEtsTheme(isDark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val statusColors = if (isDark) DarkStatusColors else LightStatusColors
    CompositionLocalProvider(LocalStatusColors provides statusColors) {
        MaterialTheme(
                colorScheme = if (isDark) DarkColors else LightColors,
                typography = AppTypography,
                content = content)
    }
}

/**
 * Responsibility: access to the status palette from any composable, like MaterialTheme.colorScheme.
 */
object AppTheme {
    /** The status palette of the current theme. */
    val statusColors: StatusColors
        @Composable
        @ReadOnlyComposable
        get() = LocalStatusColors.current

    /**
     * Gets the colors of a crowding level.
     * @param level The level.
     * @return Green, yellow or red.
     */
    @Composable
    @ReadOnlyComposable
    fun crowdingColor(level: CrowdingLevel): StatusColor = when (level) {
        CrowdingLevel.CALM -> statusColors.calm
        CrowdingLevel.MODERATE -> statusColors.moderate
        CrowdingLevel.FULL -> statusColors.full
    }

    /**
     * Gets the colors of an alert severity.
     * @param severity The severity.
     * @return Red for critical, yellow for warning, blue for information.
     */
    @Composable
    @ReadOnlyComposable
    fun severityColor(severity: AlertSeverity): StatusColor = when (severity) {
        AlertSeverity.CRITICAL -> statusColors.full
        AlertSeverity.WARNING -> statusColors.moderate
        AlertSeverity.INFO -> StatusColor(
                MaterialTheme.colorScheme.primary,
                MaterialTheme.colorScheme.primaryContainer,
                MaterialTheme.colorScheme.onPrimaryContainer)
    }
}
